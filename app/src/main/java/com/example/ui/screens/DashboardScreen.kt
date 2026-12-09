package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.domain.model.AppDestination
import com.example.domain.model.Course
import com.example.domain.model.User
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.YahidaPanel
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold500
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState

@Composable
fun DashboardScreen(
    uiState: AppUiState,
    onNavigate: (AppDestination) -> Unit,
    onOpenCourse: (String) -> Unit,
    onApproveStudent: (String) -> Unit,
    onSyncNow: () -> Unit
) {
    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot

    when {
        me.isSuperAdmin -> {
            val activeTeachers = remember(snapshot) {
                snapshot.users.count { it.isGuru && it.status == "active" }
            }
            val pendingStudents = remember(snapshot) {
                snapshot.users.filter { it.isSiswa && it.isPending }
            }
            val activeStudents = remember(snapshot, pendingStudents) {
                snapshot.users.count { it.isSiswa } - pendingStudents.size
            }
            val latestAnns = remember(snapshot.announcements) {
                snapshot.announcements.take(3)
            }

            val showBanner = !uiState.isOnline || snapshot.pendingActionCount > 0 || uiState.isSyncing
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("dashboard_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBanner) offlineBannerItem(uiState, onSyncNow)
                adminDashboardItems(
                    me = me,
                    uiState = uiState,
                    activeTeachers = activeTeachers,
                    activeStudents = activeStudents,
                    pendingStudents = pendingStudents,
                    latestAnns = latestAnns,
                    onNavigate = onNavigate,
                    onApproveStudent = onApproveStudent
                )
            }
        }

        me.isGuru -> {
            val allUngraded = remember(snapshot) {
                LmsHelpers.ungradedSubmissions(snapshot)
            }
            val ungraded = remember(allUngraded) { allUngraded.take(5) }
            val allUngradedCount = allUngraded.size
            val taskTitleById = remember(snapshot.tasks) {
                snapshot.tasks.associate { it.id to it.title }
            }
            val userNameById = remember(snapshot.users) {
                snapshot.users.associate { it.id to it.name }
            }
            val studentCount = remember(snapshot.users) {
                snapshot.users.count { it.isSiswa }
            }
            val latestAnns = remember(snapshot.announcements) {
                snapshot.announcements.take(3)
            }
            val showBanner = !uiState.isOnline || snapshot.pendingActionCount > 0 || uiState.isSyncing

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("dashboard_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBanner) offlineBannerItem(uiState, onSyncNow)
                teacherDashboardItems(
                    me = me,
                    uiState = uiState,
                    studentCount = studentCount,
                    allUngradedCount = allUngradedCount,
                    ungraded = ungraded,
                    taskTitleById = taskTitleById,
                    userNameById = userNameById,
                    latestAnns = latestAnns,
                    onNavigate = onNavigate
                )
            }
        }

        else -> {
            val visibleCourses = remember(snapshot, me) {
                LmsHelpers.visibleCourses(snapshot, me)
            }
            val progressPctByCourse = remember(snapshot.progressByUser, visibleCourses, me.id) {
                visibleCourses.associate { c ->
                    c.id to LmsHelpers.courseProgressPct(snapshot, me.id, c)
                }
            }
            val overallProg = remember(snapshot.progressByUser, me.id, visibleCourses) {
                val totalMateri = visibleCourses.sumOf { LmsHelpers.activeMateriList(it, false).size }
                if (totalMateri == 0) 0
                else {
                    val doneMateri = visibleCourses.sumOf { c ->
                        val activeM = LmsHelpers.activeMateriList(c, false)
                        val d = LmsHelpers.doneMateriIds(snapshot, me.id, c.id)
                        activeM.count { it.id in d }.coerceAtMost(activeM.size)
                    }
                    Math.round(doneMateri * 100f / totalMateri)
                }
            }
            val pendingTasks = remember(snapshot, me) {
                LmsHelpers.pendingTasks(snapshot, me)
            }
            val pendingExams = remember(snapshot, me) {
                LmsHelpers.pendingExams(snapshot, me)
            }
            val lastCourse = remember(me.lastCourse, visibleCourses, progressPctByCourse) {
                visibleCourses.firstOrNull { it.id == me.lastCourse }
                    ?: visibleCourses.firstOrNull { (progressPctByCourse[it.id] ?: 0) < 100 }
                    ?: visibleCourses.firstOrNull()
            }
            val agendaItems = remember(snapshot.courses, pendingTasks, pendingExams) {
                val courseNames = snapshot.courses.associate { it.id to it.name }
                buildList {
                    pendingTasks.forEach { t ->
                        add(
                            Triple(
                                t.due,
                                t.title,
                                "Tugas · ${courseNames[t.courseId] ?: "Mapel"}"
                            ) to AppDestination.TUGAS
                        )
                    }
                    pendingExams.forEach { e ->
                        add(
                            Triple(
                                e.date,
                                e.title,
                                "Ujian · ${courseNames[e.courseId] ?: "Mapel"}"
                            ) to AppDestination.UJIAN
                        )
                    }
                }.sortedBy { it.first.first }.take(4)
            }
            val continueCourses = remember(visibleCourses, progressPctByCourse) {
                visibleCourses.sortedWith(
                    compareBy<Course> { (progressPctByCourse[it.id] ?: 0) == 100 }
                        .thenByDescending { progressPctByCourse[it.id] ?: 0 }
                ).take(3)
            }

            val showBanner = !uiState.isOnline || snapshot.pendingActionCount > 0 || uiState.isSyncing
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("dashboard_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBanner) offlineBannerItem(uiState, onSyncNow)
                studentDashboardItems(
                    me = me,
                    uiState = uiState,
                    visibleCourses = visibleCourses,
                    progressPctByCourse = progressPctByCourse,
                    overallProg = overallProg,
                    pendingTasksCount = pendingTasks.size,
                    pendingExamsCount = pendingExams.size,
                    lastCourse = lastCourse,
                    continueCourses = continueCourses,
                    agendaItems = agendaItems,
                    onNavigate = onNavigate,
                    onOpenCourse = onOpenCourse
                )
            }
        }
    }
}

