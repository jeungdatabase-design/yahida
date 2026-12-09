package com.example.data.repository

import com.example.data.local.AnnouncementEntity
import com.example.data.local.CourseEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamQuestionEntity
import com.example.data.local.MateriEntity
import com.example.data.local.PendingActionEntity
import com.example.data.local.ProgressEntity
import com.example.data.local.ReplyEntity
import com.example.data.local.ResultEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.SubmissionEntity
import com.example.data.local.TaskEntity
import com.example.data.local.ThreadEntity
import com.example.data.local.UserEntity
import com.example.data.local.YahidaDao
import com.example.data.remote.AddTeacherRpcRequest
import com.example.data.remote.AnnouncementInsertDto
import com.example.data.remote.CourseDto
import com.example.data.remote.CourseWriteDto
import com.example.data.remote.ExamDto
import com.example.data.remote.ExamIdRpcRequest
import com.example.data.remote.ExamQuestionDto
import com.example.data.remote.ExamViewResponseDto
import com.example.data.remote.FinishExamResponseDto
import com.example.data.remote.GradeSubmissionDto
import com.example.data.remote.MateriDto
import com.example.data.remote.MateriInsertDto
import com.example.data.remote.MateriUpdateDto
import com.example.data.remote.ProfileLastCourseUpdate
import com.example.data.remote.ProfileNameUpdate
import com.example.data.remote.ProfileStudentUpdateDto
import com.example.data.remote.ProgressDto
import com.example.data.remote.RegisterStudentRpcRequest
import com.example.data.remote.ReplyInsertDto
import com.example.data.remote.ResetTeacherPassRpcRequest
import com.example.data.remote.SaveAnswerRpcRequest
import com.example.data.remote.SaveExamQuestionDto
import com.example.data.remote.SetTeacherActiveRpcRequest
import com.example.data.remote.SubmissionDto
import com.example.data.remote.SubmitTaskRpcRequest
import com.example.data.remote.SupabaseClient
import com.example.data.remote.TaskDto
import com.example.data.remote.TaskWriteDto
import com.example.data.remote.ThreadInsertDto
import com.example.data.remote.TransferCourseRpcRequest
import com.example.data.remote.UserIdRpcRequest
import com.example.domain.ContentCodec
import com.example.domain.DateUtils
import com.example.domain.model.AdminCourseSummary
import com.example.domain.model.Announcement
import com.example.domain.model.Course
import com.example.domain.model.CsvStudentRow
import com.example.domain.model.Exam
import com.example.domain.model.ExamAttempt
import com.example.domain.model.ExamQuestion
import com.example.domain.model.ExamResult
import com.example.domain.model.ExamReviewItem
import com.example.domain.model.ForumReply
import com.example.domain.model.ForumThread
import com.example.domain.model.Materi
import com.example.domain.model.Submission
import com.example.domain.model.TaskItem
import com.example.domain.model.TeacherSummary
import com.example.domain.model.User
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import retrofit2.Response

data class BulkStudentImportSummary(
    val succeeded: Int,
    val failed: List<Pair<CsvStudentRow, String>>
)

@Immutable
data class LmsSnapshot(
    val users: List<User> = emptyList(),
    val courses: List<Course> = emptyList(),
    val progressByUser: Map<String, Map<String, List<String>>> = emptyMap(),
    val tasks: List<TaskItem> = emptyList(),
    val submissions: List<Submission> = emptyList(),
    val exams: List<Exam> = emptyList(),
    val attempts: Map<String, ExamAttempt> = emptyMap(),
    val results: List<ExamResult> = emptyList(),
    val threads: List<ForumThread> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val pendingActionCount: Int = 0
)

