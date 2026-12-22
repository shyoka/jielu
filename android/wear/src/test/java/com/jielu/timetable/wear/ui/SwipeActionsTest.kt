package com.jielu.timetable.wear.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.material3.AppScaffold
import com.jielu.timetable.wear.data.Adjustment
import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.Period
import com.jielu.timetable.wear.data.ScheduleData
import com.jielu.timetable.wear.data.ScheduleStore
import com.jielu.timetable.wear.data.Term
import com.jielu.timetable.wear.data.WearPalettes
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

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

    private fun renderLive(route: SettingsRoute) {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    val data by ScheduleStore.data.collectAsState()
                    SettingsDetailScreen(
                        route = route,
                        data = data,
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

    private fun freshStore(raw: String) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ScheduleStore.init(ctx)
        Thread.sleep(500)
        assertTrue(ScheduleStore.import(raw, "text"))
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
        compose.onNodeWithText("星期 · 周一").assertExists()
        compose.onNodeWithText("节次 · 第 1 节").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("保存修改"))
        compose.onNodeWithText("保存修改").assertExists()
    }

    @Test
    fun editing_course_back_returns_instead_of_entering_add_flow() {
        var backed = false
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    SettingsDetailScreen(
                        route = SettingsRoute.CourseEdit("c1"),
                        data = data(),
                        notice = "",
                        onNotice = {},
                        onPush = {},
                        onReplace = {},
                        onBack = { backed = true },
                        onExit = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("返回"))
        compose.onNodeWithText("返回").performClick()
        compose.waitForIdle()
        assertTrue(backed)
        compose.onNodeWithText("新增课程").assertDoesNotExist()
        compose.onNodeWithText("第 1 步 · 选星期").assertDoesNotExist()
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

    @Test
    fun swipe_delete_shows_confirmation_and_cancel_keeps_row() {
        render(SettingsRoute.AdjustList)
        compose.onNodeWithText("12/25 · 放假").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("删除这条调整？").assertExists()
        compose.onNodeWithContentDescription("取消").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("删除这条调整？").assertDoesNotExist()
        compose.onNodeWithText("12/25 · 放假").assertExists()
    }

    @Test
    fun swipe_delete_adjustment_confirms_and_removes_from_store() {
        freshStore(
            """
            {"term":{"start":"2026-11-30","weeks":8},
             "periods":[{"start":"07:55","end":"08:40"}],
             "courses":[{"id":"c1","name":"数学","day":1,"start":"07:55","end":"08:40"}],
             "adjustments":[{"id":"adj-1","kind":"off","from":"2026-12-25","to":"","note":"圣诞"}]}
            """.trimIndent()
        )
        renderLive(SettingsRoute.AdjustList)
        compose.onNodeWithText("12/25 · 放假").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("删除这条调整？").assertExists()
        compose.onNodeWithContentDescription("确认删除").performClick()
        compose.waitForIdle()
        assertTrue(ScheduleStore.data.value?.adjustments.orEmpty().isEmpty())
        compose.onNodeWithText("12/25 · 放假").assertDoesNotExist()
    }

    @Test
    fun swipe_delete_course_confirms_and_removes_from_store() {
        freshStore(
            """
            {"term":{"start":"2026-11-30","weeks":8},
             "periods":[{"start":"07:55","end":"08:40"}],
             "courses":[{"id":"c1","name":"数学","day":1,"start":"07:55","end":"08:40"}]}
            """.trimIndent()
        )
        renderLive(SettingsRoute.CourseDay(LocalDate.parse("2026-11-30")))
        compose.onNodeWithText("数学").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("删除这门课？").assertExists()
        compose.onNodeWithContentDescription("确认删除").performClick()
        compose.waitForIdle()
        assertTrue(ScheduleStore.data.value?.courses.orEmpty().none { it.id == "c1" })
        compose.onNodeWithText("数学").assertDoesNotExist()
    }

    @Test
    fun debug_loading_demo_is_a_persistent_secondary_screen() {
        render(SettingsRoute.DebugLoading)
        compose.onNodeWithText("加载动画").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("返回调试中心"))
        compose.onNodeWithText("返回调试中心").assertExists()
    }
}
