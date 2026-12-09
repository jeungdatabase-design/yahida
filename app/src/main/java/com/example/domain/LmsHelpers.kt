package com.example.domain

import com.example.data.repository.LmsSnapshot
import com.example.domain.model.AppDestination
import com.example.domain.model.Course
import com.example.domain.model.Exam
import com.example.domain.model.ExamQuestion
import com.example.domain.model.ExamResult
import com.example.domain.model.Materi
import com.example.domain.model.NotificationItem
import com.example.domain.model.RekapRow
import com.example.domain.model.Submission
import com.example.domain.model.TaskItem
import com.example.domain.model.User
import androidx.compose.runtime.Immutable

object LmsHelpers {

    private val BLOCK_SPLIT_REGEX = Regex("\\n\\s*\\n")
    private val OPTION_LINE_REGEX = Regex("^([A-Ea-e])[.)]\\s*(.+)$")
    private val ANSWER_LINE_REGEX = Regex("^jawaban\\s*[:=]\\s*([A-Ea-e])", RegexOption.IGNORE_CASE)

    private val YOUTUBE_ID_REGEX = Regex("(?:youtube\\.com/(?:watch\\?(?:.*&)?v=|embed/|shorts/|live/)|youtu\\.be/)([\\w-]{11})")
    private val VIMEO_URL_REGEX = Regex("vimeo\\.com/(?:video/)?(\\d+)", RegexOption.IGNORE_CASE)
    private val VIDEO_EXT_REGEX = Regex("\\.(mp4|webm|ogg|m4v|3gp)(\\?.*)?$", RegexOption.IGNORE_CASE)
    private val IMAGE_EXT_REGEX = Regex("\\.(png|jpe?g|webp|gif|bmp)(\\?.*)?$", RegexOption.IGNORE_CASE)
    private val AUDIO_EXT_REGEX = Regex("\\.(mp3|wav|m4a|aac|flac|opus)(\\?.*)?$", RegexOption.IGNORE_CASE)

    private val TASK_LINK_REGEX = Regex("(?:@link:\\s*)?(https?://[^\\s<>\"'`]+)", RegexOption.IGNORE_CASE)
    private val STANDALONE_LINK_LINE_REGEX = Regex("^(?:@link:\\s*)?https?://\\S+$", RegexOption.IGNORE_CASE)
    private val STATUS_META_LINE_REGEX = Regex("^\\[Status]\\s*:.*$", RegexOption.IGNORE_CASE)
    private val AT_LINK_PREFIX_REGEX = Regex("@link:\\s*(https?://)", RegexOption.IGNORE_CASE)

    fun visibleCourses(snapshot: LmsSnapshot, me: User): List<Course> =
        if (me.isGuru) snapshot.courses
        else snapshot.courses.filter { c -> c.isActive && c.kelas == me.kelas }

    fun activeMateriList(course: Course, isGuru: Boolean): List<Materi> =
        if (isGuru) course.materi else course.materi.filter { it.isActive }

    fun courseName(snapshot: LmsSnapshot, courseId: String): String =
        snapshot.courses.firstOrNull { it.id == courseId }?.name ?: "-"

    fun userName(snapshot: LmsSnapshot, userId: String): String =
        snapshot.users.firstOrNull { it.id == userId }?.name ?: "Pengguna"

    fun doneMateriIds(snapshot: LmsSnapshot, userId: String, courseId: String): Set<String> =
        snapshot.progressByUser[userId]?.get(courseId)?.toSet() ?: emptySet()

    fun courseProgressPct(snapshot: LmsSnapshot, userId: String, course: Course): Int {
        var activeCount = 0
        val doneList = snapshot.progressByUser[userId]?.get(course.id)
        if (doneList.isNullOrEmpty()) return 0
        val doneSet = if (doneList.size <= 4) null else doneList.toHashSet()
        var validDone = 0
        for (m in course.materi) {
            if (m.isActive) {
                activeCount++
                val isDone = if (doneSet != null) m.id in doneSet else doneList.contains(m.id)
                if (isDone) validDone++
            }
        }
        if (activeCount == 0) return 0
        return ((validDone.toFloat() / activeCount) * 100f).toInt().coerceIn(0, 100)
    }

    fun firstUnlockedMateriIndex(snapshot: LmsSnapshot, userId: String, course: Course): Int {
        val activeMateri = course.materi.filter { it.isActive }
        val doneSet = doneMateriIds(snapshot, userId, course.id)
        val idx = activeMateri.indexOfFirst { it.id !in doneSet }
        return if (idx < 0) activeMateri.size else idx
    }

