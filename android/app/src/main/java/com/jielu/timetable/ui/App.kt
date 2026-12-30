package com.jielu.timetable.ui

import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.animation.core.LinearEasing

import androidx.compose.animation.core.Animatable

import androidx.lifecycle.LifecycleEventObserver

import androidx.lifecycle.Lifecycle

import androidx.compose.ui.platform.LocalLifecycleOwner

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jielu.timetable.BuildConfig
import com.jielu.timetable.data.AppPrefs
import com.jielu.timetable.data.Course
import com.jielu.timetable.data.CrashCenter
import com.jielu.timetable.data.CourseState
import com.jielu.timetable.data.ScheduleData
import com.jielu.timetable.data.ScheduleStore
import com.jielu.timetable.data.UpdateChecker
import com.jielu.timetable.data.UpdateInfo
import com.jielu.timetable.data.stateAt
import com.jielu.timetable.data.weekdayCN
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.delay

private val NAV_ITEMS = listOf(
    NavItem("课表", Icons.Filled.List),
    NavItem("日历", Icons.Filled.DateRange),
    NavItem("设置", Icons.Filled.Settings)
)

@Composable
fun JieluApp() {
    val data by ScheduleStore.data.collectAsState()
    val prefs by AppPrefs.prefs.collectAsState()
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (prefs.theme) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val crashReport by CrashCenter.report.collectAsState()
    val crashNow = crashReport
    if (crashNow != null) {
        // 出现错误时取消所有页面渲染，只显示错误报告页
        JieluTheme(Palettes.byKey(prefs.palette), dark, prefs.dynamicColor) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                CrashReportScreen(crashNow)
            }
        }
        return
    }

    var page by rememberSaveable { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var sheet by remember { mutableStateOf<SheetHost?>(null) }
    var toast by remember { mutableStateOf("") }
    var loadingDemo by remember { mutableStateOf(false) }
    var progressDemo by remember { mutableStateOf(false) }
    var pageDemo by remember { mutableStateOf(false) }
    var listScrolling by remember { mutableStateOf(false) }
    var autoUpdate by remember { mutableStateOf<UpdateInfo?>(null) }

    LaunchedEffect(toast) {
        if (toast.isNotEmpty()) {
            delay(2200)
            toast = ""
        }
    }
    LaunchedEffect(pageDemo) {
        if (pageDemo) {
            for (target in listOf(1, 2, 0)) {
                delay(700)
                page = target
            }
            pageDemo = false
        }
    }
    // 每次打开 / 换日时清掉已经过期的调休、请假
    LaunchedEffect(Unit) { ScheduleStore.pruneExpiredAdjustments() }
    // 进入主界面时自动检查一次更新；超时或失败不重试，可在设置里关闭
    LaunchedEffect(prefs.onboardingVersion) {
        if (prefs.onboardingVersion == BuildConfig.VERSION_CODE && prefs.autoCheckUpdate) {
            val latest = UpdateChecker.fetchLatest()
            if (latest != null && UpdateChecker.isNewer(latest.version, BuildConfig.VERSION_NAME)) {
                autoUpdate = latest
            }
        }
    }

    JieluTheme(Palettes.byKey(prefs.palette), dark, prefs.dynamicColor) {
        // Surface 会把 LocalContentColor 设成 onBackground；缺了它，深色模式下
        // 没显式写颜色的文字会退回默认的黑色，直接看不见
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (prefs.onboardingVersion != BuildConfig.VERSION_CODE) {
            // 初次启动或版本更新后先走一遍引导：颜色 → 进度条样式 → 隐藏上完的课
            PhoneOnboarding(
                prefs = prefs,
                onDone = {
                    // 走完引导统一回到课表首页；调试中心重看引导后也不会停在设置页
                    page = 0
                    selected = LocalDate.now()
                    sheet = null
                    AppPrefs.markOnboardingDone()
                }
            )
        } else {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().systemBarsPadding()) {
                // Typecho M3E 的页面切换：不做平移，新页从 0.96× 淡入放大、
                // 旧页快速淡出（320ms 空间弹簧 + 140ms 淡出）
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        (
                            fadeIn(tween(160, easing = M3EEffects)) + scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(240, easing = M3ESpatial)
                            )
                            ).togetherWith(fadeOut(tween(100, easing = M3EEffects)))
                    },
                    label = "phone-page"
                ) { target ->
                    when (target) {
                        0 -> TodayScreen(
                            data = data,
                            date = selected,
                            onPickDate = { selected = it },
                            onOpenCourse = { course, _ -> sheet = SheetHost.CourseDetail(course, selected) },
                            onAdd = { sheet = SheetHost.CourseEdit(null, selected) },
                            ringStyle = prefs.ringStyle,
                            hideFinished = prefs.hideFinished,
                            secondsLastMinute = prefs.secondsLastMinute,
                            onScrollActive = { listScrolling = it }
                        )
                        1 -> CalendarScreen(
                            data = data,
                            selected = selected,
                            onSelect = { selected = it },
                            onOpenCourse = { sheet = SheetHost.CourseDetail(it, selected) },
                            onAdd = { sheet = SheetHost.CourseEdit(null, selected) },
                            onScrollActive = { listScrolling = it }
                        )
                        else -> SettingsScreen(
                            data = data,
                            prefs = prefs,
                            onOpen = { sheet = it },
                            onToast = { toast = it },
                            onScrollActive = { listScrolling = it }
                        )
                    }
                }
            }

            NavCapsule(
                page = page,
                items = NAV_ITEMS,
                onPage = { page = it },
                modifier = Modifier.align(Alignment.BottomCenter).systemBarsPadding(),
                scrolling = listScrolling
            )

            if (progressDemo) {
                // 调试中心的进度条测试：10 秒内从 0 走到 100%
                BackHandler(enabled = true) { progressDemo = false }
                val progress = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    progress.snapTo(0f)
                    progress.animateTo(1f, tween(10_000, easing = LinearEasing))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                        .clickable { progressDemo = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 30.dp, vertical = 24.dp)
                    ) {
                        Box(Modifier.size(180.dp), contentAlignment = Alignment.Center) {
                            WaveProgressRing(
                                progress = progress.value,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 14.dp,
                                restartKey = Unit,
                                style = prefs.ringStyle
                            )
                            Text(
                                "${(progress.value * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("进度条 10 秒测试", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "从 0 到 100% · 点按任意处返回",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (loadingDemo) {
                // 调试中心的加载动画演示：全屏二级层，一直循环，点任意处或返回键收起
                BackHandler(enabled = true) { loadingDemo = false }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                        .clickable { loadingDemo = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 34.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExpressiveLoading(size = 72.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "加载动画一直显示",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "圆点绕透明圆轨道旋转 · 尾迹等粗同色缓慢伸缩\n点按任意处返回",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            SheetLayer(
                sheet = sheet,
                onDismiss = { sheet = null },
                onReplace = { sheet = it },
                onToast = { toast = it },
                onDebugLoading = { loadingDemo = true },
                onDebugProgress = { progressDemo = true },
                onDebugPages = { pageDemo = true },
                onDebugRing = {
                    selected = LocalDate.now()
                    page = 0
                    toast = "回到课表，看圆环从零转起"
                }
            )

            // 提示条画在弹层之上，弹层里的“提示条”测试与操作反馈才不会被遮住
            if (toast.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 104.dp, start = 24.dp, end = 24.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(toast, color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 13.sp)
                }
            }

            autoUpdate?.let { info ->
                UpdateDialog(info = info, onDismiss = { autoUpdate = null })
            }
        }
        }
        }
    }
}

