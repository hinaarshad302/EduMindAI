package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AiStreamState
import com.example.data.PdfDocumentMeta
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.EduPrimaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediumToneCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalEduColors

private val PDF_CATEGORIES = listOf("All", "Textbooks", "Lecture Notes", "Handouts", "Assignments", "Research Papers", "Past Papers", "Study Guides")

@Composable
fun PdfLibraryScreen(
    documents: List<PdfDocumentMeta>,
    aiLanguage: String,
    pdfAiStream: AiStreamState,
    onRegisterPdf: (title: String, fileName: String, uri: String, subject: String, category: String, sizeBytes: Long, pageCount: Long) -> Unit,
    onAnalyzePage: (docId: String?, pageBitmap: Bitmap, instruction: String, aiLang: String) -> Unit,
    onClearAiStream: () -> Unit,
    onDeleteDocument: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var activeDoc by remember { mutableStateOf<PdfDocumentMeta?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            val meta = queryPdfInfo(context, uri)
            onRegisterPdf(
                meta.first.removeSuffix(".pdf"),
                meta.first,
                uri.toString(),
                "General",
                if (selectedCategory == "All") "Lecture Notes" else selectedCategory,
                meta.second,
                meta.third.toLong()
            )
        }
    }

    if (activeDoc != null) {
        PdfViewerWithAiPane(
            doc = activeDoc!!,
            aiLanguage = aiLanguage,
            streamState = pdfAiStream,
            onBack = {
                onClearAiStream()
                activeDoc = null
            },
            onAnalyze = { bmp, instruction ->
                onAnalyzePage(activeDoc?.id, bmp, instruction, aiLanguage)
            }
        )
        return
    }

    val filtered = remember(documents, query, selectedCategory) {
        documents.filter { d ->
            val catOk = selectedCategory == "All" || d.category.equals(selectedCategory, ignoreCase = true)
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() || d.title.lowercase().contains(q) || d.subject.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.pdfTitle, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            EduPrimaryButton(
                text = strings.pickPdf,
                icon = Icons.Default.Add,
                onClick = { picker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.testTag("pick_pdf_button")
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(strings.pdfLocalNotice, style = MaterialTheme.typography.bodySmall, color = edu.textSecondary)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text(strings.searchPdfs) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PDF_CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(if (cat == "All") strings.all else cat, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                title = strings.pdfEmptyTitle,
                description = strings.pdfEmptyDesc,
                actionLabel = strings.pickPdf,
                onAction = { picker.launch(arrayOf("application/pdf")) }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { doc ->
                    MediumToneCard(onClick = { activeDoc = doc }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(edu.highlight.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = edu.highlight)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(
                                    "${doc.category} • ${doc.pageCount}p • ${doc.sizeBytes / 1024} KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = edu.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteDocument(doc.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (doc.summaryText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            StatusBadge(text = strings.aiPdfAssistant, color = edu.success)
                            Spacer(Modifier.height(4.dp))
                            Text(doc.summaryText, style = MaterialTheme.typography.bodySmall, maxLines = 3, color = edu.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfViewerWithAiPane(
    doc: PdfDocumentMeta,
    aiLanguage: String,
    streamState: AiStreamState,
    onBack: () -> Unit,
    onAnalyze: (Bitmap, String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val edu = LocalEduColors.current
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(1) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var question by remember { mutableStateOf("") }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val rendererHolder = remember(doc.contentUri) {
        try {
            val pfd = context.contentResolver.openFileDescriptor(Uri.parse(doc.contentUri), "r")
            pfd?.let { Pair(it, PdfRenderer(it)) }
        } catch (e: Exception) {
            loadError = "Unable to open PDF URI on this device: ${e.localizedMessage}"
            null
        }
    }

    DisposableEffect(rendererHolder) {
        onDispose {
            try { rendererHolder?.second?.close() } catch (_: Exception) {}
            try { rendererHolder?.first?.close() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(rendererHolder, pageIndex) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        pageCount = renderer.pageCount.coerceAtLeast(1)
        val safeIdx = pageIndex.coerceIn(0, pageCount - 1)
        try {
            renderer.openPage(safeIdx).use { page ->
                val bmp = Bitmap.createBitmap(
                    (page.width * 1.5f).toInt().coerceIn(400, 1400),
                    (page.height * 1.5f).toInt().coerceIn(500, 1800),
                    Bitmap.Config.ARGB_8888
                )
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap = bmp
            }
        } catch (e: Exception) {
            loadError = e.localizedMessage
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = edu.cardMain, shape = RoundedCornerShape(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.Default.Close, contentDescription = strings.close) }
                    Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.8f) }) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
                    }
                    IconButton(onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.2f) }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
                    }
                }
            }
        }

        loadError?.let { AiErrorBanner(message = it) }

        MediumToneCard(contentPadding = PaddingValues(8.dp)) {
            val bmp = bitmap
            if (bmp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "${strings.pageLabel} ${pageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth(zoom.coerceAtMost(1f)).height((360 * zoom).dp)
                    )
                }
            } else {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(enabled = pageIndex > 0, onClick = { pageIndex-- }) {
                    Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = strings.previous)
                }
                Text("${strings.pageLabel} ${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.labelLarge)
                IconButton(enabled = pageIndex < pageCount - 1, onClick = { pageIndex++ }) {
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = strings.next)
                }
            }
        }

        // Multimodal Gemini AI PDF Assistant
        MediumToneCard(secondary = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.aiPdfAssistant, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val bmp = bitmap
                listOf(
                    strings.summarizePage to "Summarize this PDF page clearly with headings.",
                    strings.keyPoints to "List the most important bullet points and facts from this page.",
                    strings.generateMcqs to "Generate 5 MCQs strictly from this PDF page with answers.",
                    strings.translateToUrdu to "Translate the visible text on this page into natural Urdu (اردو).",
                    strings.translateToEnglish to "Translate the visible text on this page into clear English."
                ).forEach { (chipLabel, prompt) ->
                    FilterChip(
                        selected = false,
                        enabled = bmp != null,
                        onClick = { if (bmp != null) onAnalyze(bmp, prompt) },
                        label = { Text(chipLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    placeholder = { Text(strings.askAboutPage) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                EduPrimaryButton(
                    text = strings.send,
                    enabled = bitmap != null && question.isNotBlank(),
                    loading = streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming,
                    onClick = {
                        bitmap?.let { onAnalyze(it, question) }
                        question = ""
                    }
                )
            }

            when (streamState) {
                is AiStreamState.Streaming -> {
                    Spacer(Modifier.height(10.dp))
                    Text(streamState.text, style = MaterialTheme.typography.bodySmall)
                }
                is AiStreamState.Success -> {
                    Spacer(Modifier.height(10.dp))
                    MediumToneCard(contentPadding = PaddingValues(12.dp)) {
                        Text(streamState.text, style = MaterialTheme.typography.bodySmall)
                    }
                }
                is AiStreamState.Error -> {
                    Spacer(Modifier.height(10.dp))
                    AiErrorBanner(message = streamState.message)
                }
                else -> {}
            }
        }
    }
}

private fun queryPdfInfo(context: Context, uri: Uri): Triple<String, Long, Int> {
    var name = "Document.pdf"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
        }
    }
    var pages = 1
    try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { r -> pages = r.pageCount.coerceAtLeast(1) }
        }
    } catch (_: Exception) {
    }
    return Triple(name, size, pages)
}
