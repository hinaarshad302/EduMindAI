package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.text.StaticLayout
import android.text.TextPaint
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AiStreamState
import com.example.data.StudyNote
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors
import java.io.File
import java.io.FileOutputStream

private val NOTE_CATEGORIES = listOf(
    "All", "Class Notes", "Lecture Notes", "Short Notes",
    "Detailed Notes", "Revision Notes", "Important Questions", "Exam Preparation"
)

@Composable
fun NotesScreen(
    notes: List<StudyNote>,
    appLanguage: String,
    noteGenStream: AiStreamState,
    onCreateNote: (title: String, content: String, subject: String, category: String, lang: String) -> Unit,
    onUpdateNote: (id: String, title: String, content: String, subject: String, category: String) -> Unit,
    onTogglePin: (StudyNote) -> Unit,
    onDeleteNote: (String) -> Unit,
    onGenerateAiNote: (subject: String, topic: String, category: String, lang: String) -> Unit,
    onSaveAiNote: (title: String, content: String, subject: String, category: String, lang: String) -> Unit,
    onClearAiStream: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }

    val filtered = remember(notes, query, selectedCategory) {
        notes.filter { note ->
            val matchesCat = selectedCategory == "All" || note.category.equals(selectedCategory, ignoreCase = true)
            val q = query.trim().lowercase()
            val matchesQ = q.isEmpty() || note.title.lowercase().contains(q) ||
                note.subject.lowercase().contains(q) || note.content.lowercase().contains(q)
            matchesCat && matchesQ
        }.sortedByDescending { it.pinned }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.notesTitle, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showAiDialog = true },
                    modifier = Modifier.testTag("open_ai_notes_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.generateAiNote, maxLines = 1)
                }
                EduPrimaryButton(
                    text = strings.createNote,
                    icon = Icons.Default.Add,
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("open_new_note_button")
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text(strings.searchNotes) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("notes_search_input")
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NOTE_CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(if (cat == "All") strings.all else cat, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                title = strings.notesEmptyTitle,
                description = strings.notesEmptyDesc,
                actionLabel = strings.generateAiNote,
                onAction = { showAiDialog = true }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { note ->
                    MediumToneCard(secondary = note.pinned) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${note.subject} • ${note.category} • ${note.language}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = edu.textSecondary
                                )
                            }
                            StatusBadge(
                                text = if (note.source == "AI") strings.sourceAi else strings.sourcePersonal,
                                color = if (note.source == "AI") edu.highlight else edu.success
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 5
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { onTogglePin(note) }) {
                                Icon(
                                    Icons.Default.PushPin,
                                    contentDescription = if (note.pinned) strings.unpinNote else strings.pinNote,
                                    tint = if (note.pinned) MaterialTheme.colorScheme.primary else edu.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { editingNote = note }) {
                                Icon(Icons.Default.Edit, contentDescription = strings.editProfile, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                val res = exportNoteToPdf(context, note)
                                onShowMessage(res)
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = strings.exportPdf, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, note.title)
                                    putExtra(Intent.EXTRA_TEXT, "${note.title}\n(${note.subject})\n\n${note.content}")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.share))
                            }) {
                                Icon(Icons.Default.Share, contentDescription = strings.share, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingNote != null) {
        val initial = editingNote
        var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
        var subject by remember(initial) { mutableStateOf(initial?.subject ?: "Computer Science") }
        var category by remember(initial) { mutableStateOf(initial?.category ?: "Class Notes") }
        var content by remember(initial) { mutableStateOf(initial?.content.orEmpty()) }
        var lang by remember(initial) { mutableStateOf(initial?.language ?: appLanguage) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false; editingNote = null },
            title = { Text(if (initial == null) strings.createNote else strings.editProfile) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(title, { title = it }, label = { Text(strings.noteTitle) }, singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true)
                    OutlinedTextField(category, { category = it }, label = { Text(strings.noteCategory) }, singleLine = true)
                    if (initial == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = lang == "EN", onClick = { lang = "EN" }, label = { Text("EN") })
                            FilterChip(selected = lang == "UR", onClick = { lang = "UR" }, label = { Text("اردو") })
                        }
                    }
                    OutlinedTextField(content, { content = it }, label = { Text(strings.noteContent) }, minLines = 5)
                }
            },
            confirmButton = {
                EduPrimaryButton(
                    text = strings.save,
                    onClick = {
                        if (title.isNotBlank() && content.isNotBlank()) {
                            if (initial == null) onCreateNote(title, content, subject, category, lang)
                            else onUpdateNote(initial.id, title, content, subject, category)
                            showCreateDialog = false
                            editingNote = null
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false; editingNote = null }) { Text(strings.cancel) }
            }
        )
    }

    if (showAiDialog) {
        var subject by remember { mutableStateOf("Computer Science") }
        var topic by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Revision Notes") }
        var lang by remember { mutableStateOf(appLanguage) }
        val previewText = when (noteGenStream) {
            is AiStreamState.Streaming -> noteGenStream.text
            is AiStreamState.Success -> noteGenStream.text
            else -> ""
        }
        val busy = noteGenStream is AiStreamState.Loading || noteGenStream is AiStreamState.Streaming

        AlertDialog(
            onDismissRequest = { onClearAiStream(); showAiDialog = false },
            title = { Text(strings.generateAiNote) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(subject, { subject = it }, label = { Text(strings.noteSubject) }, singleLine = true)
                    OutlinedTextField(topic, { topic = it }, label = { Text(strings.topicLabel) }, singleLine = true)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Short Notes", "Detailed Notes", "Revision Notes", "Important Questions", "Exam Preparation").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = lang == "EN", onClick = { lang = "EN" }, label = { Text("English") })
                        FilterChip(selected = lang == "UR", onClick = { lang = "UR" }, label = { Text("اردو") })
                    }
                    EduPrimaryButton(
                        text = strings.generateWithAi,
                        loading = busy,
                        enabled = topic.isNotBlank(),
                        onClick = { onGenerateAiNote(subject, topic, category, lang) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (noteGenStream is AiStreamState.Error) {
                        AiErrorBanner(message = noteGenStream.message)
                    }
                    if (previewText.isNotBlank()) {
                        MediumToneCard(secondary = true, contentPadding = PaddingValues(10.dp)) {
                            Text(previewText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                if (noteGenStream is AiStreamState.Success) {
                    EduPrimaryButton(
                        text = strings.save,
                        onClick = {
                            onSaveAiNote(topic.ifBlank { "$subject Notes" }, noteGenStream.text, subject, category, lang)
                            showAiDialog = false
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onClearAiStream(); showAiDialog = false }) { Text(strings.close) }
            }
        )
    }
}

private fun exportNoteToPdf(context: Context, note: StudyNote): String {
    return try {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40
        val usableWidth = pageWidth - margin * 2

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 18f
            isFakeBoldText = true
            color = android.graphics.Color.rgb(38, 54, 75)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11.5f
            color = android.graphics.Color.rgb(45, 55, 70)
        }

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawText(note.title.take(60), margin.toFloat(), (margin + 18).toFloat(), titlePaint)
        canvas.drawText("${note.subject} | ${note.category}", margin.toFloat(), (margin + 38).toFloat(), bodyPaint)

        val layout = StaticLayout.Builder
            .obtain(note.content, 0, note.content.length, bodyPaint, usableWidth)
            .build()
        canvas.save()
        canvas.translate(margin.toFloat(), (margin + 58).toFloat())
        layout.draw(canvas)
        canvas.restore()
        doc.finishPage(page)

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        val safeName = note.title.replace(Regex("[^a-zA-Z0-9_]"), "_").take(30).ifBlank { "note" }
        val file = File(dir, "${safeName}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        "PDF exported: ${file.name}"
    } catch (e: Exception) {
        "Export failed: ${e.localizedMessage}"
    }
}
