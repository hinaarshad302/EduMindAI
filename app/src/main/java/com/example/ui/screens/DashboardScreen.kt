package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Announcement
import com.example.data.AppRoute
import com.example.data.ExamSchedule
import com.example.data.QuizRecord
import com.example.data.StudyNote
import com.example.data.UserProfile
import com.example.ui.components.EduSectionHeader
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.LocalIsUrdu

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    notes: List<StudyNote>,
    quizzes: List<QuizRecord>,
    exams: List<ExamSchedule>,
    announcements: List<Announcement>,
    onNavigate: (AppRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    val isUrdu = LocalIsUrdu.current

    val studyHours = ((profile?.totalStudyMinutes ?: 0L) / 60.0)
    val avgQuizScore = if (quizzes.isEmpty()) 0 else quizzes.map { it.scorePercent }.average().toInt()
    val upcomingExams = exams
        .filter { it.examDateMillis >= System.currentTimeMillis() - 86_400_000L }
        .sortedBy { it.examDateMillis }
        .take(3)

    val quickTools = listOf(
        Triple(AppRoute.TUTOR, strings.navTutor, Icons.Default.AutoAwesome to MaterialTheme.colorScheme.primary),
        Triple(AppRoute.NOTES, strings.navNotes, Icons.Default.Description to edu.success),
        Triple(AppRoute.PDF_LIBRARY, strings.navLibrary, Icons.Default.PictureAsPdf to edu.highlight),
        Triple(AppRoute.PAST_PAPERS, strings.navPastPapers, Icons.Default.MenuBook to edu.warning),
        Triple(AppRoute.QUIZ, strings.navQuiz, Icons.Default.Quiz to MaterialTheme.colorScheme.secondary),
        Triple(AppRoute.FLASHCARDS, strings.navFlashcards, Icons.Default.Style to edu.success),
        Triple(AppRoute.STUDY_HUB, strings.navRoadmapPrep, Icons.Default.Route to MaterialTheme.colorScheme.primary)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(edu.sidebar)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.welcomeBack},",
                                style = MaterialTheme.typography.bodyMedium,
                                color = edu.onSidebarMuted
                            )
                            Text(
                                text = profile?.fullName?.ifBlank { "Student" } ?: "Student",
                                style = MaterialTheme.typography.headlineMedium,
                                color = edu.onSidebar
                            )
                        }
                        StatusBadge(
                            text = profile?.planTier ?: "FREE",
                            color = edu.highlight
                        )
                    }
                    val subtitle = listOfNotNull(
                        profile?.degreeProgram?.takeIf { it.isNotBlank() },
                        profile?.institution?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ").ifBlank { strings.tagline }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = edu.onSidebarMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.learningProgress, style = MaterialTheme.typography.labelSmall, color = edu.onSidebarMuted)
                        Text("$avgQuizScore%", style = MaterialTheme.typography.labelSmall, color = edu.onSidebar, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { (avgQuizScore / 100f).coerceIn(0f, 1f) },
                        color = edu.success,
                        trackColor = edu.sidebarActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // KPI Metric Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricTile(
                        title = strings.studyHours,
                        value = String.format("%.1f", studyHours),
                        icon = Icons.Default.Schedule,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        title = strings.quizzesDone,
                        value = quizzes.size.toString(),
                        icon = Icons.Default.Quiz,
                        accentColor = edu.success,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMetricTile(
                        title = strings.learningStreak,
                        value = "${profile?.streakDays ?: 1} ${strings.daysUnit}",
                        icon = Icons.Default.LocalFireDepartment,
                        accentColor = edu.warning,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        title = strings.savedNotesCount,
                        value = notes.size.toString(),
                        icon = Icons.Default.Description,
                        accentColor = edu.highlight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Tools
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EduSectionHeader(title = strings.quickTools)
                quickTools.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (route, label, iconPair) ->
                            QuickToolTile(
                                label = label,
                                icon = iconPair.first,
                                tint = iconPair.second,
                                onClick = { onNavigate(route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Upcoming Exams
        item {
            EduSectionHeader(
                title = strings.upcomingExams,
                actionLabel = strings.tabExams,
                onAction = { onNavigate(AppRoute.STUDY_HUB) }
            )
            Spacer(Modifier.height(8.dp))
            if (upcomingExams.isEmpty()) {
                MediumToneCard(secondary = true) {
                    Text(strings.noExamsYet, style = MaterialTheme.typography.bodyMedium, color = edu.textSecondary)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcomingExams.forEach { exam ->
                        val daysLeft = ((exam.examDateMillis - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                        MediumToneCard(onClick = { onNavigate(AppRoute.STUDY_HUB) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Event, contentDescription = null, tint = edu.warning)
                                    Column {
                                        Text(exam.examTitle, style = MaterialTheme.typography.titleMedium)
                                        Text("${exam.subject} • ${exam.examType}", style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                                    }
                                }
                                StatusBadge(text = "$daysLeft ${strings.daysUnit}", color = edu.warning)
                            }
                        }
                    }
                }
            }
        }

        // Recent Notes
        item {
            EduSectionHeader(
                title = strings.recentNotes,
                actionLabel = strings.navNotes,
                onAction = { onNavigate(AppRoute.NOTES) }
            )
            Spacer(Modifier.height(8.dp))
            if (notes.isEmpty()) {
                MediumToneCard(secondary = true) {
                    Text(strings.noNotesYet, style = MaterialTheme.typography.bodyMedium, color = edu.textSecondary)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    notes.sortedByDescending { it.pinned }.take(3).forEach { note ->
                        MediumToneCard(onClick = { onNavigate(AppRoute.NOTES) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                StatusBadge(
                                    text = if (note.source == "AI") strings.sourceAi else strings.sourcePersonal,
                                    color = if (note.source == "AI") edu.highlight else edu.success
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${note.subject} • ${note.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = edu.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Announcements & FAQs
        item {
            EduSectionHeader(title = strings.announcementsTitle)
            Spacer(Modifier.height(8.dp))
            if (announcements.isEmpty()) {
                MediumToneCard(secondary = true) {
                    Text(strings.noAnnouncementsYet, style = MaterialTheme.typography.bodyMedium, color = edu.textSecondary)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    announcements.take(3).forEach { ann ->
                        val title = if (isUrdu && ann.titleUr.isNotBlank()) ann.titleUr else ann.titleEn
                        val body = if (isUrdu && ann.bodyUr.isNotBlank()) ann.bodyUr else ann.bodyEn
                        MediumToneCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(title, style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(body, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MediumToneCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        }
    }
}
