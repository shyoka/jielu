package com.jielu.timetable.wear.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.rememberScalingLazyListState
import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.ScheduleData
import com.jielu.timetable.wear.data.weekdayCN
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val WEEK_HEADS = listOf("一", "二", "三", "四", "五", "六", "日")

/**
 * 月历。
 *
 * 原来这里是「本周」——固定七天，想看别的周得先翻到「课程管理」再点日期。
 * 换成月历后，任何一个月都能直接翻，点某天就展开那一整周。
 *
 * 性能上做了两处：
 *  1. 有课的日期在后台算一次（整个月 42 个格子一次扫描），滚动/动画时不再碰数据层；
 *  2. 格子只用 Text + 一个圆点，没有 Chip、没有阴影，低端表也能一帧画完。
 */
@Composable
fun CalendarScreen(
    data: ScheduleData?,
    loading: Boolean,
    onPickDate: (LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    val thisMonth = remember(today) { YearMonth.from(today) }
    var month by remember { mutableStateOf(thisMonth) }

    // 切月时先清空，算完再填；42 次判断在后台不到 1 毫秒，肉眼只看到点「刷」地出现
    val marked by produceState(emptySet<Int>(), data, month) {
        value = if (data == null) {
            emptySet()
        } else {
            withContext(Dispatchers.Default) {
                (1..month.lengthOfMonth())
                    .filter { day -> data.coursesOn(month.atDay(day)).isNotEmpty() }
                    .toSet()
            }
        }
    }

    // 顶部 24dp 让给 TimeText，底部只留一点点；圆形表盘的上下弧本来就不适合放内容
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 8.dp, end = 8.dp, top = 28.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.Center
    ) {
        // 标题：翻月 + 回今天（点中间那块）
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepButton("‹", { month = month.minusMonths(1) }, size = 32)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { month = thisMonth }
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = "${month.monthValue} 月",
                    style = MaterialTheme.typography.title3,
                    maxLines = 1
                )
                Text(
                    text = if (month == thisMonth) "${month.year}" else "回今天",
                    style = MaterialTheme.typography.caption2,
                    color = if (month == thisMonth) JieluColors.Muted else MaterialTheme.colors.primary,
                    maxLines = 1
                )
            }
            StepButton("›", { month = month.plusMonths(1) }, size = 32)
        }

        Spacer(modifier = Modifier.size(2.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            WEEK_HEADS.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.caption2,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 换月时只做一次很短的交叉淡化：两种月份不会同时存在太久，
        // 42 个格子的组合成本压在 150ms 里摊开。
        // 高度按行数算死（一行 18dp），不跟着剩余空间伸缩 —— 小表上正好放得下。
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                fadeIn(tween(150)).togetherWith(fadeOut(tween(110)))
            },
            label = "month",
            // 高度按最多六行锁死：4 行的月份不会让整块日历跳一下
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp)
        ) { target ->
            MonthGrid(
                month = target,
                today = today,
                marked = if (target == month) marked else emptySet(),
                onPickDate = onPickDate
            )
        }

        if (data == null) {
            Text(
                text = if (loading) "正在载入" else "还没有课表",
                style = MaterialTheme.typography.caption2,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** 一个月按周排成 4–6 行，首尾补上邻月的日期，保证每行都是七天。 */
private fun monthCells(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val start = first.minusDays(leading.toLong())
    val rows = (leading + month.lengthOfMonth() + 6) / 7
    return List(rows * 7) { start.plusDays(it.toLong()) }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    marked: Set<Int>,
    onPickDate: (LocalDate) -> Unit
) {
    val cells = remember(month) { monthCells(month) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center
    ) {
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth().height(17.dp)) {
                week.forEach { date ->
                    val inMonth = YearMonth.from(date) == month
                    DayCell(
                        date = date,
                        inMonth = inMonth,
                        isToday = date == today,
                        hasCourse = inMonth && date.dayOfMonth in marked,
                        onClick = { onPickDate(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    hasCourse: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 一格只有 18dp 高，塞不下「数字 + 下面一个点」两行。有没有课改用数字颜色区分：
    // 有课是强调色，今天再叠一个实心圆 —— 信息没少，高度只剩一个圆。
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(if (isToday) MaterialTheme.colors.primary else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${date.dayOfMonth}",
                style = MaterialTheme.typography.caption2,
                color = when {
                    isToday -> MaterialTheme.colors.onPrimary
                    !inMonth -> JieluColors.Muted.copy(alpha = 0.28f)
                    hasCourse -> MaterialTheme.colors.primary
                    else -> JieluColors.OnSurface
                },
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/* ---------- 某一天所在的那一周 ---------- */

/**
 * 点日历上任意一天进来：列出那一天所在整周的课。
 *
 * 每天一个小标题 + 当天的课，全部走 [ScrollColumn]，一屏只画五六条，
 * 一周二三十节课也不会一次性组合出来。
 */
@Composable
fun WeekOfDateScreen(
    data: ScheduleData?,
    date: LocalDate,
    onPickCourse: (Course) -> Unit,
    onBack: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val monday = remember(date) { date.minusDays((date.dayOfWeek.value - 1).toLong()) }
    val sunday = remember(monday) { monday.plusDays(6) }
    val week = data?.weekOf(date) ?: 0
    // 一分钟内不会变，取出循环外，别让每节课的 Chip 各自去读一次系统时钟
    val minutesNow = remember(date) { ScheduleData.nowMinutes() }
    val parity = when {
        week <= 0 -> ""
        week % 2 == 1 -> "单周"
        else -> "双周"
    }
    // 七天的课一次算好：周视图要按天分组，逐天去查会让每条 item 各自过滤一遍
    val days by produceState<List<Pair<LocalDate, List<Course>>>?>(
        initialValue = null,
        data,
        monday
    ) {
        value = if (data == null) null else withContext(Dispatchers.Default) {
            (0..6).map { offset ->
                val day = monday.plusDays(offset.toLong())
                day to data.coursesOn(day)
            }
        }
    }

    ScrollColumn(
        state = rememberScalingLazyListState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${monday.monthValue}/${monday.dayOfMonth} – ${sunday.monthValue}/${sunday.dayOfMonth}",
                    style = MaterialTheme.typography.title2
                )
                Text(
                    text = when {
                        data == null -> "正在载入"
                        week <= 0 -> "开学前"
                        else -> "第 $week 周" + if (parity.isNotEmpty()) " · $parity" else ""
                    },
                    style = MaterialTheme.typography.caption2,
                    color = JieluColors.Muted
                )
            }
        }

        val weekDays = days
        if (weekDays == null) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) { LoadingRing() }
            }
        } else {
            weekDays.forEach { (day, courses) ->
                item {
                    DayHeading(day = day, isToday = day == today, count = courses.size, data = data)
                }
                items(count = courses.size) { index ->
                    val course = courses[index]
                    val start = ScheduleData.minutesOf(course.start)
                    val end = ScheduleData.minutesOf(course.end)
                    val isNow = day == today && minutesNow in start until end
                    val isPast = day == today && minutesNow >= end
                    CourseChip(course, isNow, isPast) { onPickCourse(course) }
                }
            }
        }

        item { BackChip("返回日历", onBack) }
    }
}

@Composable
private fun DayHeading(
    day: LocalDate,
    isToday: Boolean,
    count: Int,
    data: ScheduleData?
) {
    val adjustment = data?.adjustmentOn(day)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = weekdayCN(day),
            style = MaterialTheme.typography.caption1,
            color = if (isToday) MaterialTheme.colors.primary else JieluColors.OnSurface,
            maxLines = 1
        )
        Text(
            text = "  ${day.monthValue}/${day.dayOfMonth}",
            style = MaterialTheme.typography.caption2,
            color = if (isToday) MaterialTheme.colors.primary else JieluColors.Muted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = when {
                adjustment != null && adjustment.type == "swap-in" -> "调休"
                adjustment != null && adjustment.type == "off" -> "放假"
                adjustment != null -> "调走"
                count == 0 -> "无课"
                else -> "$count 节"
            },
            style = MaterialTheme.typography.caption2,
            color = if (adjustment != null) MaterialTheme.colors.primary else JieluColors.Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
