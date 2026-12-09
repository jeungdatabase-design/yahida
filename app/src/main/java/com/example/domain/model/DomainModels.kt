package com.example.domain.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Ikuti Sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppDestination(val route: String, val title: String) {
    BERANDA("beranda", "Beranda"),
    MODUL("modul", "Modul Pembelajaran"),
    TUGAS("tugas", "Tugas & Evaluasi"),
    UJIAN("ujian", "Ujian"),
    DISKUSI("diskusi", "Diskusi"),
    PENGUMUMAN("pengumuman", "Pengumuman"),
    REKAP("rekap", "Rekap Nilai"),
    SISWA("siswa", "Data Siswa"),
    GURU("guru", "Kelola Guru"),
    PROFIL("profil", "Profil"),
    BANTUAN("bantuan", "Pusat Bantuan")
}

@Immutable
@JsonClass(generateAdapter = true)
data class User(
    val id: String,
    val role: String,
    val name: String,
    val nis: String,
    val kelas: String,
    val status: String,
    val email: String = "",
    val mustChange: Boolean = false,
    val isAdmin: Boolean = false,
    val lastCourse: String? = null
) {
    val isGuru: Boolean get() = role == "guru"
    val isSiswa: Boolean get() = role == "siswa"
    val isSuperAdmin: Boolean get() = isGuru && isAdmin
    val isPending: Boolean get() = status == "pending"
}

@Immutable
data class Materi(
    val id: String,
    val courseId: String,
    val pos: Int,
    val title: String,
    val body: String,
    val video: String,
    val pdf: String,
    val pdfName: String,
    val slideUrl: String = "",
    val imageUrl: String = "",
    val audioUrl: String = "",
    val isActive: Boolean = true
)

@Immutable
data class Course(
    val id: String,
    val name: String,
    val cat: String,
    val kelas: String,
    val createdAt: Long,
    val materi: List<Materi> = emptyList(),
    val isActive: Boolean = true
)

@Immutable
data class TaskItem(
    val id: String,
    val title: String,
    val courseId: String,
    val due: String,
    val desc: String,
    val late: Boolean,
    val isActive: Boolean = true
)

@Immutable
data class Submission(
    val id: String,
    val taskId: String,
    val userId: String,
    val text: String,
    val at: Long,
    val grade: Int?,
    val fb: String
)

@Immutable
data class ExamQuestion(
    val id: String = "",
    val q: String,
    val o: List<String>,
    val a: Int
)

@Immutable
data class Exam(
    val id: String,
    val title: String,
    val courseId: String,
    val date: String,
    val until: String,
    val dur: Int,
    val rev: Boolean,
    val qcount: Int,
    val qs: List<ExamQuestion> = emptyList(),
    val isActive: Boolean = true,
    val isModuleTest: Boolean = false
)

@Immutable
data class ExamAttempt(
    val examId: String,
    val userId: String,
    val startedAt: Long,
    val ans: Map<Int, Int>
)

@Immutable
@JsonClass(generateAdapter = true)
data class ExamReviewItem(
    val q: String,
    val o: List<String>,
    val a: Int,
    val p: Int
)

@Immutable
data class ExamResult(
    val id: String,
    val examId: String,
    val userId: String,
    val score: Int,
    val ok: Int,
    val total: Int,
    val at: Long,
    val rv: List<ExamReviewItem>? = null
)

@Immutable
data class ForumReply(
    val id: String,
    val threadId: String,
    val by: String,
    val text: String,
    val at: Long
)

@Immutable
data class ForumThread(
    val id: String,
    val title: String,
    val body: String,
    val by: String,
    val at: Long,
    val replies: List<ForumReply> = emptyList()
)

@Immutable
data class Announcement(
    val id: String,
    val title: String,
    val body: String,
    val at: Long,
    val by: String
)

@Immutable
data class TeacherSummary(
    val teacherId: String,
    val name: String,
    val username: String,
    val status: String,
    val isAdmin: Boolean,
    val courseCount: Int
)

@Immutable
data class AdminCourseSummary(
    val courseId: String,
    val name: String,
    val kelas: String,
    val ownerId: String,
    val ownerName: String?
)

@Immutable
data class CbtQuestion(
    val q: String,
    val options: List<String>
)

@Immutable
data class CbtSession(
    val examId: String,
    val title: String,
    val questions: List<CbtQuestion>,
    val answers: Map<Int, Int>,
    val remainingMs: Long,
    val currentIndex: Int = 0,
    val leaveViolations: Int = 0,
    val maxViolations: Int = 3
)

@Immutable
data class CsvStudentRow(
    val rowNumber: Int,
    val name: String,
    val nis: String,
    val kelas: String,
    val password: String,
    val error: String? = null
) {
    val isValid: Boolean get() = error == null
}

@Immutable
data class NotificationItem(
    val title: String,
    val subtitle: String,
    val destination: AppDestination
)

@Immutable
data class RekapRow(
    val user: User,
    val progPct: Int,
    val taskDone: Int,
    val taskTotal: Int,
    val avgTask: Int?,
    val examDone: Int,
    val examTotal: Int,
    val avgExam: Int?,
    val overallAvg: Int?
)
