package com.jielu.timetable.wear

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.ScheduleStore
import com.jielu.timetable.wear.data.SettingsStore
import com.jielu.timetable.wear.ui.AgendaScreen
import com.jielu.timetable.wear.ui.Chip
import com.jielu.timetable.wear.ui.ChipDefaults
import com.jielu.timetable.wear.ui.CalendarScreen
import com.jielu.timetable.wear.ui.CourseDetailScreen
import com.jielu.timetable.wear.ui.DebugBus
import com.jielu.timetable.wear.ui.JieluColors
import com.jielu.timetable.wear.ui.JieluWearTheme
import com.jielu.timetable.wear.ui.NowScreen
import com.jielu.timetable.wear.ui.SettingsDetailScreen
import com.jielu.timetable.wear.ui.SettingsRoute
import com.jielu.timetable.wear.ui.SettingsScreen
import com.jielu.timetable.wear.ui.StackLayer
import com.jielu.timetable.wear.ui.DayScreen
import com.jielu.timetable.wear.ui.WeekScreen
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

private const val PAGE_COUNT = 4

/**
 * 盖在 Pager 之上的页面。三种来源共用一个栈，
 * 于是「右滑返回」和层叠动画在所有二级页上的手感完全一致。
 */
private sealed interface OverlayScreen {
    data class Setting(val route: SettingsRoute) : OverlayScreen
    data class Week(val date: LocalDate) : OverlayScreen
    data class Day(val date: LocalDate) : OverlayScreen
    data class Lesson(val course: Course) : OverlayScreen
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WearApp() {
    val data by ScheduleStore.data.collectAsState()
    val loading by ScheduleStore.loading.collectAsState()
    val settings by SettingsStore.settings.collectAsState()
    val pagerState = rememberPagerState(initialPage = 0) { PAGE_COUNT }

    // 二级页栈：空就表示停在 Pager 的四页主界面上。
    // 它同时决定 Pager 能不能横滑 —— 二级页开着时锁住，免得一划就把页面甩走。
    val overlay = remember { mutableStateListOf<OverlayScreen>() }
    var settingsNotice by remember { mutableStateOf("") }
    // 覆盖层进度：0 完全露出 Pager，1 完全盖住。
    // 放在这里是因为 Pager 也要跟着缩放，两边共用同一个进度才不脱节。
    val layerProgress = remember { Animatable(0f) }
    val covered = overlay.isNotEmpty()

    // 冷启动最重的一块是「首帧同时建好几页」：今日页十来个 Chip、本周页七行，
    // 全在进入的那一帧里组合，低端表就会先卡半秒。所以首帧只建当前页，
    // 画面出来、且没有正在滑动时，再把邻居页预组合上，后续翻页依旧跟手。
    var prefetch by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        delay(1200)
        while (pagerState.isScrollInProgress) delay(120)
        prefetch = 1
    }

