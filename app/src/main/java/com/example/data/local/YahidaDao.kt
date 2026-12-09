package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.domain.model.ExamReviewItem
import kotlinx.coroutines.flow.Flow

@Dao
interface YahidaDao {
    @Query("SELECT * FROM users")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM courses ORDER BY createdAt ASC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM materi ORDER BY pos ASC")
    fun observeMateri(): Flow<List<MateriEntity>>

    @Query("SELECT * FROM progress")
    fun observeProgress(): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM tasks ORDER BY due ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM submissions")
    fun observeSubmissions(): Flow<List<SubmissionEntity>>

    @Query("SELECT * FROM exams ORDER BY dateOpen ASC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exam_questions ORDER BY pos ASC")
    fun observeExamQuestions(): Flow<List<ExamQuestionEntity>>

    @Query("SELECT * FROM exam_attempts")
    fun observeExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM results")
    fun observeResults(): Flow<List<ResultEntity>>

    @Query("SELECT * FROM threads ORDER BY at DESC")
    fun observeThreads(): Flow<List<ThreadEntity>>

    @Query("SELECT * FROM replies ORDER BY at ASC")
    fun observeReplies(): Flow<List<ReplyEntity>>

    @Query("SELECT * FROM announcements ORDER BY at DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM pending_actions ORDER BY createdAt ASC")
    fun observePendingActions(): Flow<List<PendingActionEntity>>

    @Query("SELECT * FROM pending_actions ORDER BY createdAt ASC")
    suspend fun getPendingActions(): List<PendingActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingAction(action: PendingActionEntity)

    @Query("DELETE FROM pending_actions WHERE localId = :localId")
    suspend fun deletePendingAction(localId: Long)

