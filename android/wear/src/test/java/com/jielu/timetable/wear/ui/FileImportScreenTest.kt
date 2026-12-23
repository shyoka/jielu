package com.jielu.timetable.wear.ui

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.material3.AppScaffold
import com.jielu.timetable.wear.data.WearPalettes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w192dp-h192dp-round")
class FileImportScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun file_import_offers_system_picker_and_in_app_browser() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    SettingsDetailScreen(
                        route = SettingsRoute.ImportFile,
                        data = null,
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
        compose.onNodeWithText("打开 Download 文件夹").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("选择 Download 目录（免存储权限）"))
        compose.onNodeWithText("选择 Download 目录（免存储权限）").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("打开文件选择器"))
        compose.onNodeWithText("打开文件选择器").assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("授权并浏览手表文件"))
        compose.onNodeWithText("授权并浏览手表文件").assertExists()
    }
}