private fun LazyListScope.offlineBannerItem(
    uiState: AppUiState,
    onSyncNow: () -> Unit
) {
    item(key = "offline_banner") {
        OfflineStatusBanner(
            isOnline = uiState.isOnline,
            isSyncing = uiState.isSyncing,
            pendingCount = uiState.snapshot.pendingActionCount,
            onRetrySync = onSyncNow
        )
    }
}

private fun LazyListScope.studentDashboardItems(
    me: User,
    uiState: AppUiState,
    visibleCourses: List<Course>,
    progressPctByCourse: Map<String, Int>,
    overallProg: Int,
    pendingTasksCount: Int,
    pendingExamsCount: Int,
    lastCourse: Course?,
    continueCourses: List<Course>,
    agendaItems: List<Pair<Triple<String, String, String>, AppDestination>>,
    onNavigate: (AppDestination) -> Unit,
    onOpenCourse: (String) -> Unit
) {
    val snapshot = uiState.snapshot

    item(key = "student_greeting") {
        val yColors = YahidaTheme.colors
        Column {
            Text(
                text = "Assalamu’alaikum, ${me.name.split(" ").firstOrNull() ?: me.name}",
                style = MaterialTheme.typography.headlineSmall,
                color = yColors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = (if (pendingTasksCount > 0) "$pendingTasksCount tugas menunggu" else "Semua tugas terkumpul") +
                    " · ${DateUtils.formatFullToday()}",
                style = MaterialTheme.typography.bodySmall,
                color = yColors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    item(key = "student_hero") {
        val yColors = YahidaTheme.colors
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(yColors.heroStart, yColors.heroEnd, yColors.heroAccent),
                        start = Offset(0f, 0f),
                        end = Offset(1100f, 800f)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Gold300.copy(alpha = 0.58f), Color.Transparent, Gold500.copy(alpha = 0.28f))
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val cx = size.width * 0.88f
                        val cy = size.height * 0.18f
                        val center = Offset(cx, cy)
                        val auraRadius = 120.dp.toPx()
                        val auraBrush = Brush.radialGradient(
                            colors = listOf(Gold500.copy(alpha = 0.18f), Color.Transparent),
                            center = center,
                            radius = auraRadius
                        )
                        val s = 56.dp.toPx()
                        val topLeft = Offset(cx - s / 2, cy - s / 2)
                        val boxSize = Size(s, s)
                        val stroke = Stroke(width = 1.2.dp.toPx())
                        val squareColor = Gold500.copy(alpha = 0.16f)
                        val ringColor = Gold300.copy(alpha = 0.22f)
                        val ringRadius = 12.dp.toPx()
                        onDrawBehind {
                            drawCircle(brush = auraBrush, radius = auraRadius, center = center)
                            drawRect(color = squareColor, topLeft = topLeft, size = boxSize, style = stroke)
                            rotate(45f, pivot = center) {
                                drawRect(color = squareColor, topLeft = topLeft, size = boxSize, style = stroke)
                            }
                            drawCircle(color = ringColor, radius = ringRadius, center = center, style = stroke)
                        }
                    }
            )

            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MTs Anwarul Hidayah · Kelas ${me.kelas}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Ilmu adalah bekal untuk masa depan.",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                GoldPrimaryButton(
                    text = "Mulai belajar",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = { onNavigate(AppDestination.MODUL) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "hero_start_learning_button"
                )

                if (lastCourse != null) {
                    val lastActive = LmsHelpers.activeMateriList(lastCourse, false)
                    val lastPct = progressPctByCourse[lastCourse.id] ?: 0
                    val lastDone = LmsHelpers.doneMateriIds(snapshot, me.id, lastCourse.id)
                        .count { id -> lastActive.any { it.id == id } }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenCourse(lastCourse.id) }
                            .testTag("hero_resume_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Gold300.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedProgressRing(
                                progressPct = lastPct,
                                size = 48.dp,
                                trackColor = Color.White.copy(alpha = 0.18f),
                                progressColor = Gold400_Fallback(),
                                textColor = Color.White
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!me.lastCourse.isNullOrBlank()) "Terakhir dibuka" else "Mulai dari sini",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold300.copy(alpha = 0.88f)
                                )
                                Text(
                                    text = lastCourse.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Materi $lastDone/${lastActive.size} selesai",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD0DCEB)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    item(key = "student_stats") {
        val yColors = YahidaTheme.colors
        StatsGrid2x2(
            items = listOf(
                StatItemData(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    value = "${visibleCourses.size}",
                    label = "Mata pelajaran",
                    accentBg = yColors.goldSoft,
                    accentFg = yColors.goldInk,
                    onClick = { onNavigate(AppDestination.MODUL) }
                ),
                StatItemData(
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    value = "$pendingTasksCount",
                    label = "Tugas perlu dikerjakan",
                    accentBg = if (pendingTasksCount > 0) yColors.crimsonSoft else yColors.emeraldSoft,
                    accentFg = if (pendingTasksCount > 0) yColors.crimson else yColors.emerald,
                    onClick = { onNavigate(AppDestination.TUGAS) }
                ),
                StatItemData(
                    icon = Icons.Rounded.Computer,
                    value = "$pendingExamsCount",
                    label = "Ujian belum dikerjakan",
                    accentBg = yColors.goldSoft,
                    accentFg = yColors.goldInk,
                    onClick = { onNavigate(AppDestination.UJIAN) }
                ),
                StatItemData(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    value = "$overallProg%",
                    label = "Progres belajar",
                    accentBg = yColors.emeraldSoft,
                    accentFg = yColors.emerald,
                    onClick = { onNavigate(AppDestination.MODUL) }
                )
            )
        )
    }

    item(key = "student_continue") {
        val yColors = YahidaTheme.colors
        YahidaPanel(contentPadding = PaddingValues(14.dp)) {
            Column {
                PanelSectionHeader(
                    title = "Lanjutkan pembelajaran",
                    actionLabel = "Lihat semua",
                    onAction = { onNavigate(AppDestination.MODUL) }
                )
                Spacer(Modifier.height(6.dp))
                if (continueCourses.isEmpty()) {
                    Text(
                        text = "Belum ada mata pelajaran untuk kelasmu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    continueCourses.forEachIndexed { idx, c ->
                        if (idx > 0) HorizontalDivider(color = yColors.line)
                        val cp = progressPctByCourse[c.id] ?: 0
                        val activeSize = LmsHelpers.activeMateriList(c, false).size
                        DashboardRowItem(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = c.name,
                            subtitle = "Kelas ${c.kelas} · $activeSize materi",
                            trailing = {
                                AnimatedProgressRing(progressPct = cp, size = 44.dp)
                            },
                            onClick = { onOpenCourse(c.id) },
                            testTag = "dash_course_${c.id}"
                        )
                    }
                }
            }
        }
    }

    item(key = "student_agenda") {
        val yColors = YahidaTheme.colors
        YahidaPanel(contentPadding = PaddingValues(14.dp)) {
            Column {
                PanelSectionHeader(
                    title = "Agenda sekolah",
                    actionLabel = "Pengumuman",
                    onAction = { onNavigate(AppDestination.PENGUMUMAN) }
                )
                Spacer(Modifier.height(6.dp))
                if (agendaItems.isEmpty()) {
                    Text(
                        text = "Tidak ada agenda mendatang.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    agendaItems.forEachIndexed { idx, (info, dest) ->
                        if (idx > 0) HorizontalDivider(color = yColors.line)
                        val (day, mon) = DateUtils.dayAndMonth(info.first)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onNavigate(dest) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(yColors.goldSoft)
                                    .border(1.dp, yColors.goldInk.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = yColors.goldInk
                                    )
                                    Text(
                                        text = mon,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = yColors.goldInk
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.second,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yColors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = info.third,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yColors.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.teacherDashboardItems(
    me: User,
    uiState: AppUiState,
    studentCount: Int,
    allUngradedCount: Int,
    ungraded: List<com.example.domain.model.Submission>,
    taskTitleById: Map<String, String>,
    userNameById: Map<String, String>,
    latestAnns: List<com.example.domain.model.Announcement>,
    onNavigate: (AppDestination) -> Unit
) {
    val snapshot = uiState.snapshot

    item(key = "teacher_greeting") {
        val yColors = YahidaTheme.colors
        Column {
            Text(
                text = "Assalamu’alaikum, ${me.name}",
                style = MaterialTheme.typography.headlineSmall,
                color = yColors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Ringkasan aktivitas belajar di MTs Anwarul Hidayah.",
                style = MaterialTheme.typography.bodySmall,
                color = yColors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    item(key = "teacher_stats") {
        val yColors = YahidaTheme.colors
        StatsGrid2x2(
            items = listOf(
                StatItemData(
                    icon = Icons.Rounded.Groups,
                    value = "$studentCount",
                    label = "Siswa terdaftar",
                    accentBg = yColors.goldSoft,
                    accentFg = yColors.goldInk,
                    onClick = { onNavigate(AppDestination.SISWA) }
                ),
                StatItemData(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    value = "${snapshot.courses.size}",
                    label = "Mata pelajaran",
                    accentBg = yColors.emeraldSoft,
                    accentFg = yColors.emerald,
                    onClick = { onNavigate(AppDestination.MODUL) }
                ),
                StatItemData(
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    value = "$allUngradedCount",
                    label = "Menunggu dinilai",
                    accentBg = if (allUngradedCount > 0) yColors.crimsonSoft else yColors.emeraldSoft,
                    accentFg = if (allUngradedCount > 0) yColors.crimson else yColors.emerald,
                    onClick = { onNavigate(AppDestination.TUGAS) }
                ),
                StatItemData(
                    icon = Icons.Rounded.Computer,
                    value = "${snapshot.exams.size}",
                    label = "Ujian dibuat",
                    accentBg = yColors.goldSoft,
                    accentFg = yColors.goldInk,
                    onClick = { onNavigate(AppDestination.UJIAN) }
                )
            )
        )
    }

    item(key = "teacher_ungraded") {
        val yColors = YahidaTheme.colors
        YahidaPanel(contentPadding = PaddingValues(14.dp)) {
            Column {
                PanelSectionHeader(
                    title = "Perlu dinilai",
                    actionLabel = "Semua tugas",
                    onAction = { onNavigate(AppDestination.TUGAS) }
                )
                Spacer(Modifier.height(6.dp))
                if (ungraded.isEmpty()) {
                    Text(
                        text = "Tidak ada pengumpulan yang menunggu nilai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    ungraded.forEachIndexed { idx, sub ->
                        if (idx > 0) HorizontalDivider(color = yColors.line)
                        DashboardRowItem(
                            icon = Icons.AutoMirrored.Rounded.Assignment,
                            title = taskTitleById[sub.taskId] ?: "Tugas",
                            subtitle = "${userNameById[sub.userId] ?: "Siswa"} · ${DateUtils.formatTimestamp(sub.at)}",
                            onClick = { onNavigate(AppDestination.TUGAS) },
                            testTag = "dash_ungraded_${sub.id}"
                        )
                    }
                }
            }
        }
    }

    item(key = "teacher_announcements") {
        val yColors = YahidaTheme.colors
        YahidaPanel(contentPadding = PaddingValues(14.dp)) {
            Column {
                PanelSectionHeader(
                    title = "Pengumuman terbaru",
                    actionLabel = "Kelola",
                    onAction = { onNavigate(AppDestination.PENGUMUMAN) }
                )
                Spacer(Modifier.height(6.dp))
                if (latestAnns.isEmpty()) {
                    Text(
                        text = "Belum ada pengumuman.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    latestAnns.forEachIndexed { idx, ann ->
                        if (idx > 0) HorizontalDivider(color = yColors.line)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onNavigate(AppDestination.PENGUMUMAN) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = yColors.ink
                            )
                            Text(
                                text = DateUtils.formatTimestamp(ann.at),
                                style = MaterialTheme.typography.bodySmall,
                                color = yColors.muted
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.adminDashboardItems(
    me: User,
    uiState: AppUiState,
    activeTeachers: Int,
    activeStudents: Int,
    pendingStudents: List<User>,
    latestAnns: List<com.example.domain.model.Announcement>,
    onNavigate: (AppDestination) -> Unit,
    onApproveStudent: (String) -> Unit
) {
    item(key = "admin_greeting") {
        val yColors = YahidaTheme.colors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Assalamu’alaikum, ${me.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = yColors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Panel admin MTs Anwarul Hidayah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            GoldPrimaryButton(
                text = "Kelola guru",
                onClick = { onNavigate(AppDestination.GURU) },
                testTag = "admin_manage_teachers_btn"
            )
        }
    }

    item(key = "admin_stats") {
        val yColors = YahidaTheme.colors
        StatsGrid2x2(
            items = listOf(
                StatItemData(
                    icon = Icons.Rounded.Groups,
                    value = "$activeTeachers",
                    label = "Guru aktif",
                    accentBg = yColors.goldSoft,
                    accentFg = yColors.goldInk,
                    onClick = { onNavigate(AppDestination.GURU) }
                ),
                StatItemData(
                    icon = Icons.Rounded.Groups,
                    value = "$activeStudents",
                    label = "Siswa aktif",
                    accentBg = yColors.emeraldSoft,
                    accentFg = yColors.emerald,
                    onClick = { onNavigate(AppDestination.SISWA) }
                ),
                StatItemData(
                    icon = Icons.Rounded.Campaign,
                    value = "${pendingStudents.size}",
                    label = "Menunggu persetujuan",
                    accentBg = if (pendingStudents.isNotEmpty()) yColors.crimsonSoft else yColors.emeraldSoft,
                    accentFg = if (pendingStudents.isNotEmpty()) yColors.crimson else yColors.emerald,
                    onClick = { onNavigate(AppDestination.SISWA) }
                ),
                StatItemData(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    value = if (uiState.adminLoading) "…" else "${uiState.adminCourses.size}",
                    label = "Mata pelajaran",
                    accentBg = yColors.goldSoft,
                    accentFg = yColors.goldInk,
                    onClick = { onNavigate(AppDestination.GURU) }
                )
            )
        )
    }

    item(key = "admin_pending") {
        val yColors = YahidaTheme.colors
        YahidaPanel(contentPadding = PaddingValues(14.dp)) {
            Column {
                PanelSectionHeader(
                    title = "Perlu persetujuan",
                    actionLabel = "Data siswa",
                    onAction = { onNavigate(AppDestination.SISWA) }
                )
                Spacer(Modifier.height(6.dp))
                if (pendingStudents.isEmpty()) {
                    Text(
                        text = "Tidak ada akun yang menunggu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    pendingStudents.take(5).forEachIndexed { idx, student ->
                        if (idx > 0) HorizontalDivider(color = yColors.line)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yColors.ink
                                )
                                Text(
                                    text = "Kelas ${student.kelas}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yColors.muted
                                )
                            }
                            GoldPrimaryButton(
                                text = "Setujui",
                                onClick = { onApproveStudent(student.id) },
                                enabled = !uiState.actionBusy,
                                testTag = "approve_student_${student.id}"
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "admin_announcements") {
        val yColors = YahidaTheme.colors
        YahidaPanel(contentPadding = PaddingValues(14.dp)) {
            Column {
                PanelSectionHeader(
                    title = "Pengumuman terbaru",
                    actionLabel = "Kelola",
                    onAction = { onNavigate(AppDestination.PENGUMUMAN) }
                )
                Spacer(Modifier.height(6.dp))
                if (latestAnns.isEmpty()) {
                    Text(
                        text = "Belum ada pengumuman.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    latestAnns.forEachIndexed { idx, ann ->
                        if (idx > 0) HorizontalDivider(color = yColors.line)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onNavigate(AppDestination.PENGUMUMAN) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = yColors.ink
                            )
                            Text(
                                text = DateUtils.formatTimestamp(ann.at),
                                style = MaterialTheme.typography.bodySmall,
                                color = yColors.muted
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Gold400_Fallback(): Color = Gold500

private data class StatItemData(
    val icon: ImageVector,
    val value: String,
    val label: String,
    val accentBg: Color,
    val accentFg: Color,
    val onClick: (() -> Unit)? = null
)

@Composable
private fun StatsGrid2x2(items: List<StatItemData>) {
    val yColors = YahidaTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, yColors.line),
        tonalElevation = 1.dp
    ) {
        Column {
            items.chunked(2).forEachIndexed { rowIndex, pair ->
                if (rowIndex > 0) HorizontalDivider(color = yColors.line)
                Row(modifier = Modifier.fillMaxWidth()) {
                    pair.forEachIndexed { colIndex, item ->
                        if (colIndex > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(64.dp)
                                    .background(yColors.line)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (item.onClick != null) Modifier.clickable(onClick = item.onClick)
                                    else Modifier
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(item.accentBg)
                                    .border(
                                        1.dp,
                                        item.accentFg.copy(alpha = 0.2f),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = item.accentFg,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = yColors.ink,
                                    maxLines = 1
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yColors.muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PanelSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val yColors = YahidaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = yColors.ink
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = yColors.goldInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun DashboardRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val yColors = YahidaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(yColors.surfaceElevated)
                .border(1.dp, yColors.line, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (yColors.isDark) yColors.gold else yColors.ink,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = yColors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = yColors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}
