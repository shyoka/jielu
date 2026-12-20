package com.jielu.timetable.wear.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.material3.AppScaffold
import com.jielu.timetable.wear.data.ScheduleData
import com.jielu.timetable.wear.data.Term
import com.jielu.timetable.wear.data.WearPalettes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w192dp-h192dp-round")
class RingStyleScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val emptySchedule = ScheduleData(
        term = Term("2026-11-30", 8),
        periods = emptyList(),
        courses = emptyList()
    )

    @Test
    fun ring_style_is_a_separate_secondary_screen_with_preview() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    SettingsDetailScreen(
                        route = SettingsRoute.RingStyle,
                        data = emptySchedule,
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
        compose.onNodeWithText("进度条样式").assertExists()
        compose.onNodeWithText("圆弧").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("波浪环"))
        compose.onNodeWithText("波浪环").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("波浪动效"))
        compose.onNodeWithText("波浪动效").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("液面"))
        compose.onNodeWithText("液面").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("返回设置"))
        compose.onNodeWithText("返回设置").assertExists()
    }
}
