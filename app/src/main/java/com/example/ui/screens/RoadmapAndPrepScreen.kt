package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.AiStreamState
import com.example.data.ExamSchedule
import com.example.data.LearningRoadmap
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors

private val WRITING_MODES = listOf(
    "Essay Writing", "Grammar Correction", "Improve Paragraph",
    "Email Writing", "Academic Writing", "Summarization",
    "Translate to Urdu", "Translate to English", "Rewrite Clearly"
)

@Composable
fun StudyHubScreen(
    roadmaps: List<LearningRoadmap>,
    exams: List<ExamSchedule>,
    appLanguage: String,
    isGeneratingRoadmap: Boolean,
    examPlanStream: AiStreamState,
    writingStream: AiStreamState,
    onGenerateRoadmap: (title: String, subject: String, level: String, goal: String, lang: String) -> Unit,
    onToggleMilestone: (LearningRoadmap, Int) -> Unit,
    onDeleteRoadmap: (String) -> Unit,
    onAddExam: (subject: String, title: String, type: String, daysFromNow: Int, targetScore: Int) -> Unit,
    onUpdateExamProgress: (examId: String, progress: Int) -> Unit,
    onGenerateExamPlan: (ExamSchedule, String) -> Unit,
    onDeleteExam: (String) -> Unit,
    onRunWriting: (mode: String, input: String, lang: String) -> Unit,
    onSaveWritingToNote: (title: String, content: String, lang: String) -> Unit,
    onCopyToast: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.tabRoadmap) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.tabExams) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.tabWriting) })
        }

        when (selectedTab) {
            0 -> RoadmapsTab(
                roadmaps = roadmaps,
                appLanguage = appLanguage,
                isGenerating = isGeneratingRoadmap,
                onGenerate = onGenerateRoadmap,
                onToggleMilestone = onToggleMilestone,
                onDelete = onDeleteRoadmap
            )
            1 -> ExamsTab(
                exams = exams,
                appLanguage = appLanguage,
                examPlanStream = examPlanStream,
                onAddExam = onAddExam,
                onUpdateProgress = onUpdateExamProgress,
                onGeneratePlan = onGenerateExamPlan,
                onDelete = onDeleteExam
            )
            2 -> WritingTab(
                appLanguage = appLanguage,
                streamState = writingStream,
                onRun = onRunWriting,
                onSaveNote = onSaveWritingToNote,
                onCopyToast = onCopyToast
            )
        }
    }
}

