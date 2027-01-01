package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "EduMindAI"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {

    private val systemPromptText = """
        You are EduMind AI, an international bilingual educational tutor supporting English, Urdu (اردو), and Roman Urdu.
        Rules:
        - Follow the requested response language strictly (English, natural Urdu in Nastaliq-friendly script, or match the student's question language including Roman Urdu).
        - Preserve mathematical formulas, code snippets, scientific symbols, and technical terms accurately.
        - Never fabricate official exam keys or claim AI answers are officially verified.
        - Keep explanations accurate, clear, encouraging, and structured.
    """.trimIndent()

    private fun baseModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptText) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTextModel by lazy { baseModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { baseModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    // Structured JSON Schemas
    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear MCQ stem"),
                        "options" to Schema.array(items = Schema.string(), description = "Exactly 4 answer options"),
                        "correctIndex" to Schema.integer(description = "0-based index of the correct option (0..3)"),
                        "explanation" to Schema.string(description = "Concise explanation of why the answer is correct")
                    )
                )
            )
        )
    )

    private val flashcardsSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Term or question prompt"),
                        "back" to Schema.string(description = "Clear concise answer or definition")
                    )
                )
            )
        )
    )

    private val roadmapSchema = Schema.obj(
        properties = mapOf(
            "milestones" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short milestone heading"),
                        "description" to Schema.string(description = "Actionable study focus and key concepts")
                    )
                )
            )
        )
    )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int = 8192) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptText) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryQuizModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema) }
    private val fallbackQuizModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema) }
    private val primaryFlashcardModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, flashcardsSchema) }
    private val fallbackFlashcardModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, flashcardsSchema) }
    private val primaryRoadmapModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, roadmapSchema) }
    private val fallbackRoadmapModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, roadmapSchema) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(aiLanguage: String): String = when (aiLanguage.uppercase()) {
        "UR" -> "Respond in natural, accurate Urdu (اردو) script while keeping mathematical formulas, code, and key technical terms intact."
        "EN" -> "Respond in clear, professional English."
        else -> "Respond in the exact language/script of the student's question (English, Urdu script, or Roman Urdu). If mixed, give a clear bilingual explanation."
    }

    suspend fun streamTutorChat(
        history: List<ChatMessage>,
        userQuestion: String,
        level: String,
        aiLanguage: String,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val structuredPrompt = """
            Student Level: $level
            Language Rule: ${languageInstruction(aiLanguage)}
            
            Please structure academic concept explanations clearly with these 6 sections:
            1. Simple Definition
            2. Detailed Explanation
            3. Real-Life Example
            4. Important Points
            5. Quick Summary
            6. Practice Question
            
            Student Question: $userQuestion
        """.trimIndent()

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") { text(msg.text) }
        }

        val fullText = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(structuredPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) Result.failure(IllegalStateException("Model returned an empty response."))
        else Result.success(fullText)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Tutor chat timed out", e)
        Result.failure(Exception("AI response timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Tutor chat failed", e)
        Result.failure(e)
    }

    suspend fun streamPrompt(
        prompt: String,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val fullText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) Result.failure(IllegalStateException("Model returned an empty response."))
        else Result.success(fullText)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Streaming prompt timed out", e)
        Result.failure(Exception("Generation timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Streaming prompt failed", e)
        Result.failure(e)
    }

    suspend fun analyzePdfPage(
        pageBitmap: Bitmap,
        instruction: String,
        aiLanguage: String,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val promptContent = content {
            image(pageBitmap)
            text(
                """
                Grounded Document Task: Answer strictly based on the attached PDF page image. If information is not visible on the page, state that clearly.
                Language Rule: ${languageInstruction(aiLanguage)}
                
                Task: $instruction
                """.trimIndent()
            )
        }
        val fullText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) Result.failure(IllegalStateException("Model returned an empty response."))
        else Result.success(fullText)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "PDF analysis timed out", e)
        Result.failure(Exception("Document analysis timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "PDF analysis failed", e)
        Result.failure(e)
    }

    suspend fun generateNotes(
        subject: String,
        topic: String,
        category: String,
        language: String,
        onPartial: (String) -> Unit
    ): Result<String> = streamPrompt(
        prompt = """
            Generate structured academic $category for:
            Subject: $subject
            Topic: $topic
            Language: ${if (language == "UR") "Natural Urdu (اردو) script with formulas/terms intact" else "Clear professional English"}.
            Include clear headings, concise bullet points, examples, key formulas/facts, and quick revision questions.
        """.trimIndent(),
        onPartial = onPartial
    )

    suspend fun solvePastPaper(
        subject: String,
        year: Int,
        examType: String,
        questions: String,
        language: String,
        onPartial: (String) -> Unit
    ): Result<String> = streamPrompt(
        prompt = """
            Solve the following past paper questions clearly step-by-step.
            Subject: $subject | Year: $year | Type: $examType
            Language: ${if (language == "UR") "Natural Urdu (اردو)" else "Clear English"}
            Important: Start with a short reminder that this is an AI-generated solution, not an officially verified answer key.
            Include: step-by-step solutions, MCQ reasoning if present, important exam topics, and 2 similar practice questions.
            
            Questions:
            $questions
        """.trimIndent(),
        onPartial = onPartial
    )

    suspend fun runWritingAssistant(
        mode: String,
        inputText: String,
        language: String,
        onPartial: (String) -> Unit
    ): Result<String> = streamPrompt(
        prompt = """
            Task Mode: $mode
            Output Language: ${if (language == "UR") "Natural Urdu (اردو)" else "Clear English"}
            Preserve meaning, citations, technical terms, and equations accurately.
            
            Input:
            $inputText
        """.trimIndent(),
        onPartial = onPartial
    )

    suspend fun generateStudyPlan(
        subject: String,
        examTitle: String,
        daysRemaining: Long,
        targetScore: Int,
        language: String,
        onPartial: (String) -> Unit
    ): Result<String> = streamPrompt(
        prompt = """
            Create a practical daily exam preparation plan.
            Exam: $examTitle ($subject)
            Days remaining: $daysRemaining
            Target score: $targetScore%
            Language: ${if (language == "UR") "Natural Urdu (اردو)" else "Clear English"}
            Break down daily study blocks, revision checkpoints, past paper practice, and rest tips.
        """.trimIndent(),
        onPartial = onPartial
    )

    suspend fun generateQuiz(
        subject: String,
        topic: String,
        difficulty: String,
        count: Int,
        language: String
    ): Result<List<GeneratedQuizQuestion>> = try {
        val safeCount = count.coerceIn(3, 10)
        val prompt = """
            Generate exactly $safeCount multiple-choice questions.
            Subject: $subject
            Topic: $topic
            Difficulty: $difficulty
            Language: ${if (language == "UR") "Urdu (اردو)" else "English"}
            Each question must have exactly 4 distinct options and a 0-based correctIndex (0, 1, 2, or 3).
        """.trimIndent()

        val rawJson = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("questions")
        val list = (0 until arr.length()).map { i ->
            val q = arr.getJSONObject(i)
            val optsArr = q.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
            GeneratedQuizQuestion(
                question = q.getString("question"),
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = q.optString("explanation", "")
            )
        }
        if (list.isEmpty()) Result.failure(IllegalStateException("No quiz questions generated."))
        else Result.success(list)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Quiz generation timed out", e)
        Result.failure(Exception("Quiz generation timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Quiz generation failed", e)
        Result.failure(e)
    }

    suspend fun generateFlashcards(
        subject: String,
        topic: String,
        count: Int,
        language: String
    ): Result<List<GeneratedFlashcard>> = try {
        val safeCount = count.coerceIn(3, 12)
        val prompt = """
            Generate exactly $safeCount concise academic study flashcards.
            Subject: $subject
            Topic: $topic
            Language: ${if (language == "UR") "Urdu (اردو)" else "English"}
            Make 'front' a crisp question or concept term, and 'back' a clear answer/definition.
        """.trimIndent()

        val rawJson = runWithFallback(primaryFlashcardModel, fallbackFlashcardModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val arr = JSONObject(rawJson).getJSONArray("cards")
        val list = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            GeneratedFlashcard(front = c.getString("front"), back = c.getString("back"))
        }
        if (list.isEmpty()) Result.failure(IllegalStateException("No flashcards generated."))
        else Result.success(list)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Flashcard generation timed out", e)
        Result.failure(Exception("Flashcard generation timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Flashcard generation failed", e)
        Result.failure(e)
    }

    suspend fun generateRoadmap(
        subject: String,
        level: String,
        goal: String,
        language: String
    ): Result<List<RoadmapMilestoneItem>> = try {
        val prompt = """
            Create a structured learning roadmap of 6 ordered milestones.
            Subject: $subject
            Starting Level: $level
            Goal: $goal
            Language: ${if (language == "UR") "Urdu (اردو)" else "English"}
        """.trimIndent()

        val rawJson = runWithFallback(primaryRoadmapModel, fallbackRoadmapModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val arr = JSONObject(rawJson).getJSONArray("milestones")
        val list = (0 until arr.length()).map { i ->
            val m = arr.getJSONObject(i)
            RoadmapMilestoneItem(
                title = m.getString("title"),
                description = m.optString("description", ""),
                completed = false
            )
        }
        if (list.isEmpty()) Result.failure(IllegalStateException("No milestones generated."))
        else Result.success(list)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Roadmap generation timed out", e)
        Result.failure(Exception("Roadmap generation timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Roadmap generation failed", e)
        Result.failure(e)
    }
}
