package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppRoute {
    DASHBOARD,
    TUTOR,
    NOTES,
    PDF_LIBRARY,
    PAST_PAPERS,
    QUIZ,
    FLASHCARDS,
    STUDY_HUB,
    PROFILE,
    ADMIN
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val educationLevel: String = "",
    val institution: String = "",
    val degreeProgram: String = "",
    val department: String = "",
    val semester: String = "",
    val appLanguage: String = "EN",
    val aiLanguage: String = "MATCH",
    val learningGoals: String = "",
    val onboardingCompleted: Boolean = false,
    val planTier: String = "FREE",
    val aiRequestsUsed: Long = 0L,
    val totalStudyMinutes: Long = 0L,
    val streakDays: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val subject: String = "General",
    val category: String = "Class Notes",
    val language: String = "EN",
    val pinned: Boolean = false,
    val source: String = "PERSONAL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "General",
    val level: String = "INTERMEDIATE",
    val language: String = "MATCH",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val language: String = "MATCH",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PdfDocumentMeta(
    @DocumentId val id: String = "",
    val title: String = "",
    val fileName: String = "",
    val contentUri: String = "",
    val subject: String = "General",
    val category: String = "Lecture Notes",
    val sizeBytes: Long = 0L,
    val pageCount: Long = 0L,
    val summaryText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizRecord(
    @DocumentId val id: String = "",
    val subject: String = "",
    val topic: String = "",
    val difficulty: String = "INTERMEDIATE",
    val language: String = "EN",
    val totalQuestions: Long = 0L,
    val correctCount: Long = 0L,
    val scorePercent: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
    @DocumentId val id: String = "",
    val deckName: String = "",
    val subject: String = "",
    val front: String = "",
    val back: String = "",
    val language: String = "EN",
    val learned: Boolean = false,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningRoadmap(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "",
    val level: String = "BEGINNER",
    val language: String = "EN",
    val goal: String = "",
    val completedMilestones: Long = 0L,
    val totalMilestones: Long = 0L,
    val milestones: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamSchedule(
    @DocumentId val id: String = "",
    val subject: String = "",
    val examTitle: String = "",
    val examType: String = "Final Term",
    val examDateMillis: Long = 0L,
    val targetScore: Long = 85L,
    val progressPercent: Long = 0L,
    val dailyPlan: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PastPaper(
    @DocumentId val id: String = "",
    val submittedBy: String = "",
    val title: String = "",
    val institution: String = "",
    val subject: String = "",
    val courseCode: String = "",
    val semester: String = "",
    val year: Long = 2026L,
    val examType: String = "Final Term",
    val status: String = "PENDING_REVIEW",
    val questionText: String = "",
    val aiSolutionText: String = "",
    val officialVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val subject: String = "",
    val message: String = "",
    val category: String = "SUPPORT",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleUr: String = "",
    val bodyEn: String = "",
    val bodyUr: String = "",
    val category: String = "ANNOUNCEMENT",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Client-only interactive AI models
data class GeneratedQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedFlashcard(
    val front: String,
    val back: String
)

data class RoadmapMilestoneItem(
    val title: String,
    val description: String,
    val completed: Boolean
)

data class PlanSpec(
    val tier: String,
    val nameEn: String,
    val nameUr: String,
    val price: String,
    val featuresEn: List<String>,
    val featuresUr: List<String>
)

val SAAS_PLANS = listOf(
    PlanSpec(
        tier = "FREE",
        nameEn = "Free",
        nameUr = "مفت",
        price = "$0/mo",
        featuresEn = listOf(
            "AI Tutor (English & Urdu)",
            "Personal & AI Notes",
            "PDF Library + Page Viewer",
            "Quizzes & Flashcards",
            "Public Past Papers"
        ),
        featuresUr = listOf(
            "اے آئی ٹیوٹر (انگریزی اور اردو)",
            "ذاتی اور اے آئی نوٹس",
            "پی ڈی ایف لائبریری اور ویور",
            "کوئز اور فلیش کارڈز",
            "عوامی پاسٹ پیپرز"
        )
    ),
    PlanSpec(
        tier = "PRO",
        nameEn = "Pro",
        nameUr = "پرو",
        price = "$9.99/mo",
        featuresEn = listOf(
            "Higher AI usage limits",
            "Advanced Multimodal PDF Assistant",
            "AI Past Paper Solver",
            "Full Writing Assistant",
            "Priority Support"
        ),
        featuresUr = listOf(
            "زیادہ اے آئی استعمال کی حد",
            "جدید پی ڈی ایف اسسٹنٹ",
            "اے آئی پاسٹ پیپر سالور",
            "مکمل رائٹنگ اسسٹنٹ",
            "ترجیحی سپورٹ"
        )
    ),
    PlanSpec(
        tier = "PREMIUM",
        nameEn = "Premium",
        nameUr = "پریمیم",
        price = "$19.99/mo",
        featuresEn = listOf(
            "Expanded document analysis",
            "Advanced Exam Preparation",
            "Extended Roadmaps & Analytics",
            "Higher cloud quota",
            "Dedicated Academic Support"
        ),
        featuresUr = listOf(
            "توسیع شدہ دستاویز تجزیہ",
            "جدید امتحانی تیاری",
            "مکمل روڈ میپ اور تجزیات",
            "زیادہ کلاؤڈ اسٹوریج",
            "خصوصی تعلیمی سپورٹ"
        )
    )
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}
