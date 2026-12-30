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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.PagerScaffoldDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.CrashCenter
import com.jielu.timetable.wear.data.ScheduleStore
import com.jielu.timetable.wear.data.SettingsStore
import com.jielu.timetable.wear.ui.AgendaScreen
import com.jielu.timetable.wear.ui.Chip
import com.jielu.timetable.wear.ui.CrashReportScreen
import com.jielu.timetable.wear.ui.ChipDefaults
import com.jielu.timetable.wear.ui.CalendarScreen
import com.jielu.timetable.wear.ui.CourseDetailScreen
import com.jielu.timetable.wear.ui.JieluColors
import com.jielu.timetable.wear.ui.JieluWearTheme
import com.jielu.timetable.wear.ui.LoadingBlock
import com.jielu.timetable.wear.ui.LocalFisheye
import com.jielu.timetable.wear.ui.WearOnboarding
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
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

@Composable
fun WearApp() {
    val settings by SettingsStore.settings.collectAsState()
    val crashReport by CrashCenter.report.collectAsState()
    val crashNow = crashReport
    if (crashNow != null) {
        // 出现错误时取消所有页面渲染，只显示错误报告页
        JieluWearTheme(settings.palette) {
            Box(Modifier.fillMaxSize().background(JieluColors.Background)) {
                CrashReportScreen(crashNow)
            }
        }
        return
    }
    JieluWearTheme(settings.palette) {
        // 列表鱼眼是否生效由设置统一提供：方屏默认关、圆屏默认开，可在设置 / 引导里改
        CompositionLocalProvider(LocalFisheye provides settings.fisheye) {
            if (settings.hintVersion != BuildConfig.VERSION_CODE) {
                // 初次启动或更新后：先走三步引导（欢迎 → 鱼眼 → 进度条样式），
                // 选完才进主界面；之后只有在调试中心重置才会再出现
                AppScaffold {
                    WearOnboarding(onFinish = { SettingsStore.markHintShown() })
                }
            } else {
                WearMain()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WearMain() {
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
    val warmupAll = settings.warmupAll
    // 记录四个主页面是否都已经组合过，用来判断「一次性渲染全部页面」何时完成
    val composedPages = remember {
        mutableStateListOf<Boolean>().apply { repeat(PAGE_COUNT) { add(false) } }
    }
    var warming by remember { mutableStateOf(settings.warmupAll) }
    LaunchedEffect(warmupAll) {
        if (warmupAll) {
            // 实验性：进入时把四个主页面一起渲染，期间用加载动画盖住，全部组合完再露出
            warming = true
            prefetch = PAGE_COUNT - 1
            withTimeoutOrNull(2500) {
                snapshotFlow { composedPages.count { it } }.first { it >= PAGE_COUNT }
            }
            // 再让出几帧，保证页面都已经完成测量与绘制
            withFrameNanos { }
            withFrameNanos { }
            warming = false
        } else {
            warming = false
            prefetch = 0
            delay(1200)
            while (pagerState.isScrollInProgress) delay(120)
            prefetch = 1
        }
    }

    JieluWearTheme(settings.palette) {
        AppScaffold {
            Box(modifier = Modifier.fillMaxSize()) {
                // Wraive 同款：HorizontalPagerScaffold 负责底部分页指示器（M3 的 HorizontalPageIndicator），
                // 翻页时出现、停稳后淡出；滑动手感用 Wear M3 的弹簧吸附
                // 注意：Wear M3 1.5 里 HorizontalPagerScaffold 的 modifier 是加在
                // 页指示器上的，不是加在整块内容上；传 fillMaxSize 会把指示器撑到全屏、
                // 内容落在左上角。这里保持默认，让指示器在底边居中。
                HorizontalPagerScaffold(
                    pagerState = pagerState,
                    pageIndicatorAnimationSpec = PagerScaffoldDefaults.FadeOutAnimationSpec
                ) {
                HorizontalPager(
                    state = pagerState,
                    // 二级页上来时背景保持原样（Wraive 的导航背景不缩放），
                    // 前景页自己用 0.75→1 的缩放淡入叠在上面
                    modifier = Modifier.fillMaxSize(),
                    // 预组合相邻页：滑动第一帧就有现成的树；key 固定，来回滑动不会
                    // 反复销毁重建整页的滚动状态。首帧先取 0，见上面的 prefetch。
                    beyondViewportPageCount = prefetch,
                    userScrollEnabled = !covered,
                    flingBehavior = PagerScaffoldDefaults.snapWithSpringFlingBehavior(pagerState),
                    key = { index -> index },
                    rotaryScrollableBehavior = null
                ) { page ->
                    LaunchedEffect(page) { composedPages[page] = true }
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
                                // 翻页时的鱼眼：居中的页保持原大，往两侧平滑收小、淡出，
                                // 用 smoothstep 让离开中心的一瞬间变化更缓
                                val eased = distance * distance * (3f - 2f * distance)
                                val scale = 1f - 0.20f * eased
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - 0.55f * eased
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
                                visible = pagerState.settledPage == 0,
                                ringStyle = settings.ringStyle,
                                secondsLastMinute = settings.secondsLastMinute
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

                // 实验性：预热所有页面期间用加载动画盖在上面，阻止误触
                if (warmupAll && warming) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(JieluColors.Background)
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent().changes.forEach { it.consume() }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingBlock("正在预热所有页面…")
                    }
                }
            }
        }
    }
}
