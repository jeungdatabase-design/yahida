package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        CourseEntity::class,
        MateriEntity::class,
        ProgressEntity::class,
        TaskEntity::class,
        SubmissionEntity::class,
        ExamEntity::class,
        ExamQuestionEntity::class,
        ExamAttemptEntity::class,
        ResultEntity::class,
        ThreadEntity::class,
        ReplyEntity::class,
        AnnouncementEntity::class,
        PendingActionEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class YahidaDatabase : RoomDatabase() {
    abstract fun yahidaDao(): YahidaDao

    companion object {
        @Volatile
        private var INSTANCE: YahidaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE courses ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE materi ADD COLUMN slideUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materi ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materi ADD COLUMN audioUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materi ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE exams ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_materi_courseId` ON `materi` (`courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_progress_user_course` ON `progress` (`userId`, `courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tasks_courseId` ON `tasks` (`courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_submissions_task_user` ON `submissions` (`taskId`, `userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_exams_courseId` ON `exams` (`courseId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_exam_questions_examId` ON `exam_questions` (`examId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_results_exam_user` ON `results` (`examId`, `userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_replies_threadId` ON `replies` (`threadId`)")
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exams ADD COLUMN isModuleTest INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): YahidaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YahidaDatabase::class.java,
                    "yahida_lms.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
