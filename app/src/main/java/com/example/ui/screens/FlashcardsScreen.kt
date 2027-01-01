package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Flashcard
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors

@Composable
fun FlashcardsScreen(
    cards: List<Flashcard>,
    appLanguage: String,
    isGenerating: Boolean,
    onGenerateCards: (deck: String, subject: String, topic: String, count: Int, lang: String) -> Unit,
    onToggleLearned: (Flashcard) -> Unit,
    onDeleteCard: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current

    val decks = remember(cards) { listOf("All") + cards.map { it.deckName }.distinct() }
    var selectedDeck by remember { mutableStateOf("All") }
    var showGenDialog by remember { mutableStateOf(false) }

    val activeCards = remember(cards, selectedDeck) {
        if (selectedDeck == "All") cards else cards.filter { it.deckName == selectedDeck }
    }
    var currentIndex by remember(activeCards.size, selectedDeck) { mutableIntStateOf(0) }
    var flipped by remember(currentIndex, selectedDeck) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.flashcardsTitle, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            EduPrimaryButton(
                text = strings.generateFlashcards,
                icon = Icons.Default.AutoAwesome,
                loading = isGenerating,
                onClick = { showGenDialog = true },
                modifier = Modifier.testTag("generate_flashcards_button")
            )
        }

        if (decks.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                decks.forEach { d ->
                    FilterChip(
                        selected = selectedDeck == d,
                        onClick = { selectedDeck = d },
                        label = { Text(if (d == "All") strings.all else d, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (activeCards.isEmpty()) {
            EmptyStateView(
                title = strings.flashcardsTitle,
                description = strings.flashcardsEmptyDesc,
                actionLabel = strings.generateFlashcards,
                onAction = { showGenDialog = true }
            )
        } else {
            val safeIdx = currentIndex.coerceIn(0, activeCards.lastIndex)
            val card = activeCards[safeIdx]
            val learnedCount = activeCards.count { it.learned }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${safeIdx + 1} / ${activeCards.size} • ${card.deckName}", style = MaterialTheme.typography.labelLarge, color = edu.textSecondary)
                StatusBadge(text = "$learnedCount/${activeCards.size} ${strings.learnedBadge}", color = edu.success)
            }

            // Flip Card
            MediumToneCard(
                secondary = flipped,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clickable { flipped = !flipped }
                    .testTag("flashcard_flip_surface"),
                contentPadding = PaddingValues(24.dp)
            ) {
                AnimatedContent(targetState = flipped, label = "card_flip") { isBack ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatusBadge(
                                text = if (isBack) "Answer" else "Question • ${card.language}",
                                color = if (isBack) edu.success else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isBack) card.back else card.front,
                                style = if (isBack) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.tapToFlip,
                                style = MaterialTheme.typography.labelSmall,
                                color = edu.textSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = safeIdx > 0,
                    onClick = { currentIndex = safeIdx - 1 }
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null)
                    Text(strings.previous)
                }
                IconButton(onClick = { onDeleteCard(card.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                }
                OutlinedButton(
                    enabled = safeIdx < activeCards.lastIndex,
                    onClick = { currentIndex = safeIdx + 1 }
                ) {
                    Text(strings.next)
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null)
                }
            }

            EduPrimaryButton(
                text = if (card.learned) strings.learnedBadge else strings.markLearned,
                icon = Icons.Default.CheckCircle,
                onClick = { onToggleLearned(card) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showGenDialog) {
        var deck by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Biology") }
        var topic by remember { mutableStateOf("") }
        var count by remember { mutableIntStateOf(6) }
        var lang by remember { mutableStateOf(appLanguage) }

        AlertDialog(
            onDismissRequest = { showGenDialog = false },
            title = { Text(strings.generateFlashcards) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true)
                    OutlinedTextField(topic, { topic = it }, label = { Text(strings.topicLabel) }, singleLine = true)
                    OutlinedTextField(deck, { deck = it }, label = { Text(strings.deckName) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(4, 6, 10).forEach { n ->
                            FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n") })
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
                    enabled = topic.isNotBlank(),
                    onClick = {
                        onGenerateCards(deck.ifBlank { topic }, subject, topic, count, lang)
                        showGenDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showGenDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
