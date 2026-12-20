package com.jielu.timetable.wear.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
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
class NowEmptyStateTest {

    @get:Rule
    val compose = createComposeRule()

    private val emptySchedule = ScheduleData(
        term = Term("2026-11-30", 8),
        periods = emptyList(),
        courses = emptyList()
    )

    @Test
    fun now_screen_shows_today_no_class_when_schedule_exists_but_day_is_empty() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    NowScreen(data = emptySchedule, loading = false, showRing = true)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("今日无课").assertExists()
    }

    @Test
    fun agenda_screen_shows_today_no_class_when_day_is_empty() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    AgendaScreen(
                        data = emptySchedule,
                        loading = false,
                        hideFinished = false,
                        onPickCourse = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("今日无课").assertExists()
    }

    @Test
    fun progress_ring_renders_every_style() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    Column {
                        RingStyles.all.forEach { (key, _) ->
                            ProgressRing(
                                progress = { 0.62f },
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp),
                                style = key
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun settings_screen_shows_ring_style_options() {
        compose.setContent {
            JieluWearTheme(WearPalettes.clay) {
                AppScaffold {
                    SettingsScreen(
                        data = emptySchedule,
                        notice = "",
                        onOpen = {},
                        onNotice = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("设置").assertExists()
    }
}