class LmsRepository(
    private val client: SupabaseClient,
    private val dao: YahidaDao,
    private val prefs: SessionPreferences
) {
    private val api = client.api

    val snapshotFlow: Flow<LmsSnapshot> = combine(
        combine(
            dao.observeUsers(),
            dao.observeCourses(),
            dao.observeMateri(),
            dao.observeProgress(),
            dao.observeTasks()
        ) { u, c, m, p, t -> Quint(u, c, m, p, t) },
        combine(
            dao.observeSubmissions(),
            dao.observeExams(),
            dao.observeExamQuestions(),
            dao.observeExamAttempts(),
            dao.observeResults()
        ) { s, e, eq, ea, r -> Quint(s, e, eq, ea, r) },
        combine(
            dao.observeThreads(),
            dao.observeReplies(),
            dao.observeAnnouncements(),
            dao.observePendingActions()
        ) { th, rp, an, pa -> Quad(th, rp, an, pa) }
    ) { g1, g2, g3 -> Triple(g1, g2, g3) }
        .conflate()
        .map { (g1, g2, g3) ->
            val users = g1.a.map { it.toDomain() }
            // DAO queries already sort materi by pos ASC, exam_questions by pos ASC, replies by at ASC
            val materiByCourse = g1.c.groupBy { it.courseId }
            val courses = g1.b.map { ce ->
                Course(
                    id = ce.id,
                    name = ce.name,
                    cat = ce.cat,
                    kelas = ce.kelas,
                    createdAt = ce.createdAt,
                    materi = materiByCourse[ce.id].orEmpty().map { it.toDomain() },
                    isActive = ce.isActive
                )
            }
            val progMap = HashMap<String, MutableMap<String, MutableList<String>>>()
            g1.d.forEach { pe ->
                val userMap = progMap.getOrPut(pe.userId) { HashMap() }
                userMap.getOrPut(pe.courseId) { ArrayList() }.add(pe.materiId)
            }
            val tasks = g1.e.map { it.toDomain() }
            val submissions = g2.a.map { it.toDomain() }
            val qByExam = g2.c.groupBy { it.examId }
            val exams = g2.b.map { ee ->
                val qs = qByExam[ee.id].orEmpty().map {
                    ExamQuestion(id = it.id, q = it.q, o = it.options, a = it.answer)
                }
                Exam(
                    id = ee.id,
                    title = ee.title,
                    courseId = ee.courseId,
                    date = ee.dateOpen,
                    until = ee.dateUntil,
                    dur = ee.dur,
                    rev = ee.rev,
                    qcount = ee.qcount,
                    qs = qs,
                    isActive = ee.isActive,
                    isModuleTest = ee.isModuleTest
                )
            }
            val attempts = g2.d.associate { "${it.userId}_${it.examId}" to it.toDomain() }
            val results = g2.e.map { it.toDomain() }
            val repliesByThread = g3.b.groupBy { it.threadId }
            val threads = g3.a.map { te ->
                ForumThread(
                    id = te.id,
                    title = te.title,
                    body = te.body,
                    by = te.by,
                    at = te.at,
                    replies = repliesByThread[te.id].orEmpty().map { it.toDomain() }
                )
            }
            val announcements = g3.c.map { it.toDomain() }

            LmsSnapshot(
                users = users,
                courses = courses,
                progressByUser = progMap,
                tasks = tasks,
                submissions = submissions,
                exams = exams,
                attempts = attempts,
                results = results,
                threads = threads,
                announcements = announcements,
                pendingActionCount = g3.d.size
            )
        }.flowOn(Dispatchers.Default)

    private suspend fun <T> fetchAllPages(block: suspend (range: String) -> Response<List<T>>): List<T> {
        var out: MutableList<T>? = null
        var from = 0
        while (true) {
            val resp = block("$from-${from + 999}")
            if (!resp.isSuccessful) {
                throw IllegalStateException(client.parseError(resp))
            }
            val page = resp.body().orEmpty()
            if (from == 0 && page.size < 1000) return page
            val list = out ?: ArrayList<T>(page.size * 2).also { out = it }
            list.addAll(page)
            if (page.size < 1000) return list
            from += 1000
        }
    }

    suspend fun syncPendingActions(): Int {
        val pending = dao.getPendingActions()
        var synced = 0
        for (action in pending) {
            val ok = when (action.type) {
                "MARK_DONE" -> {
                    val r = runCatching {
                        api.insertProgress(
                            ProgressDto(
                                userId = action.userId,
                                materiId = action.targetId,
                                courseId = action.courseId
                            )
                        )
                    }.getOrNull()
                    r != null && (r.isSuccessful || r.code() == 409)
                }
                "UNMARK_DONE" -> {
                    val r = runCatching {
                        api.deleteProgress("eq.${action.userId}", "eq.${action.targetId}")
                    }.getOrNull()
                    r != null && r.isSuccessful
                }
                else -> true
            }
            if (ok) {
                dao.deletePendingAction(action.localId)
                synced++
            }
        }
        return synced
    }

    suspend fun hydrate(me: User): Result<User> {
        return try {
            val isGuru = me.isGuru
            val isAdmin = me.isSuperAdmin

            coroutineScope {
                // Sync pending actions in parallel with independent fetches; only progress waits on it
                val pendingSyncDef = async { syncPendingActions() }

                val coursesDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getCourses(range = range) } else null
                }
                val materiDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getMateri(range = range) } else null
                }
                val tasksDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getTasks(range = range) } else null
                }
                val examsDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getExams(range = range) } else null
                }

                val profilesDef = async {
                    if (isGuru) {
                        fetchAllPages { range -> api.getProfiles(range = range) }
                    } else {
                        val r = api.getProfileById("eq.${me.id}")
                        if (!r.isSuccessful) throw IllegalStateException(client.parseError(r))
                        r.body().orEmpty()
                    }
                }
                val directoryDef = async {
                    if (!isGuru) fetchAllPages { range -> api.getDirectory(range = range) } else emptyList()
                }
                val progressDef = async {
                    pendingSyncDef.await()
                    if (!isAdmin) fetchAllPages { range -> api.getProgress(range = range) } else null
                }
                val submissionsDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getSubmissions(range = range) } else null
                }
                val examQuestionsDef = async {
                    if (isGuru && !isAdmin) fetchAllPages { range -> api.getExamQuestions(range = range) } else null
                }
                val attemptsDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getExamAttempts(range = range) } else null
                }
                val resultsDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getResults(range = range) } else null
                }
                val threadsDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getThreads(range = range) } else null
                }
                val repliesDef = async {
                    if (!isAdmin) fetchAllPages { range -> api.getReplies(range = range) } else null
                }
                val announcementsDef = async {
                    fetchAllPages { range -> api.getAnnouncements(range = range) }
                }

                // Phase 1: Write core teaching entities (Courses, Materi, Tasks, Exams) immediately
                // so teacher & student Modul/Tugas/Ujian screens render without waiting for heavy tables.
                if (!isAdmin) {
                    val courses = coursesDef.await()
                    val materi = materiDef.await()
                    val tasks = tasksDef.await()
                    val exams = examsDef.await()
                    dao.replaceCoreTeachingData(
                        courses = courses?.map { it.toEntity() },
                        materi = materi?.map { it.toEntity() },
                        tasks = tasks?.map { it.toEntity() },
                        exams = exams?.map { it.toEntity() }
                    )
                }

                // Phase 2: Commit remaining tables as they finish
                val profiles = profilesDef.await()
                val directory = directoryDef.await()
                val progress = progressDef.await()
                val submissions = submissionsDef.await()
                val examQuestions = examQuestionsDef.await()
                val attempts = attemptsDef.await()
                val results = resultsDef.await()
                val threads = threadsDef.await()
                val replies = repliesDef.await()
                val announcements = announcementsDef.await()

                val updatedMe = profiles.firstOrNull { it.id == me.id }?.toUser() ?: me
                prefs.updateCachedUser(updatedMe)

                val userEntities = if (isGuru) {
                    profiles.map { it.toUser().toEntity() }
                } else {
                    val list = directory.map {
                        UserEntity(
                            id = it.id,
                            role = it.role,
                            name = it.name,
                            nis = "",
                            kelas = "",
                            status = "active",
                            email = "",
                            mustChange = false,
                            isAdmin = false,
                            lastCourse = null
                        )
                    }.toMutableList()
                    if (list.none { it.id == updatedMe.id }) {
                        list.add(updatedMe.toEntity())
                    } else {
                        val idx = list.indexOfFirst { it.id == updatedMe.id }
                        if (idx >= 0) list[idx] = updatedMe.toEntity()
                    }
                    list
                }

                dao.replaceSecondarySyncedData(
                    users = userEntities,
                    progress = progress?.map {
                        ProgressEntity(userId = it.userId, courseId = it.courseId, materiId = it.materiId)
                    },
                    submissions = submissions?.map { it.toEntity() },
                    examQuestions = examQuestions?.map { it.toEntity() },
                    examAttempts = attempts?.map {
                        ExamAttemptEntity(
                            examId = it.examId,
                            userId = it.userId,
                            startedAt = DateUtils.parseIsoMillis(it.startedAt),
                            ans = it.ans.orEmpty().mapNotNull { (k, v) ->
                                k.toIntOrNull()?.let { idx -> idx to v }
                            }.toMap()
                        )
                    },
                    results = results?.mapIndexed { idx, r ->
                        ResultEntity(
                            id = r.id ?: "${r.examId}_${r.userId}_$idx",
                            examId = r.examId,
                            userId = r.userId,
                            score = r.score,
                            ok = r.ok,
                            total = r.total,
                            at = DateUtils.parseIsoMillis(r.at),
                            rv = r.rv?.map { ExamReviewItem(it.q, it.o, it.a, it.p) }
                        )
                    },
                    threads = threads?.map {
                        ThreadEntity(
                            id = it.id,
                            title = it.title,
                            body = it.body.orEmpty(),
                            by = it.by,
                            at = DateUtils.parseIsoMillis(it.at)
                        )
                    },
                    replies = replies?.map {
                        ReplyEntity(
                            id = it.id,
                            threadId = it.threadId,
                            by = it.by,
                            text = it.text.orEmpty(),
                            at = DateUtils.parseIsoMillis(it.at)
                        )
                    },
                    announcements = announcements.map {
                        AnnouncementEntity(
                            id = it.id,
                            title = it.title,
                            body = it.body.orEmpty(),
                            at = DateUtils.parseIsoMillis(it.at),
                            by = it.by
                        )
                    }
                )
                prefs.updateLastSync(System.currentTimeMillis())
                Result.success(updatedMe)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ===== Targeted Fast Refreshers =====
    suspend fun refreshCoursesAndMateri(): Result<Unit> = runCatching {
        coroutineScope {
            val cDef = async { fetchAllPages { api.getCourses(range = it) } }
            val mDef = async { fetchAllPages { api.getMateri(range = it) } }
            dao.replaceCoursesAndMateri(
                courses = cDef.await().map { it.toEntity() },
                materi = mDef.await().map { it.toEntity() }
            )
            prefs.updateLastSync(System.currentTimeMillis())
        }
    }

    suspend fun refreshTasksAndSubmissions(): Result<Unit> = runCatching {
        coroutineScope {
            val tDef = async { fetchAllPages { api.getTasks(range = it) } }
            val sDef = async { fetchAllPages { api.getSubmissions(range = it) } }
            dao.replaceTasksAndSubmissions(
                tasks = tDef.await().map { it.toEntity() },
                submissions = sDef.await().map { it.toEntity() }
            )
            prefs.updateLastSync(System.currentTimeMillis())
        }
    }

    suspend fun refreshExamsAndQuestions(isGuru: Boolean): Result<Unit> = runCatching {
        coroutineScope {
            val eDef = async { fetchAllPages { api.getExams(range = it) } }
            val qDef = async {
                if (isGuru) fetchAllPages { api.getExamQuestions(range = it) } else null
            }
            dao.replaceExamsAndQuestions(
                exams = eDef.await().map { it.toEntity() },
                examQuestions = qDef.await()?.map { it.toEntity() }
            )
            prefs.updateLastSync(System.currentTimeMillis())
        }
    }

    suspend fun refreshThreadsAndReplies(): Result<Unit> = runCatching {
        coroutineScope {
            val tDef = async { fetchAllPages { api.getThreads(range = it) } }
            val rDef = async { fetchAllPages { api.getReplies(range = it) } }
            dao.replaceThreadsAndReplies(
                threads = tDef.await().map {
                    ThreadEntity(
                        id = it.id,
                        title = it.title,
                        body = it.body.orEmpty(),
                        by = it.by,
                        at = DateUtils.parseIsoMillis(it.at)
                    )
                },
                replies = rDef.await().map {
                    ReplyEntity(
                        id = it.id,
                        threadId = it.threadId,
                        by = it.by,
                        text = it.text.orEmpty(),
                        at = DateUtils.parseIsoMillis(it.at)
                    )
                }
            )
        }
    }

    suspend fun refreshAnnouncements(): Result<Unit> = runCatching {
        val list = fetchAllPages { api.getAnnouncements(range = it) }
        dao.replaceAnnouncements(
            list.map {
                AnnouncementEntity(
                    id = it.id,
                    title = it.title,
                    body = it.body.orEmpty(),
                    at = DateUtils.parseIsoMillis(it.at),
                    by = it.by
                )
            }
        )
    }

    suspend fun refreshUsers(me: User): Result<User> = runCatching {
        val profiles = if (me.isGuru) {
            fetchAllPages { api.getProfiles(range = it) }
        } else {
            val r = api.getProfileById("eq.${me.id}")
            if (!r.isSuccessful) throw IllegalStateException(client.parseError(r))
            r.body().orEmpty()
        }
        val updatedMe = profiles.firstOrNull { it.id == me.id }?.toUser() ?: me
        prefs.updateCachedUser(updatedMe)
        if (me.isGuru) {
            dao.replaceUsers(profiles.map { it.toUser().toEntity() })
        }
        updatedMe
    }

    // ===== Profile =====
    suspend fun updateProfileName(userId: String, name: String): Result<Unit> = runApi {
        val resp = api.updateProfileName("eq.$userId", ProfileNameUpdate(name.trim()))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun updateLastCourse(userId: String, courseId: String) {
        runCatching { api.updateLastCourse("eq.$userId", ProfileLastCourseUpdate(courseId)) }
    }

    // ===== Courses & Materi =====
    suspend fun saveCourse(
        id: String?,
        name: String,
        cat: String,
        kelas: String,
        isActive: Boolean = true
    ): Result<Unit> = runApi {
        val encodedName = ContentCodec.encodeCourseName(name, isActive)
        val body = CourseWriteDto(name = encodedName, cat = cat, kelas = kelas)
        val resp = if (id == null) {
            api.insertCourse(body)
        } else {
            api.updateCourse("eq.$id", body)
        }
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun setCourseActive(course: Course, active: Boolean): Result<Unit> {
        dao.setCourseActiveLocal(course.id, active)
        val res = saveCourse(
            id = course.id,
            name = course.name,
            cat = course.cat,
            kelas = course.kelas,
            isActive = active
        )
        if (res.isFailure) {
            dao.setCourseActiveLocal(course.id, course.isActive)
        }
        return res
    }

    suspend fun deleteCourse(id: String): Result<Unit> = runApi {
        val resp = api.deleteCourse("eq.$id")
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun saveMateri(
        courseId: String,
        materiId: String?,
        title: String,
        body: String,
        video: String,
        pdf: String,
        slideUrl: String = "",
        imageUrl: String = "",
        audioUrl: String = "",
        isActive: Boolean = true,
        nextPos: Int
    ): Result<String?> = runApi {
        val encodedBody = ContentCodec.encodeMateriBody(
            body = body,
            slideUrl = slideUrl,
            imageUrl = imageUrl,
            audioUrl = audioUrl,
            isActive = isActive
        )
        if (materiId == null) {
            val resp = api.insertMateri(
                MateriInsertDto(
                    title = title.trim(),
                    body = encodedBody,
                    video = video.trim(),
                    pdf = pdf.trim(),
                    courseId = courseId,
                    pos = nextPos
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
            resp.body()?.firstOrNull()?.id
        } else {
            val resp = api.updateMateri(
                "eq.$materiId",
                MateriUpdateDto(
                    title = title.trim(),
                    body = encodedBody,
                    video = video.trim(),
                    pdf = pdf.trim()
                )
            )
            if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
            materiId
        }
    }

    suspend fun setMateriActive(materi: Materi, active: Boolean): Result<String?> {
        dao.setMateriActiveLocal(materi.id, active)
        val res = saveMateri(
            courseId = materi.courseId,
            materiId = materi.id,
            title = materi.title,
            body = materi.body,
            video = materi.video,
            pdf = materi.pdf,
            slideUrl = materi.slideUrl,
            imageUrl = materi.imageUrl,
            audioUrl = materi.audioUrl,
            isActive = active,
            nextPos = materi.pos
        )
        if (res.isFailure) {
            dao.setMateriActiveLocal(materi.id, materi.isActive)
        }
        return res
    }

    suspend fun deleteMateri(materiId: String): Result<Unit> = runApi {
        val resp = api.deleteMateri("eq.$materiId")
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    // ===== Progress (Offline-first optimistic + sync queue!) =====
    suspend fun toggleMateriDone(
        userId: String,
        courseId: String,
        materiId: String,
        currentlyDone: Boolean,
        isOnline: Boolean
    ): Result<Boolean> {
        // Optimistic Room update immediately so UI is instant even offline
        if (currentlyDone) {
            dao.deleteProgress(userId, materiId)
        } else {
            dao.upsertProgress(ProgressEntity(userId, courseId, materiId))
        }

        if (!isOnline) {
            dao.deletePendingProgressFor(userId, materiId)
            dao.insertPendingAction(
                PendingActionEntity(
                    type = if (currentlyDone) "UNMARK_DONE" else "MARK_DONE",
                    userId = userId,
                    courseId = courseId,
                    targetId = materiId
                )
            )
            return Result.success(true) // Queued offline
        }

        return try {
            val resp = if (currentlyDone) {
                api.deleteProgress("eq.$userId", "eq.$materiId")
            } else {
                api.insertProgress(ProgressDto(userId = userId, materiId = materiId, courseId = courseId))
            }
            if (!resp.isSuccessful && resp.code() != 409) {
                // Revert local optimistic state if server rejected
                if (currentlyDone) {
                    dao.upsertProgress(ProgressEntity(userId, courseId, materiId))
                } else {
                    dao.deleteProgress(userId, materiId)
                }
                Result.failure(IllegalStateException(client.parseError(resp)))
            } else {
                Result.success(false)
            }
        } catch (e: Exception) {
            // Network dropped mid-flight: queue in Room so it syncs later
            dao.deletePendingProgressFor(userId, materiId)
            dao.insertPendingAction(
                PendingActionEntity(
                    type = if (currentlyDone) "UNMARK_DONE" else "MARK_DONE",
                    userId = userId,
                    courseId = courseId,
                    targetId = materiId
                )
            )
            Result.success(true)
        }
    }

    // ===== Tasks & Submissions =====
    suspend fun saveTask(
        id: String?,
        title: String,
        courseId: String,
        due: String,
        desc: String,
        late: Boolean
    ): Result<Unit> = runApi {
        val dto = TaskWriteDto(title = title.trim(), courseId = courseId, due = due, descr = desc, late = late)
        val resp = if (id == null) api.insertTask(dto) else api.updateTask("eq.$id", dto)
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun setTaskActive(task: TaskItem, active: Boolean): Result<Unit> {
        val parsed = ContentCodec.parseTaskContent(task.desc)
        val encodedDescr = ContentCodec.encodeTaskDesc(
            cleanDesc = parsed.cleanDesc,
            videoLink = parsed.videoLink,
            isActive = active
        )
        dao.setTaskActiveLocal(task.id, active, encodedDescr)
        val res = saveTask(
            id = task.id,
            title = task.title,
            courseId = task.courseId,
            due = task.due,
            desc = encodedDescr,
            late = task.late
        )
        if (res.isFailure) {
            dao.setTaskActiveLocal(task.id, task.isActive, task.desc)
        }
        return res
    }

    suspend fun deleteTask(id: String): Result<Unit> = runApi {
        val resp = api.deleteTask("eq.$id")
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun submitTask(taskId: String, text: String): Result<Unit> = runApi {
        val resp = api.submitTask(SubmitTaskRpcRequest(taskId = taskId, text = text))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun gradeSubmission(submissionId: String, grade: Int, feedback: String): Result<Unit> = runApi {
        val safeGrade = grade.coerceIn(0, 100)
        val resp = api.gradeSubmission("eq.$submissionId", GradeSubmissionDto(safeGrade, feedback))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    // ===== Exams & CBT =====
    suspend fun saveExam(
        id: String?,
        title: String,
        courseId: String,
        openDate: String,
        untilDate: String?,
        dur: Int,
        rev: Boolean,
        questions: List<ExamQuestion>?,
        isModuleTest: Boolean = false
    ): Result<Unit> = runApi {
        val encodedTitle = ContentCodec.encodeExamTitle(title, isModuleTest)
        val body = client.buildSaveExamBody(
            id = id,
            title = encodedTitle,
            courseId = courseId,
            openDate = openDate,
            untilDate = untilDate,
            dur = dur.coerceAtLeast(1),
            rev = rev,
            qs = questions?.map { SaveExamQuestionDto(q = it.q, o = it.o, a = it.a) }
        )
        val resp = api.saveExam(body)
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun setExamActive(exam: Exam, active: Boolean): Result<Unit> {
        val nextOpen = if (active) DateUtils.todayIso() else "2000-01-01"
        val nextUntil = if (active) "" else "2000-01-01"
        dao.setExamActiveLocal(exam.id, active, nextOpen, nextUntil)
        val res = saveExam(
            id = exam.id,
            title = exam.title,
            courseId = exam.courseId,
            openDate = nextOpen,
            untilDate = if (active) null else "2000-01-01",
            dur = exam.dur,
            rev = exam.rev,
            questions = null,
            isModuleTest = exam.isModuleTest
        )
        if (res.isFailure) {
            dao.setExamActiveLocal(exam.id, exam.isActive, exam.date, exam.until)
        }
        return res
    }

    suspend fun deleteExam(id: String): Result<Unit> = runApi {
        val resp = api.deleteExam("eq.$id")
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun beginExam(examId: String): Result<Unit> = runApi {
        val resp = api.beginExam(ExamIdRpcRequest(examId))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun fetchExamView(examId: String): Result<ExamViewResponseDto> = runApi {
        val resp = api.examView(ExamIdRpcRequest(examId))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
        resp.body() ?: throw IllegalStateException("Ujian tidak tersedia")
    }

    suspend fun saveExamAnswer(examId: String, index: Int, choice: Int): Result<Unit> = runApi {
        val resp = api.saveAnswer(SaveAnswerRpcRequest(examId, index, choice))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun finishExam(examId: String): Result<FinishExamResponseDto?> = runApi {
        val resp = api.finishExam(ExamIdRpcRequest(examId))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
        resp.body()
    }

    suspend fun loadResultReview(examId: String, userId: String? = null): Result<Unit> = runApi {
        val resp = if (userId != null) {
            api.getResultReviewForExamUser("eq.$examId", "eq.$userId")
        } else {
            api.getResultReviewForExam("eq.$examId")
        }
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
        resp.body().orEmpty().forEach { r ->
            dao.updateResultReview(
                examId = r.examId,
                userId = r.userId,
                rv = r.rv?.map { ExamReviewItem(it.q, it.o, it.a, it.p) }
            )
        }
    }

    // ===== Threads & Announcements =====
    suspend fun createThread(title: String, body: String, byUserId: String): Result<String?> = runApi {
        val resp = api.insertThread(ThreadInsertDto(title = title.trim(), body = body, by = byUserId))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
        resp.body()?.firstOrNull()?.id
    }

    suspend fun deleteThread(id: String): Result<Unit> = runApi {
        val resp = api.deleteThread("eq.$id")
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun replyThread(threadId: String, userId: String, text: String): Result<Unit> = runApi {
        val resp = api.insertReply(ReplyInsertDto(threadId = threadId, by = userId, text = text))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun createAnnouncement(title: String, body: String, userId: String): Result<Unit> = runApi {
        val resp = api.insertAnnouncement(AnnouncementInsertDto(title = title.trim(), body = body, by = userId))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> = runApi {
        val resp = api.deleteAnnouncement("eq.$id")
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    // ===== Students & Teachers =====
    suspend fun approveStudent(id: String): Result<Unit> = runApi {
        val resp = api.adminApprove(UserIdRpcRequest(id))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun addStudent(name: String, nis: String, kelas: String, pass: String): Result<Unit> = runApi {
        val resp = api.adminAddStudent(RegisterStudentRpcRequest(name.trim(), nis.trim(), kelas, pass))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun editStudent(
        studentId: String,
        oldStatus: String,
        name: String,
        nis: String,
        kelas: String,
        status: String
    ): Result<Unit> = runApi {
        if (oldStatus == "pending" && status == "active") {
            val approveResp = api.adminApprove(UserIdRpcRequest(studentId))
            if (!approveResp.isSuccessful) throw IllegalStateException(client.parseError(approveResp))
        }
        val resp = api.updateStudentProfile(
            "eq.$studentId",
            ProfileStudentUpdateDto(
                name = name.trim(),
                nis = nis.trim(),
                kelas = kelas,
                status = status
            )
        )
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
        if (resp.body().isNullOrEmpty()) {
            throw IllegalStateException("Profil siswa tidak dapat diubah (dibatasi hak akses server)")
        }
    }

    suspend fun bulkAddStudents(
        rows: List<CsvStudentRow>,
        onProgress: (done: Int, total: Int) -> Unit
    ): BulkStudentImportSummary {
        var okCount = 0
        val failed = mutableListOf<Pair<CsvStudentRow, String>>()
        var processed = 0
        coroutineScope {
            rows.chunked(4).forEach { batch ->
                val results = batch.map { row ->
                    async { row to addStudent(row.name, row.nis, row.kelas, row.password) }
                }.awaitAll()
                results.forEach { (row, r) ->
                    if (r.isSuccess) {
                        okCount++
                    } else {
                        failed.add(row to (r.exceptionOrNull()?.message ?: "Gagal menambahkan"))
                    }
                    processed++
                }
                onProgress(processed, rows.size)
            }
        }
        return BulkStudentImportSummary(succeeded = okCount, failed = failed)
    }

    suspend fun resetStudentPassword(id: String): Result<Unit> = runApi {
        val resp = api.adminResetStudentPassword(UserIdRpcRequest(id))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun deleteStudent(id: String): Result<Unit> = runApi {
        val resp = api.adminDeleteStudent(UserIdRpcRequest(id))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun listAdminTeachers(): Result<List<TeacherSummary>> = runApi {
        val resp = api.adminListTeachers()
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
        resp.body().orEmpty().map {
            TeacherSummary(
                teacherId = it.teacherId,
                name = it.name,
                username = it.username,
                status = it.status,
                isAdmin = it.isAdmin,
                courseCount = it.courseCount
            )
        }
    }

    suspend fun listAdminCourses(): Result<List<AdminCourseSummary>> = runApi {
        val resp = api.adminListCourses()
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
        resp.body().orEmpty().map {
            AdminCourseSummary(
                courseId = it.courseId,
                name = it.name,
                kelas = it.kelas,
                ownerId = it.ownerId,
                ownerName = it.ownerName
            )
        }
    }

    suspend fun addTeacher(name: String, username: String, pass: String): Result<Unit> = runApi {
        val resp = api.adminAddTeacher(AddTeacherRpcRequest(name.trim(), username.trim(), pass))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun resetTeacherPassword(id: String, pass: String): Result<Unit> = runApi {
        val resp = api.adminResetTeacherPassword(ResetTeacherPassRpcRequest(id, pass))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun setTeacherActive(id: String, active: Boolean): Result<Unit> = runApi {
        val resp = api.adminSetTeacherActive(SetTeacherActiveRpcRequest(id, active))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    suspend fun transferCourse(courseId: String, toTeacherId: String): Result<Unit> = runApi {
        val resp = api.adminTransferCourse(TransferCourseRpcRequest(courseId, toTeacherId))
        if (!resp.isSuccessful) throw IllegalStateException(client.parseError(resp))
    }

    private inline fun <T> runApi(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

private fun UserEntity.toDomain() = User(
    id = id,
    role = role,
    name = name,
    nis = nis,
    kelas = kelas,
    status = status,
    email = email,
    mustChange = mustChange,
    isAdmin = isAdmin,
    lastCourse = lastCourse
)

private fun User.toEntity() = UserEntity(
    id = id,
    role = role,
    name = name,
    nis = nis,
    kelas = kelas,
    status = status,
    email = email,
    mustChange = mustChange,
    isAdmin = isAdmin,
    lastCourse = lastCourse
)

private fun MateriEntity.toDomain() = Materi(
    id = id,
    courseId = courseId,
    pos = pos,
    title = title,
    body = body,
    video = video,
    pdf = pdf,
    pdfName = pdfName,
    slideUrl = slideUrl,
    imageUrl = imageUrl,
    audioUrl = audioUrl,
    isActive = isActive
)

private fun TaskEntity.toDomain() = TaskItem(
    id = id,
    title = title,
    courseId = courseId,
    due = due,
    desc = descr,
    late = late,
    isActive = isActive
)

private fun SubmissionEntity.toDomain() = Submission(
    id = id,
    taskId = taskId,
    userId = userId,
    text = text,
    at = at,
    grade = grade,
    fb = fb
)

private fun ExamAttemptEntity.toDomain() = ExamAttempt(
    examId = examId,
    userId = userId,
    startedAt = startedAt,
    ans = ans
)

private fun ResultEntity.toDomain() = ExamResult(
    id = id,
    examId = examId,
    userId = userId,
    score = score,
    ok = ok,
    total = total,
    at = at,
    rv = rv
)

private fun ReplyEntity.toDomain() = ForumReply(
    id = id,
    threadId = threadId,
    by = by,
    text = text,
    at = at
)

private fun AnnouncementEntity.toDomain() = Announcement(
    id = id,
    title = title,
    body = body,
    at = at,
    by = by
)

private fun CourseDto.toEntity(): CourseEntity {
    val (cleanName, active) = ContentCodec.parseCourseName(name)
    return CourseEntity(
        id = id,
        name = cleanName,
        cat = cat,
        kelas = kelas,
        createdAt = DateUtils.parseIsoMillis(createdAt),
        isActive = active
    )
}

private fun MateriDto.toEntity(): MateriEntity {
    val parsed = ContentCodec.parseMateriBody(body)
    return MateriEntity(
        id = id,
        courseId = courseId,
        pos = pos ?: 0,
        title = title,
        body = parsed.cleanBody,
        video = video.orEmpty(),
        pdf = pdf.orEmpty(),
        pdfName = pdfName.orEmpty(),
        slideUrl = parsed.slideUrl,
        imageUrl = parsed.imageUrl,
        audioUrl = parsed.audioUrl,
        isActive = parsed.isActive
    )
}

private fun TaskDto.toEntity(): TaskEntity {
    val parsed = ContentCodec.parseTaskContent(descr)
    return TaskEntity(
        id = id,
        title = title,
        courseId = courseId,
        due = due,
        descr = descr.orEmpty(),
        late = late ?: false,
        isActive = parsed.isActive
    )
}

private fun SubmissionDto.toEntity() = SubmissionEntity(
    id = id,
    taskId = taskId,
    userId = userId,
    text = text.orEmpty(),
    at = DateUtils.parseIsoMillis(at),
    grade = grade,
    fb = fb.orEmpty()
)

private fun ExamDto.toEntity(): ExamEntity {
    val isPaused = dateOpen == "2000-01-01" && dateUntil == "2000-01-01"
    val (cleanTitle, isModuleTest) = ContentCodec.parseExamTitle(title)
    return ExamEntity(
        id = id,
        title = cleanTitle,
        courseId = courseId,
        dateOpen = dateOpen,
        dateUntil = dateUntil.orEmpty(),
        dur = dur,
        rev = rev ?: false,
        qcount = qcount ?: 0,
        isActive = !isPaused,
        isModuleTest = isModuleTest
    )
}

private fun ExamQuestionDto.toEntity() = ExamQuestionEntity(
    id = id,
    examId = examId,
    pos = pos ?: 0,
    q = q,
    options = options,
    answer = answer
)
