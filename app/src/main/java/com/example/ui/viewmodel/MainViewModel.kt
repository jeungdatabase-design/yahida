package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.local.YahidaDatabase
import com.example.data.remote.FinishExamResponseDto
import com.example.data.remote.SupabaseClient
import com.example.data.remote.TokenHolder
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.data.repository.BulkStudentImportSummary
import com.example.data.repository.LmsRepository
import com.example.data.repository.LmsSnapshot
import com.example.data.repository.NetworkMonitor
import com.example.domain.LmsHelpers
import com.example.domain.model.AdminCourseSummary
import com.example.domain.model.AppDestination
import com.example.domain.model.CbtQuestion
import com.example.domain.model.CbtSession
import com.example.domain.model.CsvStudentRow
import com.example.domain.model.TeacherSummary
import com.example.domain.model.ThemeMode
import com.example.domain.model.User
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class AppUiState(
    val isBooting: Boolean = true,
    val currentUser: User? = null,
    val snapshot: LmsSnapshot = LmsSnapshot(),
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val lastSyncAt: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val destination: AppDestination = AppDestination.BERANDA,
    // Sub-navigation keys
    val selectedCourseId: String? = null,
    val selectedMateriId: String? = null,
    val selectedThreadId: String? = null,
    // Auth form state
    val authLoading: Boolean = false,
    val authError: String? = null,
    val authInfoMessage: String? = null,
    // Modules filter
    val moduleSearch: String = "",
    val moduleStatusFilter: String = "Semua",
    // Rekap filter
    val rekapKelasFilter: String = "Semua",
    val rekapCourseFilter: String = "Semua",
    // Admin data
    val adminTeachers: List<TeacherSummary> = emptyList(),
    val adminCourses: List<AdminCourseSummary> = emptyList(),
    val adminLoading: Boolean = false,
    // CBT Exam Runner
    val activeCbt: CbtSession? = null,
    val examViolationWarning: Int? = null,
    val finishedExamResult: FinishExamResponseDto? = null,
    val finishedExamTitle: String? = null,
    val finishedExamAuto: Boolean = false,
    val finishedExamAutoReason: String? = null,
    // Bulk CSV import progress
    val bulkImportProgress: Pair<Int, Int>? = null,
    // Busy flag for modals/actions
    val actionBusy: Boolean = false,
    // Per-item isolated toggle tracking so flipping one switch never disables or affects others
    val togglingIds: Set<String> = emptySet()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = YahidaDatabase.getInstance(application)
    private val dao = db.yahidaDao()
    private val prefs = SessionPreferences(application)
    private val tokenHolder = TokenHolder()
    private val client = SupabaseClient(tokenHolder)
    private val networkMonitor = NetworkMonitor(application)

    private val authRepo = AuthRepository(client, prefs, dao)
    private val lmsRepo = LmsRepository(client, dao, prefs)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _toastFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastFlow: SharedFlow<String> = _toastFlow.asSharedFlow()

    private var timerJob: Job? = null
    private var previousOnline: Boolean? = null

    init {
        observeBaseStreams()
        bootSession()
    }

    private fun observeBaseStreams() {
        viewModelScope.launch {
            combine(
                lmsRepo.snapshotFlow,
                networkMonitor.isOnline,
                authRepo.themeModeFlow,
                authRepo.sessionFlow
            ) { snapshot, online, theme, session ->
                QuadState(snapshot, online, theme, session.lastSyncAt)
            }.collectLatest { (snapshot, online, theme, lastSync) ->
                _uiState.update { current ->
                    val refreshedMe = current.currentUser?.let { me ->
                        snapshot.users.firstOrNull { it.id == me.id } ?: me
                    }
                    val pendingIds = current.togglingIds
                    val mergedSnapshot = if (pendingIds.isEmpty()) {
                        snapshot
                    } else {
                        val curCourses = current.snapshot.courses.associateBy { it.id }
                        val curMateri = current.snapshot.courses.flatMap { it.materi }.associateBy { it.id }
                        val curTasks = current.snapshot.tasks.associateBy { it.id }
                        val curExams = current.snapshot.exams.associateBy { it.id }
                        snapshot.copy(
                            courses = snapshot.courses.map { c ->
                                val optCourse = if (c.id in pendingIds) curCourses[c.id] else null
                                val patchedMateri = if (c.materi.any { it.id in pendingIds }) {
                                    c.materi.map { m ->
                                        val optM = if (m.id in pendingIds) curMateri[m.id] else null
                                        if (optM != null) m.copy(isActive = optM.isActive) else m
                                    }
                                } else c.materi
                                if (optCourse != null || patchedMateri !== c.materi) {
                                    c.copy(
                                        isActive = optCourse?.isActive ?: c.isActive,
                                        materi = patchedMateri
                                    )
                                } else c
                            },
                            tasks = snapshot.tasks.map { t ->
                                val optT = if (t.id in pendingIds) curTasks[t.id] else null
                                if (optT != null) t.copy(isActive = optT.isActive) else t
                            },
                            exams = snapshot.exams.map { e ->
                                val optE = if (e.id in pendingIds) curExams[e.id] else null
                                if (optE != null) e.copy(isActive = optE.isActive) else e
                            }
                        )
                    }
                    current.copy(
                        snapshot = mergedSnapshot,
                        isOnline = online,
                        themeMode = theme,
                        lastSyncAt = lastSync,
                        currentUser = refreshedMe
                    )
                }

                // Auto-sync when connectivity returns
                if (previousOnline == false && online && _uiState.value.currentUser != null) {
                    refreshAll(silent = true)
                }
                previousOnline = online
            }
        }
    }

    private fun bootSession() {
        viewModelScope.launch {
            val (online, restoredUser) = withContext(Dispatchers.IO) {
                val isOnline = networkMonitor.checkCurrentConnectivity()
                val user = authRepo.restoreSession(isOnline = isOnline)
                isOnline to user
            }
            _uiState.update {
                it.copy(
                    isBooting = false,
                    currentUser = restoredUser,
                    isOnline = online
                )
            }
            if (restoredUser != null && online) {
                refreshAll(silent = true)
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        networkMonitor.unregister()
        super.onCleared()
    }

    fun emitToast(msg: String) {
        _toastFlow.tryEmit(msg)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { authRepo.setThemeMode(mode) }
    }

    fun toggleQuickTheme(isCurrentlyDark: Boolean) {
        val next = if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    // ===== Navigation =====
    fun navigate(dest: AppDestination) {
        _uiState.update {
            it.copy(
                destination = dest,
                selectedCourseId = if (dest == AppDestination.MODUL) it.selectedCourseId else null,
                selectedMateriId = if (dest == AppDestination.MODUL) it.selectedMateriId else null,
                selectedThreadId = if (dest == AppDestination.DISKUSI) it.selectedThreadId else null
            )
        }
        if (dest == AppDestination.GURU || (dest == AppDestination.BERANDA && _uiState.value.currentUser?.isSuperAdmin == true)) {
            loadAdminDashboard()
        }
    }

    fun openCourse(courseId: String) {
        val state = _uiState.value
        val me = state.currentUser ?: return
        val course = state.snapshot.courses.firstOrNull { it.id == courseId }
        if (course != null && !me.isGuru && !course.isActive) {
            emitToast("Modul ini sedang dinonaktifkan oleh guru")
            return
        }
        val targetMateri = if (course != null) {
            val materiList = LmsHelpers.activeMateriList(course, me.isGuru)
            if (me.isGuru) {
                materiList.firstOrNull()?.id
            } else {
                val fu = LmsHelpers.firstUnlockedMateriIndex(state.snapshot, me.id, course)
                materiList.getOrNull(if (fu < materiList.size) fu else 0)?.id
            }
        } else null

        _uiState.update {
            it.copy(
                destination = AppDestination.MODUL,
                selectedCourseId = courseId,
                selectedMateriId = targetMateri
            )
        }

        if (me.isSiswa && me.lastCourse != courseId && state.isOnline) {
            viewModelScope.launch {
                lmsRepo.updateLastCourse(me.id, courseId)
                _uiState.update { st ->
                    st.copy(currentUser = st.currentUser?.copy(lastCourse = courseId))
                }
            }
        }
    }

    fun closeCourseDetail() {
        _uiState.update { it.copy(selectedCourseId = null, selectedMateriId = null) }
    }

    fun selectMateri(materiId: String) {
        val state = _uiState.value
        val me = state.currentUser ?: return
        val cid = state.selectedCourseId ?: return
        val course = state.snapshot.courses.firstOrNull { it.id == cid } ?: return
        val materiList = LmsHelpers.activeMateriList(course, me.isGuru)
        val idx = materiList.indexOfFirst { it.id == materiId }
        if (idx < 0) return
        if (!me.isGuru && idx > LmsHelpers.firstUnlockedMateriIndex(state.snapshot, me.id, course)) {
            emitToast("Materi terkunci. Selesaikan materi sebelumnya dulu.")
            return
        }
        _uiState.update { it.copy(selectedMateriId = materiId) }
    }

    fun openThread(threadId: String) {
        _uiState.update {
            it.copy(destination = AppDestination.DISKUSI, selectedThreadId = threadId)
        }
    }

    fun closeThreadDetail() {
        _uiState.update { it.copy(selectedThreadId = null) }
    }

    // ===== Auth =====
    fun clearAuthMessages() {
        _uiState.update { it.copy(authError = null, authInfoMessage = null) }
    }

    fun login(nis: String, pass: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null, authInfoMessage = null) }
            when (val res = authRepo.login(nis, pass)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            currentUser = res.user,
                            destination = AppDestination.BERANDA
                        )
                    }
                    refreshAll(silent = false)
                    if (res.user.isSuperAdmin) loadAdminDashboard()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(authLoading = false, authError = res.message) }
                }
            }
        }
    }

    fun registerStudent(name: String, nis: String, kelas: String, pass: String, onRegistered: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null, authInfoMessage = null) }
            when (val res = authRepo.registerStudent(name, nis, kelas, pass)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authInfoMessage = "Pendaftaran terkirim. Kamu bisa masuk setelah guru menyetujui akunmu."
                        )
                    }
                    onRegistered()
                }
                is AuthResult.Error -> {
                    _uiState.update { it.copy(authLoading = false, authError = res.message) }
                }
            }
        }
    }

    fun submitFirstPassword(newPass: String, confirmPass: String) {
        if (newPass != confirmPass) {
            emitToast("Kata sandi tidak sama")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            authRepo.changeFirstPassword(newPass)
                .onSuccess {
                    refreshAll(silent = true)
                    emitToast("Kata sandi diperbarui")
                }
                .onFailure { emitToast(it.message ?: "Gagal memperbarui kata sandi") }
            _uiState.update { it.copy(actionBusy = false) }
        }
    }

    fun logout() {
        timerJob?.cancel()
        viewModelScope.launch {
            authRepo.logout()
            _uiState.value = AppUiState(
                isBooting = false,
                isOnline = networkMonitor.checkCurrentConnectivity(),
                themeMode = _uiState.value.themeMode
            )
        }
    }

    // ===== Sync / Hydrate =====
    fun refreshAll(silent: Boolean = false) {
        val state = _uiState.value
        val me = state.currentUser ?: return
        if (state.isSyncing) return
        if (!state.isOnline) {
            if (!silent) emitToast("Mode offline: menampilkan data tersimpan")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val result = lmsRepo.hydrate(me)
            result.onSuccess { updatedMe ->
                _uiState.update { it.copy(isSyncing = false, currentUser = updatedMe) }
                if (updatedMe.isSuperAdmin) loadAdminDashboard()
                if (!silent) emitToast("Data diperbarui")
            }.onFailure { err ->
                _uiState.update { it.copy(isSyncing = false) }
                if (!silent) emitToast("Gagal menyinkronkan: ${err.message}")
            }
        }
    }

    // ===== Filters =====
    fun setModuleSearch(q: String) = _uiState.update { it.copy(moduleSearch = q) }
    fun setModuleStatusFilter(s: String) = _uiState.update { it.copy(moduleStatusFilter = s) }
    fun setRekapKelasFilter(k: String) = _uiState.update { it.copy(rekapKelasFilter = k, rekapCourseFilter = "Semua") }
    fun setRekapCourseFilter(c: String) = _uiState.update { it.copy(rekapCourseFilter = c) }

    // ===== Profile =====
    fun updateProfileName(name: String) {
        val me = _uiState.value.currentUser ?: return
        if (name.trim().isEmpty()) return
        runMutation(
            successToast = "Profil disimpan",
            refresh = { lmsRepo.refreshUsers(it).map { } }
        ) {
            lmsRepo.updateProfileName(me.id, name)
        }
    }

    fun changePassword(oldPass: String, newPass: String, onSuccess: () -> Unit) {
        val me = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            authRepo.changePassword(me.email, oldPass, newPass)
                .onSuccess {
                    emitToast("Kata sandi diubah")
                    onSuccess()
                }
                .onFailure { emitToast(it.message ?: "Gagal mengubah kata sandi") }
            _uiState.update { it.copy(actionBusy = false) }
        }
    }

    // ===== Courses & Materi =====
    fun saveCourse(
        id: String?,
        name: String,
        cat: String,
        kelas: String,
        isActive: Boolean = true,
        onDone: () -> Unit
    ) {
        if (name.trim().isEmpty()) {
            emitToast("Nama mata pelajaran wajib diisi")
            return
        }
        runMutation(
            successToast = "Mapel disimpan",
            onDone = onDone,
            refresh = { lmsRepo.refreshCoursesAndMateri() }
        ) {
            lmsRepo.saveCourse(id, name, cat, kelas, isActive)
        }
    }

    fun toggleCourseActive(courseId: String, active: Boolean) {
        if (_uiState.value.currentUser == null) return
        if (courseId in _uiState.value.togglingIds) return
        if (!_uiState.value.isOnline) {
            emitToast("Aksi ini memerlukan koneksi internet")
            return
        }
        val course = _uiState.value.snapshot.courses.firstOrNull { it.id == courseId } ?: return
        _uiState.update { state ->
            state.copy(
                togglingIds = state.togglingIds + courseId,
                snapshot = state.snapshot.copy(
                    courses = state.snapshot.courses.map {
                        if (it.id == courseId) it.copy(isActive = active) else it
                    }
                )
            )
        }
        viewModelScope.launch {
            try {
                lmsRepo.setCourseActive(course, active)
                    .onSuccess {
                        emitToast(if (active) "Modul diaktifkan" else "Modul dinonaktifkan")
                    }
                    .onFailure { err ->
                        _uiState.update { state ->
                            state.copy(
                                snapshot = state.snapshot.copy(
                                    courses = state.snapshot.courses.map {
                                        if (it.id == courseId) it.copy(isActive = course.isActive) else it
                                    }
                                )
                            )
                        }
                        emitToast(err.message ?: "Gagal mengubah status modul")
                    }
            } finally {
                _uiState.update { it.copy(togglingIds = it.togglingIds - courseId) }
            }
        }
    }

    fun deleteCourse(id: String, onDone: () -> Unit) {
        runMutation(
            successToast = "Mapel dihapus",
            onDone = {
                _uiState.update { it.copy(selectedCourseId = null, selectedMateriId = null) }
                onDone()
            },
            refresh = { lmsRepo.refreshCoursesAndMateri() }
        ) {
            lmsRepo.deleteCourse(id)
        }
    }

    fun saveMateri(
        courseId: String,
        materiId: String?,
        title: String,
        video: String,
        pdfUrl: String,
        slideUrl: String,
        imageUrl: String,
        audioUrl: String,
        isActive: Boolean,
        body: String,
        onDone: () -> Unit
    ) {
        val cleanTitle = title.trim()
        val cleanVideo = video.trim()
        val cleanPdf = pdfUrl.trim()
        val cleanSlide = slideUrl.trim()
        val cleanImage = imageUrl.trim()
        val cleanAudio = audioUrl.trim()
        if (cleanTitle.isEmpty()) {
            emitToast("Judul materi wajib diisi")
            return
        }
        if (cleanVideo.isNotEmpty() && !LmsHelpers.isValidHttpUrl(cleanVideo)) {
            emitToast("Link video harus diawali http:// atau https://")
            return
        }
        if (cleanPdf.isNotEmpty() && !LmsHelpers.isValidHttpUrl(cleanPdf)) {
            emitToast("Link PDF harus diawali http:// atau https://")
            return
        }
        if (cleanSlide.isNotEmpty() && !LmsHelpers.isValidHttpUrl(cleanSlide)) {
            emitToast("Link slide PowerPoint harus diawali http:// atau https://")
            return
        }
        if (cleanImage.isNotEmpty() && !LmsHelpers.isValidHttpUrl(cleanImage)) {
            emitToast("Link gambar harus diawali http:// atau https://")
            return
        }
        if (cleanAudio.isNotEmpty() && !LmsHelpers.isValidHttpUrl(cleanAudio)) {
            emitToast("Link audio harus diawali http:// atau https://")
            return
        }
        if (cleanVideo.isEmpty() && cleanPdf.isEmpty() && cleanSlide.isEmpty() &&
            cleanImage.isEmpty() && cleanAudio.isEmpty() && body.trim().isEmpty()
        ) {
            emitToast("Isi minimal satu konten: video, PDF, slide, gambar, audio, atau teks")
            return
        }

        val course = _uiState.value.snapshot.courses.firstOrNull { it.id == courseId }
        val nextPos = (course?.materi?.maxOfOrNull { it.pos } ?: -1) + 1

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            val res = lmsRepo.saveMateri(
                courseId = courseId,
                materiId = materiId,
                title = cleanTitle,
                body = body,
                video = cleanVideo,
                pdf = cleanPdf,
                slideUrl = cleanSlide,
                imageUrl = cleanImage,
                audioUrl = cleanAudio,
                isActive = isActive,
                nextPos = nextPos
            )
            res.onSuccess { newId ->
                lmsRepo.refreshCoursesAndMateri()
                if (newId != null) {
                    _uiState.update { it.copy(selectedMateriId = newId) }
                }
                emitToast("Materi disimpan")
                onDone()
            }.onFailure { emitToast(it.message ?: "Gagal menyimpan materi") }
            _uiState.update { it.copy(actionBusy = false) }
        }
    }

    fun toggleMateriActive(materiId: String, active: Boolean) {
        if (materiId in _uiState.value.togglingIds) return
        if (!_uiState.value.isOnline) {
            emitToast("Aksi ini memerlukan koneksi internet")
            return
        }
        val materi = _uiState.value.snapshot.courses
            .flatMap { it.materi }
            .firstOrNull { it.id == materiId } ?: return
        _uiState.update { state ->
            state.copy(
                togglingIds = state.togglingIds + materiId,
                snapshot = state.snapshot.copy(
                    courses = state.snapshot.courses.map { c ->
                        if (c.id == materi.courseId) {
                            c.copy(materi = c.materi.map { m ->
                                if (m.id == materiId) m.copy(isActive = active) else m
                            })
                        } else c
                    }
                )
            )
        }
        viewModelScope.launch {
            try {
                lmsRepo.setMateriActive(materi, active)
                    .onSuccess { emitToast(if (active) "Materi diaktifkan" else "Materi dinonaktifkan") }
                    .onFailure { err ->
                        _uiState.update { state ->
                            state.copy(
                                snapshot = state.snapshot.copy(
                                    courses = state.snapshot.courses.map { c ->
                                        if (c.id == materi.courseId) {
                                            c.copy(materi = c.materi.map { m ->
                                                if (m.id == materiId) m.copy(isActive = materi.isActive) else m
                                            })
                                        } else c
                                    }
                                )
                            )
                        }
                        emitToast(err.message ?: "Gagal mengubah status materi")
                    }
            } finally {
                _uiState.update { it.copy(togglingIds = it.togglingIds - materiId) }
            }
        }
    }

    fun deleteMateri(materiId: String, onDone: () -> Unit) {
        runMutation(
            successToast = "Materi dihapus",
            onDone = {
                _uiState.update { it.copy(selectedMateriId = null) }
                onDone()
            },
            refresh = { lmsRepo.refreshCoursesAndMateri() }
        ) {
            lmsRepo.deleteMateri(materiId)
        }
    }

    fun toggleMateriDone(courseId: String, materiId: String) {
        val state = _uiState.value
        val me = state.currentUser ?: return
        val course = state.snapshot.courses.firstOrNull { it.id == courseId } ?: return
        val activeMateri = LmsHelpers.activeMateriList(course, me.isGuru)
        val doneSet = LmsHelpers.doneMateriIds(state.snapshot, me.id, courseId)
        val currentlyDone = materiId in doneSet

        viewModelScope.launch {
            val res = lmsRepo.toggleMateriDone(
                userId = me.id,
                courseId = courseId,
                materiId = materiId,
                currentlyDone = currentlyDone,
                isOnline = state.isOnline
            )
            res.onSuccess { queuedOffline ->
                if (!currentlyDone) {
                    val idx = activeMateri.indexOfFirst { it.id == materiId }
                    val next = activeMateri.getOrNull(idx + 1)
                    if (next != null) {
                        _uiState.update { it.copy(selectedMateriId = next.id) }
                    }
                    val allDone = activeMateri.all { it.id == materiId || it.id in doneSet }
                    emitToast(
                        when {
                            queuedOffline -> "Ditandai selesai (disimpan offline, akan disinkronkan)"
                            allDone -> "Alhamdulillah, semua materi selesai!"
                            else -> "Materi ditandai selesai"
                        }
                    )
                } else {
                    emitToast(if (queuedOffline) "Dibatalkan (disimpan offline)" else "Status selesai dibatalkan")
                }
            }.onFailure { emitToast(it.message ?: "Gagal memperbarui progres") }
        }
    }

    // ===== Tasks =====
    fun saveTask(
        id: String?,
        title: String,
        courseId: String,
        due: String,
        desc: String,
        late: Boolean,
        onDone: () -> Unit
    ) {
        if (title.trim().isEmpty() || desc.trim().isEmpty()) {
            emitToast("Judul dan petunjuk tugas wajib diisi")
            return
        }
        runMutation(
            successToast = if (id == null) "Tugas dibuat" else "Tugas diperbarui",
            onDone = onDone,
            refresh = { lmsRepo.refreshTasksAndSubmissions() }
        ) {
            lmsRepo.saveTask(id, title, courseId, due, desc, late)
        }
    }

    fun toggleTaskActive(taskId: String, active: Boolean) {
        if (taskId in _uiState.value.togglingIds) return
        if (!_uiState.value.isOnline) {
            emitToast("Aksi ini memerlukan koneksi internet")
            return
        }
        val task = _uiState.value.snapshot.tasks.firstOrNull { it.id == taskId } ?: return
        _uiState.update { state ->
            state.copy(
                togglingIds = state.togglingIds + taskId,
                snapshot = state.snapshot.copy(
                    tasks = state.snapshot.tasks.map {
                        if (it.id == taskId) it.copy(isActive = active) else it
                    }
                )
            )
        }
        viewModelScope.launch {
            try {
                lmsRepo.setTaskActive(task, active)
                    .onSuccess { emitToast(if (active) "Tugas diaktifkan" else "Tugas dinonaktifkan") }
                    .onFailure { err ->
                        _uiState.update { state ->
                            state.copy(
                                snapshot = state.snapshot.copy(
                                    tasks = state.snapshot.tasks.map {
                                        if (it.id == taskId) it.copy(isActive = task.isActive) else it
                                    }
                                )
                            )
                        }
                        emitToast(err.message ?: "Gagal mengubah status tugas")
                    }
            } finally {
                _uiState.update { it.copy(togglingIds = it.togglingIds - taskId) }
            }
        }
    }

    fun deleteTask(id: String, onDone: () -> Unit) {
        runMutation(
            successToast = "Tugas dihapus",
            onDone = onDone,
            refresh = { lmsRepo.refreshTasksAndSubmissions() }
        ) { lmsRepo.deleteTask(id) }
    }

    fun submitTask(taskId: String, text: String, onDone: () -> Unit) {
        if (text.trim().isEmpty()) {
            emitToast("Jawaban tidak boleh kosong")
            return
        }
        runMutation(
            successToast = "Tugas dikumpulkan",
            onDone = onDone,
            refresh = { lmsRepo.refreshTasksAndSubmissions() }
        ) { lmsRepo.submitTask(taskId, text) }
    }

    fun gradeSubmission(submissionId: String, gradeText: String, feedback: String) {
        val grade = gradeText.toIntOrNull()
        if (grade == null || grade !in 0..100) {
            emitToast("Nilai harus antara 0 sampai 100")
            return
        }
        runMutation(
            successToast = "Nilai disimpan",
            refresh = { lmsRepo.refreshTasksAndSubmissions() }
        ) { lmsRepo.gradeSubmission(submissionId, grade, feedback) }
    }

    // ===== Exams & CBT =====
    fun saveExam(
        id: String?,
        title: String,
        courseId: String,
        openDate: String,
        untilDate: String,
        durText: String,
        rev: Boolean,
        questionsRawText: String,
        isLocked: Boolean,
        isModuleTest: Boolean = false,
        onDone: () -> Unit
    ) {
        val label = if (isModuleTest) "Tes pemahaman" else "Ujian"
        if (title.trim().isEmpty()) {
            emitToast("Judul ${label.lowercase()} wajib diisi")
            return
        }
        if (untilDate.isNotBlank() && untilDate < openDate) {
            emitToast("Tanggal tutup tidak boleh sebelum tanggal buka")
            return
        }
        val dur = durText.toIntOrNull()?.coerceIn(1, 240) ?: run {
            emitToast("Durasi ${label.lowercase()} tidak valid (1-240 menit)")
            return
        }
        val parsedQuestions = if (isLocked) null else {
            val (qs, totalBlocks) = LmsHelpers.parseExamQuestions(questionsRawText)
            if (qs.isEmpty() || qs.size < totalBlocks) {
                emitToast("Format soal belum benar. Tiap soal perlu pilihan A, B, … dan baris “Jawaban: X”.")
                return
            }
            qs
        }
        val msg = if (id != null) "$label diperbarui" else "$label dibuat (${parsedQuestions?.size ?: 0} soal)"
        runMutation(
            successToast = msg,
            onDone = onDone,
            refresh = { lmsRepo.refreshExamsAndQuestions(it.isGuru) }
        ) {
            lmsRepo.saveExam(id, title, courseId, openDate, untilDate.ifBlank { null }, dur, rev, parsedQuestions, isModuleTest)
        }
    }

    fun toggleExamActive(examId: String, active: Boolean) {
        if (examId in _uiState.value.togglingIds) return
        if (!_uiState.value.isOnline) {
            emitToast("Aksi ini memerlukan koneksi internet")
            return
        }
        val exam = _uiState.value.snapshot.exams.firstOrNull { it.id == examId } ?: return
        val label = if (exam.isModuleTest) "Tes pemahaman" else "Ujian"
        _uiState.update { state ->
            state.copy(
                togglingIds = state.togglingIds + examId,
                snapshot = state.snapshot.copy(
                    exams = state.snapshot.exams.map {
                        if (it.id == examId) it.copy(isActive = active) else it
                    }
                )
            )
        }
        viewModelScope.launch {
            try {
                lmsRepo.setExamActive(exam, active)
                    .onSuccess { emitToast(if (active) "$label diaktifkan" else "$label dinonaktifkan") }
                    .onFailure { err ->
                        _uiState.update { state ->
                            state.copy(
                                snapshot = state.snapshot.copy(
                                    exams = state.snapshot.exams.map {
                                        if (it.id == examId) it.copy(isActive = exam.isActive) else it
                                    }
                                )
                            )
                        }
                        emitToast(err.message ?: "Gagal mengubah status ${label.lowercase()}")
                    }
            } finally {
                _uiState.update { it.copy(togglingIds = it.togglingIds - examId) }
            }
        }
    }

    fun deleteExam(id: String, onDone: () -> Unit) {
        val exam = _uiState.value.snapshot.exams.firstOrNull { it.id == id }
        val label = if (exam?.isModuleTest == true) "Tes pemahaman" else "Ujian"
        runMutation(
            successToast = "$label dihapus",
            onDone = onDone,
            refresh = { lmsRepo.refreshExamsAndQuestions(it.isGuru) }
        ) { lmsRepo.deleteExam(id) }
    }

    fun startOrResumeExam(examId: String) {
        val state = _uiState.value
        val me = state.currentUser ?: return
        val exam = state.snapshot.exams.firstOrNull { it.id == examId } ?: return
        val label = if (exam.isModuleTest) "Tes pemahaman" else "Ujian"
        if (!exam.isActive) {
            emitToast("$label sedang dinonaktifkan oleh guru")
            return
        }
        if (LmsHelpers.myExamResult(state.snapshot, examId, me.id) != null) return
        val hasAttempt = state.snapshot.attempts.containsKey("${me.id}_$examId")
        if (exam.isModuleTest && !me.isGuru && !hasAttempt) {
            val course = state.snapshot.courses.firstOrNull { it.id == exam.courseId }
            if (course != null && !LmsHelpers.isModuleMateriCompleted(state.snapshot, me.id, course)) {
                emitToast("Selesaikan semua materi di modul ini terlebih dahulu")
                return
            }
        }
        if (!state.isOnline) {
            emitToast("Memulai ${label.lowercase()} membutuhkan koneksi internet")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            if (!hasAttempt) {
                if (!LmsHelpers.isExamOpen(exam)) {
                    emitToast("$label tidak sedang dibuka")
                    _uiState.update { it.copy(actionBusy = false) }
                    return@launch
                }
                val beginRes = lmsRepo.beginExam(examId)
                if (beginRes.isFailure) {
                    emitToast(beginRes.exceptionOrNull()?.message ?: "Gagal memulai ${label.lowercase()}")
                    _uiState.update { it.copy(actionBusy = false) }
                    return@launch
                }
            }

            val viewRes = lmsRepo.fetchExamView(examId)
            viewRes.onSuccess { view ->
                val answers = view.ans.orEmpty().mapNotNull { (k, v) ->
                    k.toIntOrNull()?.let { idx -> idx to v }
                }.toMap()
                val questions = view.qs.map { CbtQuestion(q = it.q, options = it.o) }
                _uiState.update {
                    it.copy(
                        actionBusy = false,
                        examViolationWarning = null,
                        activeCbt = CbtSession(
                            examId = examId,
                            title = exam.title,
                            questions = questions,
                            answers = answers,
                            remainingMs = view.leftMs.coerceAtLeast(0L),
                            currentIndex = 0,
                            leaveViolations = 0,
                            maxViolations = 3
                        )
                    )
                }
                startCbtTimer()
            }.onFailure { err ->
                emitToast(err.message ?: "Ujian tidak tersedia")
                _uiState.update { it.copy(actionBusy = false) }
            }
        }
    }

    private fun startCbtTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value.activeCbt ?: break
                val nextLeft = (current.remainingMs - 1000L).coerceAtLeast(0L)
                _uiState.update { it.copy(activeCbt = current.copy(remainingMs = nextLeft)) }
                if (nextLeft <= 0L) {
                    finishCbtExam(auto = true, reason = "Waktu habis")
                    break
                }
            }
        }
    }

    fun selectCbtQuestion(index: Int) {
        val cbt = _uiState.value.activeCbt ?: return
        if (index in cbt.questions.indices) {
            _uiState.update { it.copy(activeCbt = cbt.copy(currentIndex = index)) }
        }
    }

    fun pickCbtAnswer(choiceIndex: Int) {
        val cbt = _uiState.value.activeCbt ?: return
        if (cbt.remainingMs <= 0L) return
        val updatedAns = cbt.answers.toMutableMap().apply { put(cbt.currentIndex, choiceIndex) }
        _uiState.update { it.copy(activeCbt = cbt.copy(answers = updatedAns)) }
        viewModelScope.launch {
            lmsRepo.saveExamAnswer(cbt.examId, cbt.currentIndex, choiceIndex)
                .onFailure { emitToast(it.message ?: "Gagal menyimpan jawaban") }
        }
    }

    fun recordExamLeaveViolation() {
        val cbt = _uiState.value.activeCbt ?: return
        if (_uiState.value.actionBusy) return
        val nextCount = cbt.leaveViolations + 1
        if (nextCount >= cbt.maxViolations) {
            _uiState.update {
                it.copy(
                    activeCbt = cbt.copy(leaveViolations = nextCount),
                    examViolationWarning = null
                )
            }
            finishCbtExam(
                auto = true,
                reason = "Nilai dikirim otomatis (${cbt.maxViolations}x keluar layar ujian)"
            )
        } else {
            _uiState.update {
                it.copy(
                    activeCbt = cbt.copy(leaveViolations = nextCount),
                    examViolationWarning = nextCount
                )
            }
        }
    }

    fun dismissExamViolationWarning() {
        _uiState.update { it.copy(examViolationWarning = null) }
    }

    fun finishCbtExam(auto: Boolean = false, reason: String? = null) {
        val cbt = _uiState.value.activeCbt ?: return
        timerJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            val res = lmsRepo.finishExam(cbt.examId)
            res.onSuccess { finishDto ->
                _uiState.value.currentUser?.let { lmsRepo.hydrate(it) }
                _uiState.update {
                    it.copy(
                        actionBusy = false,
                        activeCbt = null,
                        examViolationWarning = null,
                        finishedExamResult = finishDto,
                        finishedExamTitle = cbt.title,
                        finishedExamAuto = auto,
                        finishedExamAutoReason = reason ?: if (auto) "Waktu habis" else null
                    )
                }
                if (finishDto == null) {
                    emitToast("Ujian sudah diselesaikan")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(actionBusy = false) }
                emitToast(err.message ?: "Gagal mengirim ujian")
            }
        }
    }

    fun dismissFinishedExamModal() {
        _uiState.update {
            it.copy(
                finishedExamResult = null,
                finishedExamTitle = null,
                finishedExamAuto = false,
                finishedExamAutoReason = null
            )
        }
    }

    fun loadExamReview(examId: String, userId: String? = null) {
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            lmsRepo.loadResultReview(examId, userId)
        }
    }

    // ===== Forum & Announcements =====
    fun createThread(title: String, body: String, onDone: () -> Unit) {
        val me = _uiState.value.currentUser ?: return
        if (title.trim().isEmpty() || body.trim().isEmpty()) {
            emitToast("Judul dan isi diskusi wajib diisi")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            lmsRepo.createThread(title, body, me.id)
                .onSuccess { newId ->
                    lmsRepo.refreshThreadsAndReplies()
                    if (newId != null) {
                        _uiState.update { it.copy(selectedThreadId = newId) }
                    }
                    onDone()
                }
                .onFailure { emitToast(it.message ?: "Gagal membuat topik") }
            _uiState.update { it.copy(actionBusy = false) }
        }
    }

    fun replyThread(threadId: String, text: String, onDone: () -> Unit) {
        val me = _uiState.value.currentUser ?: return
        if (text.trim().isEmpty()) return
        runMutation(null, onDone, refresh = { lmsRepo.refreshThreadsAndReplies() }) {
            lmsRepo.replyThread(threadId, me.id, text)
        }
    }

    fun deleteThread(threadId: String) {
        runMutation(
            successToast = "Topik dihapus",
            onDone = { _uiState.update { it.copy(selectedThreadId = null) } },
            refresh = { lmsRepo.refreshThreadsAndReplies() }
        ) { lmsRepo.deleteThread(threadId) }
    }

    fun createAnnouncement(title: String, body: String, onDone: () -> Unit) {
        val me = _uiState.value.currentUser ?: return
        if (title.trim().isEmpty() || body.trim().isEmpty()) {
            emitToast("Judul dan isi pengumuman wajib diisi")
            return
        }
        runMutation("Pengumuman terbit", onDone, refresh = { lmsRepo.refreshAnnouncements() }) {
            lmsRepo.createAnnouncement(title, body, me.id)
        }
    }

    fun deleteAnnouncement(id: String) {
        runMutation("Pengumuman dihapus", refresh = { lmsRepo.refreshAnnouncements() }) {
            lmsRepo.deleteAnnouncement(id)
        }
    }

    // ===== Students & Teachers (Guru / Admin) =====
    fun approveStudent(id: String) =
        runMutation("Akun disetujui", refresh = { lmsRepo.refreshUsers(it).map { } }) {
            lmsRepo.approveStudent(id)
        }

    fun addStudent(name: String, nis: String, kelas: String, pass: String, onDone: () -> Unit) {
        if (name.trim().isEmpty() || nis.trim().isEmpty() || pass.length < 6) {
            emitToast("Lengkapi nama, NIS, dan kata sandi min. 6 karakter")
            return
        }
        runMutation("Siswa ditambahkan", onDone, refresh = { lmsRepo.refreshUsers(it).map { } }) {
            lmsRepo.addStudent(name, nis, kelas, pass)
        }
    }

    fun editStudent(
        studentId: String,
        oldStatus: String,
        name: String,
        nis: String,
        kelas: String,
        status: String,
        onDone: () -> Unit
    ) {
        if (name.trim().isEmpty() || nis.trim().isEmpty()) {
            emitToast("Nama dan NIS wajib diisi")
            return
        }
        runMutation("Data siswa diperbarui", onDone, refresh = { lmsRepo.refreshUsers(it).map { } }) {
            lmsRepo.editStudent(studentId, oldStatus, name, nis, kelas, status)
        }
    }

    fun bulkImportStudents(
        rows: List<CsvStudentRow>,
        onComplete: (BulkStudentImportSummary) -> Unit
    ) {
        val me = _uiState.value.currentUser ?: return
        if (!_uiState.value.isOnline) {
            emitToast("Impor CSV memerlukan koneksi internet")
            return
        }
        val validRows = rows.filter { it.isValid }
        if (validRows.isEmpty()) {
            emitToast("Tidak ada baris CSV yang valid untuk diimpor")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, bulkImportProgress = 0 to validRows.size) }
            val summary = lmsRepo.bulkAddStudents(validRows) { done, total ->
                _uiState.update { it.copy(bulkImportProgress = done to total) }
            }
            lmsRepo.refreshUsers(me)
            _uiState.update { it.copy(actionBusy = false, bulkImportProgress = null) }
            if (summary.succeeded > 0 && summary.failed.isEmpty()) {
                emitToast("${summary.succeeded} siswa berhasil diimpor")
            } else if (summary.succeeded > 0) {
                emitToast("${summary.succeeded} berhasil, ${summary.failed.size} gagal")
            } else {
                emitToast("Gagal mengimpor data siswa")
            }
            onComplete(summary)
        }
    }

    fun resetStudentPassword(id: String) =
        runMutation("Kata sandi direset ke siswa123", refresh = { lmsRepo.refreshUsers(it).map { } }) {
            lmsRepo.resetStudentPassword(id)
        }

    fun deleteStudent(id: String) =
        runMutation("Siswa dihapus", refresh = { lmsRepo.refreshUsers(it).map { } }) {
            lmsRepo.deleteStudent(id)
        }

    fun loadAdminDashboard() {
        val me = _uiState.value.currentUser ?: return
        if (!me.isSuperAdmin || !_uiState.value.isOnline) return
        viewModelScope.launch {
            _uiState.update { it.copy(adminLoading = true) }
            val (tRes, cRes) = coroutineScope {
                val tDef = async { lmsRepo.listAdminTeachers() }
                val cDef = async { lmsRepo.listAdminCourses() }
                tDef.await() to cDef.await()
            }
            _uiState.update {
                it.copy(
                    adminLoading = false,
                    adminTeachers = tRes.getOrElse { emptyList() },
                    adminCourses = cRes.getOrElse { emptyList() }
                )
            }
        }
    }

    fun addTeacher(name: String, username: String, pass: String, onDone: () -> Unit) {
        if (name.trim().isEmpty() || username.trim().isEmpty() || pass.length < 8) {
            emitToast("Lengkapi nama, pengguna, dan sandi min. 8 karakter")
            return
        }
        runMutation("Guru ditambahkan", {
            loadAdminDashboard()
            onDone()
        }, refresh = { Result.success(Unit) }) { lmsRepo.addTeacher(name, username, pass) }
    }

    fun resetTeacherPassword(id: String, pass: String, onDone: () -> Unit) {
        if (pass.length < 8) {
            emitToast("Kata sandi minimal 8 karakter")
            return
        }
        runMutation("Kata sandi direset", onDone, refresh = { Result.success(Unit) }) {
            lmsRepo.resetTeacherPassword(id, pass)
        }
    }

    fun setTeacherActive(id: String, active: Boolean) {
        runMutation(if (active) "Guru diaktifkan" else "Guru dinonaktifkan", {
            loadAdminDashboard()
        }, refresh = { Result.success(Unit) }) { lmsRepo.setTeacherActive(id, active) }
    }

    fun transferCourse(courseId: String, toTeacherId: String) {
        runMutation("Mapel dipindahkan", {
            loadAdminDashboard()
        }, refresh = { Result.success(Unit) }) { lmsRepo.transferCourse(courseId, toTeacherId) }
    }

    private fun runMutation(
        successToast: String?,
        onDone: (() -> Unit)? = null,
        refresh: suspend (User) -> Result<*> = { lmsRepo.hydrate(it) },
        block: suspend () -> Result<Unit>
    ) {
        val me = _uiState.value.currentUser ?: return
        if (!_uiState.value.isOnline) {
            emitToast("Aksi ini memerlukan koneksi internet")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            block()
                .onSuccess {
                    refresh(me)
                    if (successToast != null) emitToast(successToast)
                    onDone?.invoke()
                }
                .onFailure { emitToast(it.message ?: "Gagal menyimpan perubahan") }
            _uiState.update { it.copy(actionBusy = false) }
        }
    }
}

private data class QuadState<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
