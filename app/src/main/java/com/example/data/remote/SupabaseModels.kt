package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseErrorDto(
    val message: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    val msg: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthTokenRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String
)

@JsonClass(generateAdapter = true)
data class AuthTokenResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    val user: AuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class UpdatePasswordRequest(
    val password: String
)

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String,
    val role: String,
    val name: String,
    val nis: String? = "",
    val kelas: String? = "",
    val status: String? = "active",
    @Json(name = "login_email") val loginEmail: String? = "",
    @Json(name = "must_change") val mustChange: Boolean? = false,
    @Json(name = "is_admin") val isAdmin: Boolean? = false,
    @Json(name = "last_course") val lastCourse: String? = null
)

@JsonClass(generateAdapter = true)
data class DirectoryDto(
    val id: String,
    val role: String,
    val name: String
)

@JsonClass(generateAdapter = true)
data class CourseDto(
    val id: String,
    val name: String,
    val cat: String,
    val kelas: String,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class MateriDto(
    val id: String,
    @Json(name = "course_id") val courseId: String,
    val pos: Int? = 0,
    val title: String,
    val body: String? = "",
    val video: String? = "",
    val pdf: String? = "",
    @Json(name = "pdf_path") val pdfPath: String? = null,
    @Json(name = "pdf_name") val pdfName: String? = ""
)

@JsonClass(generateAdapter = true)
data class ProgressDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "course_id") val courseId: String,
    @Json(name = "materi_id") val materiId: String
)

@JsonClass(generateAdapter = true)
data class TaskDto(
    val id: String,
    val title: String,
    @Json(name = "course_id") val courseId: String,
    val due: String,
    val descr: String? = "",
    val late: Boolean? = false
)

@JsonClass(generateAdapter = true)
data class SubmissionDto(
    val id: String,
    @Json(name = "task_id") val taskId: String,
    @Json(name = "user_id") val userId: String,
    val text: String? = "",
    val at: String? = null,
    val grade: Int? = null,
    val fb: String? = ""
)

@JsonClass(generateAdapter = true)
data class ExamDto(
    val id: String,
    val title: String,
    @Json(name = "course_id") val courseId: String,
    @Json(name = "date_open") val dateOpen: String,
    @Json(name = "date_until") val dateUntil: String? = null,
    val dur: Int,
    val rev: Boolean? = false,
    val qcount: Int? = 0
)

@JsonClass(generateAdapter = true)
data class ExamQuestionDto(
    val id: String,
    @Json(name = "exam_id") val examId: String,
    val pos: Int? = 0,
    val q: String,
    val options: List<String> = emptyList(),
    val answer: Int = 0
)

@JsonClass(generateAdapter = true)
data class ExamAttemptDto(
    @Json(name = "exam_id") val examId: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "started_at") val startedAt: String? = null,
    val ans: Map<String, Int>? = emptyMap()
)

@JsonClass(generateAdapter = true)
data class ExamReviewItemDto(
    val q: String,
    val o: List<String> = emptyList(),
    val a: Int = 0,
    val p: Int = -1
)

