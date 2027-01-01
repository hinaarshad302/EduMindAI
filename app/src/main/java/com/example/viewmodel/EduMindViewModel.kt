package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AiStreamState
import com.example.data.Announcement
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.EduMindRepository
import com.example.data.ExamSchedule
import com.example.data.Flashcard
import com.example.data.GeneratedFlashcard
import com.example.data.GeneratedQuizQuestion
import com.example.data.LearningRoadmap
import com.example.data.PastPaper
import com.example.data.PdfDocumentMeta
import com.example.data.QuizRecord
import com.example.data.RoadmapMilestoneItem
import com.example.data.StudyNote
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "EduMindVM"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class EduMindViewModel(
    private val repo: EduMindRepository,
    private val aiRepo: AiRepository,
    val currentUserId: String,
    private val initialEmail: String?,
    private val initialDisplayName: String?,
    private val initialAppLanguage: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(repo.isCurrentUserBootstrappedAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> =
        repo.observeProfile(currentUserId).toUiState("profile")

    val notesState: StateFlow<UiState<List<StudyNote>>> =
        repo.observeNotes(currentUserId).toUiState("notes")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repo.observeConversations(currentUserId).toUiState("conversations")

    val documentsState: StateFlow<UiState<List<PdfDocumentMeta>>> =
        repo.observeDocuments(currentUserId).toUiState("documents")

    val quizzesState: StateFlow<UiState<List<QuizRecord>>> =
        repo.observeQuizzes(currentUserId).toUiState("quizzes")

    val flashcardsState: StateFlow<UiState<List<Flashcard>>> =
        repo.observeFlashcards(currentUserId).toUiState("flashcards")

    val roadmapsState: StateFlow<UiState<List<LearningRoadmap>>> =
        repo.observeRoadmaps(currentUserId).toUiState("roadmaps")

    val examsState: StateFlow<UiState<List<ExamSchedule>>> =
        repo.observeExams(currentUserId).toUiState("exams")

    val ticketsState: StateFlow<UiState<List<SupportTicket>>> =
        repo.observeTickets(currentUserId).toUiState("tickets")

    val approvedPapersState: StateFlow<UiState<List<PastPaper>>> =
        repo.observeApprovedPastPapers(currentUserId).toUiState("past papers")

    val myPapersState: StateFlow<UiState<List<PastPaper>>> =
        repo.observeMyPastPapers(currentUserId).toUiState("my past papers")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repo.observePublishedAnnouncements(currentUserId).toUiState("announcements")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repo.observeAllUsersAdmin(currentUserId) else flowOf(emptyList())
        }.toUiState("admin users")

    val adminPapersState: StateFlow<UiState<List<PastPaper>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repo.observeAllPastPapersAdmin(currentUserId) else flowOf(emptyList())
        }.toUiState("admin papers")

    val adminAnnouncementsState: StateFlow<UiState<List<Announcement>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repo.observeAllAnnouncementsAdmin(currentUserId) else flowOf(emptyList())
        }.toUiState("admin announcements")

    // Active conversation messages
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessagesState: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repo.observeMessages(currentUserId, convId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing messages", fsError ?: error)
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // AI streaming states
    private val _tutorStream = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val tutorStream: StateFlow<AiStreamState> = _tutorStream.asStateFlow()

    private val _noteGenStream = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val noteGenStream: StateFlow<AiStreamState> = _noteGenStream.asStateFlow()

    private val _pdfAiStream = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val pdfAiStream: StateFlow<AiStreamState> = _pdfAiStream.asStateFlow()

    private val _paperSolveStream = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val paperSolveStream: StateFlow<AiStreamState> = _paperSolveStream.asStateFlow()

    private val _writingStream = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val writingStream: StateFlow<AiStreamState> = _writingStream.asStateFlow()

    private val _examPlanStream = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val examPlanStream: StateFlow<AiStreamState> = _examPlanStream.asStateFlow()

    private val _quizGenState = MutableStateFlow<UiState<List<GeneratedQuizQuestion>>?>(null)
    val quizGenState: StateFlow<UiState<List<GeneratedQuizQuestion>>?> = _quizGenState.asStateFlow()

    private val _isGeneratingFlashcards = MutableStateFlow(false)
    val isGeneratingFlashcards: StateFlow<Boolean> = _isGeneratingFlashcards.asStateFlow()

    private val _isGeneratingRoadmap = MutableStateFlow(false)
    val isGeneratingRoadmap: StateFlow<Boolean> = _isGeneratingRoadmap.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureProfileExists(
                defaultName = initialDisplayName ?: "Student",
                email = initialEmail,
                initialLang = initialAppLanguage
            )
            _isAdmin.value = repo.checkIsAdmin(currentUserId)
        }
    }

    private fun emitToast(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    // ---- Profile & Preferences ----
    fun updateLanguagePreference(appLanguage: String) {
        viewModelScope.launch {
            repo.updateProfile(mapOf("appLanguage" to appLanguage))
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update language") }
        }
    }

    fun updateAiLanguagePreference(aiLanguage: String) {
        viewModelScope.launch {
            repo.updateProfile(mapOf("aiLanguage" to aiLanguage))
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update AI language") }
        }
    }

    fun saveProfile(
        fullName: String,
        educationLevel: String,
        institution: String,
        degreeProgram: String,
        department: String,
        semester: String,
        appLanguage: String,
        aiLanguage: String,
        learningGoals: String,
        completeOnboarding: Boolean
    ) {
        viewModelScope.launch {
            val fields = mapOf(
                "fullName" to fullName.trim().ifBlank { "Student" }.take(120),
                "educationLevel" to educationLevel.trim().take(60),
                "institution" to institution.trim().take(160),
                "degreeProgram" to degreeProgram.trim().take(160),
                "department" to department.trim().take(120),
                "semester" to semester.trim().take(40),
                "appLanguage" to if (appLanguage == "UR") "UR" else "EN",
                "aiLanguage" to if (aiLanguage in listOf("EN", "UR", "MATCH")) aiLanguage else "MATCH",
                "learningGoals" to learningGoals.trim().take(500),
                "onboardingCompleted" to completeOnboarding
            )
            repo.updateProfile(fields)
                .onSuccess { emitToast("Profile saved") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to save profile") }
        }
    }

    fun deleteAccountDoc(onComplete: () -> Unit) {
        viewModelScope.launch {
            repo.deleteMyAccountDoc()
                .onSuccess { onComplete() }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete account data") }
        }
    }

    // ---- AI Tutor ----
    fun selectConversation(convId: String?) {
        _activeConversationId.value = convId
        _tutorStream.value = AiStreamState.Idle
    }

    fun sendTutorMessage(question: String, level: String, aiLanguage: String, subject: String = "General") {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _tutorStream.value = AiStreamState.Loading
            var convId = _activeConversationId.value
            if (convId == null) {
                val created = repo.createConversation(
                    title = trimmed.take(60),
                    subject = subject,
                    level = level,
                    language = aiLanguage
                )
                if (created.isFailure) {
                    _tutorStream.value = AiStreamState.Error(created.exceptionOrNull()?.localizedMessage ?: "Failed to create conversation")
                    return@launch
                }
                convId = created.getOrThrow()
                _activeConversationId.value = convId
            }

            val historySnapshot = activeMessagesState.value
            repo.addMessage(convId, "user", trimmed, aiLanguage)

            val result = aiRepo.streamTutorChat(
                history = historySnapshot,
                userQuestion = trimmed,
                level = level,
                aiLanguage = aiLanguage
            ) { partial ->
                _tutorStream.value = AiStreamState.Streaming(partial)
            }
            result.onSuccess { finalReply ->
                repo.addMessage(convId, "model", finalReply, aiLanguage)
                repo.incrementAiUsage(4L)
                _tutorStream.value = AiStreamState.Idle
            }.onFailure { err ->
                _tutorStream.value = AiStreamState.Error(err.localizedMessage ?: "AI Tutor request failed")
            }
        }
    }

    fun deleteConversation(convId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == convId) _activeConversationId.value = null
            repo.deleteConversation(convId)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete chat") }
        }
    }

    // ---- Notes ----
    fun createPersonalNote(title: String, content: String, subject: String, category: String, language: String) {
        viewModelScope.launch {
            repo.createNote(title, content, subject, category, language, "PERSONAL")
                .onSuccess { emitToast("Note saved") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to save note") }
        }
    }

    fun generateAndPreviewAiNote(subject: String, topic: String, category: String, language: String) {
        viewModelScope.launch {
            _noteGenStream.value = AiStreamState.Loading
            val res = aiRepo.generateNotes(subject, topic, category, language) { partial ->
                _noteGenStream.value = AiStreamState.Streaming(partial)
            }
            res.onSuccess { full ->
                _noteGenStream.value = AiStreamState.Success(full)
                repo.incrementAiUsage(3L)
            }.onFailure { err ->
                _noteGenStream.value = AiStreamState.Error(err.localizedMessage ?: "Note generation failed")
            }
        }
    }

    fun saveGeneratedNote(title: String, content: String, subject: String, category: String, language: String) {
        viewModelScope.launch {
            repo.createNote(title, content, subject, category, language, "AI")
                .onSuccess {
                    emitToast("AI note saved")
                    _noteGenStream.value = AiStreamState.Idle
                }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to save AI note") }
        }
    }

    fun clearNoteGenStream() {
        _noteGenStream.value = AiStreamState.Idle
    }

    fun togglePinNote(note: StudyNote) {
        viewModelScope.launch {
            repo.updateNote(note.id, mapOf("pinned" to !note.pinned))
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update note") }
        }
    }

    fun updateNoteContent(noteId: String, title: String, content: String, subject: String, category: String) {
        viewModelScope.launch {
            repo.updateNote(
                noteId,
                mapOf(
                    "title" to title.trim().take(200),
                    "content" to content.trim().take(20000),
                    "subject" to subject.trim().take(100),
                    "category" to category.trim().take(60)
                )
            ).onSuccess { emitToast("Note updated") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update note") }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repo.deleteNote(noteId)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete note") }
        }
    }

    // ---- PDF Library & Multimodal AI Assistant ----
    fun registerPdfDocument(
        title: String,
        fileName: String,
        contentUri: String,
        subject: String,
        category: String,
        sizeBytes: Long,
        pageCount: Long
    ) {
        viewModelScope.launch {
            repo.addPdfDocument(title, fileName, contentUri, subject, category, sizeBytes, pageCount)
                .onSuccess { emitToast("PDF added to library") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to register PDF") }
        }
    }

    fun analyzePdfPage(docId: String?, pageBitmap: Bitmap, instruction: String, aiLanguage: String) {
        viewModelScope.launch {
            _pdfAiStream.value = AiStreamState.Loading
            val res = aiRepo.analyzePdfPage(pageBitmap, instruction, aiLanguage) { partial ->
                _pdfAiStream.value = AiStreamState.Streaming(partial)
            }
            res.onSuccess { text ->
                _pdfAiStream.value = AiStreamState.Success(text)
                repo.incrementAiUsage(4L)
                if (!docId.isNullOrBlank() && instruction.contains("summarize", ignoreCase = true)) {
                    repo.updatePdfSummary(docId, text)
                }
            }.onFailure { err ->
                _pdfAiStream.value = AiStreamState.Error(err.localizedMessage ?: "PDF AI analysis failed")
            }
        }
    }

    fun clearPdfAiStream() {
        _pdfAiStream.value = AiStreamState.Idle
    }

    fun deletePdfDocument(docId: String) {
        viewModelScope.launch {
            repo.deletePdfDocument(docId)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete document") }
        }
    }

    // ---- Past Papers ----
    fun submitPastPaper(
        title: String,
        institution: String,
        subject: String,
        courseCode: String,
        semester: String,
        year: Int,
        examType: String,
        questionText: String
    ) {
        viewModelScope.launch {
            repo.submitPastPaper(title, institution, subject, courseCode, semester, year, examType, questionText)
                .onSuccess { emitToast("Paper submitted") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to submit paper") }
        }
    }

    fun solvePastPaperWithAi(
        paperId: String?,
        subject: String,
        year: Int,
        examType: String,
        questions: String,
        language: String
    ) {
        viewModelScope.launch {
            _paperSolveStream.value = AiStreamState.Loading
            val res = aiRepo.solvePastPaper(subject, year, examType, questions, language) { partial ->
                _paperSolveStream.value = AiStreamState.Streaming(partial)
            }
            res.onSuccess { solution ->
                _paperSolveStream.value = AiStreamState.Success(solution)
                repo.incrementAiUsage(5L)
                if (!paperId.isNullOrBlank()) {
                    repo.updatePastPaperSolution(paperId, solution)
                }
            }.onFailure { err ->
                _paperSolveStream.value = AiStreamState.Error(err.localizedMessage ?: "Past paper solver failed")
            }
        }
    }

    fun clearPaperSolveStream() {
        _paperSolveStream.value = AiStreamState.Idle
    }

    // ---- Quiz Generator ----
    fun generateQuiz(subject: String, topic: String, difficulty: String, count: Int, language: String) {
        viewModelScope.launch {
            _quizGenState.value = UiState.Loading
            val res = aiRepo.generateQuiz(subject, topic, difficulty, count, language)
            res.onSuccess { questions ->
                _quizGenState.value = UiState.Success(questions)
                repo.incrementAiUsage(4L)
            }.onFailure { err ->
                _quizGenState.value = UiState.Error(err.localizedMessage ?: "Quiz generation failed")
            }
        }
    }

    fun saveQuizAttempt(subject: String, topic: String, difficulty: String, language: String, total: Int, correct: Int) {
        viewModelScope.launch {
            repo.saveQuizResult(subject, topic, difficulty, language, total, correct)
                .onSuccess { emitToast("Quiz score saved") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to save quiz score") }
        }
    }

    fun clearGeneratedQuiz() {
        _quizGenState.value = null
    }

    // ---- Flashcards ----
    fun generateAndSaveFlashcards(deckName: String, subject: String, topic: String, count: Int, language: String) {
        viewModelScope.launch {
            _isGeneratingFlashcards.value = true
            val res = aiRepo.generateFlashcards(subject, topic, count, language)
            res.onSuccess { cards ->
                repo.addFlashcards(deckName.ifBlank { topic }, subject, language, cards)
                    .onSuccess {
                        emitToast("${cards.size} flashcards created")
                        repo.incrementAiUsage(3L)
                    }
                    .onFailure { emitToast(it.localizedMessage ?: "Failed to save flashcards") }
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Flashcard generation failed")
            }
            _isGeneratingFlashcards.value = false
        }
    }

    fun toggleFlashcardLearned(card: Flashcard) {
        viewModelScope.launch {
            repo.toggleFlashcardLearned(card.id, !card.learned)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update flashcard") }
        }
    }

    fun deleteFlashcard(cardId: String) {
        viewModelScope.launch {
            repo.deleteFlashcard(cardId)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete flashcard") }
        }
    }

    // ---- Learning Roadmap ----
    fun generateAndSaveRoadmap(title: String, subject: String, level: String, goal: String, language: String) {
        viewModelScope.launch {
            _isGeneratingRoadmap.value = true
            val res = aiRepo.generateRoadmap(subject, level, goal, language)
            res.onSuccess { milestones ->
                repo.createRoadmap(title.ifBlank { "$subject Roadmap" }, subject, level, language, goal, milestones)
                    .onSuccess {
                        emitToast("Roadmap created")
                        repo.incrementAiUsage(3L)
                    }
                    .onFailure { emitToast(it.localizedMessage ?: "Failed to save roadmap") }
            }.onFailure { err ->
                emitToast(err.localizedMessage ?: "Roadmap generation failed")
            }
            _isGeneratingRoadmap.value = false
        }
    }

    fun toggleRoadmapMilestone(roadmap: LearningRoadmap, index: Int) {
        val current = roadmap.milestones.map { m ->
            RoadmapMilestoneItem(
                title = m["title"]?.toString().orEmpty(),
                description = m["description"]?.toString().orEmpty(),
                completed = m["completed"] as? Boolean ?: false
            )
        }.toMutableList()
        if (index !in current.indices) return
        current[index] = current[index].copy(completed = !current[index].completed)
        viewModelScope.launch {
            repo.updateRoadmapMilestones(roadmap.id, current)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update milestone") }
        }
    }

    fun deleteRoadmap(id: String) {
        viewModelScope.launch {
            repo.deleteRoadmap(id)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete roadmap") }
        }
    }

    // ---- Exam Preparation ----
    fun addExam(subject: String, title: String, type: String, daysFromNow: Int, targetScore: Int) {
        val millis = System.currentTimeMillis() + daysFromNow.coerceAtLeast(1) * 86_400_000L
        viewModelScope.launch {
            repo.createExam(subject, title, type, millis, targetScore, "")
                .onSuccess { emitToast("Exam added") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to add exam") }
        }
    }

    fun updateExamProgress(examId: String, progress: Int) {
        viewModelScope.launch {
            repo.updateExamProgress(examId, progress)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update progress") }
        }
    }

    fun generateExamStudyPlan(exam: ExamSchedule, language: String) {
        val daysLeft = ((exam.examDateMillis - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(1L)
        viewModelScope.launch {
            _examPlanStream.value = AiStreamState.Loading
            val res = aiRepo.generateStudyPlan(
                subject = exam.subject,
                examTitle = exam.examTitle,
                daysRemaining = daysLeft,
                targetScore = exam.targetScore.toInt(),
                language = language
            ) { partial -> _examPlanStream.value = AiStreamState.Streaming(partial) }
            res.onSuccess { plan ->
                _examPlanStream.value = AiStreamState.Success(plan)
                repo.updateExamProgress(exam.id, exam.progressPercent.toInt(), plan)
                repo.incrementAiUsage(3L)
            }.onFailure { err ->
                _examPlanStream.value = AiStreamState.Error(err.localizedMessage ?: "Plan generation failed")
            }
        }
    }

    fun deleteExam(id: String) {
        viewModelScope.launch {
            repo.deleteExam(id)
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete exam") }
        }
    }

    // ---- AI Writing Assistant ----
    fun runWritingAssistant(mode: String, input: String, language: String) {
        if (input.isBlank()) return
        viewModelScope.launch {
            _writingStream.value = AiStreamState.Loading
            val res = aiRepo.runWritingAssistant(mode, input, language) { partial ->
                _writingStream.value = AiStreamState.Streaming(partial)
            }
            res.onSuccess { text ->
                _writingStream.value = AiStreamState.Success(text)
                repo.incrementAiUsage(2L)
            }.onFailure { err ->
                _writingStream.value = AiStreamState.Error(err.localizedMessage ?: "Writing assistant failed")
            }
        }
    }

    // ---- Support & Plan Upgrade Requests ----
    fun submitTicket(subject: String, message: String, category: String) {
        viewModelScope.launch {
            repo.submitTicket(subject, message, category)
                .onSuccess { emitToast("Request submitted") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to submit ticket") }
        }
    }

    // ---- Admin Operations ----
    fun moderatePaper(paperId: String, status: String, officialVerified: Boolean) {
        viewModelScope.launch {
            repo.moderatePastPaperAdmin(paperId, status, officialVerified)
                .onSuccess { emitToast("Paper updated") }
                .onFailure { emitToast(it.localizedMessage ?: "Admin action failed") }
        }
    }

    fun setUserPlanAdmin(targetUid: String, planTier: String) {
        viewModelScope.launch {
            repo.updateUserPlanAdmin(targetUid, planTier)
                .onSuccess { emitToast("Plan tier updated") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update user plan") }
        }
    }

    fun publishAnnouncement(titleEn: String, titleUr: String, bodyEn: String, bodyUr: String, category: String) {
        viewModelScope.launch {
            repo.publishAnnouncementAdmin(titleEn, titleUr, bodyEn, bodyUr, category)
                .onSuccess { emitToast("Published") }
                .onFailure { emitToast(it.localizedMessage ?: "Publish failed") }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            repo.deleteAnnouncementAdmin(id)
                .onFailure { emitToast(it.localizedMessage ?: "Delete failed") }
        }
    }
}
