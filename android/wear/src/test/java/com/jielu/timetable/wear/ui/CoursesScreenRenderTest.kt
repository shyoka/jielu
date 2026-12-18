package com.jielu.timetable.wear.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.material3.AppScaffold
import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.Period
import com.jielu.timetable.wear.data.ScheduleData
import com.jielu.timetable.wear.data.Term
import com.jielu.timetable.wear.data.WearPalettes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w192dp-h192dp-round")
class CoursesScreenRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun data(): ScheduleData = ScheduleData(
        term = Term("2026-11-30", 8),
        periods = listOf(Period("07:55", "08:40")),
        courses = listOf(
            Course(
                id = "c1", name = "数学", day = 1, start = "07:55", end = "08:40",
                room = "10班教室", teacher = "", kind = "", tone = "clay", credits = 0.0,
                weekStart = 1, weekEnd = 8, parity = "all", note = ""
            )
        )
    )

    @Test
    fun renders_courses_screen_without_crashing() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    SettingsDetailScreen(
                        route = SettingsRoute.Courses,
                        data = data(),
                        notice = "",
                        onNotice = {},
                        onPush = {},
                        onReplace = {},
                        onBack = {},
                        onExit = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("课程管理").assertExists()
    }
}
