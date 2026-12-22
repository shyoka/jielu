package com.jielu.timetable.wear.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.material3.AppScaffold
import com.jielu.timetable.wear.data.Adjustment
import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.Period
import com.jielu.timetable.wear.data.ScheduleData
import com.jielu.timetable.wear.data.Term
import com.jielu.timetable.wear.data.WearPalettes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w192dp-h192dp-round")
class SwipeActionsTest {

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
        ),
        adjustments = listOf(
            Adjustment("adj-1", "off", "2026-12-25", "", "圣诞")
        )
    )

    private fun render(route: SettingsRoute) {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    SettingsDetailScreen(
                        route = route,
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
    }

    @Test
    fun adjustment_list_uses_swipe_hint_instead_of_double_tap() {
        render(SettingsRoute.AdjustList)
        compose.onNodeWithText("调休与调课").assertExists()
        compose.onNodeWithText("12/25 · 放假").assertExists()
        compose.onNodeWithText("再点一次删除").assertDoesNotExist()
    }

    @Test
    fun course_day_list_swipe_hint_and_no_double_tap() {
        render(SettingsRoute.CourseDay(LocalDate.parse("2026-11-30")))
        compose.onNodeWithText("数学").assertExists()
        compose.onNodeWithText("再点一次删除").assertDoesNotExist()
    }

    @Test
    fun course_edit_screen_opens_prefilled() {
        render(SettingsRoute.CourseEdit("c1"))
        compose.onNodeWithText("数学").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("保存修改"))
        compose.onNodeWithText("保存修改").assertExists()
    }

    @Test
    fun adjustment_edit_screen_opens_prefilled() {
        render(SettingsRoute.AdjustEdit("adj-1"))
        compose.onNodeWithText("更改调整").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("保存修改"))
        compose.onNodeWithText("保存修改").assertExists()
    }

    @Test
    fun settings_has_debug_entry_not_switch() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    SettingsScreen(
                        data = data(),
                        notice = "",
                        onOpen = {},
                        onNotice = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction()).onLast().performScrollToNode(hasText("调试中心"))
        compose.onNodeWithText("调试中心").assertExists()
        compose.onNodeWithText("调试模式").assertDoesNotExist()
    }
}
