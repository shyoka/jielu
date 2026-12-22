package com.jielu.timetable.wear.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Text
import com.jielu.timetable.wear.data.WearPalettes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w192dp-h192dp-round")
class StackScrollTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun push_and_pop_keeps_previous_page_scroll_position() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    val stack = remember { mutableStateListOf(0) }
                    val progress = remember { Animatable(0f) }
                    StackLayer(
                        stack = stack,
                        progress = progress,
                        onPop = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                        onClear = {}
                    ) { page, back, _ ->
                        if (page == 0) {
                            ScrollColumn(state = rememberTransformingLazyColumnState()) {
                                items(24) { index ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(38.dp)
                                            .clickable { stack.add(1) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("第 ${index + 1} 行")
                                    }
                                }
                            }
                        } else {
                            ScrollColumn(state = rememberTransformingLazyColumnState()) {
                                item {
                                    Chip(
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("二级页") },
                                        secondaryLabel = { Text("返回后上一页位置不变") },
                                        onClick = back
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("第 12 行"))
        compose.waitForIdle()
        compose.onNodeWithText("第 12 行").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("二级页").assertExists()
        compose.onNodeWithText("二级页").performClick()
        compose.waitForIdle()
        compose.waitForIdle()
        compose.onNodeWithText("第 12 行").assertExists()
        compose.onNodeWithText("第 1 行").assertDoesNotExist()
    }
}
