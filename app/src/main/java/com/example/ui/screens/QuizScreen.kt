package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedQuizQuestion
import com.example.data.QuizRecord
import com.example.data.UiState
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.EduLoadingState
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EduSectionHeader
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors

@Composable
fun QuizScreen(
    quizHistory: List<QuizRecord>,
    quizGenState: UiState<List<GeneratedQuizQuestion>>?,
    appLanguage: String,
    onGenerateQuiz: (subject: String, topic: String, difficulty: String, count: Int, lang: String) -> Unit,
    onSaveResult: (subject: String, topic: String, difficulty: String, lang: String, total: Int, correct: Int) -> Unit,
    onClearQuiz: () -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current

    var subject by remember { mutableStateOf("Computer Science") }
    var topic by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("INTERMEDIATE") }
    var count by remember { mutableIntStateOf(5) }
    var lang by remember { mutableStateOf(appLanguage) }

    var qIndex by remember(quizGenState) { mutableIntStateOf(0) }
    var selectedOption by remember(quizGenState, qIndex) { mutableStateOf<Int?>(null) }
    var correctCount by remember(quizGenState) { mutableIntStateOf(0) }
    var finished by remember(quizGenState) { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.quizTitle, style = MaterialTheme.typography.headlineSmall)
        }

        // Runner when quiz is generated
        when (quizGenState) {
            is UiState.Loading -> item { EduLoadingState() }
            is UiState.Error -> item { AiErrorBanner(message = quizGenState.message, onDismiss = onClearQuiz) }
            is UiState.Success -> {
                val questions = quizGenState.data
                item {
                    if (finished) {
                        val scorePct = if (questions.isEmpty()) 0 else ((correctCount * 100.0) / questions.size).toInt()
                        MediumToneCard(secondary = true) {
                            Text("${strings.scoreLabel}: $correctCount / ${questions.size} ($scorePct%)", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(10.dp))
                            EduPrimaryButton(
                                text = strings.generateQuiz,
                                onClick = onClearQuiz,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        val q = questions[qIndex]
                        MediumToneCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatusBadge(text = "${qIndex + 1} / ${questions.size}", color = MaterialTheme.colorScheme.primary)
                                StatusBadge(text = difficulty, color = edu.highlight)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(q.question, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            q.options.forEachIndexed { idx, opt ->
                                val isPicked = selectedOption == idx
                                val isCorrect = idx == q.correctIndex
                                val bg = when {
                                    selectedOption == null -> edu.cardSecondary
                                    isCorrect -> edu.success.copy(alpha = 0.2f)
                                    isPicked && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                                    else -> edu.cardSecondary
                                }
                                val border = when {
                                    selectedOption == null -> edu.border
                                    isCorrect -> edu.success
                                    isPicked && !isCorrect -> MaterialTheme.colorScheme.error
                                    else -> edu.border
                                }
                                Surface(
                                    onClick = {
                                        if (selectedOption == null) {
                                            selectedOption = idx
                                            if (idx == q.correctIndex) correctCount++
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .testTag("quiz_option_$idx")
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                                }
                            }
                            if (selectedOption != null) {
                                Spacer(Modifier.height(8.dp))
                                MediumToneCard(secondary = true, contentPadding = PaddingValues(10.dp)) {
                                    Text("${strings.explanationLabel}: ${q.explanation}", style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(Modifier.height(10.dp))
                                EduPrimaryButton(
                                    text = if (qIndex < questions.lastIndex) strings.nextQuestion else strings.finishQuiz,
                                    onClick = {
                                        if (qIndex < questions.lastIndex) {
                                            qIndex++
                                        } else {
                                            finished = true
                                            onSaveResult(subject, topic, difficulty, lang, questions.size, correctCount)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
            null -> {
                item {
                    MediumToneCard {
                        Text(strings.quizEmptyDesc, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(topic, { topic = it }, label = { Text(strings.topicLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("quiz_topic_input"))
                        Spacer(Modifier.height(8.dp))
                        Text(strings.difficultyLabel, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("BEGINNER" to strings.levelBeginner, "INTERMEDIATE" to strings.levelIntermediate, "ADVANCED" to strings.levelAdvanced).forEach { (code, lbl) ->
                                FilterChip(selected = difficulty == code, onClick = { difficulty = code }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${strings.questionCount}:", style = MaterialTheme.typography.labelLarge)
                            listOf(3, 5, 8).forEach { n ->
                                FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n") })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = lang == "EN", onClick = { lang = "EN" }, label = { Text("English") })
                            FilterChip(selected = lang == "UR", onClick = { lang = "UR" }, label = { Text("اردو") })
                        }
                        Spacer(Modifier.height(10.dp))
                        EduPrimaryButton(
                            text = strings.generateQuiz,
                            enabled = topic.isNotBlank(),
                            onClick = { onGenerateQuiz(subject, topic, difficulty, count, lang) },
                            modifier = Modifier.fillMaxWidth().testTag("generate_quiz_button")
                        )
                    }
                }
            }
        }

        // Quiz History
        item {
            EduSectionHeader(title = strings.quizHistory)
        }
        if (quizHistory.isEmpty()) {
            item {
                MediumToneCard(secondary = true) {
                    Text(strings.quizEmptyDesc, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                }
            }
        } else {
            items(quizHistory, key = { it.id }) { rec ->
                MediumToneCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.topic, style = MaterialTheme.typography.titleMedium)
                            Text("${rec.subject} • ${rec.difficulty} • ${rec.language}", style = MaterialTheme.typography.labelSmall, color = edu.textSecondary)
                        }
                        StatusBadge(
                            text = "${rec.scorePercent}% (${rec.correctCount}/${rec.totalQuestions})",
                            color = if (rec.scorePercent >= 70) edu.success else edu.warning
                        )
                    }
                }
            }
        }
    }
}