@Composable
private fun RoadmapsTab(
    roadmaps: List<LearningRoadmap>,
    appLanguage: String,
    isGenerating: Boolean,
    onGenerate: (String, String, String, String, String) -> Unit,
    onToggleMilestone: (LearningRoadmap, Int) -> Unit,
    onDelete: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    var showDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EduPrimaryButton(
                text = strings.generateRoadmap,
                icon = Icons.Default.AutoAwesome,
                loading = isGenerating,
                onClick = { showDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("generate_roadmap_button")
            )
        }
        if (roadmaps.isEmpty()) {
            item {
                EmptyStateView(
                    title = strings.tabRoadmap,
                    description = strings.roadmapEmptyDesc,
                    showIllustration = false
                )
            }
        } else {
            items(roadmaps, key = { it.id }) { rm ->
                val pct = if (rm.totalMilestones <= 0L) 0f
                else (rm.completedMilestones.toFloat() / rm.totalMilestones.toFloat()).coerceIn(0f, 1f)
                MediumToneCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rm.title, style = MaterialTheme.typography.titleMedium)
                            Text("${rm.subject} • ${rm.level} • ${rm.completedMilestones}/${rm.totalMilestones}", style = MaterialTheme.typography.labelSmall, color = edu.textSecondary)
                        }
                        IconButton(onClick = { onDelete(rm.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = edu.success,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    rm.milestones.forEachIndexed { idx, m ->
                        val done = m["completed"] as? Boolean ?: false
                        val mTitle = m["title"]?.toString().orEmpty()
                        val mDesc = m["description"]?.toString().orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleMilestone(rm, idx) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(checked = done, onCheckedChange = { onToggleMilestone(rm, idx) })
                            Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                                Text(mTitle, style = MaterialTheme.typography.titleSmall)
                                if (mDesc.isNotBlank()) Text(mDesc, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var subject by remember { mutableStateOf("Python Programming") }
        var goal by remember { mutableStateOf("Build web apps and master data analysis") }
        var level by remember { mutableStateOf("BEGINNER") }
        var lang by remember { mutableStateOf(appLanguage) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(strings.generateRoadmap) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true)
                    OutlinedTextField(goal, { goal = it }, label = { Text(strings.learningGoals) }, minLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BEGINNER", "INTERMEDIATE", "ADVANCED").forEach { l ->
                            FilterChip(selected = level == l, onClick = { level = l }, label = { Text(l, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = lang == "EN", onClick = { lang = "EN" }, label = { Text("English") })
                        FilterChip(selected = lang == "UR", onClick = { lang = "UR" }, label = { Text("اردو") })
                    }
                }
            },
            confirmButton = {
                EduPrimaryButton(
                    text = strings.generateWithAi,
                    enabled = subject.isNotBlank(),
                    onClick = {
                        onGenerate("$subject Roadmap", subject, level, goal, lang)
                        showDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun ExamsTab(
    exams: List<ExamSchedule>,
    appLanguage: String,
    examPlanStream: AiStreamState,
    onAddExam: (String, String, String, Int, Int) -> Unit,
    onUpdateProgress: (String, Int) -> Unit,
    onGeneratePlan: (ExamSchedule, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EduPrimaryButton(
                text = strings.addExam,
                icon = Icons.Default.Add,
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (examPlanStream is AiStreamState.Streaming) {
            item {
                MediumToneCard(secondary = true) {
                    Text(examPlanStream.text, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else if (examPlanStream is AiStreamState.Error) {
            item { AiErrorBanner(message = examPlanStream.message) }
        }
        if (exams.isEmpty()) {
            item {
                EmptyStateView(title = strings.upcomingExams, description = strings.noExamsYet, showIllustration = false)
            }
        } else {
            items(exams.sortedBy { it.examDateMillis }, key = { it.id }) { exam ->
                val daysLeft = ((exam.examDateMillis - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                var sliderVal by remember(exam.id, exam.progressPercent) { mutableFloatStateOf(exam.progressPercent.toFloat()) }
                MediumToneCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exam.examTitle, style = MaterialTheme.typography.titleMedium)
                            Text("${exam.subject} • ${exam.examType} • Target ${exam.targetScore}%", style = MaterialTheme.typography.labelSmall, color = edu.textSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(text = "$daysLeft ${strings.daysUnit}", color = edu.warning)
                            IconButton(onClick = { onDelete(exam.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        onValueChangeFinished = { onUpdateProgress(exam.id, sliderVal.toInt()) },
                        valueRange = 0f..100f
                    )
                    Text("${strings.learningProgress}: ${sliderVal.toInt()}%", style = MaterialTheme.typography.labelSmall, color = edu.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { onGeneratePlan(exam, appLanguage) }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  ${strings.generateStudyPlan}")
                    }
                    if (exam.dailyPlan.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        MediumToneCard(secondary = true, contentPadding = PaddingValues(10.dp)) {
                            Text(exam.dailyPlan, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var subject by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Final Term") }
        var days by remember { mutableStateOf("14") }
        var target by remember { mutableStateOf("85") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.addExam) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true)
                    OutlinedTextField(title, { title = it }, label = { Text(strings.examTitle) }, singleLine = true)
                    OutlinedTextField(type, { type = it }, label = { Text(strings.examType) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(days, { days = it }, label = { Text(strings.examDate) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(target, { target = it }, label = { Text(strings.targetScore) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                EduPrimaryButton(
                    text = strings.save,
                    enabled = subject.isNotBlank() && title.isNotBlank(),
                    onClick = {
                        onAddExam(subject, title, type, days.toIntOrNull() ?: 14, target.toIntOrNull() ?: 85)
                        showAdd = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun WritingTab(
    appLanguage: String,
    streamState: AiStreamState,
    onRun: (String, String, String) -> Unit,
    onSaveNote: (String, String, String) -> Unit,
    onCopyToast: () -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    val clipboard = LocalClipboardManager.current

    var mode by remember { mutableStateOf(WRITING_MODES.first()) }
    var input by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf(appLanguage) }
    val outputText = when (streamState) {
        is AiStreamState.Streaming -> streamState.text
        is AiStreamState.Success -> streamState.text
        else -> ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MediumToneCard {
                Text(strings.writingEmptyHint, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                Spacer(Modifier.height(8.dp))
                Text(strings.writingModeLabel, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WRITING_MODES.forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = lang == "EN", onClick = { lang = "EN" }, label = { Text("English") })
                    FilterChip(selected = lang == "UR", onClick = { lang = "UR" }, label = { Text("اردو") })
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(strings.writingPromptLabel) },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                EduPrimaryButton(
                    text = strings.runWritingAssistant,
                    icon = Icons.Default.AutoAwesome,
                    loading = streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming,
                    enabled = input.isNotBlank(),
                    onClick = { onRun(mode, input, lang) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (streamState is AiStreamState.Error) {
            item { AiErrorBanner(message = streamState.message) }
        }
        if (outputText.isNotBlank()) {
            item {
                MediumToneCard(secondary = true) {
                    Text(outputText, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(outputText)); onCopyToast() }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copy)
                        }
                        IconButton(onClick = { onSaveNote("$mode Result", outputText, lang) }) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = strings.saveToNotes, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
