package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.ui.components.BadgeTone
import com.example.ui.components.FormAlertDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.YahidaPanel
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState

@Composable
fun DiscussionScreen(
    uiState: AppUiState,
    onOpenThread: (String) -> Unit,
    onCloseThread: () -> Unit,
    onCreateThread: (title: String, body: String, onDone: () -> Unit) -> Unit,
    onReplyThread: (threadId: String, text: String, onDone: () -> Unit) -> Unit,
    onDeleteThread: (threadId: String) -> Unit,
    onSyncNow: () -> Unit
) {
    val selectedId = uiState.selectedThreadId
    if (selectedId != null) {
        BackHandler { onCloseThread() }
        ThreadDetailScreen(
            uiState = uiState,
            threadId = selectedId,
            onBack = onCloseThread,
            onReply = onReplyThread,
            onDelete = onDeleteThread
        )
        return
    }

    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    // DAO already orders threads by at DESC
    val threads = snapshot.threads
    val userNameById = remember(snapshot.users) {
        snapshot.users.associate { it.id to it.name }
    }
    var showNewDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("discussion_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!uiState.isOnline || snapshot.pendingActionCount > 0 || uiState.isSyncing) {
                    OfflineStatusBanner(
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = snapshot.pendingActionCount,
                        onRetrySync = onSyncNow
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${threads.size} topik tanya jawab",
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    GoldPrimaryButton(
                        text = "Topik baru",
                        icon = Icons.Rounded.Add,
                        onClick = { showNewDialog = true },
                        testTag = "new_thread_button"
                    )
                }
            }
        }

        if (threads.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    title = "Belum ada topik",
                    subtitle = "Mulai diskusi pertama seputar materi pelajaran."
                )
            }
        } else {
            items(threads, key = { it.id }) { t ->
                YahidaPanel(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
                    DashboardRowItem(
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        title = t.title,
                        subtitle = "${userNameById[t.by] ?: "Pengguna"} · ${DateUtils.formatTimestamp(t.at)}",
                        trailing = { StatusBadge("${t.replies.size} balasan", BadgeTone.NEUTRAL) },
                        onClick = { onOpenThread(t.id) },
                        testTag = "thread_row_${t.id}"
                    )
                }
            }
        }
    }

    if (showNewDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        FormAlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("Topik baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Isi pertanyaan atau pembahasan") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Terbitkan",
                    enabled = !uiState.actionBusy,
                    onClick = { onCreateThread(title, body) { showNewDialog = false } }
                )
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ThreadDetailScreen(
    uiState: AppUiState,
    threadId: String,
    onBack: () -> Unit,
    onReply: (threadId: String, text: String, onDone: () -> Unit) -> Unit,
    onDelete: (threadId: String) -> Unit
) {
    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val thread = remember(snapshot.threads, threadId) {
        snapshot.threads.firstOrNull { it.id == threadId }
    }
    val userNameById = remember(snapshot.users) {
        snapshot.users.associate { it.id to it.name }
    }
    var replyText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    if (thread == null) {
        Column(modifier = Modifier.padding(16.dp)) {
            EmptyStatePanel(
                icon = Icons.AutoMirrored.Rounded.Chat,
                title = "Topik tidak ditemukan",
                subtitle = "Topik mungkin sudah dihapus.",
                action = { GoldPrimaryButton(text = "Kembali", onClick = onBack) }
            )
        }
        return
    }

    val canDelete = me.isGuru || thread.by == me.id

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("thread_detail_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryOutlineButton(
                        text = "Semua topik",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onBack,
                        testTag = "thread_back_button"
                    )
                    if (canDelete) {
                        if (!confirmDelete) {
                            SecondaryOutlineButton(
                                text = "Hapus",
                                icon = Icons.Rounded.Delete,
                                isDanger = true,
                                onClick = { confirmDelete = true }
                            )
                        } else {
                            SecondaryOutlineButton(
                                text = "Konfirmasi",
                                isDanger = true,
                                enabled = !uiState.actionBusy,
                                onClick = { onDelete(thread.id) }
                            )
                        }
                    }
                }
                Text(thread.title, style = MaterialTheme.typography.headlineSmall, color = yColors.ink)
                Text(
                    "${userNameById[thread.by] ?: "Pengguna"} · ${DateUtils.formatTimestamp(thread.at)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )
            }
        }

        item(key = "body") {
            YahidaPanel(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(thread.body, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${thread.replies.size} balasan",
                        style = MaterialTheme.typography.titleLarge,
                        color = yColors.ink
                    )
                    thread.replies.forEach { r ->
                        HorizontalDivider(color = yColors.line)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${userNameById[r.by] ?: "Pengguna"} · ${DateUtils.formatTimestamp(r.at)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = yColors.ink
                            )
                            Text(r.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    HorizontalDivider(color = yColors.line)
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        label = { Text("Tulis balasan") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("thread_reply_input")
                    )
                    GoldPrimaryButton(
                        text = "Kirim balasan",
                        enabled = !uiState.actionBusy && replyText.isNotBlank(),
                        onClick = { onReply(thread.id, replyText) { replyText = "" } },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "thread_reply_button"
                    )
                }
            }
        }
    }
}

@Composable
fun AnnouncementsScreen(
    uiState: AppUiState,
    onCreateAnnouncement: (title: String, body: String, onDone: () -> Unit) -> Unit,
    onDeleteAnnouncement: (id: String) -> Unit,
    onSyncNow: () -> Unit
) {
    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    // DAO already orders announcements by at DESC
    val announcements = snapshot.announcements
    val userNameById = remember(snapshot.users) {
        snapshot.users.associate { it.id to it.name }
    }
    var showNewDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("announcements_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!uiState.isOnline || snapshot.pendingActionCount > 0 || uiState.isSyncing) {
                    OfflineStatusBanner(
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = snapshot.pendingActionCount,
                        onRetrySync = onSyncNow
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${announcements.size} pengumuman akademik sekolah",
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (me.isGuru) {
                        Spacer(Modifier.width(10.dp))
                        GoldPrimaryButton(
                            text = "Buat",
                            icon = Icons.Rounded.Add,
                            onClick = { showNewDialog = true },
                            testTag = "add_announcement_button"
                        )
                    }
                }
            }
        }

        if (announcements.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Campaign,
                    title = "Belum ada pengumuman",
                    subtitle = "Informasi akademik sekolah akan muncul di sini."
                )
            }
        } else {
            items(announcements, key = { it.id }) { ann ->
                YahidaPanel(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ann.title, style = MaterialTheme.typography.titleMedium, color = yColors.ink)
                        Text(
                            "${DateUtils.formatTimestamp(ann.at)} · ${userNameById[ann.by] ?: "Pengguna"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(ann.body, style = MaterialTheme.typography.bodyMedium)
                        if (me.isGuru) {
                            Spacer(Modifier.height(4.dp))
                            SecondaryOutlineButton(
                                text = "Hapus",
                                icon = Icons.Rounded.Delete,
                                isDanger = true,
                                enabled = !uiState.actionBusy,
                                onClick = { onDeleteAnnouncement(ann.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        FormAlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("Buat pengumuman") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Isi pengumuman") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Terbitkan",
                    enabled = !uiState.actionBusy,
                    onClick = { onCreateAnnouncement(title, body) { showNewDialog = false } }
                )
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Batal") }
            }
        )
    }
}
