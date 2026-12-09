package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CourseEntity
import com.example.data.local.ExamEntity
import com.example.data.local.YahidaDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LMS YAHIDA", appName)
    }

    @Test
    fun mainActivity_launchesAndDisplaysLoginScreen() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_nis_input").assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("login_submit_button").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_register").performClick()
        composeRule.onNodeWithTag("register_name_input").assertIsDisplayed()
    }

    @Test
    fun roomDatabase_cachesAndReadsCoursesAndModuleTests() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, YahidaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.yahidaDao()
            dao.insertCourses(
                listOf(
                    CourseEntity(
                        id = "c1",
                        name = "Bahasa Arab",
                        cat = "Bahasa",
                        kelas = "VIII",
                        createdAt = 1000L
                    )
                )
            )
            dao.insertExams(
                listOf(
                    ExamEntity(
                        id = "mt1",
                        title = "Tes Pemahaman Bahasa Arab",
                        courseId = "c1",
                        dateOpen = "2026-05-10",
                        dateUntil = "",
                        dur = 15,
                        rev = true,
                        qcount = 5,
                        isActive = true,
                        isModuleTest = true
                    )
                )
            )
            val loaded = dao.observeCourses().first()
            assertEquals(1, loaded.size)
            assertEquals("Bahasa Arab", loaded[0].name)

            val loadedExams = dao.observeExams().first()
            assertEquals(1, loadedExams.size)
            assertEquals("Tes Pemahaman Bahasa Arab", loadedExams[0].title)
            assertTrue(loadedExams[0].isModuleTest)
        } finally {
            db.close()
        }
    }
}
