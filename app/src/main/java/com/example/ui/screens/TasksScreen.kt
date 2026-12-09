package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ContentCodec
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.domain.model.Course
import com.example.domain.model.Submission
import com.example.domain.model.TaskItem
import com.example.ui.components.BadgeTone
import com.example.ui.components.FormAlertDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.MediaViewerDialog
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TaskMediaAttachmentsBlock
import com.example.ui.components.YahidaActiveSwitch
import com.example.ui.components.YahidaPanel
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.theme.Navy900
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState

@Composable
fun TasksScreen(
    uiState: AppUiState,
    onToggleTaskActive: (taskId: String, active: Boolean) -> Unit,
    onSaveTask: (id: String?, title: String, courseId: String, due: String, desc: String, late: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteTask: (id: String, onDone: () -> Unit) -> Unit,
    onSubmitTask: (taskId: String, text: String, onDone: () -> Unit) -> Unit,
    onGradeSubmission: (submissionId: String, gradeText: String, feedback: String) -> Unit,
    onSyncNow: () -> Unit,
    onToast: (String) -> Unit
) {
    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val tasks = remember(snapshot.courses, snapshot.tasks, me) { LmsHelpers.visibleTasks(snapshot, me) }
    val courseNameById = remember(snapshot.courses) {
        snapshot.courses.associate { it.id to it.name }
    }
    val submissionsByTask = remember(snapshot.submissions, me.isGuru) {
        if (me.isGuru) snapshot.submissions.groupBy { it.taskId } else emptyMap()
    }
    val mySubmissionByTask = remember(snapshot.submissions, me.id, me.isGuru) {
        if (me.isGuru) emptyMap()
        else snapshot.submissions.filter { it.userId == me.id }.associateBy { it.taskId }
    }
    val today = remember { DateUtils.todayIso() }
    val pendingCount = remember(tasks, mySubmissionByTask, me.isGuru) {
        if (me.isGuru) 0 else tasks.count { it.id !in mySubmissionByTask }
    }

    var selectedTask by remember { mutableStateOf<TaskItem?>(null) }
    var editingTask by remember { mutableStateOf<Pair<Boolean, TaskItem?>>(false to null) }
    var mediaViewer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var zoomImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var guruTaskFilter by rememberSaveable { mutableStateOf("Semua") }
    var studentTaskFilter by rememberSaveable { mutableStateOf("Semua") }

    val ungradedTaskCount = remember(tasks, submissionsByTask, me.isGuru) {
        if (!me.isGuru) 0
        else tasks.count { t -> submissionsByTask[t.id].orEmpty().any { it.grade == null } }
    }
    val displayedTasks = remember(tasks, submissionsByTask, mySubmissionByTask, guruTaskFilter, studentTaskFilter, me.isGuru) {
        if (me.isGuru) {
            when (guruTaskFilter) {
                "Perlu dinilai" -> tasks.filter { t ->
                    submissionsByTask[t.id].orEmpty().any { it.grade == null }
                }
                "Sudah dinilai" -> tasks.filter { t ->
                    val subs = submissionsByTask[t.id].orEmpty()
                    subs.isNotEmpty() && subs.all { it.grade != null }
                }
                "Nonaktif" -> tasks.filter { !it.isActive }
                else -> tasks
            }
        } else {
            when (studentTaskFilter) {
                "Belum" -> tasks.filter { it.id !in mySubmissionByTask }
                "Selesai" -> tasks.filter { it.id in mySubmissionByTask }
                else -> tasks
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tasks_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!me.isGuru && (!uiState.isOnline || snapshot.pendingActionCount > 0 || uiState.isSyncing)) {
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
                        text = when {
                            me.isGuru -> "${tasks.size} tugas · $ungradedTaskCount perlu dinilai"
                            pendingCount > 0 -> "${tasks.size} tugas · $pendingCount belum dikumpulkan"
                            else -> "${tasks.size} tugas · Semua sudah dikumpulkan"
                        },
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
                            onClick = {
                                if (snapshot.courses.isEmpty()) {
                                    onToast("Tambah mata pelajaran dulu")
                                } else {
                                    editingTask = true to null
                                }
                            },
                            testTag = "add_task_button"
                        )
                    }
                }
                if (tasks.isNotEmpty()) {
                    val chips = if (me.isGuru) {
                        listOf("Semua", "Perlu dinilai", "Sudah dinilai", "Nonaktif")
                    } else {
                        listOf("Semua", "Belum", "Selesai")
                    }
                    val selectedFilter = if (me.isGuru) guruTaskFilter else studentTaskFilter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chips.forEach { chip ->
                            val label = when {
                                me.isGuru && chip == "Perlu dinilai" && ungradedTaskCount > 0 -> "Perlu dinilai ($ungradedTaskCount)"
                                !me.isGuru && chip == "Belum" && pendingCount > 0 -> "Belum ($pendingCount)"
                                else -> chip
                            }
                            FilterChip(
                                selected = selectedFilter == chip,
                                onClick = {
                                    if (me.isGuru) guruTaskFilter = chip else studentTaskFilter = chip
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Navy900,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("task_filter_$chip")
                            )
                        }
                    }
                }
            }
        }

        if (tasks.isEmpty() && uiState.isSyncing) {
            item(key = "loading") {
                YahidaPanel {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = yColors.gold
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Memuat daftar tugas…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yColors.muted
                        )
                    }
                }
            }
        } else if (displayedTasks.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    title = if (tasks.isNotEmpty()) "Tidak ada tugas di filter ini" else "Belum ada tugas",
                    subtitle = when {
                        tasks.isNotEmpty() -> "Pilih filter Semua untuk melihat seluruh daftar tugas."
                        me.isGuru -> "Klik “Buat” untuk menambahkan tugas pertama."
                        else -> "Belum ada tugas untuk kelasmu."
                    }
                )
            }
        } else {
            items(displayedTasks, key = { it.id }) { task ->
                val hasVideo = remember(task.id, task.desc) { LmsHelpers.containsVideoUrl(task.desc) }
                val videoTag = if (hasVideo) " · Video" else ""
                val courseName = courseNameById[task.courseId] ?: "-"
                if (me.isGuru) {
                    val subs = submissionsByTask[task.id].orEmpty()
                    val ungraded = subs.count { it.grade == null }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedTask = task }
                            .testTag("task_row_${task.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (!task.isActive) yColors.crimson.copy(alpha = 0.45f) else yColors.line
                        ),
                        tonalElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .alpha(if (task.isActive) 1f else 0.78f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(yColors.surfaceElevated)
                                    .border(1.dp, yColors.line, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Assignment,
                                    contentDescription = null,
                                    tint = if (yColors.isDark) yColors.gold else yColors.ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = yColors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusBadge(
                                        text = when {
                                            !task.isActive -> "Nonaktif"
                                            ungraded > 0 -> "$ungraded nilai"
                                            else -> "Aktif"
                                        },
                                        tone = when {
                                            !task.isActive -> BadgeTone.RED
                                            ungraded > 0 -> BadgeTone.GOLD
                                            else -> BadgeTone.GREEN
                                        }
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "$courseName$videoTag · ${DateUtils.formatShortDate(task.due)} · ${subs.size} kumpul",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yColors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            YahidaActiveSwitch(
                                checked = task.isActive,
                                onCheckedChange = { checked -> onToggleTaskActive(task.id, checked) },
                                testTag = "task_active_switch_${task.id}"
                            )
                        }
                    }
                } else {
                    YahidaPanel(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)) {
                        val sub = mySubmissionByTask[task.id]
                        val (badgeText, tone) = when {
                            sub != null && sub.grade != null -> "Nilai ${sub.grade}" to BadgeTone.GREEN
                            sub != null -> "Sudah dikumpulkan" to BadgeTone.NEUTRAL
                            task.due < today -> "Terlambat" to BadgeTone.RED
                            else -> "Perlu dikerjakan" to BadgeTone.GOLD
                        }
                        DashboardRowItem(
                            icon = Icons.AutoMirrored.Rounded.Assignment,
                            title = task.title,
                            subtitle = "$courseName$videoTag · Tenggat ${DateUtils.formatShortDate(task.due)}",
                            trailing = { StatusBadge(text = badgeText, tone = tone) },
                            onClick = { selectedTask = task },
                            testTag = "task_row_${task.id}"
                        )
                    }
                }
            }
        }
    }

    selectedTask?.let { task ->
        val freshTask = snapshot.tasks.firstOrNull { it.id == task.id }
        if (freshTask == null) {
            selectedTask = null
        } else if (me.isGuru) {
            TeacherTaskDetailDialog(
                uiState = uiState,
                task = freshTask,
                isFullscreenOpen = mediaViewer != null || zoomImage != null,
                onOpenFullscreenMedia = { title, url -> mediaViewer = title to url },
                onOpenZoomImage = { title, url -> zoomImage = title to url },
                onDismiss = { selectedTask = null },
                onToggleActive = { active -> onToggleTaskActive(freshTask.id, active) },
                onEdit = {
                    selectedTask = null
                    editingTask = true to freshTask
                },
                onDelete = {
                    onDeleteTask(freshTask.id) { selectedTask = null }
                },
                onGrade = onGradeSubmission
            )
        } else {
            StudentTaskDetailDialog(
                task = freshTask,
                courseName = LmsHelpers.courseName(snapshot, freshTask.courseId),
                submission = LmsHelpers.mySubmission(snapshot, freshTask.id, me.id),
                busy = uiState.actionBusy,
                isFullscreenOpen = mediaViewer != null || zoomImage != null,
                onOpenFullscreenMedia = { title, url -> mediaViewer = title to url },
                onOpenZoomImage = { title, url -> zoomImage = title to url },
                onDismiss = { selectedTask = null },
                onSubmit = { text ->
                    onSubmitTask(freshTask.id, text) { selectedTask = null }
                }
            )
        }
    }

    if (editingTask.first) {
        val editorCourses = remember(snapshot.courses, me) { LmsHelpers.visibleCourses(snapshot, me) }
        TaskEditorDialog(
            courses = editorCourses,
            task = editingTask.second,
            busy = uiState.actionBusy,
            onDismiss = { editingTask = false to null },
            onSave = { title, courseId, due, desc, late ->
                onSaveTask(editingTask.second?.id, title, courseId, due, desc, late) {
                    editingTask = false to null
                }
            }
        )
    }

    mediaViewer?.let { (title, url) ->
        MediaViewerDialog(
            title = title,
            url = url,
            onDismiss = { mediaViewer = null }
        )
    }

    zoomImage?.let { (title, url) ->
        ZoomableImageDialog(
            title = title,
            url = url,
            onDismiss = { zoomImage = null }
        )
    }
}

