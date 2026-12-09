package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.domain.LmsHelpers
import com.example.domain.model.Materi
import com.example.ui.components.BadgeTone
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.MateriBodyContent
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.YahidaActiveSwitch
import com.example.ui.components.YahidaPanel
import com.example.ui.theme.Navy900
import com.example.ui.theme.YahidaTheme

private enum class MateriMediaKind(
    val label: String,
    val fieldTitle: String,
    val hint: String,
    val placeholder: String,
    val icon: ImageVector
) {
    VIDEO(
        label = "Video",
        fieldTitle = "Link Video Pembelajaran",
        hint = "YouTube, Google Drive, atau file .mp4",
        placeholder = "https://youtu.be/... atau drive.google.com/...",
        icon = Icons.Rounded.PlayArrow
    ),
    PDF(
        label = "PDF",
        fieldTitle = "Dokumen PDF",
        hint = "Link PDF Google Drive atau URL langsung",
        placeholder = "https://drive.google.com/file/d/.../view",
        icon = Icons.Rounded.PictureAsPdf
    ),
    SLIDE(
        label = "Slide",
        fieldTitle = "Slide Presentasi",
        hint = "Google Slides, PowerPoint (.pptx), atau Canva",
        placeholder = "https://docs.google.com/presentation/...",
        icon = Icons.Rounded.Slideshow
    ),
    IMAGE(
        label = "Gambar",
        fieldTitle = "Gambar Ilustrasi",
        hint = "URL gambar (.jpg/.png) atau Google Drive",
        placeholder = "https://...",
        icon = Icons.Rounded.Image
    ),
    AUDIO(
        label = "Audio",
        fieldTitle = "Audio Materi",
        hint = "File .mp3, .m4a, .ogg, atau Google Drive",
        placeholder = "https://...",
        icon = Icons.Rounded.Audiotrack
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MateriEditorDialog(
    courseName: String,
    materi: Materi?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        video: String,
        pdfUrl: String,
        slideUrl: String,
        imageUrl: String,
        audioUrl: String,
        isActive: Boolean,
        body: String
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val yColors = YahidaTheme.colors
    val context = LocalContext.current

    val initialPdf = remember(materi) {
        if (materi?.pdf?.startsWith("data:") == true) "" else materi?.pdf.orEmpty()
    }
    var title by remember(materi?.id) { mutableStateOf(materi?.title.orEmpty()) }
    var video by remember(materi?.id) { mutableStateOf(materi?.video.orEmpty()) }
    var pdfUrl by remember(materi?.id) { mutableStateOf(initialPdf) }
    var slideUrl by remember(materi?.id) { mutableStateOf(materi?.slideUrl.orEmpty()) }
    var imageUrl by remember(materi?.id) { mutableStateOf(materi?.imageUrl.orEmpty()) }
    var audioUrl by remember(materi?.id) { mutableStateOf(materi?.audioUrl.orEmpty()) }
    var isActive by remember(materi?.id) { mutableStateOf(materi?.isActive ?: true) }
    var bodyField by remember(materi?.id) {
        mutableStateOf(TextFieldValue(materi?.body.orEmpty()))
    }
    val body = bodyField.text
    var showPreview by remember(materi?.id) { mutableStateOf(false) }

    var expandedMedia by remember(materi?.id) {
        mutableStateOf(
            buildSet {
                if (materi?.video?.isNotBlank() == true) add(MateriMediaKind.VIDEO)
                if (initialPdf.isNotBlank()) add(MateriMediaKind.PDF)
                if (materi?.slideUrl?.isNotBlank() == true) add(MateriMediaKind.SLIDE)
                if (materi?.imageUrl?.isNotBlank() == true) add(MateriMediaKind.IMAGE)
                if (materi?.audioUrl?.isNotBlank() == true) add(MateriMediaKind.AUDIO)
            }
        )
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(
        title, video, pdfUrl, slideUrl, imageUrl, audioUrl, isActive, body, materi, initialPdf
    ) {
        title != materi?.title.orEmpty() ||
            video != materi?.video.orEmpty() ||
            pdfUrl != initialPdf ||
            slideUrl != materi?.slideUrl.orEmpty() ||
            imageUrl != materi?.imageUrl.orEmpty() ||
            audioUrl != materi?.audioUrl.orEmpty() ||
            isActive != (materi?.isActive ?: true) ||
            body != materi?.body.orEmpty()
    }

    val handleCloseRequest = {
        if (hasUnsavedChanges && !busy) {
            showDiscardConfirm = true
        } else {
            onDismiss()
        }
    }

    val doSave = {
        onSave(title, video, pdfUrl, slideUrl, imageUrl, audioUrl, isActive, body)
    }

    val attachedMediaCount = remember(video, pdfUrl, slideUrl, imageUrl, audioUrl) {
        listOf(video, pdfUrl, slideUrl, imageUrl, audioUrl).count { it.isNotBlank() }
    }

    val wordCount = remember(body) {
        val trimmed = body.replace(Regex("<[^>]*>"), " ").trim()
        if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
    }

    Dialog(
        onDismissRequest = handleCloseRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(enabled = !busy) { handleCloseRequest() }

        // Tanpa ini, pada sebagian perangkat keyboard menutupi tombol Simpan/Batal di bawah.
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                titleContentColor = yColors.ink
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = handleCloseRequest,
                                    enabled = !busy,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("materi_editor_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Tutup editor materi",
                                        tint = yColors.ink
                                    )
                                }
                            },
                            title = {
                                Column {
                                    Text(
                                        text = if (materi == null) "Tambah Materi" else "Edit Materi",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = yColors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = courseName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = yColors.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                TextButton(
                                    onClick = doSave,
                                    enabled = !busy,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("materi_save_top_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (busy) "Menyimpan…" else "Simpan",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (onDelete != null) {
                                    IconButton(
                                        onClick = { showDeleteConfirm = true },
                                        enabled = !busy,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("materi_editor_delete_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Hapus materi",
                                            tint = yColors.crimson
                                        )
                                    }
                                }
                            }
                        )
                        HorizontalDivider(color = yColors.line)
                    }
                },
                bottomBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                        ) {
                            HorizontalDivider(color = yColors.line)
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 720.dp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SecondaryOutlineButton(
                                        text = "Batal",
                                        enabled = !busy,
                                        onClick = handleCloseRequest,
                                        modifier = Modifier.weight(1f),
                                        testTag = "materi_cancel_button"
                                    )
                                    GoldPrimaryButton(
                                        text = if (busy) "Menyimpan…" else "Simpan Materi",
                                        icon = Icons.Rounded.Check,
                                        enabled = !busy,
                                        onClick = doSave,
                                        modifier = Modifier.weight(2f),
                                        testTag = "materi_save_button"
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Primary Lesson Content
                        YahidaPanel(contentPadding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Konten Utama Materi",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = yColors.ink
                                    )
                                    Text(
                                        text = "Isi judul dan catatan pelajaran yang mudah dibaca siswa.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yColors.muted
                                    )
                                }

                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text("Judul materi *") },
                                    placeholder = { Text("Contoh: Bab 1 · Pengertian Thaharah") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Next
                                    ),
                                    trailingIcon = if (title.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { title = "" }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Bersihkan judul",
                                                    tint = yColors.muted
                                                )
                                            }
                                        }
                                    } else null,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("materi_title_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = !showPreview,
                                        onClick = { showPreview = false },
                                        label = { Text("Tulis") },
                                        modifier = Modifier.testTag("materi_mode_write")
                                    )
                                    FilterChip(
                                        selected = showPreview,
                                        onClick = { showPreview = true },
                                        label = { Text("Pratinjau") },
                                        modifier = Modifier.testTag("materi_mode_preview")
                                    )
                                }

                                if (!showPreview) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        HTML_SNIPPETS.forEach { snippet ->
                                            AssistChip(
                                                onClick = {
                                                    bodyField = bodyField.applySnippet(snippet)
                                                },
                                                label = { Text(snippet.label) },
                                                modifier = Modifier.testTag("materi_html_${snippet.label}")
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = bodyField,
                                        onValueChange = { bodyField = it },
                                        label = { Text("Isi / penjelasan materi (boleh HTML)") },
                                        placeholder = {
                                            Text("Tulis ringkasan materi, poin penting, dalil, atau langkah belajar untuk siswa. Boleh memakai tag HTML.")
                                        },
                                        minLines = 6,
                                        maxLines = 14,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("materi_body_input")
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = yColors.surfaceElevated,
                                        border = BorderStroke(1.dp, yColors.line),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 160.dp)
                                            .testTag("materi_body_preview")
                                    ) {
                                        Box(modifier = Modifier.padding(14.dp)) {
                                            if (body.isBlank()) {
                                                Text(
                                                    text = "Belum ada isi untuk dipratinjau.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = yColors.muted
                                                )
                                            } else {
                                                MateriBodyContent(body = body)
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (body.isBlank() && attachedMediaCount == 0) {
                                            "Isi penjelasan teks atau minimal satu lampiran media."
                                        } else {
                                            "Tips: blok teks lalu ketuk B, I, Daftar, dll. Cek hasilnya di Pratinjau."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = yColors.muted,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "$wordCount kata",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = yColors.muted
                                    )
                                }
                            }
                        }

                        // 2. Optional Media Attachments (Expandable Chips -> Clean Link Cards)
                        YahidaPanel(contentPadding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Lampiran Media (Opsional)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = yColors.ink
                                        )
                                        Text(
                                            text = "Pilih jenis media yang ingin ditambahkan ke materi ini.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = yColors.muted
                                        )
                                    }
                                    if (attachedMediaCount > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        StatusBadge(
                                            text = "$attachedMediaCount link",
                                            tone = BadgeTone.GOLD
                                        )
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MateriMediaKind.entries.forEach { kind ->
                                        val currentVal = when (kind) {
                                            MateriMediaKind.VIDEO -> video
                                            MateriMediaKind.PDF -> pdfUrl
                                            MateriMediaKind.SLIDE -> slideUrl
                                            MateriMediaKind.IMAGE -> imageUrl
                                            MateriMediaKind.AUDIO -> audioUrl
                                        }
                                        val hasValue = currentVal.isNotBlank()
                                        val isOpen = kind in expandedMedia || hasValue

                                        FilterChip(
                                            selected = isOpen,
                                            onClick = {
                                                expandedMedia = if (kind in expandedMedia && !hasValue) {
                                                    expandedMedia - kind
                                                } else if (kind !in expandedMedia) {
                                                    expandedMedia + kind
                                                } else {
                                                    expandedMedia - kind
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (hasValue) Icons.Rounded.Check else kind.icon,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(kind.label)
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (hasValue) Navy900 else yColors.goldSoft,
                                                selectedLabelColor = if (hasValue) Color.White else yColors.goldInk,
                                                selectedLeadingIconColor = if (hasValue) Color.White else yColors.goldInk
                                            ),
                                            modifier = Modifier.testTag("materi_media_chip_${kind.name.lowercase()}")
                                        )
                                    }
                                }

                                MateriMediaKind.entries.forEach { kind ->
                                    val value = when (kind) {
                                        MateriMediaKind.VIDEO -> video
                                        MateriMediaKind.PDF -> pdfUrl
                                        MateriMediaKind.SLIDE -> slideUrl
                                        MateriMediaKind.IMAGE -> imageUrl
                                        MateriMediaKind.AUDIO -> audioUrl
                                    }
                                    val visible = kind in expandedMedia || value.isNotBlank()
                                    AnimatedVisibility(
                                        visible = visible,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        MediaLinkInputCard(
                                            kind = kind,
                                            value = value,
                                            onValueChange = { updated ->
                                                when (kind) {
                                                    MateriMediaKind.VIDEO -> video = updated
                                                    MateriMediaKind.PDF -> pdfUrl = updated
                                                    MateriMediaKind.SLIDE -> slideUrl = updated
                                                    MateriMediaKind.IMAGE -> imageUrl = updated
                                                    MateriMediaKind.AUDIO -> audioUrl = updated
                                                }
                                            },
                                            onPasteFromClipboard = {
                                                val pasted = readClipboardText(context)
                                                if (!pasted.isNullOrBlank()) {
                                                    when (kind) {
                                                        MateriMediaKind.VIDEO -> video = pasted.trim()
                                                        MateriMediaKind.PDF -> pdfUrl = pasted.trim()
                                                        MateriMediaKind.SLIDE -> slideUrl = pasted.trim()
                                                        MateriMediaKind.IMAGE -> imageUrl = pasted.trim()
                                                        MateriMediaKind.AUDIO -> audioUrl = pasted.trim()
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Visibility Switch Card
                        YahidaPanel(contentPadding = PaddingValues(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tampilkan materi untuk siswa",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = yColors.ink
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (isActive) {
                                            "Materi langsung terlihat dan dapat dipelajari siswa"
                                        } else {
                                            "Disimpan sebagai draf (disembunyikan dari siswa)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yColors.muted
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                YahidaActiveSwitch(
                                    checked = isActive,
                                    onCheckedChange = { isActive = it },
                                    testTag = "materi_editor_active_switch"
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus materi ini?") },
            text = {
                Text("Materi “${title.ifBlank { materi?.title.orEmpty() }}” akan dihapus permanen dari modul.")
            },
            confirmButton = {
                SecondaryOutlineButton(
                    text = "Ya, hapus",
                    isDanger = true,
                    enabled = !busy,
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    testTag = "confirm_delete_materi_button"
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Buang perubahan?") },
            text = {
                Text("Perubahan pada materi ini belum disimpan. Yakin ingin keluar?")
            },
            confirmButton = {
                SecondaryOutlineButton(
                    text = "Buang",
                    isDanger = true,
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("Lanjut edit") }
            }
        )
    }
}

@Composable
private fun MediaLinkInputCard(
    kind: MateriMediaKind,
    value: String,
    onValueChange: (String) -> Unit,
    onPasteFromClipboard: () -> Unit
) {
    val yColors = YahidaTheme.colors
    val trimmed = value.trim()
    val hasUrlError = trimmed.isNotEmpty() && !LmsHelpers.isValidHttpUrl(trimmed)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = yColors.surfaceElevated,
        border = BorderStroke(
            1.dp,
            when {
                hasUrlError -> yColors.crimson.copy(alpha = 0.55f)
                trimmed.isNotEmpty() -> yColors.emerald.copy(alpha = 0.45f)
                else -> yColors.line
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(yColors.goldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = kind.icon,
                        contentDescription = null,
                        tint = yColors.goldInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kind.fieldTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = yColors.ink
                    )
                    Text(
                        text = kind.hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = yColors.muted
                    )
                }
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(kind.placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                isError = hasUrlError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                trailingIcon = {
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { onValueChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus link ${kind.label}",
                                tint = yColors.muted
                            )
                        }
                    } else {
                        IconButton(onClick = onPasteFromClipboard) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Tempel link ${kind.label}",
                                tint = yColors.goldInk
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("materi_input_${kind.name.lowercase()}")
            )

            if (hasUrlError) {
                Text(
                    text = "Link harus diawali http:// atau https://",
                    style = MaterialTheme.typography.labelSmall,
                    color = yColors.crimson
                )
            } else if (trimmed.isNotEmpty()) {
                Text(
                    text = "Link valid siap disimpan",
                    style = MaterialTheme.typography.labelSmall,
                    color = yColors.emerald
                )
            }
        }
    }
}

private fun readClipboardText(context: Context): String? {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount <= 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}

private data class HtmlSnippet(
    val label: String,
    val open: String,
    val close: String,
    val placeholder: String
)

private val HTML_SNIPPETS = listOf(
    HtmlSnippet("B", "<b>", "</b>", "teks tebal"),
    HtmlSnippet("I", "<i>", "</i>", "teks miring"),
    HtmlSnippet("U", "<u>", "</u>", "teks bergaris bawah"),
    HtmlSnippet("Judul", "<h3>", "</h3>", "Judul bagian"),
    HtmlSnippet("Paragraf", "<p>", "</p>", "isi paragraf"),
    HtmlSnippet("Daftar", "<ul>\n<li>", "</li>\n</ul>", "poin"),
    HtmlSnippet("Nomor", "<ol>\n<li>", "</li>\n</ol>", "langkah"),
    HtmlSnippet("Tautan", "<a href=\"https://\">", "</a>", "teks tautan"),
    HtmlSnippet("Kutipan", "<blockquote>", "</blockquote>", "kutipan / dalil"),
    HtmlSnippet(
        "Tabel",
        "<table>\n<tr><th>Kolom 1</th><th>Kolom 2</th></tr>\n<tr><td>",
        "</td><td>isi</td></tr>\n</table>",
        "isi"
    ),
    HtmlSnippet("Garis", "<hr>", "", "")
)

/** Membungkus teks terpilih dengan tag; jika tidak ada pilihan, menyisipkan contoh teks. */
private fun TextFieldValue.applySnippet(snippet: HtmlSnippet): TextFieldValue {
    val start = selection.min.coerceIn(0, text.length)
    val end = selection.max.coerceIn(0, text.length)
    val chosen = if (start == end) snippet.placeholder else text.substring(start, end)
    val newText = text.substring(0, start) + snippet.open + chosen + snippet.close + text.substring(end)
    val selStart = start + snippet.open.length
    val selEnd = selStart + chosen.length
    return copy(text = newText, selection = TextRange(selStart, selEnd))
}
