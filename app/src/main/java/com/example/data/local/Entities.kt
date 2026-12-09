package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.data.remote.YahidaJson
import com.example.domain.model.ExamReviewItem
import com.squareup.moshi.Types

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val role: String,
    val name: String,
    val nis: String,
    val kelas: String,
    val status: String,
    val email: String,
    val mustChange: Boolean,
    val isAdmin: Boolean,
    val lastCourse: String?
)

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val cat: String,
    val kelas: String,
    val createdAt: Long,
    val isActive: Boolean = true
)

@Entity(
    tableName = "materi",
    indices = [Index(value = ["courseId"], name = "idx_materi_courseId")]
)
data class MateriEntity(
    @PrimaryKey val id: String,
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

@Entity(
    tableName = "progress",
    primaryKeys = ["userId", "materiId"],
    indices = [Index(value = ["userId", "courseId"], name = "idx_progress_user_course")]
)
data class ProgressEntity(
    val userId: String,
    val courseId: String,
    val materiId: String
)

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["courseId"], name = "idx_tasks_courseId")]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseId: String,
    val due: String,
    val descr: String,
    val late: Boolean,
    val isActive: Boolean = true
)

@Entity(
    tableName = "submissions",
    indices = [Index(value = ["taskId", "userId"], name = "idx_submissions_task_user")]
)
data class SubmissionEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val userId: String,
    val text: String,
    val at: Long,
    val grade: Int?,
    val fb: String
)

@Entity(
    tableName = "exams",
    indices = [Index(value = ["courseId"], name = "idx_exams_courseId")]
)
data class ExamEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseId: String,
    val dateOpen: String,
    val dateUntil: String,
    val dur: Int,
    val rev: Boolean,
    val qcount: Int,
    val isActive: Boolean = true,
    val isModuleTest: Boolean = false
)

@Entity(
    tableName = "exam_questions",
    indices = [Index(value = ["examId"], name = "idx_exam_questions_examId")]
)
data class ExamQuestionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val pos: Int,
    val q: String,
    val options: List<String>,
    val answer: Int
)

@Entity(tableName = "exam_attempts", primaryKeys = ["userId", "examId"])
data class ExamAttemptEntity(
    val examId: String,
    val userId: String,
    val startedAt: Long,
    val ans: Map<Int, Int>
)

@Entity(
    tableName = "results",
    indices = [Index(value = ["examId", "userId"], name = "idx_results_exam_user")]
)
data class ResultEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val userId: String,
    val score: Int,
    val ok: Int,
    val total: Int,
    val at: Long,
    val rv: List<ExamReviewItem>?
)

@Entity(tableName = "threads")
data class ThreadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val by: String,
    val at: Long
)

@Entity(
    tableName = "replies",
    indices = [Index(value = ["threadId"], name = "idx_replies_threadId")]
)
data class ReplyEntity(
    @PrimaryKey val id: String,
    val threadId: String,
    val by: String,
    val text: String,
    val at: Long
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val at: Long,
    val by: String
)

@Entity(tableName = "pending_actions")
data class PendingActionEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val type: String, // "MARK_DONE" | "UNMARK_DONE"
    val userId: String,
    val courseId: String,
    val targetId: String,
    val createdAt: Long = System.currentTimeMillis()
)

class RoomConverters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String = stringListAdapter.toJson(value ?: emptyList())

    @TypeConverter
    fun toStringList(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else stringListAdapter.fromJson(value) ?: emptyList()

    @TypeConverter
    fun fromIntMap(value: Map<Int, Int>?): String = intMapAdapter.toJson(value ?: emptyMap())

    @TypeConverter
    fun toIntMap(value: String?): Map<Int, Int> =
        if (value.isNullOrBlank()) emptyMap() else intMapAdapter.fromJson(value) ?: emptyMap()

    @TypeConverter
    fun fromReviewList(value: List<ExamReviewItem>?): String? =
        value?.let { reviewListAdapter.toJson(it) }

    @TypeConverter
    fun toReviewList(value: String?): List<ExamReviewItem>? =
        if (value.isNullOrBlank()) null else reviewListAdapter.fromJson(value)

    private companion object {
        val stringListAdapter = YahidaJson.moshi.adapter<List<String>>(
            Types.newParameterizedType(List::class.java, String::class.java)
        )
        val intMapAdapter = YahidaJson.moshi.adapter<Map<Int, Int>>(
            Types.newParameterizedType(
                Map::class.java,
                Integer::class.javaObjectType,
                Integer::class.javaObjectType
            )
        )
        val reviewListAdapter = YahidaJson.moshi.adapter<List<ExamReviewItem>>(
            Types.newParameterizedType(List::class.java, ExamReviewItem::class.java)
        )
    }
}