@Composable
private fun StudentTaskDetailDialog(
    task: TaskItem,
    courseName: String,
    submission: Submission?,
    busy: Boolean,
    isFullscreenOpen: Boolean,
    onOpenFullscreenMedia: (String, String) -> Unit,
    onOpenZoomImage: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val yColors = YahidaTheme.colors
    val today = DateUtils.todayIso()
    val isLocked = submission?.grade != null
    val isPastDueBlocked = task.due < today && !task.late && !isLocked
    var answerText by remember(task.id, submission?.id) { mutableStateOf(submission?.text.orEmpty()) }
    val extractedDesc = remember(task.desc) { LmsHelpers.extractMediaFromText(task.desc) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(task.title)
                Text(
                    text = "$courseName · Tenggat ${DateUtils.formatShortDate(task.due)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (extractedDesc.displayText.isNotBlank()) {
                    Text(extractedDesc.displayText, style = MaterialTheme.typography.bodyMedium)
                }
                TaskMediaAttachmentsBlock(
                    rawText = task.desc,
                    titlePrefix = task.title,
                    isFullscreenOpen = isFullscreenOpen,
                    onOpenFullscreenMedia = onOpenFullscreenMedia,
                    onOpenZoomImage = onOpenZoomImage
                )

                when {
                    isPastDueBlocked -> {
                        Text(
                            text = "Tenggat sudah lewat dan tugas ini tidak menerima pengumpulan terlambat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.crimson
                        )
                        if (submission != null) {
                            val extractedSub = remember(submission.text) {
                                LmsHelpers.extractMediaFromText(submission.text)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = yColors.surfaceElevated,
                                border = BorderStroke(1.dp, yColors.line),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (extractedSub.displayText.isNotBlank()) {
                                        Text(
                                            text = extractedSub.displayText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    TaskMediaAttachmentsBlock(
                                        rawText = submission.text,
                                        titlePrefix = "${task.title} · Jawabanmu",
                                        isFullscreenOpen = isFullscreenOpen,
                                        onOpenFullscreenMedia = onOpenFullscreenMedia,
                                        onOpenZoomImage = onOpenZoomImage
                                    )
                                }
                            }
                        }
                    }
                    isLocked && submission != null -> {
                        val extractedSub = remember(submission.text) {
                            LmsHelpers.extractMediaFromText(submission.text)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = yColors.surfaceElevated,
                            border = BorderStroke(1.dp, yColors.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Nilai: ${submission.grade}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yColors.emerald,
                                    fontWeight = FontWeight.Bold
                                )
                                if (submission.fb.isNotBlank()) {
                                    Text(
                                        text = "Catatan guru: ${submission.fb}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yColors.muted
                                    )
                                }
                                if (extractedSub.displayText.isNotBlank()) {
                                    Text(
                                        text = extractedSub.displayText,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                TaskMediaAttachmentsBlock(
                                    rawText = submission.text,
                                    titlePrefix = "${task.title} · Jawabanmu",
                                    isFullscreenOpen = isFullscreenOpen,
                                    onOpenFullscreenMedia = onOpenFullscreenMedia,
                                    onOpenZoomImage = onOpenZoomImage
                                )
                            }
                        }
                    }
                    else -> {
                        val previewAnswerMedia = remember(answerText) {
                            LmsHelpers.extractMediaFromText(answerText)
                        }
                        OutlinedTextField(
                            value = answerText,
                            onValueChange = { answerText = it },
                            label = { Text("Jawaban kamu") },
                            supportingText = {
                                Text("Bisa tulis jawaban atau tempel link video (YouTube, Vimeo, Drive, .mp4)")
                            },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_task_answer_input")
                        )
                        if (previewAnswerMedia.hasAnyMedia) {
                            Text(
                                text = "Pratinjau media jawaban",
                                style = MaterialTheme.typography.labelMedium,
                                color = yColors.goldInk
                            )
                            TaskMediaAttachmentsBlock(
                                rawText = answerText,
                                titlePrefix = "${task.title} · Jawabanmu",
                                isFullscreenOpen = isFullscreenOpen,
                                onOpenFullscreenMedia = onOpenFullscreenMedia,
                                onOpenZoomImage = onOpenZoomImage
                            )
                        }
                        if (task.due < today) {
                            Text(
                                text = "Tenggat sudah lewat. Pengumpulan akan ditandai terlambat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = yColors.crimson
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isLocked && !isPastDueBlocked) {
                GoldPrimaryButton(
                    text = if (submission != null) "Perbarui jawaban" else "Kumpulkan",
                    enabled = !busy,
                    onClick = { onSubmit(answerText) },
                    testTag = "submit_task_button"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun TeacherTaskDetailDialog(
    uiState: AppUiState,
    task: TaskItem,
    isFullscreenOpen: Boolean,
    onOpenFullscreenMedia: (String, String) -> Unit,
    onOpenZoomImage: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onGrade: (submissionId: String, gradeText: String, feedback: String) -> Unit
) {
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val subs = remember(snapshot.submissions, task.id) {
        snapshot.submissions.filter { it.taskId == task.id }
    }
    val course = remember(snapshot.courses, task.courseId) {
        snapshot.courses.firstOrNull { it.id == task.courseId }
    }
    val missingStudents = remember(snapshot.users, subs, course) {
        if (course != null) {
            val submittedIds = subs.mapTo(HashSet(subs.size)) { it.userId }
            snapshot.users.filter { it.isSiswa && !it.isPending && it.kelas == course.kelas && it.id !in submittedIds }
        } else emptyList()
    }
    val userNameById = remember(snapshot.users) {
        snapshot.users.associate { it.id to it.name }
    }
    val extractedDesc = remember(task.desc) { LmsHelpers.extractMediaFromText(task.desc) }

    var confirmDelete by remember { mutableStateOf(false) }
    var showTaskMedia by remember { mutableStateOf(false) }
    var showMissingStudents by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = task.title,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(
                        text = if (task.isActive) "Aktif" else "Nonaktif",
                        tone = if (task.isActive) BadgeTone.GREEN else BadgeTone.RED
                    )
                }
                Text(
                    text = "${course?.name ?: "-"} · Tenggat ${DateUtils.formatShortDate(task.due)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Status tugas untuk siswa", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (task.isActive) "Tugas tampil & dapat dikumpulkan" else "Tugas disembunyikan dari siswa",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                    YahidaActiveSwitch(
                        checked = task.isActive,
                        onCheckedChange = onToggleActive,
                        testTag = "dialog_task_active_switch_${task.id}"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryOutlineButton(
                        text = "Edit",
                        icon = Icons.Rounded.Edit,
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    )
                    if (!confirmDelete) {
                        SecondaryOutlineButton(
                            text = "Hapus",
                            icon = Icons.Rounded.Delete,
                            isDanger = true,
                            onClick = { confirmDelete = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SecondaryOutlineButton(
                            text = "Konfirmasi",
                            isDanger = true,
                            enabled = !uiState.actionBusy,
                            onClick = onDelete,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (extractedDesc.displayText.isNotBlank()) {
                    Text(extractedDesc.displayText, style = MaterialTheme.typography.bodySmall, color = yColors.ink)
                }

                if (extractedDesc.hasAnyMedia) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = yColors.surfaceElevated,
                        border = BorderStroke(1.dp, yColors.line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showTaskMedia = !showTaskMedia }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showTaskMedia) "Sembunyikan lampiran media" else "Lihat lampiran media tugas",
                                style = MaterialTheme.typography.labelLarge,
                                color = yColors.goldInk
                            )
                            Icon(
                                imageVector = if (showTaskMedia) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showTaskMedia) "Tutup lampiran" else "Buka lampiran",
                                tint = yColors.goldInk
                            )
                        }
                    }
                    if (showTaskMedia) {
                        TaskMediaAttachmentsBlock(
                            rawText = task.desc,
                            titlePrefix = task.title,
                            isFullscreenOpen = isFullscreenOpen,
                            onOpenFullscreenMedia = onOpenFullscreenMedia,
                            onOpenZoomImage = onOpenZoomImage
                        )
                    }
                }

                HorizontalDivider(color = yColors.line)

                Text(
                    text = "Pengumpulan (${subs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = yColors.ink
                )

                if (missingStudents.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = yColors.surfaceElevated,
                        border = BorderStroke(1.dp, yColors.line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showMissingStudents = !showMissingStudents }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Belum mengumpulkan (${missingStudents.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = yColors.muted
                                )
                                Icon(
                                    imageVector = if (showMissingStudents) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Lihat daftar belum mengumpulkan",
                                    tint = yColors.muted
                                )
                            }
                            if (showMissingStudents) {
                                Text(
                                    text = missingStudents.joinToString { it.name },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yColors.muted
                                )
                            }
                        }
                    }
                }

                if (subs.isEmpty()) {
                    Text(
                        text = "Belum ada yang mengumpulkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted
                    )
                } else {
                    subs.forEach { sub ->
                        SubmissionGradeCard(
                            sub = sub,
                            studentName = userNameById[sub.userId] ?: "Siswa",
                            dueIso = task.due,
                            busy = uiState.actionBusy,
                            isFullscreenOpen = isFullscreenOpen,
                            onOpenFullscreenMedia = onOpenFullscreenMedia,
                            onOpenZoomImage = onOpenZoomImage,
                            onGrade = { g, fb -> onGrade(sub.id, g, fb) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun SubmissionGradeCard(
    sub: Submission,
    studentName: String,
    dueIso: String,
    busy: Boolean,
    isFullscreenOpen: Boolean,
    onOpenFullscreenMedia: (String, String) -> Unit,
    onOpenZoomImage: (String, String) -> Unit,
    onGrade: (String, String) -> Unit
) {
    val yColors = YahidaTheme.colors
    var gradeText by remember(sub.id) { mutableStateOf(sub.grade?.toString().orEmpty()) }
    var feedback by remember(sub.id) { mutableStateOf(sub.fb) }
    val isLate = sub.at > DateUtils.endOfDayMillis(dueIso)
    val extractedSub = remember(sub.text) { LmsHelpers.extractMediaFromText(sub.text) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = yColors.surfaceElevated,
        border = BorderStroke(1.dp, yColors.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "$studentName · ${DateUtils.formatTimestamp(sub.at)}" + if (isLate) " · terlambat" else "",
                style = MaterialTheme.typography.titleSmall,
                color = yColors.ink
            )
            if (extractedSub.displayText.isNotBlank()) {
                Text(extractedSub.displayText, style = MaterialTheme.typography.bodySmall)
            }
            TaskMediaAttachmentsBlock(
                rawText = sub.text,
                titlePrefix = studentName,
                isFullscreenOpen = isFullscreenOpen,
                onOpenFullscreenMedia = onOpenFullscreenMedia,
                onOpenZoomImage = onOpenZoomImage
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = gradeText,
                    onValueChange = { gradeText = it },
                    label = { Text("Nilai") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.4f)
                )
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    label = { Text("Catatan") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
            }
            GoldPrimaryButton(
                text = if (sub.grade == null) "Beri nilai" else "Perbarui nilai",
                enabled = !busy,
                onClick = { onGrade(gradeText, feedback) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorDialog(
    courses: List<Course>,
    task: TaskItem?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, courseId: String, due: String, desc: String, late: Boolean) -> Unit
) {
    val yColors = YahidaTheme.colors
    val parsedTask = remember(task?.id, task?.desc) {
        ContentCodec.parseTaskContent(task?.desc)
    }
    var title by remember { mutableStateOf(task?.title.orEmpty()) }
    var courseId by remember { mutableStateOf(task?.courseId ?: courses.firstOrNull()?.id.orEmpty()) }
    var due by remember { mutableStateOf(task?.due ?: DateUtils.todayIso()) }
    var desc by remember { mutableStateOf(parsedTask.cleanDesc) }
    var videoUrl by remember { mutableStateOf(parsedTask.videoLink) }
    var isActive by remember { mutableStateOf(task?.isActive ?: parsedTask.isActive) }
    var allowLate by remember { mutableStateOf(task?.late ?: true) }
    var courseDropdown by remember { mutableStateOf(false) }

    val selectedCourse = courses.firstOrNull { it.id == courseId }

    FormAlertDialog(
        scrollContent = false,
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) "Buat tugas" else "Edit tugas") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul tugas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Aktifkan tugas untuk siswa", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isActive) "Tampil & dapat dikumpulkan siswa" else "Disembunyikan dari siswa",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                    YahidaActiveSwitch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = courseDropdown,
                    onExpandedChange = { courseDropdown = !courseDropdown }
                ) {
                    OutlinedTextField(
                        value = selectedCourse?.let { "${it.name} (${it.kelas})" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Mata pelajaran") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(courseDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = courseDropdown,
                        onDismissRequest = { courseDropdown = false }
                    ) {
                        courses.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.name} (${c.kelas})") },
                                onClick = { courseId = c.id; courseDropdown = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it },
                    label = { Text("Tenggat (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = { videoUrl = it },
                    label = { Text("Link video tugas (opsional)") },
                    placeholder = { Text("https://youtu.be/... atau Drive / .mp4") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_video_url_input")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowLate, onCheckedChange = { allowLate = it })
                    Text("Izinkan pengumpulan terlambat", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Petunjuk tugas") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Simpan",
                enabled = !busy,
                onClick = {
                    val encodedDesc = ContentCodec.encodeTaskDesc(desc, videoUrl, isActive = isActive)
                    onSave(title, courseId, due, encodedDesc, allowLate)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