    fun visibleTasks(snapshot: LmsSnapshot, me: User): List<TaskItem> {
        val courseIds = visibleCourses(snapshot, me).mapTo(HashSet()) { it.id }
        return snapshot.tasks
            .filter { it.courseId in courseIds && (me.isGuru || it.isActive) }
            .sortedBy { it.due }
    }

    fun visibleExams(snapshot: LmsSnapshot, me: User): List<Exam> {
        val courseIds = visibleCourses(snapshot, me).mapTo(HashSet()) { it.id }
        val matching = snapshot.exams.filter { it.courseId in courseIds && !it.isModuleTest }
        return if (me.isGuru) {
            matching.sortedWith(compareBy<Exam> { it.title.lowercase() }.thenBy { it.id })
        } else {
            matching.sortedBy { it.date }
        }
    }

    fun moduleTestsForCourse(snapshot: LmsSnapshot, courseId: String, isGuru: Boolean): List<Exam> {
        val matching = snapshot.exams.filter {
            it.isModuleTest && it.courseId == courseId && (isGuru || it.isActive)
        }
        return if (isGuru) {
            matching.sortedWith(compareBy<Exam> { it.title.lowercase() }.thenBy { it.id })
        } else {
            matching.sortedBy { it.date }
        }
    }

    fun moduleMateriDoneAndTotal(snapshot: LmsSnapshot, userId: String, course: Course): Pair<Int, Int> {
        val activeMateri = course.materi.filter { it.isActive }
        if (activeMateri.isEmpty()) return 0 to 0
        val doneSet = doneMateriIds(snapshot, userId, course.id)
        val doneCount = activeMateri.count { it.id in doneSet }
        return doneCount to activeMateri.size
    }

    fun isModuleMateriCompleted(snapshot: LmsSnapshot, userId: String, course: Course): Boolean {
        val (done, total) = moduleMateriDoneAndTotal(snapshot, userId, course)
        return total > 0 && done >= total
    }

    fun mySubmission(snapshot: LmsSnapshot, taskId: String, userId: String): Submission? =
        snapshot.submissions.firstOrNull { it.taskId == taskId && it.userId == userId }

    fun myExamResult(snapshot: LmsSnapshot, examId: String, userId: String): ExamResult? =
        snapshot.results.firstOrNull { it.examId == examId && it.userId == userId }

    fun pendingTasks(snapshot: LmsSnapshot, me: User): List<TaskItem> {
        val submittedTaskIds = snapshot.submissions
            .asSequence()
            .filter { it.userId == me.id }
            .mapTo(HashSet()) { it.taskId }
        return visibleTasks(snapshot, me).filter { it.id !in submittedTaskIds }
    }

    fun pendingExams(snapshot: LmsSnapshot, me: User): List<Exam> {
        val today = DateUtils.todayIso()
        val doneExamIds = snapshot.results
            .asSequence()
            .filter { it.userId == me.id }
            .mapTo(HashSet()) { it.examId }
        return visibleExams(snapshot, me).filter { ex ->
            ex.isActive &&
                ex.id !in doneExamIds &&
                !(ex.until.isNotBlank() && ex.until < today)
        }
    }

    fun ungradedSubmissions(snapshot: LmsSnapshot): List<Submission> {
        val validTaskIds = snapshot.tasks.mapTo(HashSet()) { it.id }
        return snapshot.submissions.filter { it.grade == null && it.taskId in validTaskIds }
    }

    fun isExamOpen(exam: Exam, today: String = DateUtils.todayIso()): Boolean =
        exam.isActive && exam.date <= today && (exam.until.isBlank() || today <= exam.until)

    fun isExamUsed(snapshot: LmsSnapshot, examId: String): Boolean =
        snapshot.results.any { it.examId == examId } ||
            snapshot.attempts.keys.any { it.endsWith("_$examId") }

