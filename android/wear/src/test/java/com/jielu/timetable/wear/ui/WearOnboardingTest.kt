package com.jielu.timetable.wear.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.material3.AppScaffold
import com.jielu.timetable.wear.data.SettingsStore
import com.jielu.timetable.wear.data.WearPalettes
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w192dp-h192dp-round")
class WearOnboardingTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun onboarding_walks_through_welcome_fisheye_and_ring_style() {
        SettingsStore.setFisheye(false)
        SettingsStore.markHintShown()
        var finished = false

        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    WearOnboarding(onFinish = { finished = true })
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("欢迎使用节律").assertExists()
        compose.onNodeWithText("开始设置").performClick()
        compose.waitForIdle()

        // 第二步：鱼眼开关与继续
        compose.onNodeWithText("列表鱼眼").assertExists()
        compose.onAllNodes(hasScrollAction()).onLast().performScrollToNode(hasText("继续"))
        compose.onNodeWithText("继续").performClick()
        compose.waitForIdle()

        // 第三步：进度条样式，选完点完成才结束
        compose.onNodeWithText("进度条样式").assertExists()
        compose.onAllNodes(hasScrollAction()).onLast().performScrollToNode(hasText("波浪环"))
        compose.onNodeWithText("波浪环").performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction()).onLast().performScrollToNode(hasText("完成，进入主界面"))
        compose.onNodeWithText("完成，进入主界面").performClick()
        compose.waitForIdle()

        assertTrue(finished)
    }
}
