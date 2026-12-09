package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LmsHelpers
import com.example.domain.model.AppDestination
import com.example.domain.model.User
import com.example.ui.components.YahidaBrandMark
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.CbtExamRunnerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiscussionScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.FinishedExamResultDialog
import com.example.ui.screens.ForcePasswordChangeScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ModulesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RekapScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TeachersScreen
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.Gold600
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YahidaAppRoot(
    uiState: AppUiState,
    viewModel: MainViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastFlow.collectLatest { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    if (uiState.isBooting) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                YahidaBrandMark(size = 56.dp, fontSize = 30)
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator(color = Gold500)
            }
        }
        return
    }

    val me = uiState.currentUser
    if (me == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                LoginScreen(
                    isLoading = uiState.authLoading,
                    errorMessage = uiState.authError,
                    infoMessage = uiState.authInfoMessage,
                    onLogin = viewModel::login,
                    onRegister = viewModel::registerStudent,
                    onClearMessages = viewModel::clearAuthMessages
                )
            }
        }
        return
    }

    if (me.mustChange) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                ForcePasswordChangeScreen(
                    isBusy = uiState.actionBusy,
                    onSubmit = viewModel::submitFirstPassword,
                    onLogout = viewModel::logout
                )
            }
        }
        return
    }

    MainAuthenticatedShell(
        me = me,
        uiState = uiState,
        viewModel = viewModel,
        snackbarHostState = snackbarHostState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAuthenticatedShell(
    me: User,
    uiState: AppUiState,
    viewModel: MainViewModel,
    snackbarHostState: SnackbarHostState
) {
    val yColors = YahidaTheme.colors
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showMoreMenuSheet by remember { mutableStateOf(false) }

    val (notifications, badgeCount) = remember(uiState.snapshot, me) {
        LmsHelpers.buildNotifications(uiState.snapshot, me)
    }

    val primaryTabs = remember(me.isSuperAdmin) {
        if (me.isSuperAdmin) {
            listOf(
                AppDestination.BERANDA,
                AppDestination.GURU,
                AppDestination.SISWA,
                AppDestination.PENGUMUMAN
            )
        } else {
            listOf(
                AppDestination.BERANDA,
                AppDestination.MODUL,
                AppDestination.TUGAS,
                AppDestination.UJIAN
            )
        }
    }

    val allDestinations = remember(me.role, me.isAdmin) {
        if (me.isSuperAdmin) {
            listOf(
                AppDestination.BERANDA,
                AppDestination.GURU,
                AppDestination.SISWA,
                AppDestination.PENGUMUMAN,
                AppDestination.PROFIL,
                AppDestination.BANTUAN
            )
        } else {
            buildList {
                add(AppDestination.BERANDA)
                add(AppDestination.PROFIL)
                add(AppDestination.MODUL)
                add(AppDestination.TUGAS)
                add(AppDestination.UJIAN)
                add(AppDestination.DISKUSI)
                add(AppDestination.PENGUMUMAN)
                if (me.isGuru) {
                    add(AppDestination.REKAP)
                    add(AppDestination.SISWA)
                    if (me.isAdmin) add(AppDestination.GURU)
                }
                add(AppDestination.BANTUAN)
            }
        }
    }

    // Return to Beranda on Back press from other destinations (when not inside CBT or sub-screen)
    BackHandler(enabled = uiState.destination != AppDestination.BERANDA && uiState.activeCbt == null) {
        viewModel.navigate(AppDestination.BERANDA)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 640.dp
        val inCbt = uiState.activeCbt != null

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWide && !inCbt) {
                NavigationRail(
                    containerColor = Navy900,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Spacer(Modifier.height(12.dp))
                    YahidaBrandMark(size = 40.dp, fontSize = 20)
                    Spacer(Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allDestinations.forEach { dest ->
                            val selected = uiState.destination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigate(dest) },
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest),
                                        contentDescription = dest.title
                                    )
                                },
                                label = { Text(shortLabel(dest), maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Gold300,
                                    selectedTextColor = Gold300,
                                    indicatorColor = Gold500.copy(alpha = 0.2f),
                                    unselectedIconColor = Color(0xFFA9B7CA),
                                    unselectedTextColor = Color(0xFFA9B7CA)
                                )
                            )
                        }
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!inCbt) {
                        Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                titleContentColor = yColors.ink
                            ),
                            navigationIcon = {
                                if (!isWide) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 14.dp)
                                    ) {
                                        YahidaBrandMark(size = 34.dp, fontSize = 18)
                                    }
                                }
                            },
                            title = {
                                Column(modifier = Modifier.padding(start = if (!isWide) 6.dp else 0.dp)) {
                                    Text(
                                        text = uiState.destination.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = yColors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (me.isGuru) {
                                            if (me.isAdmin) "Admin · ${me.name}" else "Guru · ${me.name}"
                                        } else {
                                            "Kelas ${me.kelas} · ${me.name}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = yColors.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.toggleQuickTheme(yColors.isDark) },
                                    modifier = Modifier.testTag("topbar_theme_button")
                                ) {
                                    Icon(
                                        imageVector = if (yColors.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Ganti tema terang atau gelap",
                                        tint = if (yColors.isDark) Gold400 else yColors.muted
                                    )
                                }
                                IconButton(
                                    onClick = { showNotificationsSheet = true },
                                    modifier = Modifier.testTag("topbar_bell_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge(containerColor = yColors.crimson, contentColor = Color.White) {
                                                    Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = "Notifikasi",
                                            tint = yColors.muted
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(end = 14.dp, start = 4.dp)
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, Gold400, CircleShape)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Gold300, Gold500, Gold600)))
                                        .clickable { viewModel.navigate(AppDestination.PROFIL) }
                                        .testTag("topbar_profile_avatar"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = me.name.firstOrNull()?.uppercaseChar()?.toString() ?: "Y",
                                        fontFamily = NewsreaderFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = Navy950
                                    )
                                }
                            }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            yColors.line,
                                            Gold500.copy(alpha = if (yColors.isDark) 0.42f else 0.28f),
                                            yColors.line
                                        )
                                    )
                                )
                        )
                    }
                }
                },
                bottomBar = {
                    if (!isWide && !inCbt) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                yColors.line,
                                                Gold500.copy(alpha = if (yColors.isDark) 0.35f else 0.22f),
                                                yColors.line
                                            )
                                        )
                                    )
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 0.dp
                            ) {
                                primaryTabs.forEach { dest ->
                                    val selected = uiState.destination == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.navigate(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = destinationIcon(dest),
                                                contentDescription = dest.title
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = shortLabel(dest),
                                                maxLines = 1,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = yColors.goldInk,
                                            selectedTextColor = yColors.goldInk,
                                            indicatorColor = yColors.goldSoft,
                                            unselectedIconColor = yColors.muted,
                                            unselectedTextColor = yColors.muted
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                                NavigationBarItem(
                                    selected = uiState.destination !in primaryTabs,
                                    onClick = { showMoreMenuSheet = true },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = "Menu lainnya"
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Menu",
                                            fontWeight = if (uiState.destination !in primaryTabs) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = yColors.goldInk,
                                        selectedTextColor = yColors.goldInk,
                                        indicatorColor = yColors.goldSoft,
                                        unselectedIconColor = yColors.muted,
                                        unselectedTextColor = yColors.muted
                                    ),
                                    modifier = Modifier.testTag("nav_more_menu")
                                )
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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1100.dp)
                    ) {
                        val activeCbt = uiState.activeCbt
                        if (activeCbt != null) {
                            CbtExamRunnerScreen(
                                session = activeCbt,
                                busy = uiState.actionBusy,
                                violationWarning = uiState.examViolationWarning,
                                onSelectQuestion = viewModel::selectCbtQuestion,
                                onPickAnswer = viewModel::pickCbtAnswer,
                                onFinishExam = { viewModel.finishCbtExam(auto = false) },
                                onRecordLeaveViolation = viewModel::recordExamLeaveViolation,
                                onDismissViolationWarning = viewModel::dismissExamViolationWarning
                            )
                        } else {
                            AnimatedContent(
                                targetState = uiState.destination,
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopStart,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(65)) togetherWith
                                        fadeOut(animationSpec = tween(45))
                                },
                                label = "destinationContent"
                            ) { dest ->
                                when (dest) {
                                AppDestination.BERANDA -> DashboardScreen(
                                    uiState = uiState,
                                    onNavigate = viewModel::navigate,
                                    onOpenCourse = viewModel::openCourse,
                                    onApproveStudent = viewModel::approveStudent,
                                    onSyncNow = { viewModel.refreshAll(silent = false) }
                                )
                                AppDestination.MODUL -> ModulesScreen(
                                    uiState = uiState,
                                    onSearchChange = viewModel::setModuleSearch,
                                    onStatusFilterChange = viewModel::setModuleStatusFilter,
                                    onOpenCourse = viewModel::openCourse,
                                    onCloseCourse = viewModel::closeCourseDetail,
                                    onSelectMateri = viewModel::selectMateri,
                                    onToggleMateriDone = viewModel::toggleMateriDone,
                                    onToggleCourseActive = viewModel::toggleCourseActive,
                                    onToggleMateriActive = viewModel::toggleMateriActive,
                                    onSaveCourse = viewModel::saveCourse,
                                    onDeleteCourse = viewModel::deleteCourse,
                                    onSaveMateri = viewModel::saveMateri,
                                    onDeleteMateri = viewModel::deleteMateri,
                                    onStartOrResumeExam = viewModel::startOrResumeExam,
                                    onLoadExamReview = viewModel::loadExamReview,
                                    onToggleExamActive = viewModel::toggleExamActive,
                                    onSaveExam = viewModel::saveExam,
                                    onDeleteExam = viewModel::deleteExam,
                                    onSyncNow = { viewModel.refreshAll(silent = false) },
                                    onToast = viewModel::emitToast
                                )
                                AppDestination.TUGAS -> TasksScreen(
                                    uiState = uiState,
                                    onToggleTaskActive = viewModel::toggleTaskActive,
                                    onSaveTask = viewModel::saveTask,
                                    onDeleteTask = viewModel::deleteTask,
                                    onSubmitTask = viewModel::submitTask,
                                    onGradeSubmission = viewModel::gradeSubmission,
                                    onSyncNow = { viewModel.refreshAll(silent = false) },
                                    onToast = viewModel::emitToast
                                )
                                AppDestination.UJIAN -> ExamsScreen(
                                    uiState = uiState,
                                    onStartOrResumeExam = viewModel::startOrResumeExam,
                                    onLoadExamReview = viewModel::loadExamReview,
                                    onToggleExamActive = viewModel::toggleExamActive,
                                    onSaveExam = viewModel::saveExam,
                                    onDeleteExam = viewModel::deleteExam,
                                    onSyncNow = { viewModel.refreshAll(silent = false) },
                                    onToast = viewModel::emitToast
                                )
                                AppDestination.DISKUSI -> DiscussionScreen(
                                    uiState = uiState,
                                    onOpenThread = viewModel::openThread,
                                    onCloseThread = viewModel::closeThreadDetail,
                                    onCreateThread = viewModel::createThread,
                                    onReplyThread = viewModel::replyThread,
                                    onDeleteThread = viewModel::deleteThread,
                                    onSyncNow = { viewModel.refreshAll(silent = false) }
                                )
                                AppDestination.PENGUMUMAN -> AnnouncementsScreen(
                                    uiState = uiState,
                                    onCreateAnnouncement = viewModel::createAnnouncement,
                                    onDeleteAnnouncement = viewModel::deleteAnnouncement,
                                    onSyncNow = { viewModel.refreshAll(silent = false) }
                                )
                                AppDestination.REKAP -> RekapScreen(
                                    uiState = uiState,
                                    onKelasFilterChange = viewModel::setRekapKelasFilter,
                                    onCourseFilterChange = viewModel::setRekapCourseFilter
                                )
                                AppDestination.SISWA -> StudentsScreen(
                                    uiState = uiState,
                                    onApprove = viewModel::approveStudent,
                                    onAddStudent = viewModel::addStudent,
                                    onEditStudent = viewModel::editStudent,
                                    onBulkImportStudents = viewModel::bulkImportStudents,
                                    onResetPassword = viewModel::resetStudentPassword,
                                    onDeleteStudent = viewModel::deleteStudent
                                )
                                AppDestination.GURU -> TeachersScreen(
                                    uiState = uiState,
                                    onAddTeacher = viewModel::addTeacher,
                                    onResetTeacherPass = viewModel::resetTeacherPassword,
                                    onToggleTeacherActive = viewModel::setTeacherActive,
                                    onTransferCourse = viewModel::transferCourse
                                )
                                AppDestination.PROFIL -> ProfileScreen(
                                    uiState = uiState,
                                    onUpdateName = viewModel::updateProfileName,
                                    onChangePassword = viewModel::changePassword,
                                    onThemeChange = viewModel::setThemeMode,
                                    onSyncNow = { viewModel.refreshAll(silent = false) },
                                    onLogout = viewModel::logout
                                )
                                AppDestination.BANTUAN -> HelpScreen()
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    FinishedExamResultDialog(
        uiState = uiState,
        onDismiss = viewModel::dismissFinishedExamModal
    )

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Notifikasi",
                    style = MaterialTheme.typography.headlineSmall,
                    color = yColors.ink
                )
                Spacer(Modifier.height(4.dp))
                if (notifications.isEmpty()) {
                    Text(
                        text = "Tidak ada notifikasi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    notifications.forEach { n ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showNotificationsSheet = false
                                    viewModel.navigate(n.destination)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = yColors.surfaceElevated
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, color = yColors.ink)
                                Text(n.subtitle, style = MaterialTheme.typography.bodySmall, color = yColors.muted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMoreMenuSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreMenuSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    YahidaBrandMark(size = 40.dp, fontSize = 20)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "MTs Anwarul Hidayah",
                            style = MaterialTheme.typography.titleMedium,
                            color = yColors.ink
                        )
                        Text(
                            text = "Babakan Keusik · Ruang belajar digital",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                }
                HorizontalDivider(color = yColors.line)
                Spacer(Modifier.height(4.dp))

                allDestinations.forEach { dest ->
                    val selected = uiState.destination == dest
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) yColors.goldSoft else Color.Transparent)
                            .clickable {
                                showMoreMenuSheet = false
                                viewModel.navigate(dest)
                            }
                            .testTag("drawer_${dest.route}")
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = destinationIcon(dest),
                            contentDescription = null,
                            tint = if (selected) yColors.goldInk else yColors.muted
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = dest.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) yColors.ink else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = yColors.line, modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showMoreMenuSheet = false
                            viewModel.logout()
                        }
                        .testTag("drawer_logout")
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = yColors.crimson
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "Keluar",
                        style = MaterialTheme.typography.titleSmall,
                        color = yColors.crimson
                    )
                }
            }
        }
    }
}