    fun buildNotifications(snapshot: LmsSnapshot, me: User): Pair<List<NotificationItem>, Int> {
        val list = mutableListOf<NotificationItem>()
        var badge = 0
        val today = DateUtils.todayIso()

        if (me.isGuru) {
            val validTaskIds = snapshot.tasks.mapTo(HashSet()) { it.id }
            val ungradedCount = snapshot.submissions.count { it.grade == null && it.taskId in validTaskIds }
            val pendingStudentCount = snapshot.users.count { it.isSiswa && it.isPending }
            badge = ungradedCount + pendingStudentCount
            if (pendingStudentCount > 0) {
                list.add(
                    NotificationItem(
                        title = "Pendaftaran siswa",
                        subtitle = "$pendingStudentCount akun menunggu persetujuan",
                        destination = AppDestination.SISWA
                    )
                )
            }
            if (ungradedCount > 0 && !me.isSuperAdmin) {
                list.add(
                    NotificationItem(
                        title = "Tugas perlu dinilai",
                        subtitle = "$ungradedCount pengumpulan menunggu nilai",
                        destination = AppDestination.TUGAS
                    )
                )
            }
        } else {
            val pTasks = pendingTasks(snapshot, me)
            pTasks.forEach { t ->
                badge++
                val prefix = if (t.due < today) "Lewat tenggat · " else "Tenggat "
                list.add(
                    NotificationItem(
                        title = t.title,
                        subtitle = prefix + DateUtils.formatShortDate(t.due),
                        destination = AppDestination.TUGAS
                    )
                )
            }
            val pExams = pendingExams(snapshot, me)
            pExams.forEach { e ->
                badge++
                val sub = if (e.date <= today) "Ujian sudah dibuka" else "Dibuka ${DateUtils.formatShortDate(e.date)}"
                list.add(
                    NotificationItem(
                        title = e.title,
                        subtitle = sub,
                        destination = AppDestination.UJIAN
                    )
                )
            }
        }

        snapshot.announcements
            .sortedByDescending { it.at }
            .take(2)
            .forEach { a ->
                list.add(
                    NotificationItem(
                        title = a.title,
                        subtitle = "Pengumuman · ${DateUtils.formatTimestamp(a.at)}",
                        destination = AppDestination.PENGUMUMAN
                    )
                )
            }

        return list to badge
    }

