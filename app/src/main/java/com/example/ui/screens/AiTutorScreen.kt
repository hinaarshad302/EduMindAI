package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AiStreamState
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.MediumToneCard
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors
import com.example.ui.theme.UrduNastaliqFontFamily

private fun containsArabicScript(text: String): Boolean =
    text.any { ch -> ch.code in 0x0600..0x06FF || ch.code in 0x0750..0x077F }

@Composable
fun AiTutorScreen(
    conversations: List<Conversation>,
    activeConversationId: String?,
    messages: List<ChatMessage>,
    streamState: AiStreamState,
    defaultAiLanguage: String,
    onSelectConversation: (String?) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSendMessage: (question: String, level: String, aiLang: String) -> Unit,
    onSaveMessageToNote: (title: String, content: String, lang: String) -> Unit,
    onCopyToast: () -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("INTERMEDIATE") }
    var aiLang by remember(defaultAiLanguage) { mutableStateOf(defaultAiLanguage) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val isBusy = streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming

    LaunchedEffect(messages.size, streamState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Controls toolbar
        Surface(color = edu.cardMain, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.tutorTitle, style = MaterialTheme.typography.titleLarge)
                        Text(strings.tutorSubtitle, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                    }
                    Row {
                        IconButton(
                            onClick = { showHistoryDialog = true },
                            modifier = Modifier.testTag("tutor_history_button")
                        ) {
                            Icon(Icons.Default.History, contentDescription = strings.conversations)
                        }
                        IconButton(
                            onClick = { onSelectConversation(null) },
                            modifier = Modifier.testTag("tutor_new_chat_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = strings.newChat)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "BEGINNER" to strings.levelBeginner,
                        "INTERMEDIATE" to strings.levelIntermediate,
                        "ADVANCED" to strings.levelAdvanced
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = level == code,
                            onClick = { level = code },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    listOf(
                        "MATCH" to strings.aiLangMatch,
                        "EN" to "EN",
                        "UR" to "اردو"
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = aiLang == code,
                            onClick = { aiLang = code },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // Chat List
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && streamState is AiStreamState.Idle) {
                item {
                    MediumToneCard(contentPadding = PaddingValues(0.dp)) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_ai_tutor_banner)
                        } else null
                        AsyncImage(
                            model = R.drawable.img_ai_tutor_banner,
                            contentDescription = strings.tutorTitle,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 7f)
                        )
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(strings.tutorEmptyHint, style = MaterialTheme.typography.bodyMedium, color = edu.textSecondary)
                            listOf(
                                strings.tutorPromptSample1,
                                strings.tutorPromptSample2,
                                strings.tutorPromptSample3
                            ).forEach { sample ->
                                MediumToneCard(
                                    secondary = true,
                                    onClick = {
                                        onSendMessage(sample, level, aiLang)
                                    },
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Text(sample, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { it.text.hashCode().toString() } }) { msg ->
                ChatBubble(
                    role = msg.role,
                    text = msg.text,
                    onCopy = {
                        clipboard.setText(AnnotatedString(msg.text))
                        onCopyToast()
                    },
                    onSaveNote = {
                        val detectedUrdu = containsArabicScript(msg.text)
                        onSaveMessageToNote(
                            msg.text.lineSequence().firstOrNull()?.take(80) ?: "AI Tutor Note",
                            msg.text,
                            if (detectedUrdu) "UR" else "EN"
                        )
                    }
                )
            }

            if (streamState is AiStreamState.Loading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(strings.loading, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
                    }
                }
            } else if (streamState is AiStreamState.Streaming) {
                item {
                    ChatBubble(
                        role = "model",
                        text = streamState.text,
                        onCopy = { clipboard.setText(AnnotatedString(streamState.text)); onCopyToast() },
                        onSaveNote = null
                    )
                }
            } else if (streamState is AiStreamState.Error) {
                item {
                    AiErrorBanner(message = streamState.message)
                }
            }
        }

        // Composer
        Surface(color = edu.cardMain, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.askPlaceholder) },
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tutor_input_field")
                )
                Surface(
                    onClick = {
                        if (!isBusy && inputText.isNotBlank()) {
                            val q = inputText
                            inputText = ""
                            onSendMessage(q, level, aiLang)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isBusy || inputText.isBlank()) edu.cardSecondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("tutor_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.send,
                            tint = if (isBusy || inputText.isBlank()) edu.textSecondary else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text(strings.conversations) },
            text = {
                if (conversations.isEmpty()) {
                    Text(strings.noNotesYet, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        conversations.take(10).forEach { conv ->
                            MediumToneCard(
                                secondary = conv.id == activeConversationId,
                                onClick = {
                                    onSelectConversation(conv.id)
                                    showHistoryDialog = false
                                },
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(conv.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text("${conv.messageCount} msgs • ${conv.language}", style = MaterialTheme.typography.labelSmall, color = edu.textSecondary)
                                    }
                                    IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text(strings.close) }
            }
        )
    }
}

@Composable
private fun ChatBubble(
    role: String,
    text: String,
    onCopy: () -> Unit,
    onSaveNote: (() -> Unit)?
) {
    val edu = LocalEduColors.current
    val strings = LocalAppStrings.current
    val isUser = role == "user"
    val isUrduText = containsArabicScript(text)
    val bubbleDir = if (isUrduText) LayoutDirection.Rtl else LayoutDirection.Ltr

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isUser) edu.sidebar else edu.cardMain,
            border = if (isUser) null else androidx.compose.foundation.BorderStroke(1.dp, edu.border),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.96f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides bubbleDir) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = if (isUrduText) UrduNastaliqFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
                        ),
                        color = if (isUser) edu.onSidebar else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!isUser) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onCopy) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copy, modifier = Modifier.size(18.dp), tint = edu.textSecondary)
                        }
                        if (onSaveNote != null) {
                            IconButton(onClick = onSaveNote) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = strings.saveToNotes, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