/* ---------- 今日 ---------- */

@Composable
fun TodayScreen(
    data: ScheduleData?,
    date: LocalDate,
    onPickDate: (LocalDate) -> Unit,
    onOpenCourse: (Course, LocalDate) -> Unit,
    onAdd: () -> Unit,
    ringStyle: String = RingStyles.ARC,
    hideFinished: Boolean = false,
    secondsLastMinute: Boolean = true,
    onScrollActive: (Boolean) -> Unit = {}
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState, onScrollActive) {
        snapshotFlow { listState.isScrollInProgress }.collect { onScrollActive(it) }
    }
    DisposableEffect(listState) {
        onDispose { onScrollActive(false) }
    }
    // 退到后台再回来时立即按当前时间刷新，避免进度停在退后台之前
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 最后 1 分钟且开了开关时，改成每秒刷新显示秒数
    val now by produceState(LocalDateTime.now(), data, secondsLastMinute, resumeTick) {
        while (true) {
            val current = LocalDateTime.now()
            value = current
            val mins = current.hour * 60 + current.minute
            val active = data?.stateAt(current.toLocalDate(), mins) as? CourseState.Active
            val fast = secondsLastMinute && active != null && active.leftMinutes <= 1
            delay(
                if (fast) {
                    1_000L - current.nano / 1_000_000L + 20L
                } else {
                    20_000L
                }
            )
        }
    }
    val today = now.toLocalDate()
    val minutes = now.hour * 60 + now.minute
    val allCourses = remember(data, date) { data?.coursesOn(date).orEmpty() }
    // 「不显示已上完的课程」只作用于今天：已经到下课时间的课从列表收起，标题与空态跟着变
    val courses = remember(allCourses, date, today, minutes, hideFinished) {
        if (hideFinished && date == today) {
            allCourses.filterNot { minutes >= ScheduleData.minutesOf(it.end) }
        } else {
            allCourses
        }
    }
    val allDone = allCourses.isNotEmpty() && courses.isEmpty()
    val state = remember(data, date, minutes) { data?.stateAt(date, minutes) }
    val secondsLeft: Int? = if (secondsLastMinute && state is CourseState.Active && state.leftMinutes <= 1) {
        val endSec = ScheduleData.minutesOf(state.course.end) * 60
        val nowSec = minutes * 60 + now.second
        (endSec - nowSec).coerceAtLeast(1)
    } else {
        null
    }
    val monday = remember(date) { date.minusDays((date.dayOfWeek.value - 1).toLong()) }

    // 跨过零点后也自动清掉刚过期的调休 / 请假
    LaunchedEffect(today) { ScheduleStore.pruneExpiredAdjustments() }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 0)) {
                todayHeader(data, date, courses.size, minutes)
            }
        }
        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 1)) {
                weekStrip(data, monday, date, today, onPickDate)
            }
        }
        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 2)) {
                heroCard(data, state, ringStyle, secondsLeft)
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .m3eScrollItem(listState, 3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        allCourses.isEmpty() -> "课程"
                        allDone -> "今日课程已结束"
                        else -> "今日 ${courses.size} 节"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onAdd) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "添加课程",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(OrganicShapes.blob)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(8.dp)
                    )
                }
            }
        }
        if (courses.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 4)) {
                    Text(
                        text = when {
                            allDone -> "今天的课都上完了，剩下的时间留给自己。"
                            date == today -> "今天没有课，可以安排一下自己的时间。"
                            else -> "这一天没有课。"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        } else {
            items(courses.size, key = { courses[it].id }) { index ->
                val course = courses[index]
                val start = ScheduleData.minutesOf(course.start)
                val end = ScheduleData.minutesOf(course.end)
                val active = date == today && minutes in start until end
                val past = date == today && minutes >= end
                CourseRow(
                    course, active, past,
                    onClick = { onOpenCourse(course, date) },
                    modifier = Modifier
                        .m3eScrollItem(listState, 4 + index)
                        .animateItem(
                            fadeInSpec = tween(240, easing = M3EEffects),
                            placementSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                            fadeOutSpec = tween(160, easing = M3EEffects)
                        )
                )
            }
        }
    }
}