    JieluWearTheme(settings.palette) {
        AppScaffold {
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // 二级页压上来时整块 Pager 退到后面，形成层次
                            val scale = 1f - 0.10f * layerProgress.value
                            scaleX = scale
                            scaleY = scale
                        },
                    // 预组合相邻页：滑动第一帧就有现成的树；key 固定，来回滑动不会
                    // 反复销毁重建整页的滚动状态。首帧先取 0，见上面的 prefetch。
                    beyondViewportPageCount = prefetch,
                    userScrollEnabled = !covered,
                    key = { index -> index }
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            // M3 的 shared axis：翻页时旧页缩小淡出、新页放大进入，
                            // 和 Pager 自身的位移叠在一起就有了纵深。
                            // 状态在绘制阶段读取，滑动中只改图层属性，不重组。
                            .graphicsLayer {
                                val offset = pagerState.currentPage - page +
                                    pagerState.currentPageOffsetFraction
                                val distance = abs(offset).coerceIn(0f, 1f)
                                val scale = 1f - 0.14f * distance
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - 0.45f * distance
                            }
                    ) {
                        // 只有停稳的当前页向 AppScaffold 上报滚动状态；预取的其他页静默，
                        // 否则 TimeText 会跟着最后组合的那一页走。
                        CompositionLocalProvider(
                            LocalScreenIsActive provides (!covered && pagerState.settledPage == page)
                        ) {
                        when (page) {
                            0 -> NowScreen(
                                data = data,
                                loading = loading,
                                showRing = settings.showRing,
                                // 停稳在当前页才播“进入”动画；滑走再回来会重新来一遍
                                visible = pagerState.settledPage == 0
                            )
                            1 -> AgendaScreen(
                                data = data,
                                loading = loading,
                                hideFinished = settings.hideFinished,
                                onPickCourse = { overlay.add(OverlayScreen.Lesson(it)) }
                            )
                            2 -> CalendarScreen(
                                data = data,
                                loading = loading,
                                onPickDate = { overlay.add(OverlayScreen.Week(it)) }
                            )
                            else -> SettingsScreen(
                                data = data,
                                notice = settingsNotice,
                                onOpen = {
                                    settingsNotice = ""
                                    overlay.add(OverlayScreen.Setting(it))
                                },
                                onNotice = { settingsNotice = it }
                            )
                        }
                        }
                    }
                }

                PageDots(
                    pagerState = pagerState,
                    visible = !covered,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                )

                if (settings.hintVersion != BuildConfig.VERSION_CODE) {
                    FirstRunHint(onDismiss = { SettingsStore.markHintShown() })
                }

                // 盖在 Pager 之上、TimeText 之下（同在 Scaffold 内容里，TimeText 后画）
                StackLayer(
                    stack = overlay,
                    progress = layerProgress,
                    onPop = {
                        if (overlay.isNotEmpty()) overlay.removeAt(overlay.lastIndex)
                    },
                    onClear = { overlay.clear() }
                ) { screen, back, exit ->
                    when (screen) {
                        is OverlayScreen.Setting -> SettingsDetailScreen(
                            route = screen.route,
                            data = data,
                            notice = settingsNotice,
                            onNotice = { settingsNotice = it },
                            onPush = { overlay.add(OverlayScreen.Setting(it)) },
                            onReplace = {
                                if (overlay.isNotEmpty()) {
                                    overlay[overlay.lastIndex] = OverlayScreen.Setting(it)
                                }
                            },
                            onBack = back,
                            onExit = exit
                        )
                        is OverlayScreen.Week -> WeekScreen(
                            data = data,
                            date = screen.date,
                            onPickDay = { overlay.add(OverlayScreen.Day(it)) },
                            onBack = back
                        )
                        is OverlayScreen.Day -> DayScreen(
                            data = data,
                            date = screen.date,
                            onPickCourse = { overlay.add(OverlayScreen.Lesson(it)) },
                            onBack = back
                        )
                        is OverlayScreen.Lesson -> CourseDetailScreen(
                            course = screen.course,
                            onBack = back
                        )
                    }
                }
            }
        }
    }
}

/**
 * 页点贴在表盘底边，避开顶部 TimeText。
 *
 * 平时不出现：只有翻页时亮起，停稳 1.9 秒后淡出。调试模式可以手动点亮一次。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageDots(
    pagerState: PagerState,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    // 状态在这里读，翻页时只重组这一行圆点，不牵动 Pager 里的页面
    val current = pagerState.currentPage
    val flash by DebugBus.dotsFlash.collectAsState()
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }.collectLatest { scrolling ->
            if (scrolling) {
                revealed = true
            } else {
                delay(1900)
                revealed = false
            }
        }
    }
    // 动画实验室的「闪一下页点」
    LaunchedEffect(flash) {
        if (flash > 0) {
            revealed = true
            delay(2200)
            revealed = false
        }
    }

    AnimatedVisibility(
        visible = visible && revealed,
        modifier = modifier,
        enter = fadeIn(tween(140)) + slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 },
        exit = fadeOut(tween(320)) + slideOutVertically(tween(260)) { it / 2 }
    ) {
        // 小胶囊：一个半透明胶囊里装着所有页位，当前页拉长成一条小药丸
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(JieluColors.Surface.copy(alpha = 0.72f))
                .padding(horizontal = 4.dp, vertical = 3.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(PAGE_COUNT) { index ->
                    val active = index == current
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 12.dp else 4.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else JieluColors.Muted.copy(alpha = 0.45f)
                            )
                    )
                }
            }
        }
    }
}

/**
 * 首次启动提示，只弹一次。
 *
 * 冷启动时系统还在给应用做编译优化，低端表会卡上一阵，很容易被当成「这应用有问题」。
 * 这里把原因和办法说清楚：放上充电座闲置一会儿，等系统编译完就顺畅了。
 */
@Composable
private fun FirstRunHint(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            // 半透明遮罩，同时吃掉所有触摸 —— 弹窗没关之前，底下的页面不能滑也不能点
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
            .background(Color.Black.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "首次运行会有些卡顿",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "这属于正常现象。放上充电座闲置一会儿，等系统完成编译后就会明显改善。",
                style = MaterialTheme.typography.bodySmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Chip(
                modifier = Modifier.fillMaxWidth(0.72f),
                label = { Text("知道了") },
                onClick = onDismiss,
                colors = ChipDefaults.primaryChipColors()
            )
        }
    }
}
