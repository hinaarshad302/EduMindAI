package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_EMAIL = "hinaarshad044@gmail.com"

class EduMindRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun checkIsAdmin(uid: String): Boolean {
        if (isCurrentUserBootstrappedAdmin()) return true
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // ---- Observations ----
    private fun <T> observeList(
        uid: String,
        path: String,
        query: Query,
        clazz: Class<T>
    ): Flow<List<T>> = query.snapshots()
        .map { snapshot ->
            snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotes(uid: String): Flow<List<StudyNote>> =
        observeList(uid, "users/$uid/notes", userDoc(uid).collection("notes"), StudyNote::class.java)

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        observeList(uid, "users/$uid/conversations", userDoc(uid).collection("conversations"), Conversation::class.java)

    fun observeMessages(uid: String, convId: String): Flow<List<ChatMessage>> =
        observeList(
            uid,
            "users/$uid/conversations/$convId/messages",
            userDoc(uid).collection("conversations").document(convId).collection("messages"),
            ChatMessage::class.java
        )

    fun observeDocuments(uid: String): Flow<List<PdfDocumentMeta>> =
        observeList(uid, "users/$uid/documents", userDoc(uid).collection("documents"), PdfDocumentMeta::class.java)

    fun observeQuizzes(uid: String): Flow<List<QuizRecord>> =
        observeList(uid, "users/$uid/quizzes", userDoc(uid).collection("quizzes"), QuizRecord::class.java)

    fun observeFlashcards(uid: String): Flow<List<Flashcard>> =
        observeList(uid, "users/$uid/flashcards", userDoc(uid).collection("flashcards"), Flashcard::class.java)

    fun observeRoadmaps(uid: String): Flow<List<LearningRoadmap>> =
        observeList(uid, "users/$uid/roadmaps", userDoc(uid).collection("roadmaps"), LearningRoadmap::class.java)

    fun observeExams(uid: String): Flow<List<ExamSchedule>> =
        observeList(uid, "users/$uid/exams", userDoc(uid).collection("exams"), ExamSchedule::class.java)

    fun observeTickets(uid: String): Flow<List<SupportTicket>> =
        observeList(uid, "users/$uid/tickets", userDoc(uid).collection("tickets"), SupportTicket::class.java)

    fun observeApprovedPastPapers(uid: String): Flow<List<PastPaper>> =
        observeList(
            uid,
            "past_papers",
            db.collection("past_papers").whereEqualTo("status", "APPROVED"),
            PastPaper::class.java
        )

    fun observeMyPastPapers(uid: String): Flow<List<PastPaper>> =
        observeList(
            uid,
            "past_papers",
            db.collection("past_papers").whereEqualTo("submittedBy", uid),
            PastPaper::class.java
        )

    fun observePublishedAnnouncements(uid: String): Flow<List<Announcement>> =
        observeList(
            uid,
            "announcements",
            db.collection("announcements").whereEqualTo("published", true),
            Announcement::class.java
        )

    // Admin queries (only collected when isAdmin == true)
    fun observeAllUsersAdmin(uid: String): Flow<List<UserProfile>> =
        observeList(uid, "users", db.collection("users"), UserProfile::class.java)

    fun observeAllPastPapersAdmin(uid: String): Flow<List<PastPaper>> =
        observeList(uid, "past_papers", db.collection("past_papers"), PastPaper::class.java)

    fun observeAllAnnouncementsAdmin(uid: String): Flow<List<Announcement>> =
        observeList(uid, "announcements", db.collection("announcements"), Announcement::class.java)

    // ---- Helper Wrapper ----
    private suspend fun <T> safeWrite(
        op: OperationType,
        path: String,
        block: suspend (String) -> T
    ): Result<T> = try {
        val uid = requireUserId()
        Result.success(block(uid))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    // ---- Profile ----
    suspend fun ensureProfileExists(defaultName: String, email: String?, initialLang: String): Result<Unit> =
        safeWrite(OperationType.CREATE, "users/self") { uid ->
            val ref = userDoc(uid)
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = defaultName.trim().ifBlank { "Student" }.take(120)
                val safeLang = if (initialLang == "UR") "UR" else "EN"
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "email" to email?.take(254),
                    "educationLevel" to "",
                    "institution" to "",
                    "degreeProgram" to "",
                    "department" to "",
                    "semester" to "",
                    "appLanguage" to safeLang,
                    "aiLanguage" to "MATCH",
                    "learningGoals" to "",
                    "onboardingCompleted" to false,
                    "planTier" to "FREE",
                    "aiRequestsUsed" to 0L,
                    "totalStudyMinutes" to 0L,
                    "streakDays" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
        }

    suspend fun updateProfile(fields: Map<String, Any?>): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/self") { uid ->
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(cleaned).await()
        }

    suspend fun incrementAiUsage(studyMinutesDelta: Long = 3L): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/self") { uid ->
            userDoc(uid).update(
                mapOf(
                    "aiRequestsUsed" to FieldValue.increment(1L),
                    "totalStudyMinutes" to FieldValue.increment(studyMinutesDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteMyAccountDoc(): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/self") { uid ->
            userDoc(uid).delete().await()
        }

    // ---- Notes ----
    suspend fun createNote(
        title: String,
        content: String,
        subject: String,
        category: String,
        language: String,
        source: String
    ): Result<String> = safeWrite(OperationType.CREATE, "users/self/notes") { uid ->
        val ref = userDoc(uid).collection("notes").document()
        val payload = mapOf(
            "title" to title.trim().ifBlank { "Untitled Note" }.take(200),
            "content" to content.trim().ifBlank { " " }.take(20000),
            "subject" to subject.trim().ifBlank { "General" }.take(100),
            "category" to category.trim().ifBlank { "Class Notes" }.take(60),
            "language" to if (language == "UR") "UR" else "EN",
            "pinned" to false,
            "source" to if (source == "AI") "AI" else "PERSONAL",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(payload).await()
        ref.id
    }

    suspend fun updateNote(noteId: String, updates: Map<String, Any>): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/self/notes/$noteId") { uid ->
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("notes").document(noteId).update(payload).await()
        }

    suspend fun deleteNote(noteId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/self/notes/$noteId") { uid ->
            userDoc(uid).collection("notes").document(noteId).delete().await()
        }

    // ---- Conversations & Messages ----
    suspend fun createConversation(
        title: String,
        subject: String,
        level: String,
        language: String
    ): Result<String> = safeWrite(OperationType.CREATE, "users/self/conversations") { uid ->
        val ref = userDoc(uid).collection("conversations").document()
        val safeLevel = if (level in listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")) level else "INTERMEDIATE"
        val safeLang = if (language in listOf("EN", "UR", "MATCH")) language else "MATCH"
        ref.set(
            mapOf(
                "title" to title.trim().ifBlank { "Study Chat" }.take(160),
                "subject" to subject.trim().ifBlank { "General" }.take(100),
                "level" to safeLevel,
                "language" to safeLang,
                "lastMessagePreview" to "",
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun addMessage(convId: String, role: String, text: String, language: String): Result<Unit> =
        safeWrite(OperationType.CREATE, "users/self/conversations/$convId/messages") { uid ->
            val convRef = userDoc(uid).collection("conversations").document(convId)
            val msgRef = convRef.collection("messages").document()
            val safeRole = if (role == "model") "model" else "user"
            val safeLang = if (language in listOf("EN", "UR", "MATCH")) language else "MATCH"
            val safeText = text.trim().ifBlank { " " }.take(20000)
            msgRef.set(
                mapOf(
                    "role" to safeRole,
                    "text" to safeText,
                    "language" to safeLang,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to safeText.take(200),
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteConversation(convId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/self/conversations/$convId") { uid ->
            userDoc(uid).collection("conversations").document(convId).delete().await()
        }

    // ---- PDF Library Metadata ----
    suspend fun addPdfDocument(
        title: String,
        fileName: String,
        contentUri: String,
        subject: String,
        category: String,
        sizeBytes: Long,
        pageCount: Long
    ): Result<String> = safeWrite(OperationType.CREATE, "users/self/documents") { uid ->
        val ref = userDoc(uid).collection("documents").document()
        ref.set(
            mapOf(
                "title" to title.trim().ifBlank { fileName }.take(200),
                "fileName" to fileName.trim().ifBlank { "document.pdf" }.take(260),
                "contentUri" to contentUri.take(2000),
                "subject" to subject.trim().ifBlank { "General" }.take(100),
                "category" to category.trim().ifBlank { "Lecture Notes" }.take(60),
                "sizeBytes" to sizeBytes.coerceAtLeast(0L),
                "pageCount" to pageCount.coerceIn(0L, 5000L),
                "summaryText" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun updatePdfSummary(docId: String, summary: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/self/documents/$docId") { uid ->
            userDoc(uid).collection("documents").document(docId).update(
                mapOf(
                    "summaryText" to summary.take(10000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deletePdfDocument(docId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/self/documents/$docId") { uid ->
            userDoc(uid).collection("documents").document(docId).delete().await()
        }

    // ---- Quizzes ----
    suspend fun saveQuizResult(
        subject: String,
        topic: String,
        difficulty: String,
        language: String,
        total: Int,
        correct: Int
    ): Result<Unit> = safeWrite(OperationType.CREATE, "users/self/quizzes") { uid ->
        val safeTotal = total.coerceIn(1, 50)
        val safeCorrect = correct.coerceIn(0, safeTotal)
        val score = ((safeCorrect * 100.0) / safeTotal).toInt().coerceIn(0, 100)
        val safeDiff = if (difficulty in listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")) difficulty else "INTERMEDIATE"
        userDoc(uid).collection("quizzes").document().set(
            mapOf(
                "subject" to subject.trim().ifBlank { "General" }.take(100),
                "topic" to topic.trim().ifBlank { "Quiz" }.take(200),
                "difficulty" to safeDiff,
                "language" to if (language == "UR") "UR" else "EN",
                "totalQuestions" to safeTotal.toLong(),
                "correctCount" to safeCorrect.toLong(),
                "scorePercent" to score.toLong(),
                "completed" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- Flashcards ----
    suspend fun addFlashcards(
        deckName: String,
        subject: String,
        language: String,
        cards: List<GeneratedFlashcard>
    ): Result<Unit> = safeWrite(OperationType.CREATE, "users/self/flashcards") { uid ->
        val batch = db.batch()
        val col = userDoc(uid).collection("flashcards")
        cards.take(20).forEach { card ->
            val ref = col.document()
            batch.set(
                ref,
                mapOf(
                    "deckName" to deckName.trim().ifBlank { "Study Deck" }.take(120),
                    "subject" to subject.trim().ifBlank { "General" }.take(100),
                    "front" to card.front.trim().ifBlank { "Question" }.take(1000),
                    "back" to card.back.trim().ifBlank { "Answer" }.take(2000),
                    "language" to if (language == "UR") "UR" else "EN",
                    "learned" to false,
                    "reviewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun toggleFlashcardLearned(cardId: String, learned: Boolean): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/self/flashcards/$cardId") { uid ->
            userDoc(uid).collection("flashcards").document(cardId).update(
                mapOf(
                    "learned" to learned,
                    "reviewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteFlashcard(cardId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/self/flashcards/$cardId") { uid ->
            userDoc(uid).collection("flashcards").document(cardId).delete().await()
        }

    // ---- Roadmaps ----
    suspend fun createRoadmap(
        title: String,
        subject: String,
        level: String,
        language: String,
        goal: String,
        milestones: List<RoadmapMilestoneItem>
    ): Result<Unit> = safeWrite(OperationType.CREATE, "users/self/roadmaps") { uid ->
        val mapped = milestones.take(25).map {
            mapOf(
                "title" to it.title.take(160),
                "description" to it.description.take(500),
                "completed" to it.completed
            )
        }
        val safeLevel = if (level in listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")) level else "BEGINNER"
        userDoc(uid).collection("roadmaps").document().set(
            mapOf(
                "title" to title.trim().ifBlank { "Learning Roadmap" }.take(200),
                "subject" to subject.trim().ifBlank { "General" }.take(100),
                "level" to safeLevel,
                "language" to if (language == "UR") "UR" else "EN",
                "goal" to goal.trim().take(500),
                "completedMilestones" to 0L,
                "totalMilestones" to mapped.size.toLong(),
                "milestones" to mapped,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateRoadmapMilestones(roadmapId: String, milestones: List<RoadmapMilestoneItem>): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/self/roadmaps/$roadmapId") { uid ->
            val mapped = milestones.take(25).map {
                mapOf(
                    "title" to it.title.take(160),
                    "description" to it.description.take(500),
                    "completed" to it.completed
                )
            }
            val completedCount = milestones.count { it.completed }.toLong()
            userDoc(uid).collection("roadmaps").document(roadmapId).update(
                mapOf(
                    "milestones" to mapped,
                    "completedMilestones" to completedCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteRoadmap(roadmapId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/self/roadmaps/$roadmapId") { uid ->
            userDoc(uid).collection("roadmaps").document(roadmapId).delete().await()
        }

    // ---- Exam Schedules ----
    suspend fun createExam(
        subject: String,
        examTitle: String,
        examType: String,
        examDateMillis: Long,
        targetScore: Int,
        dailyPlan: String
    ): Result<Unit> = safeWrite(OperationType.CREATE, "users/self/exams") { uid ->
        userDoc(uid).collection("exams").document().set(
            mapOf(
                "subject" to subject.trim().ifBlank { "General" }.take(100),
                "examTitle" to examTitle.trim().ifBlank { "Upcoming Exam" }.take(160),
                "examType" to examType.trim().ifBlank { "Final Term" }.take(60),
                "examDateMillis" to examDateMillis.coerceAtLeast(1L),
                "targetScore" to targetScore.coerceIn(0, 100).toLong(),
                "progressPercent" to 0L,
                "dailyPlan" to dailyPlan.take(5000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateExamProgress(examId: String, progress: Int, dailyPlan: String? = null): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/self/exams/$examId") { uid ->
            val map = mutableMapOf<String, Any>(
                "progressPercent" to progress.coerceIn(0, 100).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (dailyPlan != null) map["dailyPlan"] = dailyPlan.take(5000)
            userDoc(uid).collection("exams").document(examId).update(map).await()
        }

    suspend fun deleteExam(examId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/self/exams/$examId") { uid ->
            userDoc(uid).collection("exams").document(examId).delete().await()
        }

    // ---- Past Papers ----
    suspend fun submitPastPaper(
        title: String,
        institution: String,
        subject: String,
        courseCode: String,
        semester: String,
        year: Int,
        examType: String,
        questionText: String,
        aiSolutionText: String = ""
    ): Result<String> = safeWrite(OperationType.CREATE, "past_papers") { uid ->
        val ref = db.collection("past_papers").document()
        val status = if (isCurrentUserBootstrappedAdmin()) "APPROVED" else "PENDING_REVIEW"
        ref.set(
            mapOf(
                "submittedBy" to uid,
                "title" to title.trim().ifBlank { "Past Paper" }.take(200),
                "institution" to institution.trim().ifBlank { "General Institution" }.take(160),
                "subject" to subject.trim().ifBlank { "General" }.take(100),
                "courseCode" to courseCode.trim().take(40),
                "semester" to semester.trim().take(40),
                "year" to year.coerceIn(1980, 2100).toLong(),
                "examType" to examType.trim().ifBlank { "Final Term" }.take(60),
                "status" to status,
                "questionText" to questionText.take(15000),
                "aiSolutionText" to aiSolutionText.take(15000),
                "officialVerified" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun updatePastPaperSolution(paperId: String, solution: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "past_papers/$paperId") { _ ->
            db.collection("past_papers").document(paperId).update(
                mapOf(
                    "aiSolutionText" to solution.take(15000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun moderatePastPaperAdmin(paperId: String, status: String, officialVerified: Boolean): Result<Unit> =
        safeWrite(OperationType.UPDATE, "past_papers/$paperId") { _ ->
            db.collection("past_papers").document(paperId).update(
                mapOf(
                    "status" to status,
                    "officialVerified" to officialVerified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deletePastPaper(paperId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "past_papers/$paperId") { _ ->
            db.collection("past_papers").document(paperId).delete().await()
        }

    // ---- Tickets ----
    suspend fun submitTicket(subject: String, message: String, category: String): Result<Unit> =
        safeWrite(OperationType.CREATE, "users/self/tickets") { uid ->
            val safeCat = if (category in listOf("SUPPORT", "BILLING", "FEEDBACK", "ACCOUNT")) category else "SUPPORT"
            userDoc(uid).collection("tickets").document().set(
                mapOf(
                    "subject" to subject.trim().ifBlank { "Support Request" }.take(160),
                    "message" to message.trim().ifBlank { "Request details" }.take(4000),
                    "category" to safeCat,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // ---- Admin Actions ----
    suspend fun updateUserPlanAdmin(targetUid: String, planTier: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/$targetUid") { _ ->
            val safeTier = if (planTier in listOf("FREE", "PRO", "PREMIUM")) planTier else "FREE"
            db.collection("users").document(targetUid).update(
                mapOf(
                    "planTier" to safeTier,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun publishAnnouncementAdmin(
        titleEn: String,
        titleUr: String,
        bodyEn: String,
        bodyUr: String,
        category: String
    ): Result<Unit> = safeWrite(OperationType.CREATE, "announcements") { _ ->
        val safeCat = if (category == "FAQ") "FAQ" else "ANNOUNCEMENT"
        db.collection("announcements").document().set(
            mapOf(
                "titleEn" to titleEn.trim().ifBlank { "Announcement" }.take(200),
                "titleUr" to titleUr.trim().take(200),
                "bodyEn" to bodyEn.trim().ifBlank { "Details" }.take(4000),
                "bodyUr" to bodyUr.trim().take(4000),
                "category" to safeCat,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteAnnouncementAdmin(id: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "announcements/$id") { _ ->
            db.collection("announcements").document(id).delete().await()
        }
}