    /**
     * Parses question blocks matching the HTML format:
     * Question line
     * A. Option 1
     * B. Option 2
     * ...
     * Jawaban: B
     */
    fun parseExamQuestions(rawText: String): Pair<List<ExamQuestion>, Int> {
        val blocks = rawText.trim().split(BLOCK_SPLIT_REGEX).filter { it.isNotBlank() }

        val parsed = blocks.mapNotNull { block ->
            val lines = block.trim().split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) return@mapNotNull null
            val qText = lines[0]
            val opts = mutableListOf<String>()
            var ansIdx = -1
            for (i in 1 until lines.size) {
                val line = lines[i]
                val optMatch = OPTION_LINE_REGEX.find(line)
                if (optMatch != null) {
                    opts.add(optMatch.groupValues[2].trim())
                } else {
                    val ansMatch = ANSWER_LINE_REGEX.find(line)
                    if (ansMatch != null) {
                        val letter = ansMatch.groupValues[1].uppercase()[0]
                        ansIdx = "ABCDE".indexOf(letter)
                    }
                }
            }
            if (qText.isNotEmpty() && opts.size >= 2 && ansIdx in opts.indices) {
                ExamQuestion(q = qText, o = opts, a = ansIdx)
            } else {
                null
            }
        }
        return parsed to blocks.size
    }

    fun formatQuestionsToText(questions: List<ExamQuestion>): String {
        return questions.joinToString("\n\n") { q ->
            val opts = q.o.mapIndexed { idx, opt ->
                val letter = "ABCDE".getOrNull(idx) ?: '?'
                "$letter. $opt"
            }.joinToString("\n")
            val ansLetter = "ABCDE".getOrNull(q.a) ?: 'A'
            "${q.q}\n$opts\nJawaban: $ansLetter"
        }
    }

    fun computeRekapRows(
        snapshot: LmsSnapshot,
        kelasFilter: String,
        courseFilter: String
    ): List<RekapRow> {
        val filteredCourses = snapshot.courses.filter {
            (kelasFilter == "Semua" || it.kelas == kelasFilter) &&
                (courseFilter == "Semua" || it.id == courseFilter)
        }
        val coursesByKelas = filteredCourses.groupBy { it.kelas }
        val courseIds = filteredCourses.mapTo(HashSet()) { it.id }

        val tasksByCourse = snapshot.tasks
            .filter { it.courseId in courseIds }
            .groupBy { it.courseId }
        val examsByCourse = snapshot.exams
            .filter { it.courseId in courseIds }
            .groupBy { it.courseId }

        val subByUserTask = HashMap<String, MutableMap<String, Submission>>(snapshot.submissions.size)
        for (s in snapshot.submissions) {
            subByUserTask.getOrPut(s.userId) { HashMap() }[s.taskId] = s
        }
        val resultByUserExam = HashMap<String, MutableMap<String, ExamResult>>(snapshot.results.size)
        for (r in snapshot.results) {
            resultByUserExam.getOrPut(r.userId) { HashMap() }[r.examId] = r
        }

        fun avg(sum: Int, count: Int): Int? =
            if (count == 0) null else Math.round(sum.toFloat() / count)

        return snapshot.users
            .filter { it.isSiswa && !it.isPending && (kelasFilter == "Semua" || it.kelas == kelasFilter) }
            .sortedWith(compareBy<User> { it.kelas }.thenBy { it.name })
            .map { student ->
                val mine = coursesByKelas[student.kelas].orEmpty()
                val progForUser = snapshot.progressByUser[student.id]
                var totalMateri = 0
                var doneMateri = 0
                var taskTotal = 0
                var taskDone = 0
                var taskGradeSum = 0
                var taskGradeCount = 0
                var examTotal = 0
                var examDone = 0
                var examScoreSum = 0

                val userSubs = subByUserTask[student.id]
                val userResults = resultByUserExam[student.id]

                for (c in mine) {
                    totalMateri += c.materi.size
                    val doneList = progForUser?.get(c.id)
                    if (!doneList.isNullOrEmpty()) {
                        val doneSet = doneList.toHashSet()
                        for (m in c.materi) {
                            if (m.id in doneSet) doneMateri++
                        }
                    }

                    val cTasks = tasksByCourse[c.id].orEmpty()
                    taskTotal += cTasks.size
                    if (userSubs != null) {
                        for (t in cTasks) {
                            val sub = userSubs[t.id]
                            if (sub != null) {
                                taskDone++
                                val g = sub.grade
                                if (g != null) {
                                    taskGradeSum += g
                                    taskGradeCount++
                                }
                            }
                        }
                    }

                    val cExams = examsByCourse[c.id].orEmpty()
                    examTotal += cExams.size
                    if (userResults != null) {
                        for (e in cExams) {
                            val res = userResults[e.id]
                            if (res != null) {
                                examDone++
                                examScoreSum += res.score
                            }
                        }
                    }
                }

                val progPct = if (totalMateri == 0) 0 else Math.round(doneMateri * 100f / totalMateri)
                val at = avg(taskGradeSum, taskGradeCount)
                val ae = avg(examScoreSum, examDone)
                val overall = when {
                    at != null && ae != null -> Math.round((at + ae) / 2f)
                    at != null -> at
                    ae != null -> ae
                    else -> null
                }

                RekapRow(
                    user = student,
                    progPct = progPct,
                    taskDone = taskDone,
                    taskTotal = taskTotal,
                    avgTask = at,
                    examDone = examDone,
                    examTotal = examTotal,
                    avgExam = ae,
                    overallAvg = overall
                )
            }
    }

    private fun csvCell(v: Any?): String {
        var t = v?.toString().orEmpty()
        if (t.isNotEmpty() && (t[0] == '=' || t[0] == '+' || t[0] == '-' || t[0] == '@' || t[0] == '\t' || t[0] == '\r')) {
            t = "'$t"
        }
        return "\"${t.replace("\"", "\"\"")}\""
    }

    fun generateExamCsv(snapshot: LmsSnapshot, examId: String): String {
        val header = listOf("Nama", "NIS", "Kelas", "Benar", "Total soal", "Skor", "Waktu selesai")
        val usersById = snapshot.users.associateBy { it.id }
        val rows = snapshot.results
            .filter { it.examId == examId }
            .sortedByDescending { it.score }
            .map { r ->
                val u = usersById[r.userId]
                listOf(
                    u?.name ?: "Pengguna",
                    u?.nis.orEmpty(),
                    u?.kelas.orEmpty(),
                    r.ok,
                    r.total,
                    r.score,
                    DateUtils.formatFullTimestamp(r.at)
                )
            }
        return "\uFEFF" + (listOf(header) + rows)
            .joinToString("\r\n") { line -> line.joinToString(";") { csvCell(it) } }
    }

    fun generateRekapCsv(
        snapshot: LmsSnapshot,
        kelasFilter: String,
        courseFilter: String
    ): String {
        val header = listOf(
            "Nama", "NIS", "Kelas", "Progres (%)",
            "Tugas dikumpulkan", "Total tugas", "Nilai tugas",
            "Ujian dikerjakan", "Total ujian", "Nilai ujian", "Rata-rata"
        )
        val rows = computeRekapRows(snapshot, kelasFilter, courseFilter).map { r ->
            listOf(
                r.user.name, r.user.nis, r.user.kelas, r.progPct,
                r.taskDone, r.taskTotal, r.avgTask ?: "",
                r.examDone, r.examTotal, r.avgExam ?: "", r.overallAvg ?: ""
            )
        }
        return "\uFEFF" + (listOf(header) + rows)
            .joinToString("\r\n") { line -> line.joinToString(";") { csvCell(it) } }
    }

    fun extractYouTubeId(url: String): String? =
        YOUTUBE_ID_REGEX.find(url)?.groupValues?.getOrNull(1)

    fun isValidHttpUrl(url: String): Boolean {
        val u = url.trim()
        return u.startsWith("http://", ignoreCase = true) ||
            u.startsWith("https://", ignoreCase = true)
    }

    fun isVideoUrl(url: String): Boolean {
        val u = url.trim()
        if (u.isEmpty()) return false
        if (extractYouTubeId(u) != null) return true
        if (VIMEO_URL_REGEX.containsMatchIn(u)) return true
        if (VIDEO_EXT_REGEX.containsMatchIn(u)) return true
        if (u.contains("drive.google.com/", ignoreCase = true)) return true
        return false
    }

    fun containsVideoUrl(rawText: String?): Boolean {
        if (rawText.isNullOrBlank()) return false
        if (!rawText.contains("http://", ignoreCase = true) && !rawText.contains("https://", ignoreCase = true)) {
            return false
        }
        return TASK_LINK_REGEX.findAll(rawText).any { isVideoUrl(it.groupValues[1]) }
    }

    fun isImageUrl(url: String): Boolean =
        IMAGE_EXT_REGEX.containsMatchIn(url.trim())

    fun isAudioUrl(url: String): Boolean =
        AUDIO_EXT_REGEX.containsMatchIn(url.trim())

    @Immutable
    data class ExtractedMedia(
        val displayText: String,
        val videoUrls: List<String>,
        val imageUrls: List<String>,
        val audioUrls: List<String>,
        val otherUrls: List<String>
    ) {
        val hasAnyMedia: Boolean
            get() = videoUrls.isNotEmpty() || imageUrls.isNotEmpty() || audioUrls.isNotEmpty() || otherUrls.isNotEmpty()
    }

    fun extractMediaFromText(rawText: String?): ExtractedMedia {
        if (rawText.isNullOrBlank()) {
            return ExtractedMedia("", emptyList(), emptyList(), emptyList(), emptyList())
        }

        val foundUrls = linkedSetOf<String>()
        TASK_LINK_REGEX.findAll(rawText).forEach { match ->
            var url = match.groupValues[1].trim()
            while (url.isNotEmpty() && url.last() in charArrayOf('.', ',', ';', ':', '!', '?', ']', '}', '>')) {
                url = url.dropLast(1)
            }
            if (url.endsWith(")") && url.count { it == '(' } < url.count { it == ')' }) {
                url = url.dropLast(1)
            }
            if (isValidHttpUrl(url)) {
                foundUrls.add(url)
            }
        }

        val videos = mutableListOf<String>()
        val images = mutableListOf<String>()
        val audios = mutableListOf<String>()
        val others = mutableListOf<String>()

        foundUrls.forEach { url ->
            when {
                isVideoUrl(url) -> videos.add(url)
                isImageUrl(url) -> images.add(url)
                isAudioUrl(url) -> audios.add(url)
                else -> others.add(url)
            }
        }

        val cleanedLines = rawText.replace("\r\n", "\n")
            .split("\n")
            .mapNotNull { line ->
                val trimmed = line.trim()
                if (STANDALONE_LINK_LINE_REGEX.matches(trimmed) || STATUS_META_LINE_REGEX.matches(trimmed)) {
                    null
                } else {
                    AT_LINK_PREFIX_REGEX.replace(line, "$1")
                }
            }

        return ExtractedMedia(
            displayText = cleanedLines.joinToString("\n").trim(),
            videoUrls = videos,
            imageUrls = images,
            audioUrls = audios,
            otherUrls = others
        )
    }
}
