package com.jielu.timetable.wear.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.jielu.timetable.wear.WearApp
import com.jielu.timetable.wear.data.ScheduleStore
import com.jielu.timetable.wear.data.SettingsStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Text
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
class OverlayCrashTest {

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
    fun pushing_overlay_hides_pager_page_and_shows_courses() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    var overlay by remember { mutableStateOf(false) }
                    val progress = remember { Animatable(0f) }
                    LaunchedEffect(overlay) {
                        if (overlay) {
                            progress.snapTo(0f)
                            progress.animateTo(1f)
                        }
                    }
                    Box(Modifier.fillMaxSize()) {
                        HorizontalPager(state = rememberPagerState { 1 }) { _ ->
                            CompositionLocalProvider(LocalScreenIsActive provides !overlay) {
                                ScrollColumn(state = rememberTransformingLazyColumnState()) {
                                    item {
                                        Chip(
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("课程管理") },
                                            secondaryLabel = { Text("点我打开二级页") },
                                            onClick = { overlay = true }
                                        )
                                    }
                                }
                            }
                        }
                        if (overlay) {
                            StackLayer(
                                stack = listOf(1),
                                progress = progress,
                                onPop = {},
                                onClear = {}
                            ) { _, _, _ ->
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
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("课程管理").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("新增课程").assertExists()
    }

    @Test
    fun wear_app_renders_and_pages_with_m3_scaffold() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SettingsStore.init(context)
        SettingsStore.markHintShown()
        ScheduleStore.init(context)

        compose.setContent { WearApp() }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { swipeRight() }
        compose.waitForIdle()
        compose.onRoot().assertExists()
    }
}