@JsonClass(generateAdapter = true)
data class ResultDto(
    val id: String? = null,
    @Json(name = "exam_id") val examId: String,
    @Json(name = "user_id") val userId: String,
    val score: Int = 0,
    val ok: Int = 0,
    val total: Int = 0,
    val at: String? = null,
    val rv: List<ExamReviewItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class ThreadDto(
    val id: String,
    val title: String,
    val body: String? = "",
    val by: String,
    val at: String? = null
)

@JsonClass(generateAdapter = true)
data class ReplyDto(
    val id: String,
    @Json(name = "thread_id") val threadId: String,
    val by: String,
    val text: String? = "",
    val at: String? = null
)

@JsonClass(generateAdapter = true)
data class AnnouncementDto(
    val id: String,
    val title: String,
    val body: String? = "",
    val at: String? = null,
    val by: String
)

// ===== RPC & Write Payloads =====

@JsonClass(generateAdapter = true)
data class LoginEmailRpcRequest(
    @Json(name = "p_nis") val nis: String
)

@JsonClass(generateAdapter = true)
data class RegisterStudentRpcRequest(
    @Json(name = "p_name") val name: String,
    @Json(name = "p_nis") val nis: String,
    @Json(name = "p_kelas") val kelas: String,
    @Json(name = "p_pass") val pass: String
)

@JsonClass(generateAdapter = true)
data class ProfileNameUpdate(
    val name: String
)

@JsonClass(generateAdapter = true)
data class ProfileLastCourseUpdate(
    @Json(name = "last_course") val lastCourse: String
)

@JsonClass(generateAdapter = true)
data class ProfileStudentUpdateDto(
    val name: String,
    val nis: String,
    val kelas: String,
    val status: String
)

@JsonClass(generateAdapter = true)
data class CourseWriteDto(
    val name: String,
    val cat: String,
    val kelas: String
)

@JsonClass(generateAdapter = true)
data class MateriUpdateDto(
    val title: String,
    val body: String,
    val video: String,
    val pdf: String
)

@JsonClass(generateAdapter = true)
data class MateriInsertDto(
    val title: String,
    val body: String,
    val video: String,
    val pdf: String,
    @Json(name = "course_id") val courseId: String,
    val pos: Int
)

@JsonClass(generateAdapter = true)
data class IdOnlyDto(
    val id: String
)

@JsonClass(generateAdapter = true)
data class TaskWriteDto(
    val title: String,
    @Json(name = "course_id") val courseId: String,
    val due: String,
    val descr: String,
    val late: Boolean
)

@JsonClass(generateAdapter = true)
data class SubmitTaskRpcRequest(
    @Json(name = "p_task") val taskId: String,
    @Json(name = "p_text") val text: String
)

@JsonClass(generateAdapter = true)
data class GradeSubmissionDto(
    val grade: Int,
    val fb: String
)

@JsonClass(generateAdapter = true)
data class SaveExamQuestionDto(
    val q: String,
    val o: List<String>,
    val a: Int
)

@JsonClass(generateAdapter = true)
data class ExamIdRpcRequest(
    @Json(name = "p_exam") val examId: String
)

@JsonClass(generateAdapter = true)
data class SaveAnswerRpcRequest(
    @Json(name = "p_exam") val examId: String,
    @Json(name = "p_i") val index: Int,
    @Json(name = "p_choice") val choice: Int
)

@JsonClass(generateAdapter = true)
data class ExamViewQuestionDto(
    val q: String,
    val o: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ExamViewResponseDto(
    val qs: List<ExamViewQuestionDto> = emptyList(),
    @Json(name = "left_ms") val leftMs: Long = 0L,
    val ans: Map<String, Int>? = emptyMap()
)

@JsonClass(generateAdapter = true)
data class FinishExamResponseDto(
    val score: Int = 0,
    val ok: Int = 0,
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class ThreadInsertDto(
    val title: String,
    val body: String,
    val by: String
)

@JsonClass(generateAdapter = true)
data class ReplyInsertDto(
    @Json(name = "thread_id") val threadId: String,
    val by: String,
    val text: String
)

@JsonClass(generateAdapter = true)
data class AnnouncementInsertDto(
    val title: String,
    val body: String,
    val by: String
)

@JsonClass(generateAdapter = true)
data class UserIdRpcRequest(
    @Json(name = "p_id") val id: String
)

@JsonClass(generateAdapter = true)
data class AddTeacherRpcRequest(
    @Json(name = "p_name") val name: String,
    @Json(name = "p_username") val username: String,
    @Json(name = "p_pass") val pass: String
)

@JsonClass(generateAdapter = true)
data class ResetTeacherPassRpcRequest(
    @Json(name = "p_id") val id: String,
    @Json(name = "p_pass") val pass: String
)

@JsonClass(generateAdapter = true)
data class SetTeacherActiveRpcRequest(
    @Json(name = "p_id") val id: String,
    @Json(name = "p_active") val active: Boolean
)

@JsonClass(generateAdapter = true)
data class TransferCourseRpcRequest(
    @Json(name = "p_course") val courseId: String,
    @Json(name = "p_to") val toTeacherId: String
)

@JsonClass(generateAdapter = true)
data class AdminTeacherDto(
    @Json(name = "teacher_id") val teacherId: String,
    val name: String,
    val username: String,
    val status: String,
    @Json(name = "is_admin") val isAdmin: Boolean = false,
    @Json(name = "course_count") val courseCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class AdminCourseDto(
    @Json(name = "course_id") val courseId: String,
    val name: String,
    val kelas: String,
    @Json(name = "owner_id") val ownerId: String,
    @Json(name = "owner_name") val ownerName: String? = null
)
