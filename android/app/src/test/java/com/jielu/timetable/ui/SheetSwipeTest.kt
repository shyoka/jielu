package com.jielu.timetable.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xhdpi")
class SheetSwipeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun swipeUpOnSheetDoesNotCrash() {
        compose.setContent {
            JieluTheme(Palettes.all[0], false) {
                SheetLayer(
                    sheet = SheetHost.Appearance,
                    onDismiss = {},
                    onReplace = {},
                    onToast = {},
                    onDebugLoading = {},
                    onDebugProgress = {},
                    onDebugPages = {},
                    onDebugRing = {}
                )
            }
        }
        compose.waitForIdle()
        // 弹层现在是独立的 ModalBottomSheet 窗口，直接在可滚动的弹层内容上滑
        compose.onAllNodes(hasScrollAction())[0].performTouchInput {
            swipe(
                start = androidx.compose.ui.geometry.Offset(centerX, bottom * 0.85f),
                end = androidx.compose.ui.geometry.Offset(centerX, top + 20f),
                durationMillis = 400
            )
        }
        compose.waitForIdle()
    }
}
