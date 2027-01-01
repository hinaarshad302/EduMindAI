package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AiStreamState
import com.example.data.PastPaper
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors

private val EXAM_TYPES = listOf("All", "Midterm", "Final Term", "Annual", "Supplementary", "Model Paper")

@Composable
fun PastPapersScreen(
    approvedPapers: List<PastPaper>,
    myPapers: List<PastPaper>,
    appLanguage: String,
    solveStream: AiStreamState,
    onSubmitPaper: (
        title: String, institution: String, subject: String,
        courseCode: String, semester: String, year: Int,
        examType: String, questionText: String
    ) -> Unit,
    onSolveWithAi: (paperId: String?, subject: String, year: Int, examType: String, questions: String, lang: String) -> Unit,
    onClearSolveStream: () -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current

    var query by remember { mutableStateOf("") }
    var examFilter by remember { mutableStateOf("All") }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showSolverDialog by remember { mutableStateOf(false) }
    var selectedPaperForSolve by remember { mutableStateOf<PastPaper?>(null) }

    val merged = remember(approvedPapers, myPapers) {
        (approvedPapers + myPapers).distinctBy { it.id }
    }
    val filtered = remember(merged, query, examFilter) {
        merged.filter { p ->
            val typeOk = examFilter == "All" || p.examType.equals(examFilter, ignoreCase = true)
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() || p.title.lowercase().contains(q) ||
                p.subject.lowercase().contains(q) || p.institution.lowercase().contains(q) ||
                p.courseCode.lowercase().contains(q)
            typeOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.pastPapersTitle, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { selectedPaperForSolve = null; showSolverDialog = true }) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.solveWithAi, maxLines = 1)
                }
                EduPrimaryButton(
                    text = strings.submitPaper,
                    icon = Icons.Default.Add,
                    onClick = { showSubmitDialog = true },
                    modifier = Modifier.testTag("submit_paper_button")
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(strings.aiSolutionNotice, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text(strings.searchPapers) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EXAM_TYPES.forEach { t ->
                FilterChip(
                    selected = examFilter == t,
                    onClick = { examFilter = t },
                    label = { Text(if (t == "All") strings.all else t, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                title = strings.papersEmptyTitle,
                description = strings.papersEmptyDesc,
                actionLabel = strings.submitPaper,
                onAction = { showSubmitDialog = true }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { paper ->
                    MediumToneCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(paper.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${paper.institution} • ${paper.subject} (${paper.year})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = edu.textSecondary
                                )
                                Text(
                                    listOfNotNull(
                                        paper.courseCode.takeIf { it.isNotBlank() },
                                        paper.semester.takeIf { it.isNotBlank() },
                                        paper.examType
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = edu.textSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusBadge(
                                    text = if (paper.status == "APPROVED") strings.approvedBadge else strings.pendingReviewBadge,
                                    color = if (paper.status == "APPROVED") edu.success else edu.warning
                                )
                                if (paper.officialVerified) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = edu.success, modifier = Modifier.size(14.dp))
                                        Text(strings.officialVerifiedBadge, style = MaterialTheme.typography.labelSmall, color = edu.success)
                                    }
                                }
                            }
                        }
                        if (paper.questionText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(paper.questionText, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                        }
                        if (paper.aiSolutionText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            StatusBadge(text = "AI-Generated Solution", color = edu.highlight)
                            Spacer(Modifier.height(4.dp))
                            Text(paper.aiSolutionText, style = MaterialTheme.typography.bodySmall, maxLines = 4, color = edu.textSecondary)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                selectedPaperForSolve = paper
                                showSolverDialog = true
                            }
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.solveWithAi)
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        var title by remember { mutableStateOf("") }
        var institution by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var courseCode by remember { mutableStateOf("") }
        var semester by remember { mutableStateOf("") }
        var year by remember { mutableStateOf("2025") }
        var examType by remember { mutableStateOf("Final Term") }
        var questions by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(strings.submitPaper) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(title, { title = it }, label = { Text(strings.noteTitle) }, singleLine = true)
                    OutlinedTextField(institution, { institution = it }, label = { Text(strings.institution) }, singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(courseCode, { courseCode = it }, label = { Text(strings.courseCode) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(year, { year = it }, label = { Text(strings.yearLabel) }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(semester, { semester = it }, label = { Text(strings.semester) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(examType, { examType = it }, label = { Text(strings.examType) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(questions, { questions = it }, label = { Text(strings.questionTextLabel) }, minLines = 4)
                }
            },
            confirmButton = {
                EduPrimaryButton(
                    text = strings.save,
                    enabled = title.isNotBlank() && institution.isNotBlank() && subject.isNotBlank(),
                    onClick = {
                        onSubmitPaper(title, institution, subject, courseCode, semester, year.toIntOrNull() ?: 2025, examType, questions)
                        showSubmitDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showSolverDialog) {
        val target = selectedPaperForSolve
        var subject by remember(target) { mutableStateOf(target?.subject ?: "Computer Science") }
        var year by remember(target) { mutableStateOf((target?.year ?: 2025L).toString()) }
        var questions by remember(target) { mutableStateOf(target?.questionText.orEmpty()) }
        var lang by remember { mutableStateOf(appLanguage) }
        val busy = solveStream is AiStreamState.Loading || solveStream is AiStreamState.Streaming
        val solutionText = when (solveStream) {
            is AiStreamState.Streaming -> solveStream.text
            is AiStreamState.Success -> solveStream.text
            else -> ""
        }

        AlertDialog(
            onDismissRequest = { onClearSolveStream(); showSolverDialog = false },
            title = { Text(strings.solveWithAi) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(strings.aiSolutionNotice, style = MaterialTheme.typography.labelSmall, color = edu.warning)
                    OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true)
                    OutlinedTextField(questions, { questions = it }, label = { Text(strings.questionTextLabel) }, minLines = 4)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = lang == "EN", onClick = { lang = "EN" }, label = { Text("English") })
                        FilterChip(selected = lang == "UR", onClick = { lang = "UR" }, label = { Text("اردو") })
                    }
                    EduPrimaryButton(
                        text = strings.solveWithAi,
                        loading = busy,
                        enabled = questions.isNotBlank(),
                        onClick = {
                            onSolveWithAi(target?.id, subject, year.toIntOrNull() ?: 2025, target?.examType ?: "Final Term", questions, lang)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (solveStream is AiStreamState.Error) AiErrorBanner(message = solveStream.message)
                    if (solutionText.isNotBlank()) {
                        MediumToneCard(secondary = true, contentPadding = PaddingValues(10.dp)) {
                            Text(solutionText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onClearSolveStream(); showSolverDialog = false }) { Text(strings.close) }
            }
        )
    }
}
