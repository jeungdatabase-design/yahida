package com.example.data.remote

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface SupabaseApi {
    // ===== Auth =====
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(@Body body: AuthTokenRequest): Response<AuthTokenResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(@Body body: RefreshTokenRequest): Response<AuthTokenResponse>

    @POST("auth/v1/logout")
    suspend fun signOut(): Response<Unit>

    @PUT("auth/v1/user")
    suspend fun updateUserPassword(@Body body: UpdatePasswordRequest): Response<AuthUserDto>

    // ===== Public / Auth RPCs =====
    @POST("rest/v1/rpc/login_email_for")
    suspend fun loginEmailFor(@Body body: LoginEmailRpcRequest): Response<String?>

    @POST("rest/v1/rpc/register_student")
    suspend fun registerStudent(@Body body: RegisterStudentRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/password_changed")
    suspend fun markPasswordChanged(): Response<Unit>

    // ===== Hydrate Table Queries =====
    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ProfileDto>>

    @GET("rest/v1/profiles")
    suspend fun getProfileById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*"
    ): Response<List<ProfileDto>>

    @GET("rest/v1/directory")
    suspend fun getDirectory(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<DirectoryDto>>

    @GET("rest/v1/courses")
    suspend fun getCourses(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<CourseDto>>

    @GET("rest/v1/materi")
    suspend fun getMateri(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<MateriDto>>

    @GET("rest/v1/progress")
    suspend fun getProgress(
        @Query("select") select: String = "*",
        @Query("order") order: String = "user_id,materi_id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ProgressDto>>

    @GET("rest/v1/tasks")
    suspend fun getTasks(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<TaskDto>>

    @GET("rest/v1/submissions")
    suspend fun getSubmissions(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<SubmissionDto>>

    @GET("rest/v1/exams")
    suspend fun getExams(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ExamDto>>

    @GET("rest/v1/exam_questions")
    suspend fun getExamQuestions(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ExamQuestionDto>>

    @GET("rest/v1/exam_attempts")
    suspend fun getExamAttempts(
        @Query("select") select: String = "*",
        @Query("order") order: String = "exam_id,user_id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ExamAttemptDto>>

    @GET("rest/v1/results")
    suspend fun getResults(
        @Query("select") select: String = "id,exam_id,user_id,score,ok,total,at",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ResultDto>>

    @GET("rest/v1/results")
    suspend fun getResultReviewForExam(
        @Query("exam_id") examIdFilter: String,
        @Query("select") select: String = "exam_id,user_id,rv"
    ): Response<List<ResultDto>>

    @GET("rest/v1/results")
    suspend fun getResultReviewForExamUser(
        @Query("exam_id") examIdFilter: String,
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "exam_id,user_id,rv"
    ): Response<List<ResultDto>>

    @GET("rest/v1/threads")
    suspend fun getThreads(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ThreadDto>>

    @GET("rest/v1/replies")
    suspend fun getReplies(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<ReplyDto>>

    @GET("rest/v1/announcements")
    suspend fun getAnnouncements(
        @Query("select") select: String = "*",
        @Query("order") order: String = "id",
        @Header("Range") range: String = "0-999"
    ): Response<List<AnnouncementDto>>

    // ===== Profile Updates =====
    @PATCH("rest/v1/profiles")
    suspend fun updateProfileName(
        @Query("id") idFilter: String,
        @Body body: ProfileNameUpdate
    ): Response<Unit>

    @PATCH("rest/v1/profiles")
    suspend fun updateLastCourse(
        @Query("id") idFilter: String,
        @Body body: ProfileLastCourseUpdate
    ): Response<Unit>

    @PATCH("rest/v1/profiles")
    suspend fun updateStudentProfile(
        @Query("id") idFilter: String,
        @Body body: ProfileStudentUpdateDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<ProfileDto>>

    // ===== Courses & Materi =====
    @POST("rest/v1/courses")
    suspend fun insertCourse(
        @Body body: CourseWriteDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<CourseDto>>

    @PATCH("rest/v1/courses")
    suspend fun updateCourse(
        @Query("id") idFilter: String,
        @Body body: CourseWriteDto
    ): Response<Unit>

    @DELETE("rest/v1/courses")
    suspend fun deleteCourse(@Query("id") idFilter: String): Response<Unit>

    @POST("rest/v1/materi")
    suspend fun insertMateri(
        @Body body: MateriInsertDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<IdOnlyDto>>

    @PATCH("rest/v1/materi")
    suspend fun updateMateri(
        @Query("id") idFilter: String,
        @Body body: MateriUpdateDto
    ): Response<Unit>

    @DELETE("rest/v1/materi")
    suspend fun deleteMateri(@Query("id") idFilter: String): Response<Unit>

    // ===== Progress =====
    @POST("rest/v1/progress")
    suspend fun insertProgress(@Body body: ProgressDto): Response<Unit>

    @DELETE("rest/v1/progress")
    suspend fun deleteProgress(
        @Query("user_id") userIdFilter: String,
        @Query("materi_id") materiIdFilter: String
    ): Response<Unit>

    // ===== Tasks & Submissions =====
    @POST("rest/v1/tasks")
    suspend fun insertTask(@Body body: TaskWriteDto): Response<Unit>

    @PATCH("rest/v1/tasks")
    suspend fun updateTask(
        @Query("id") idFilter: String,
        @Body body: TaskWriteDto
    ): Response<Unit>

    @DELETE("rest/v1/tasks")
    suspend fun deleteTask(@Query("id") idFilter: String): Response<Unit>

    @POST("rest/v1/rpc/submit_task")
    suspend fun submitTask(@Body body: SubmitTaskRpcRequest): Response<Unit>

    @PATCH("rest/v1/submissions")
    suspend fun gradeSubmission(
        @Query("id") idFilter: String,
        @Body body: GradeSubmissionDto
    ): Response<Unit>

    // ===== Exams & CBT =====
    @POST("rest/v1/rpc/save_exam")
    suspend fun saveExam(@Body body: RequestBody): Response<Unit>

    @DELETE("rest/v1/exams")
    suspend fun deleteExam(@Query("id") idFilter: String): Response<Unit>

    @POST("rest/v1/rpc/begin_exam")
    suspend fun beginExam(@Body body: ExamIdRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/exam_view")
    suspend fun examView(@Body body: ExamIdRpcRequest): Response<ExamViewResponseDto?>

    @POST("rest/v1/rpc/save_answer")
    suspend fun saveAnswer(@Body body: SaveAnswerRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/finish_exam")
    suspend fun finishExam(@Body body: ExamIdRpcRequest): Response<FinishExamResponseDto?>

    // ===== Discussion & Announcements =====
    @POST("rest/v1/threads")
    suspend fun insertThread(
        @Body body: ThreadInsertDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<IdOnlyDto>>

    @DELETE("rest/v1/threads")
    suspend fun deleteThread(@Query("id") idFilter: String): Response<Unit>

    @POST("rest/v1/replies")
    suspend fun insertReply(@Body body: ReplyInsertDto): Response<Unit>

    @POST("rest/v1/announcements")
    suspend fun insertAnnouncement(@Body body: AnnouncementInsertDto): Response<Unit>

    @DELETE("rest/v1/announcements")
    suspend fun deleteAnnouncement(@Query("id") idFilter: String): Response<Unit>

    // ===== Student & Teacher Admin RPCs =====
    @POST("rest/v1/rpc/admin_approve")
    suspend fun adminApprove(@Body body: UserIdRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/admin_add_student")
    suspend fun adminAddStudent(@Body body: RegisterStudentRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/admin_reset_password")
    suspend fun adminResetStudentPassword(@Body body: UserIdRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/admin_delete_student")
    suspend fun adminDeleteStudent(@Body body: UserIdRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/admin_list_teachers")
    suspend fun adminListTeachers(): Response<List<AdminTeacherDto>>

    @POST("rest/v1/rpc/admin_list_courses")
    suspend fun adminListCourses(): Response<List<AdminCourseDto>>

    @POST("rest/v1/rpc/admin_add_teacher")
    suspend fun adminAddTeacher(@Body body: AddTeacherRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/admin_reset_teacher_password")
    suspend fun adminResetTeacherPassword(@Body body: ResetTeacherPassRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/admin_set_teacher_active")
    suspend fun adminSetTeacherActive(@Body body: SetTeacherActiveRpcRequest): Response<Unit>

    @POST("rest/v1/rpc/admin_transfer_course")
    suspend fun adminTransferCourse(@Body body: TransferCourseRpcRequest): Response<Unit>
}