@Composable
private fun todayHeader(data: ScheduleData?, date: LocalDate, count: Int, minutes: Int) {
    val week = data?.weekOf(date) ?: 0
    val parity = when {
        week <= 0 -> ""
        week % 2 == 1 -> "单周"
        else -> "双周"
    }
    Column {
        Text(
            text = "${date.monthValue} 月 ${date.dayOfMonth} 日",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = ""
                + weekdayCN(date)
                + (if (week > 0) " · 第 $week 周" else "")
                + (if (parity.isNotEmpty()) " · $parity" else ""),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )
        // MD3E 的波浪线：标题下面压一小段，给整页定个调
        WavyDivider(
            modifier = Modifier
                .padding(top = 8.dp)
                .width(58.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
            amplitude = 1.8.dp,
            wavelength = 10.dp,
            strokeWidth = 2.dp
        )
    }
}

@Composable
private fun weekStrip(
    data: ScheduleData?,
    monday: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    onPick: (LocalDate) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        for (offset in 0..6) {
            val day = monday.plusDays(offset.toLong())
            val isSelected = day == selected
            val isToday = day == today
            val has = remember(data, day) { data?.coursesOn(day)?.isNotEmpty() == true }
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPick(day) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = weekdayCN(day).removePrefix("周"),
                    fontSize = 11.sp,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                // Typecho 日期戳：选中时曲奇形状 rotate(10deg) scale(1.08)，480ms 空间弹簧
                val stamp by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = tween(480, easing = M3ESpatial),
                    label = "week-stamp"
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            rotationZ = 10f * stamp
                            val scale = 1f + 0.08f * stamp
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(OrganicShapes.cookie9)
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .then(
                            if (isToday && !isSelected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, OrganicShapes.cookie9)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${day.dayOfMonth}",
                        fontSize = 14.sp,
                        fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (has) if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            else Color.Transparent
                        )
                )
            }
        }
    }
}