private fun destinationIcon(dest: AppDestination): ImageVector = when (dest) {
    AppDestination.BERANDA -> Icons.Rounded.Home
    AppDestination.MODUL -> Icons.AutoMirrored.Rounded.MenuBook
    AppDestination.TUGAS -> Icons.AutoMirrored.Rounded.Assignment
    AppDestination.UJIAN -> Icons.Rounded.Computer
    AppDestination.DISKUSI -> Icons.AutoMirrored.Rounded.Chat
    AppDestination.PENGUMUMAN -> Icons.Rounded.Campaign
    AppDestination.REKAP -> Icons.AutoMirrored.Rounded.TrendingUp
    AppDestination.SISWA, AppDestination.GURU -> Icons.Rounded.Groups
    AppDestination.PROFIL -> Icons.Rounded.Person
    AppDestination.BANTUAN -> Icons.AutoMirrored.Rounded.HelpOutline
}

private fun shortLabel(dest: AppDestination): String = when (dest) {
    AppDestination.BERANDA -> "Beranda"
    AppDestination.MODUL -> "Modul"
    AppDestination.TUGAS -> "Tugas"
    AppDestination.UJIAN -> "Ujian"
    AppDestination.DISKUSI -> "Diskusi"
    AppDestination.PENGUMUMAN -> "Info"
    AppDestination.REKAP -> "Rekap"
    AppDestination.SISWA -> "Siswa"
    AppDestination.GURU -> "Guru"
    AppDestination.PROFIL -> "Profil"
    AppDestination.BANTUAN -> "Bantuan"
}