    @Query("DELETE FROM pending_actions WHERE userId = :userId AND targetId = :targetId")
    suspend fun deletePendingProgressFor(userId: String, targetId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(item: ProgressEntity)

    @Query("DELETE FROM progress WHERE userId = :userId AND materiId = :materiId")
    suspend fun deleteProgress(userId: String, materiId: String)

    @Query("UPDATE results SET rv = :rv WHERE examId = :examId AND userId = :userId")
    suspend fun updateResultReview(examId: String, userId: String, rv: List<ExamReviewItem>?)

    @Query("SELECT * FROM results")
    suspend fun getResultsSnapshot(): List<ResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(items: List<UserEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(items: List<CourseEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMateri(items: List<MateriEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(items: List<ProgressEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(items: List<TaskEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmissions(items: List<SubmissionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(items: List<ExamEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamQuestions(items: List<ExamQuestionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempts(items: List<ExamAttemptEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResults(items: List<ResultEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThreads(items: List<ThreadEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplies(items: List<ReplyEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(items: List<AnnouncementEntity>)

    @Query("DELETE FROM users")
    suspend fun clearUsers()
    @Query("DELETE FROM courses")
    suspend fun clearCourses()
    @Query("DELETE FROM materi")
    suspend fun clearMateri()
    @Query("DELETE FROM progress")
    suspend fun clearProgress()
    @Query("DELETE FROM tasks")
    suspend fun clearTasks()
    @Query("DELETE FROM submissions")
    suspend fun clearSubmissions()
    @Query("DELETE FROM exams")
    suspend fun clearExams()
    @Query("DELETE FROM exam_questions")
    suspend fun clearExamQuestions()
    @Query("DELETE FROM exam_attempts")
    suspend fun clearExamAttempts()
    @Query("DELETE FROM results")
    suspend fun clearResults()
    @Query("DELETE FROM threads")
    suspend fun clearThreads()
    @Query("DELETE FROM replies")
    suspend fun clearReplies()
    @Query("DELETE FROM announcements")
    suspend fun clearAnnouncements()
    @Query("DELETE FROM pending_actions")
    suspend fun clearPendingActions()

    @Query("UPDATE courses SET isActive = :isActive WHERE id = :id")
    suspend fun setCourseActiveLocal(id: String, isActive: Boolean)

    @Query("UPDATE materi SET isActive = :isActive WHERE id = :id")
    suspend fun setMateriActiveLocal(id: String, isActive: Boolean)

    @Query("UPDATE tasks SET isActive = :isActive, descr = :descr WHERE id = :id")
    suspend fun setTaskActiveLocal(id: String, isActive: Boolean, descr: String)

    @Query("UPDATE exams SET isActive = :isActive, dateOpen = :dateOpen, dateUntil = :dateUntil WHERE id = :id")
    suspend fun setExamActiveLocal(id: String, isActive: Boolean, dateOpen: String, dateUntil: String)

    @Transaction
    suspend fun replaceCoreTeachingData(
        courses: List<CourseEntity>?,
        materi: List<MateriEntity>?,
        tasks: List<TaskEntity>?,
        exams: List<ExamEntity>?
    ) {
        if (courses != null) { clearCourses(); insertCourses(courses) }
        if (materi != null) { clearMateri(); insertMateri(materi) }
        if (tasks != null) { clearTasks(); insertTasks(tasks) }
        if (exams != null) { clearExams(); insertExams(exams) }
    }

    @Transaction
    suspend fun replaceSecondarySyncedData(
        users: List<UserEntity>?,
        progress: List<ProgressEntity>?,
        submissions: List<SubmissionEntity>?,
        examQuestions: List<ExamQuestionEntity>?,
        examAttempts: List<ExamAttemptEntity>?,
        results: List<ResultEntity>?,
        threads: List<ThreadEntity>?,
        replies: List<ReplyEntity>?,
        announcements: List<AnnouncementEntity>?
    ) {
        if (users != null) { clearUsers(); insertUsers(users) }
        if (progress != null) { clearProgress(); insertProgress(progress) }
        if (submissions != null) { clearSubmissions(); insertSubmissions(submissions) }
        if (examQuestions != null) { clearExamQuestions(); insertExamQuestions(examQuestions) }
        if (examAttempts != null) { clearExamAttempts(); insertExamAttempts(examAttempts) }
        if (results != null) {
            val existingRv = getResultsSnapshot().associate { (it.examId to it.userId) to it.rv }
            val merged = results.map { r ->
                if (r.rv != null) r else r.copy(rv = existingRv[r.examId to r.userId])
            }
            clearResults()
            insertResults(merged)
        }
        if (threads != null) { clearThreads(); insertThreads(threads) }
        if (replies != null) { clearReplies(); insertReplies(replies) }
        if (announcements != null) { clearAnnouncements(); insertAnnouncements(announcements) }
    }

    @Transaction
    suspend fun replaceCoursesAndMateri(courses: List<CourseEntity>, materi: List<MateriEntity>) {
        clearCourses(); insertCourses(courses)
        clearMateri(); insertMateri(materi)
    }

    @Transaction
    suspend fun replaceTasksAndSubmissions(tasks: List<TaskEntity>, submissions: List<SubmissionEntity>) {
        clearTasks(); insertTasks(tasks)
        clearSubmissions(); insertSubmissions(submissions)
    }

    @Transaction
    suspend fun replaceExamsAndQuestions(exams: List<ExamEntity>, examQuestions: List<ExamQuestionEntity>?) {
        clearExams(); insertExams(exams)
        if (examQuestions != null) { clearExamQuestions(); insertExamQuestions(examQuestions) }
    }

    @Transaction
    suspend fun replaceThreadsAndReplies(threads: List<ThreadEntity>, replies: List<ReplyEntity>) {
        clearThreads(); insertThreads(threads)
        clearReplies(); insertReplies(replies)
    }

    @Transaction
    suspend fun replaceAnnouncements(announcements: List<AnnouncementEntity>) {
        clearAnnouncements(); insertAnnouncements(announcements)
    }

    @Transaction
    suspend fun replaceUsers(users: List<UserEntity>) {
        clearUsers(); insertUsers(users)
    }

    @Transaction
    suspend fun replaceAllSyncedData(
        users: List<UserEntity>?,
        courses: List<CourseEntity>?,
        materi: List<MateriEntity>?,
        progress: List<ProgressEntity>?,
        tasks: List<TaskEntity>?,
        submissions: List<SubmissionEntity>?,
        exams: List<ExamEntity>?,
        examQuestions: List<ExamQuestionEntity>?,
        examAttempts: List<ExamAttemptEntity>?,
        results: List<ResultEntity>?,
        threads: List<ThreadEntity>?,
        replies: List<ReplyEntity>?,
        announcements: List<AnnouncementEntity>?
    ) {
        replaceCoreTeachingData(courses, materi, tasks, exams)
        replaceSecondarySyncedData(
            users = users,
            progress = progress,
            submissions = submissions,
            examQuestions = examQuestions,
            examAttempts = examAttempts,
            results = results,
            threads = threads,
            replies = replies,
            announcements = announcements
        )
    }

    @Transaction
    suspend fun clearAllData() {
        clearUsers()
        clearCourses()
        clearMateri()
        clearProgress()
        clearTasks()
        clearSubmissions()
        clearExams()
        clearExamQuestions()
        clearExamAttempts()
        clearResults()
        clearThreads()
        clearReplies()
        clearAnnouncements()
        clearPendingActions()
    }
}