@Composable
private fun heroCard(
    data: ScheduleData?,
    state: CourseState?,
    ringStyle: String = RingStyles.ARC,
    secondsLeft: Int? = null
) {
    val scheme = MaterialTheme.colorScheme
    val tinted = state is CourseState.Active || state is CourseState.Upcoming
    Card(
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (tinted) scheme.primaryContainer else scheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
        when (state) {
            is CourseState.Active -> {
                val tone = courseColor(state.course.tone, isDarkColors())
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("正在上课", color = tone, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            state.course.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            listOf(state.course.room, state.course.teacher).filter { it.isNotBlank() }.joinToString(" · "),
                            color = scheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "还有 " + (secondsLeft?.let { "$it 秒" } ?: "${state.leftMinutes} 分钟"),
                            color = tone,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        WaveProgressRing(
                            progress = state.progress,
                            color = tone,
                            modifier = Modifier.size(96.dp),
                            strokeWidth = 9.dp,
                            restartKey = state.course.id,
                            style = ringStyle
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${(state.progress * 100).toInt()}%",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("进行中", fontSize = 10.sp, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
            is CourseState.Upcoming -> {
                val tone = courseColor(state.course.tone, isDarkColors())
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("接下来", color = tone, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        state.course.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${state.course.start} – ${state.course.end} · ${state.inMinutes} 分钟后",
                        color = scheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                    val meta = listOf(state.course.room, state.course.teacher).filter { it.isNotBlank() }
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(meta.joinToString(" · "), color = scheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
            }
            is CourseState.Done -> {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("今日课程结束", color = scheme.onSurfaceVariant, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "今天的课结束了。",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("最后一节 ${state.lastEnd} 下课", color = scheme.onSurfaceVariant, fontSize = 14.sp)
                }
            }
            else -> {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("今天", color = scheme.onSurfaceVariant, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (data == null) "还没有课表" else "今天没有课。",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (data == null) "点右上角的 + 添加第一门课程" else "可以安排一下自己的时间。",
                        color = scheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }
        }
        WavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 14.dp),
            color = scheme.onSurfaceVariant.copy(alpha = 0.30f),
            amplitude = 1.5.dp,
            wavelength = 12.dp,
            strokeWidth = 1.6.dp
        )
        }
    }
}

@Composable
private fun isDarkColors(): Boolean = MaterialTheme.colorScheme.surface.isDarkSurface()

@Composable
fun CourseRow(
    course: Course,
    active: Boolean,
    past: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tone = courseColor(course.tone, isDarkColors())
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (active) tone.copy(alpha = 0.16f) else scheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(54.dp)) {
            Text(course.start, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (past) scheme.onSurfaceVariant else tone)
            Text(course.end, fontSize = 11.sp, color = scheme.onSurfaceVariant)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = course.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (past) scheme.onSurfaceVariant else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOf(course.room, course.teacher).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(meta, fontSize = 12.sp, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (active) {
            Text("现在", fontSize = 11.sp, color = tone, fontWeight = FontWeight.SemiBold)
        }
    }
}
