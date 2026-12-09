package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.BulkStudentImportSummary
import com.example.domain.ContentCodec
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.domain.model.CsvStudentRow
import com.example.domain.model.ThemeMode
import com.example.domain.model.User
import com.example.ui.components.BadgeTone
import com.example.ui.components.FormAlertDialog
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.YahidaPanel
import com.example.ui.components.shareCsvText
import com.example.ui.theme.Navy900
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RekapScreen(
    uiState: AppUiState,
    onKelasFilterChange: (String) -> Unit,
    onCourseFilterChange: (String) -> Unit
) {
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val context = LocalContext.current

    val rows = remember(snapshot, uiState.rekapKelasFilter, uiState.rekapCourseFilter) {
        LmsHelpers.computeRekapRows(
            snapshot = snapshot,
            kelasFilter = uiState.rekapKelasFilter,
            courseFilter = uiState.rekapCourseFilter
        )
    }
    val availableCourses = remember(snapshot, uiState.rekapKelasFilter) {
        snapshot.courses.filter {
            uiState.rekapKelasFilter == "Semua" || it.kelas == uiState.rekapKelasFilter
        }
    }
    var kelasMenu by remember { mutableStateOf(false) }
    var courseMenu by remember { mutableStateOf(false) }

    val (avgProg, avgOverall) = remember(rows) {
        if (rows.isEmpty()) {
            0 to "-"
        } else {
            var progSum = 0L
            var overallSum = 0L
            var overallCount = 0
            for (r in rows) {
                progSum += r.progPct
                val o = r.overallAvg
                if (o != null) {
                    overallSum += o
                    overallCount++
                }
            }
            val p = kotlin.math.round(progSum.toDouble() / rows.size).toInt()
            val ov = if (overallCount == 0) "-" else kotlin.math.round(overallSum.toDouble() / overallCount).toInt().toString()
            p to ov
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rekap_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "summary") {
            YahidaPanel(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${rows.size}", style = MaterialTheme.typography.titleMedium, color = yColors.ink)
                            Text("Siswa", style = MaterialTheme.typography.labelSmall, color = yColors.muted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$avgProg%", style = MaterialTheme.typography.titleMedium, color = yColors.ink)
                            Text("Progres", style = MaterialTheme.typography.labelSmall, color = yColors.muted)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(avgOverall, style = MaterialTheme.typography.titleMedium, color = yColors.ink)
                            Text("Nilai", style = MaterialTheme.typography.labelSmall, color = yColors.muted)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    GoldPrimaryButton(
                        text = "CSV",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            val csv = LmsHelpers.generateRekapCsv(snapshot, uiState.rekapKelasFilter, uiState.rekapCourseFilter)
                            shareCsvText(context, "Rekap Nilai YAHIDA", csv)
                        },
                        testTag = "rekap_csv_button"
                    )
                }
            }
        }

        item(key = "filters") {
            YahidaPanel(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = kelasMenu,
                        onExpandedChange = { kelasMenu = !kelasMenu },
                        modifier = Modifier.weight(0.4f)
                    ) {
                        OutlinedTextField(
                            value = uiState.rekapKelasFilter,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Kelas") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(kelasMenu) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = kelasMenu, onDismissRequest = { kelasMenu = false }) {
                            listOf("Semua", "VII", "VIII", "IX").forEach { k ->
                                DropdownMenuItem(text = { Text(k) }, onClick = {
                                    onKelasFilterChange(k)
                                    kelasMenu = false
                                })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = courseMenu,
                        onExpandedChange = { courseMenu = !courseMenu },
                        modifier = Modifier.weight(0.6f)
                    ) {
                        val label = availableCourses.firstOrNull { it.id == uiState.rekapCourseFilter }?.let {
                            "${it.name} (${it.kelas})"
                        } ?: "Semua"
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Mapel") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(courseMenu) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = courseMenu, onDismissRequest = { courseMenu = false }) {
                            DropdownMenuItem(text = { Text("Semua") }, onClick = {
                                onCourseFilterChange("Semua")
                                courseMenu = false
                            })
                            availableCourses.forEach { c ->
                                DropdownMenuItem(text = { Text("${c.name} (${c.kelas})") }, onClick = {
                                    onCourseFilterChange(c.id)
                                    courseMenu = false
                                })
                            }
                        }
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            item(key = "empty_rekap") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Groups,
                    title = "Tidak ada data",
                    subtitle = "Tidak ada siswa pada filter ini."
                )
            }
        } else {
            items(rows, key = { it.user.id }) { r ->
                YahidaPanel(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${r.user.name} (${r.user.kelas})",
                                style = MaterialTheme.typography.titleSmall,
                                color = yColors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(
                                text = "Rata-rata ${r.overallAvg?.toString() ?: "-"}",
                                tone = if (r.overallAvg != null) BadgeTone.GREEN else BadgeTone.NEUTRAL
                            )
                        }
                        Text(
                            text = "Progres ${r.progPct}% · Tugas ${r.taskDone}/${r.taskTotal} (nilai ${r.avgTask ?: "-"}) · Ujian ${r.examDone}/${r.examTotal} (nilai ${r.avgExam ?: "-"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    uiState: AppUiState,
    onApprove: (String) -> Unit,
    onAddStudent: (name: String, nis: String, kelas: String, pass: String, onDone: () -> Unit) -> Unit,
    onEditStudent: (id: String, oldStatus: String, name: String, nis: String, kelas: String, status: String, onDone: () -> Unit) -> Unit,
    onBulkImportStudents: (rows: List<CsvStudentRow>, onComplete: (BulkStudentImportSummary) -> Unit) -> Unit,
    onResetPassword: (String) -> Unit,
    onDeleteStudent: (String) -> Unit
) {
    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val students = remember(snapshot) {
        snapshot.users.filter { it.isSiswa }.sortedBy { it.name }
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<User?>(null) }
    var deletingStudent by remember { mutableStateOf<User?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filterChip by remember { mutableStateOf("Semua") }

    val filteredStudents = remember(students, searchQuery, filterChip) {
        val q = searchQuery.trim()
        students.filter { s ->
            val matchQuery = q.isEmpty() ||
                s.name.contains(q, ignoreCase = true) ||
                s.nis.contains(q, ignoreCase = true)
            val matchChip = when (filterChip) {
                "Menunggu" -> s.isPending
                "VII", "VIII", "IX" -> s.kelas == filterChip
                else -> true
            }
            matchQuery && matchChip
        }
    }

    val pendingCount = remember(students) { students.count { it.isPending } }
    val activeMateriByKelas = remember(snapshot.courses, me.isSuperAdmin) {
        if (me.isSuperAdmin) {
            emptyMap()
        } else {
            snapshot.courses
                .filter { it.isActive }
                .groupBy { it.kelas }
                .mapValues { (_, clsCourses) ->
                    clsCourses.map { c ->
                        c.id to c.materi.filter { it.isActive }.map { it.id }.toHashSet()
                    }
                }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("students_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${students.size} siswa · $pendingCount menunggu persetujuan",
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    GoldPrimaryButton(
                        text = "Tambah",
                        icon = Icons.Rounded.Add,
                        onClick = { showAddDialog = true },
                        testTag = "add_student_button"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari nama atau NIS") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Cari siswa",
                                tint = yColors.muted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_search_input")
                    )
                    SecondaryOutlineButton(
                        text = "CSV",
                        icon = Icons.Rounded.UploadFile,
                        onClick = { showCsvDialog = true },
                        testTag = "bulk_csv_button"
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Semua", "Menunggu", "VII", "VIII", "IX").forEach { chip ->
                        val chipLabel = if (chip == "Menunggu" && pendingCount > 0) {
                            "Menunggu ($pendingCount)"
                        } else chip
                        FilterChip(
                            selected = filterChip == chip,
                            onClick = { filterChip = chip },
                            label = { Text(chipLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Navy900,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("student_filter_$chip")
                        )
                    }
                }
            }
        }

        if (filteredStudents.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Groups,
                    title = if (students.isEmpty()) "Belum ada siswa" else "Siswa tidak ditemukan",
                    subtitle = if (students.isEmpty()) {
                        "Klik Tambah atau CSV untuk mendaftarkan siswa secara cepat."
                    } else {
                        "Ubah kata kunci pencarian atau filter kelas."
                    }
                )
            }
        } else {
            items(filteredStudents, key = { it.id }) { s ->
                val prog = remember(snapshot.progressByUser, activeMateriByKelas, s.id, s.kelas, me.isSuperAdmin) {
                    if (me.isSuperAdmin) {
                        0
                    } else {
                        val courseMateriPairs = activeMateriByKelas[s.kelas].orEmpty()
                        var totalM = 0
                        var doneM = 0
                        val userProg = snapshot.progressByUser[s.id].orEmpty()
                        for ((cid, activeIds) in courseMateriPairs) {
                            val size = activeIds.size
                            if (size > 0) {
                                totalM += size
                                val doneList = userProg[cid].orEmpty()
                                var cDone = 0
                                for (mId in doneList) {
                                    if (mId in activeIds) cDone++
                                }
                                doneM += cDone.coerceAtMost(size)
                            }
                        }
                        if (totalM == 0) 0 else kotlin.math.round(doneM * 100f / totalM)
                    }
                }

                YahidaPanel(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yColors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "NIS ${s.nis} · Kelas ${s.kelas}" + if (me.isSuperAdmin) "" else " · Progres $prog%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yColors.muted
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(
                                text = if (s.isPending) "Menunggu" else "Aktif",
                                tone = if (s.isPending) BadgeTone.RED else BadgeTone.GREEN
                            )
                        }
                        if (s.isPending) {
                            GoldPrimaryButton(
                                text = "Setujui Akun",
                                enabled = !uiState.actionBusy,
                                onClick = { onApprove(s.id) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "approve_student_row_${s.id}"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SecondaryOutlineButton(
                                text = "Edit",
                                icon = Icons.Rounded.Edit,
                                enabled = !uiState.actionBusy,
                                onClick = { editingStudent = s },
                                modifier = Modifier.weight(1f),
                                testTag = "edit_student_${s.id}"
                            )
                            SecondaryOutlineButton(
                                text = "Reset",
                                icon = Icons.Rounded.LockReset,
                                enabled = !uiState.actionBusy,
                                onClick = { onResetPassword(s.id) },
                                modifier = Modifier.weight(1f),
                                testTag = "reset_student_${s.id}"
                            )
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = yColors.surfaceElevated,
                                border = BorderStroke(1.dp, yColors.crimson.copy(alpha = 0.35f)),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = { deletingStudent = s },
                                    enabled = !uiState.actionBusy,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("delete_student_${s.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Hapus ${s.name}",
                                        tint = yColors.crimson
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var nis by remember { mutableStateOf("") }
        var kelas by remember { mutableStateOf("VIII") }
        var pass by remember { mutableStateOf("siswa123") }
        var kelasMenu by remember { mutableStateOf(false) }

        FormAlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah siswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama lengkap") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nis,
                        onValueChange = { nis = it },
                        label = { Text("NIS") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(
                        expanded = kelasMenu,
                        onExpandedChange = { kelasMenu = !kelasMenu }
                    ) {
                        OutlinedTextField(
                            value = kelas,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Kelas") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(kelasMenu) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = kelasMenu, onDismissRequest = { kelasMenu = false }) {
                            listOf("VII", "VIII", "IX").forEach { k ->
                                DropdownMenuItem(text = { Text(k) }, onClick = { kelas = k; kelasMenu = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Kata sandi awal (min. 6)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Simpan",
                    enabled = !uiState.actionBusy,
                    onClick = { onAddStudent(name, nis, kelas, pass) { showAddDialog = false } }
                )
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }

    editingStudent?.let { target ->
        EditStudentDialog(
            student = target,
            busy = uiState.actionBusy,
            onDismiss = { editingStudent = null },
            onSave = { name, nis, kelas, status ->
                onEditStudent(target.id, target.status, name, nis, kelas, status) {
                    editingStudent = null
                }
            }
        )
    }

    deletingStudent?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingStudent = null },
            title = { Text("Hapus akun siswa?") },
            text = {
                Text("Akun ${target.name} (NIS ${target.nis}) beserta data progresnya akan dihapus permanen.")
            },
            confirmButton = {
                SecondaryOutlineButton(
                    text = "Ya, Hapus",
                    isDanger = true,
                    enabled = !uiState.actionBusy,
                    onClick = {
                        val id = target.id
                        deletingStudent = null
                        onDeleteStudent(id)
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { deletingStudent = null }) { Text("Batal") }
            }
        )
    }

    if (showCsvDialog) {
        BulkCsvImportDialog(
            existingStudents = students,
            busy = uiState.actionBusy,
            progress = uiState.bulkImportProgress,
            onDismiss = { if (!uiState.actionBusy) showCsvDialog = false },
            onStartImport = onBulkImportStudents
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditStudentDialog(
    student: User,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, nis: String, kelas: String, status: String) -> Unit
) {
    var name by remember(student.id) { mutableStateOf(student.name) }
    var nis by remember(student.id) { mutableStateOf(student.nis) }
    var kelas by remember(student.id) { mutableStateOf(student.kelas.ifBlank { "VIII" }) }
    var status by remember(student.id) { mutableStateOf(student.status.ifBlank { "active" }) }
    var kelasMenu by remember { mutableStateOf(false) }
    var statusMenu by remember { mutableStateOf(false) }

    FormAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit data siswa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama lengkap") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_student_name")
                )
                OutlinedTextField(
                    value = nis,
                    onValueChange = { nis = it },
                    label = { Text("NIS") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_student_nis")
                )
                ExposedDropdownMenuBox(
                    expanded = kelasMenu,
                    onExpandedChange = { kelasMenu = !kelasMenu }
                ) {
                    OutlinedTextField(
                        value = kelas,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kelas") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(kelasMenu) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = kelasMenu, onDismissRequest = { kelasMenu = false }) {
                        listOf("VII", "VIII", "IX").forEach { k ->
                            DropdownMenuItem(text = { Text(k) }, onClick = { kelas = k; kelasMenu = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = statusMenu,
                    onExpandedChange = { statusMenu = !statusMenu }
                ) {
                    OutlinedTextField(
                        value = if (status == "active") "Aktif" else "Menunggu persetujuan",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status akun") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(statusMenu) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Aktif") },
                            onClick = { status = "active"; statusMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Menunggu persetujuan") },
                            onClick = { status = "pending"; statusMenu = false }
                        )
                    }
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Simpan",
                enabled = !busy,
                onClick = { onSave(name, nis, kelas, status) },
                testTag = "save_edit_student_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun BulkCsvImportDialog(
    existingStudents: List<User>,
    busy: Boolean,
    progress: Pair<Int, Int>?,
    onDismiss: () -> Unit,
    onStartImport: (rows: List<CsvStudentRow>, onComplete: (BulkStudentImportSummary) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val yColors = YahidaTheme.colors
    var csvText by remember { mutableStateOf("") }
    var fileError by remember { mutableStateOf<String?>(null) }
    var importResult by remember { mutableStateOf<BulkStudentImportSummary?>(null) }

    val existingNis = remember(existingStudents) {
        existingStudents.map { it.nis.trim() }.toSet()
    }
    val parsedRows = remember(csvText, existingNis) {
        ContentCodec.parseStudentsCsv(csvText, existingNis)
    }
    val validCount = parsedRows.count { it.isValid }
    val invalidCount = parsedRows.size - validCount

    val csvPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (text.isNullOrBlank()) {
                    fileError = "File CSV kosong atau tidak terbaca"
                } else {
                    fileError = null
                    importResult = null
                    csvText = text
                }
            }.onFailure { err ->
                fileError = err.message ?: "Gagal membaca file CSV"
            }
        }
    }

    FormAlertDialog(
        scrollContent = false,
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Upload massal siswa (CSV)")
                Text(
                    text = "Format kolom: Nama,NIS,Kelas,Kata Sandi",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldPrimaryButton(
                        text = "Pilih .CSV",
                        icon = Icons.Rounded.UploadFile,
                        enabled = !busy,
                        onClick = {
                            csvPicker.launch(
                                arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
                            )
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "pick_csv_file_button"
                    )
                    SecondaryOutlineButton(
                        text = "Contoh",
                        enabled = !busy,
                        onClick = {
                            fileError = null
                            importResult = null
                            csvText = ContentCodec.sampleStudentCsvTemplate()
                        },
                        testTag = "load_sample_csv_button"
                    )
                    SecondaryOutlineButton(
                        text = "Templat",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            shareCsvText(
                                context,
                                "Templat Impor Siswa YAHIDA",
                                ContentCodec.sampleStudentCsvTemplate()
                            )
                        }
                    )
                }

                fileError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = yColors.crimson)
                }

                OutlinedTextField(
                    value = csvText,
                    onValueChange = {
                        csvText = it
                        importResult = null
                    },
                    enabled = !busy,
                    label = { Text("Isi CSV (bisa tempel teks langsung)") },
                    placeholder = { Text("Nama,NIS,Kelas,Kata Sandi\nAhmad Fauzi,2026101,VIII,siswa123") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("csv_text_input")
                )

                if (progress != null) {
                    val (done, total) = progress
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { if (total <= 0) 0f else done.toFloat() / total.toFloat() },
                            color = yColors.gold,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Mengunggah data siswa… ($done / $total)",
                            style = MaterialTheme.typography.labelMedium,
                            color = yColors.goldInk
                        )
                    }
                }

                if (parsedRows.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(text = "$validCount siap impor", tone = BadgeTone.GREEN)
                        if (invalidCount > 0) {
                            StatusBadge(text = "$invalidCount bermasalah", tone = BadgeTone.RED)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = yColors.surfaceElevated,
                        border = BorderStroke(1.dp, yColors.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            parsedRows.take(30).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (row.isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (row.isValid) yColors.emerald else yColors.crimson,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${row.name.ifBlank { "-" }} · NIS ${row.nis.ifBlank { "-" }} · Kls ${row.kelas}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = yColors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (row.error != null) {
                                            Text(
                                                text = "Baris ${row.rowNumber}: ${row.error}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = yColors.crimson
                                            )
                                        }
                                    }
                                }
                            }
                            if (parsedRows.size > 30) {
                                Text(
                                    text = "+ ${parsedRows.size - 30} baris lainnya",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = yColors.muted
                                )
                            }
                        }
                    }
                }

                importResult?.let { sum ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sum.failed.isEmpty()) yColors.emeraldSoft else yColors.goldSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Hasil impor: ${sum.succeeded} berhasil, ${sum.failed.size} gagal",
                                style = MaterialTheme.typography.titleSmall,
                                color = yColors.ink
                            )
                            sum.failed.take(5).forEach { (r, msg) ->
                                Text(
                                    text = "${r.name} (${r.nis}): $msg",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yColors.crimson
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Impor ($validCount)",
                enabled = !busy && validCount > 0,
                onClick = {
                    onStartImport(parsedRows) { sum ->
                        importResult = sum
                    }
                },
                testTag = "submit_csv_import_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Tutup") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeachersScreen(
    uiState: AppUiState,
    onAddTeacher: (name: String, username: String, pass: String, onDone: () -> Unit) -> Unit,
    onResetTeacherPass: (id: String, pass: String, onDone: () -> Unit) -> Unit,
    onToggleTeacherActive: (id: String, active: Boolean) -> Unit,
    onTransferCourse: (courseId: String, toTeacherId: String) -> Unit
) {
    val me = uiState.currentUser ?: return
    val yColors = YahidaTheme.colors
    var showAddTeacher by remember { mutableStateOf(false) }
    var resetPassTeacherId by remember { mutableStateOf<String?>(null) }
    var teacherTab by rememberSaveable { mutableIntStateOf(0) }

    val activeTeachers = remember(uiState.adminTeachers) {
        uiState.adminTeachers.filter { it.status == "active" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("teachers_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.adminTeachers.size} guru · ${uiState.adminCourses.size} mapel",
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    GoldPrimaryButton(
                        text = "Tambah",
                        icon = Icons.Rounded.Add,
                        onClick = { showAddTeacher = true },
                        testTag = "add_teacher_button"
                    )
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "Daftar Guru (${uiState.adminTeachers.size})",
                        "Semua Mapel (${uiState.adminCourses.size})"
                    ).forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = teacherTab == idx,
                            onClick = { teacherTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                            modifier = Modifier.testTag("admin_teacher_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (uiState.adminLoading) {
            item(key = "loading") {
                YahidaPanel(contentPadding = PaddingValues(16.dp)) {
                    Text("Memuat data guru & mapel…", color = yColors.muted)
                }
            }
        } else if (teacherTab == 0) {
            if (uiState.adminTeachers.isEmpty()) {
                item(key = "empty_teachers") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Groups,
                        title = "Belum ada data guru",
                        subtitle = "Klik Tambah untuk mendaftarkan akun guru baru."
                    )
                }
            } else {
                items(uiState.adminTeachers, key = { it.teacherId }) { t ->
                    YahidaPanel(contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t.name + if (t.isAdmin) " (admin)" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = yColors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${t.username} · ${t.courseCount} mapel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yColors.muted
                                    )
                                }
                                if (t.status != "active") {
                                    Spacer(Modifier.width(8.dp))
                                    StatusBadge("Nonaktif", BadgeTone.RED)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryOutlineButton(
                                    text = "Reset sandi",
                                    onClick = { resetPassTeacherId = t.teacherId },
                                    modifier = Modifier.weight(1f)
                                )
                                if (t.teacherId != me.id) {
                                    SecondaryOutlineButton(
                                        text = if (t.status == "active") "Nonaktifkan" else "Aktifkan",
                                        isDanger = t.status == "active",
                                        enabled = !uiState.actionBusy,
                                        onClick = { onToggleTeacherActive(t.teacherId, t.status != "active") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (uiState.adminCourses.isEmpty()) {
                item(key = "empty_courses") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Groups,
                        title = "Belum ada mapel",
                        subtitle = "Mata pelajaran yang dibuat guru akan muncul di sini."
                    )
                }
            } else {
                items(uiState.adminCourses, key = { it.courseId }) { c ->
                    var menuOpen by remember { mutableStateOf(false) }
                    YahidaPanel(contentPadding = PaddingValues(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${c.name} (Kelas ${c.kelas})",
                                style = MaterialTheme.typography.titleSmall,
                                color = yColors.ink
                            )
                            ExposedDropdownMenuBox(
                                expanded = menuOpen,
                                onExpandedChange = { menuOpen = !menuOpen }
                            ) {
                                OutlinedTextField(
                                    value = c.ownerName ?: "-",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Guru pengampu") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuOpen) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    activeTeachers.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text(t.name) },
                                            onClick = {
                                                menuOpen = false
                                                if (t.teacherId != c.ownerId) {
                                                    onTransferCourse(c.courseId, t.teacherId)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTeacher) {
        var name by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        FormAlertDialog(
            onDismissRequest = { showAddTeacher = false },
            title = { Text("Tambah guru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Nama pengguna") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Kata sandi awal (min. 8)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Guru diminta mengganti kata sandi saat login pertama.", style = MaterialTheme.typography.bodySmall, color = yColors.muted)
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Simpan",
                    enabled = !uiState.actionBusy,
                    onClick = { onAddTeacher(name, username, pass) { showAddTeacher = false } }
                )
            },
            dismissButton = { TextButton(onClick = { showAddTeacher = false }) { Text("Batal") } }
        )
    }

    resetPassTeacherId?.let { tid ->
        var newPass by remember { mutableStateOf("") }
        FormAlertDialog(
            onDismissRequest = { resetPassTeacherId = null },
            title = { Text("Reset kata sandi guru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("Kata sandi baru (min. 8)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Guru wajib menggantinya saat login berikutnya.", style = MaterialTheme.typography.bodySmall, color = yColors.muted)
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Simpan",
                    enabled = !uiState.actionBusy,
                    onClick = { onResetTeacherPass(tid, newPass) { resetPassTeacherId = null } }
                )
            },
            dismissButton = { TextButton(onClick = { resetPassTeacherId = null }) { Text("Batal") } }
        )
    }
}

@Composable
fun ProfileScreen(
    uiState: AppUiState,
    onUpdateName: (String) -> Unit,
    onChangePassword: (oldPass: String, newPass: String, onDone: () -> Unit) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit
) {
    val me = uiState.currentUser ?: return
    val yColors = YahidaTheme.colors
    var name by remember(me.name) { mutableStateOf(me.name) }
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "personal_data") {
            YahidaPanel(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data diri", style = MaterialTheme.typography.titleLarge, color = yColors.ink)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = me.nis,
                            onValueChange = {},
                            enabled = false,
                            label = { Text(if (me.isGuru) "Nama pengguna" else "NIS") },
                            modifier = Modifier.weight(1f)
                        )
                        if (me.isSiswa) {
                            OutlinedTextField(
                                value = me.kelas,
                                onValueChange = {},
                                enabled = false,
                                label = { Text("Kelas") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    GoldPrimaryButton(
                        text = "Simpan perubahan",
                        enabled = !uiState.actionBusy,
                        onClick = { onUpdateName(name) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "save_profile_name_button"
                    )
                }
            }
        }

        item(key = "theme_and_sync") {
            YahidaPanel(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tampilan & Sinkronisasi", style = MaterialTheme.typography.titleLarge, color = yColors.ink)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = uiState.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size),
                                icon = {
                                    val icon = when (mode) {
                                        ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                                    }
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }
                    Text(
                        text = if (uiState.lastSyncAt > 0L) {
                            "Cache Room aktif · Terakhir sinkron: ${DateUtils.formatTimestamp(uiState.lastSyncAt)}"
                        } else {
                            "Cache Room aktif untuk akses offline"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted
                    )
                    SecondaryOutlineButton(
                        text = if (uiState.isSyncing) "Menyinkronkan…" else "Sinkronkan sekarang",
                        icon = Icons.Rounded.Sync,
                        enabled = uiState.isOnline && !uiState.isSyncing,
                        onClick = onSyncNow,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "profile_sync_button"
                    )
                }
            }
        }

        item(key = "password") {
            YahidaPanel(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ubah kata sandi", style = MaterialTheme.typography.titleLarge, color = yColors.ink)
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        label = { Text("Kata sandi lama") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("Kata sandi baru (min. 6)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GoldPrimaryButton(
                        text = "Ubah kata sandi",
                        enabled = !uiState.actionBusy && oldPass.isNotBlank() && newPass.length >= 6,
                        onClick = {
                            onChangePassword(oldPass, newPass) {
                                oldPass = ""
                                newPass = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "change_password_button"
                    )
                    HorizontalDivider(color = yColors.line)
                    SecondaryOutlineButton(
                        text = "Keluar dari akun",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        isDanger = true,
                        onClick = onLogout,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "logout_button"
                    )
                }
            }
        }
    }
}

private val HELP_FAQS = listOf(
    "Bagaimana cara masuk?" to "Gunakan NIS dan kata sandi dari sekolah. Jika belum punya akun, pilih tab “Daftar siswa”.",
    "Bagaimana menandai materi selesai?" to "Buka Modul, pilih mata pelajaran, baca materi, lalu tekan “Tandai selesai”. Progres terhitung otomatis dan tetap tersimpan saat offline.",
    "Bagaimana mengumpulkan tugas?" to "Buka Tugas & Evaluasi, pilih tugas, tulis jawaban, lalu tekan Kumpulkan. Jawaban bisa diperbarui sebelum dinilai guru.",
    "Bagaimana aturan ujian?" to "Ujian dibuka sesuai tanggal dan hanya bisa dikerjakan satu kali. Waktu berjalan terus setelah dimulai, dan jawaban terkirim otomatis saat waktu habis.",
    "Lupa kata sandi?" to "Minta guru mereset kata sandimu lewat menu Data Siswa. Setelah masuk, ubah kata sandi di menu Profil.",
    "Apakah datanya aman di perangkat lain?" to "Data tersimpan aman di server Supabase dan di-cache secara lokal di Room agar tetap bisa dibaca saat offline."
)

@Composable
fun HelpScreen() {
    val yColors = YahidaTheme.colors

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("help_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            Text(
                text = "Jawaban untuk pertanyaan yang sering diajukan.",
                style = MaterialTheme.typography.bodySmall,
                color = yColors.muted
            )
        }
        item(key = "faq_panel") {
            YahidaPanel(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                Column {
                    HELP_FAQS.forEachIndexed { idx, (q, a) ->
                        if (idx > 0) HorizontalDivider(color = yColors.line)
                        var expanded by rememberSaveable { mutableStateOf(idx == 0) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded }
                                .padding(vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                        contentDescription = null,
                                        tint = yColors.goldInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(q, style = MaterialTheme.typography.titleSmall, color = yColors.ink)
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = yColors.muted
                                )
                            }
                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Text(
                                    text = a,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = yColors.muted,
                                    modifier = Modifier.padding(top = 8.dp, start = 28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
