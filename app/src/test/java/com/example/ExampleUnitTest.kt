package com.example

import com.example.data.remote.ExamViewResponseDto
import com.example.data.remote.ProfileDto
import com.example.data.repository.LmsSnapshot
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.domain.model.Course
import com.example.domain.model.Exam
import com.example.domain.model.Materi
import com.example.domain.model.TaskItem
import com.example.domain.model.User
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun parseExamQuestions_parsesValidBlocks() {
        val raw = """
            Ibu kota Indonesia adalah...
            A. Bandung
            B. Jakarta
            C. Surabaya
            Jawaban: B

            2 + 3 = ...
            A. 4
            B. 5
            Jawaban: B
        """.trimIndent()

        val (qs, total) = LmsHelpers.parseExamQuestions(raw)
        assertEquals(2, total)
        assertEquals(2, qs.size)
        assertEquals("Ibu kota Indonesia adalah...", qs[0].q)
        assertEquals(1, qs[0].a)
        assertEquals(listOf("Bandung", "Jakarta", "Surabaya"), qs[0].o)
    }

    @Test
    fun courseProgressPct_calculatesCorrectly() {
        val course = Course(
            id = "c1",
            name = "Fiqih",
            cat = "Agama",
            kelas = "VIII",
            createdAt = 1L,
            materi = listOf(
                Materi("m1", "c1", 0, "Bab 1", "Isi", "", "", ""),
                Materi("m2", "c1", 1, "Bab 2", "Isi", "", "", "")
            )
        )
        val snapshot = LmsSnapshot(
            courses = listOf(course),
            progressByUser = mapOf("u1" to mapOf("c1" to listOf("m1")))
        )
        assertEquals(50, LmsHelpers.courseProgressPct(snapshot, "u1", course))
    }

    @Test
    fun dateUtils_parsesIsoAndDayMonth() {
        val ms = DateUtils.parseIsoMillis("2026-05-14T08:30:00.123456+00:00")
        assertTrue(ms > 0L)
        assertEquals("14" to "Mei", DateUtils.dayAndMonth("2026-05-14"))
    }

    @Test
    fun moshi_parsesDtosAndNullableScalarString() {
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val strAdapter = moshi.adapter(String::class.java)
        assertEquals("a@b.com", strAdapter.fromJson("\"a@b.com\""))
        assertNull(strAdapter.fromJson("null"))

        val profileAdapter = moshi.adapter(ProfileDto::class.java)
        val p = profileAdapter.fromJson("""{"id":"1","role":"siswa","name":"Ahmad","nis":"123","kelas":"VIII"}""")
        assertNotNull(p)
        assertEquals("Ahmad", p?.name)

        val examViewAdapter = moshi.adapter(ExamViewResponseDto::class.java)
        val ev = examViewAdapter.fromJson("""{"qs":[{"q":"1+1?","o":["1","2"]}],"left_ms":120000,"ans":{"0":1}}""")
        assertNotNull(ev)
        assertEquals(120000L, ev?.leftMs)
        assertEquals(1, ev?.ans?.get("0"))
    }

    @Test
    fun contentCodec_roundTripsCourseAndMateriMetadata() {
        val encodedCourse = com.example.domain.ContentCodec.encodeCourseName("Fiqih", isActive = false)
        assertEquals("[Nonaktif] Fiqih", encodedCourse)
        val (decodedName, activeFlag) = com.example.domain.ContentCodec.parseCourseName(encodedCourse)
        assertEquals("Fiqih", decodedName)
        assertEquals(false, activeFlag)

        val encodedBody = com.example.domain.ContentCodec.encodeMateriBody(
            body = "Penjelasan bab 1",
            slideUrl = "https://docs.google.com/presentation/d/abc123/edit",
            imageUrl = "https://example.com/chart.png",
            audioUrl = "https://example.com/recitation.mp3",
            isActive = false
        )
        val parsed = com.example.domain.ContentCodec.parseMateriBody(encodedBody)
        assertEquals("Penjelasan bab 1", parsed.cleanBody)
        assertEquals("https://docs.google.com/presentation/d/abc123/edit", parsed.slideUrl)
        assertEquals("https://example.com/chart.png", parsed.imageUrl)
        assertEquals("https://example.com/recitation.mp3", parsed.audioUrl)
        assertEquals(false, parsed.isActive)
    }

    @Test
    fun contentCodec_parsesCsvWithValidationAndDuplicates() {
        val csv = """
            Nama,NIS,Kelas,Kata Sandi
            Ahmad Fauzi,202601,7,siswa123
            Siti Aisyah,202602,VIII,pass999
            Duplikat NIS,202601,IX,siswa123
            Kelas Salah,202604,XI,siswa123
        """.trimIndent()
        val rows = com.example.domain.ContentCodec.parseStudentsCsv(csv, existingNis = setOf("2026099"))
        assertEquals(4, rows.size)
        assertTrue(rows[0].isValid)
        assertEquals("VII", rows[0].kelas)
        assertTrue(rows[1].isValid)
        assertTrue(!rows[2].isValid)
        assertTrue(!rows[3].isValid)
    }

    @Test
    fun lmsHelpers_extractsAtLinkAndVideoUrlsFromTaskOrSubmission() {
        val subText = "@link:https://youtu.be/-OhMFJ8cAvI?si=LyNuTIHq34N52L_8"
        val extracted = LmsHelpers.extractMediaFromText(subText)
        assertEquals("", extracted.displayText)
        assertEquals(listOf("https://youtu.be/-OhMFJ8cAvI?si=LyNuTIHq34N52L_8"), extracted.videoUrls)
        assertEquals("-OhMFJ8cAvI", LmsHelpers.extractYouTubeId(extracted.videoUrls.first()))

        val mixed = "Tonton video penjelasan berikut:\nhttps://www.youtube.com/watch?v=dQw4w9WgXcQ\nLalu buat ringkasan."
        val mixedRes = LmsHelpers.extractMediaFromText(mixed)
        assertEquals("Tonton video penjelasan berikut:\nLalu buat ringkasan.", mixedRes.displayText)
        assertEquals(listOf("https://www.youtube.com/watch?v=dQw4w9WgXcQ"), mixedRes.videoUrls)

        val encoded = com.example.domain.ContentCodec.encodeTaskDesc(
            cleanDesc = "Buat poster TIK",
            videoLink = "https://youtu.be/-OhMFJ8cAvI"
        )
        val (descPart, linkPart) = com.example.domain.ContentCodec.parseTaskDesc(encoded)
        assertEquals("Buat poster TIK", descPart)
        assertEquals("https://youtu.be/-OhMFJ8cAvI", linkPart)
    }

    @Test
    fun contentCodec_roundTripsTaskActiveStatusAndStripsMetaDisplay() {
        val encoded = com.example.domain.ContentCodec.encodeTaskDesc(
            cleanDesc = "Kerjakan latihan halaman 12",
            videoLink = "https://youtu.be/-OhMFJ8cAvI",
            isActive = false
        )
        val parsed = com.example.domain.ContentCodec.parseTaskContent(encoded)
        assertEquals("Kerjakan latihan halaman 12", parsed.cleanDesc)
        assertEquals("https://youtu.be/-OhMFJ8cAvI", parsed.videoLink)
        assertFalse(parsed.isActive)

        val media = LmsHelpers.extractMediaFromText(encoded)
        assertEquals("Kerjakan latihan halaman 12", media.displayText)
        assertEquals(listOf("https://youtu.be/-OhMFJ8cAvI"), media.videoUrls)
    }

    @Test
    fun lmsHelpers_filtersInactiveTasksForStudentAndKeepsStableGuruExamOrder() {
        val guru = User("g1", "guru", "Ust. Ali", "guru1", "VIII", "active")
        val siswa = User("s1", "siswa", "Ahmad", "1001", "VIII", "active")
        val course = Course("c1", "Fiqih", "Agama", "VIII", 1L, isActive = true)
        val snapshot = LmsSnapshot(
            courses = listOf(course),
            tasks = listOf(
                TaskItem("t1", "Tugas Aktif", "c1", "2026-05-10", "Desc 1", true, isActive = true),
                TaskItem("t2", "Tugas Nonaktif", "c1", "2026-05-12", "Desc 2", true, isActive = false)
            ),
            exams = listOf(
                Exam("e2", "Ujian B", "c1", "2026-05-20", "", 30, false, 10, isActive = true),
                Exam("e1", "Ujian A", "c1", "2000-01-01", "2000-01-01", 30, false, 10, isActive = false)
            )
        )

        val guruTasks = LmsHelpers.visibleTasks(snapshot, guru)
        val siswaTasks = LmsHelpers.visibleTasks(snapshot, siswa)
        assertEquals(listOf("t1", "t2"), guruTasks.map { it.id })
        assertEquals(listOf("t1"), siswaTasks.map { it.id })

        // Even with e1 deactivated (date = 2000-01-01), Guru exam order remains stable by title
        val guruExamsBefore = LmsHelpers.visibleExams(snapshot, guru).map { it.id }
        val reactivatedSnapshot = snapshot.copy(
            exams = snapshot.exams.map {
                if (it.id == "e1") it.copy(date = "2026-06-01", until = "", isActive = true) else it
            }
        )
        val guruExamsAfter = LmsHelpers.visibleExams(reactivatedSnapshot, guru).map { it.id }
        assertEquals(listOf("e1", "e2"), guruExamsBefore)
        assertEquals(guruExamsBefore, guruExamsAfter)
    }

    @Test
    fun contentCodec_roundTripsModuleTestTitleAndLmsHelpersSeparatesModuleTests() {
        val encoded = com.example.domain.ContentCodec.encodeExamTitle("Tes Pemahaman Fiqih", isModuleTest = true)
        assertEquals("[Tes Modul] Tes Pemahaman Fiqih", encoded)
        val (decodedTitle, isModTest) = com.example.domain.ContentCodec.parseExamTitle(encoded)
        assertEquals("Tes Pemahaman Fiqih", decodedTitle)
        assertTrue(isModTest)

        val (regularTitle, notModTest) = com.example.domain.ContentCodec.parseExamTitle("UTS Semester Genap")
        assertEquals("UTS Semester Genap", regularTitle)
        assertFalse(notModTest)

        val guru = User("g1", "guru", "Ust. Ali", "guru1", "VIII", "active")
        val siswa = User("s1", "siswa", "Ahmad", "1001", "VIII", "active")
        val course = Course(
            id = "c1",
            name = "Fiqih",
            cat = "Agama",
            kelas = "VIII",
            createdAt = 1L,
            materi = listOf(
                Materi("m1", "c1", 0, "Bab 1", "Isi 1", "", "", "", isActive = true),
                Materi("m2", "c1", 1, "Bab 2", "Isi 2", "", "", "", isActive = true),
                Materi("m3", "c1", 2, "Draft", "Isi 3", "", "", "", isActive = false)
            ),
            isActive = true
        )
        val snapshot = LmsSnapshot(
            courses = listOf(course),
            progressByUser = mapOf("s1" to mapOf("c1" to listOf("m1"))),
            exams = listOf(
                Exam("e1", "UTS Fiqih", "c1", "2026-05-10", "", 30, false, 10, isActive = true, isModuleTest = false),
                Exam("mt1", "Tes Pemahaman Fiqih", "c1", "2026-05-10", "", 15, true, 5, isActive = true, isModuleTest = true),
                Exam("mt2", "Draft Tes", "c1", "2000-01-01", "2000-01-01", 15, true, 5, isActive = false, isModuleTest = true)
            )
        )

        // Regular exams list excludes module comprehension tests
        assertEquals(listOf("e1"), LmsHelpers.visibleExams(snapshot, siswa).map { it.id })
        assertEquals(listOf("e1"), LmsHelpers.visibleExams(snapshot, guru).map { it.id })

        // Module tests helper returns only module tests, filtering active for siswa
        assertEquals(listOf("mt1"), LmsHelpers.moduleTestsForCourse(snapshot, "c1", isGuru = false).map { it.id })
        assertEquals(listOf("mt2", "mt1"), LmsHelpers.moduleTestsForCourse(snapshot, "c1", isGuru = true).map { it.id })

        // Module comprehension test unlocks only when all active materi (m1, m2) are done (ignores inactive m3)
        assertFalse(LmsHelpers.isModuleMateriCompleted(snapshot, "s1", course))
        assertEquals(1 to 2, LmsHelpers.moduleMateriDoneAndTotal(snapshot, "s1", course))

        val completedSnapshot = snapshot.copy(
            progressByUser = mapOf("s1" to mapOf("c1" to listOf("m1", "m2")))
        )
        assertTrue(LmsHelpers.isModuleMateriCompleted(completedSnapshot, "s1", course))
        assertEquals(2 to 2, LmsHelpers.moduleMateriDoneAndTotal(completedSnapshot, "s1", course))
    }
}
