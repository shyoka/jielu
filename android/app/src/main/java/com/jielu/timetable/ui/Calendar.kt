package com.jielu.timetable.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jielu.timetable.data.Course
import com.jielu.timetable.data.ScheduleData
import com.jielu.timetable.data.weekdayCN
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    data: ScheduleData?,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onOpenCourse: (Course) -> Unit,
    onAdd: () -> Unit,
    onScrollActive: (Boolean) -> Unit = {}
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState, onScrollActive) {
        snapshotFlow { listState.isScrollInProgress }.collect { onScrollActive(it) }
    }
    DisposableEffect(listState) {
        onDispose { onScrollActive(false) }
    }
    var month by remember { mutableStateOf(YearMonth.from(selected)) }
    val today = remember { LocalDate.now() }
    val scheme = MaterialTheme.colorScheme

    val cells = remember(month) {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - 1
        List(42) { first.minusDays(leading.toLong()).plusDays(it.toLong()) }
    }
    val marked = remember(data, month) {
        cells.filter { YearMonth.from(it) == month && data?.coursesOn(it)?.isNotEmpty() == true }.toSet()
    }
    val monthStat = remember(data, month) {
        var lessons = 0
        var days = 0
        cells.forEach { day ->
            if (YearMonth.from(day) == month) {
                val count = data?.coursesOn(day)?.size ?: 0
                if (count > 0) {
                    lessons += count
                    days += 1
                }
            }
        }
        lessons to days
    }
    val courses = remember(data, selected) { data?.coursesOn(selected).orEmpty() }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .m3eScrollItem(listState, 0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${month.year} 年 ${month.monthValue} 月",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${monthStat.first} 节课 · ${monthStat.second} 个上课日",
                        color = scheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    WavyDivider(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .width(48.dp),
                        color = scheme.primary.copy(alpha = 0.68f),
                        amplitude = 1.7.dp,
                        wavelength = 9.dp,
                        strokeWidth = 1.8.dp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (month != YearMonth.from(today)) {
                        TextButton(onClick = { month = YearMonth.from(today); onSelect(today) }) {
                            Text("今天", fontSize = 13.sp)
                        }
                    }
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上个月")
                    }
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下个月")
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().m3eScrollItem(listState, 1)) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { name ->
                    Text(
                        text = name,
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            Column(
                modifier = Modifier.m3eScrollItem(listState, 2),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            val inMonth = YearMonth.from(day) == month
                            val isToday = day == today
                            val isSelected = day == selected
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // Typecho 日期戳：选中时 rotate(10deg) scale(1.07)
                                val stamp by animateFloatAsState(
                                    targetValue = if (isSelected) 1f else 0f,
                                    animationSpec = tween(480, easing = M3ESpatial),
                                    label = "cal-stamp"
                                )
                                Column(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .graphicsLayer {
                                            rotationZ = 10f * stamp
                                            val s = 1f + 0.07f * stamp
                                            scaleX = s
                                            scaleY = s
                                        }
                                        // MD3E 的曲奇日期戳：今天与选中日不再用正圆
                                        .clip(OrganicShapes.cookie9)
                                        .then(
                                            when {
                                                isSelected -> Modifier.background(scheme.primary)
                                                isToday -> Modifier.border(1.5.dp, scheme.primary, OrganicShapes.cookie9)
                                                else -> Modifier
                                            }
                                        )
                                        .clickable {
                                            if (!inMonth) month = YearMonth.from(day)
                                            onSelect(day)
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${day.dayOfMonth}",
                                        fontSize = 14.sp,
                                        fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> scheme.onPrimary
                                            !inMonth -> scheme.onSurfaceVariant.copy(alpha = 0.4f)
                                            isToday -> scheme.primary
                                            day in marked -> scheme.primary
                                            else -> scheme.onSurface
                                        }
                                    )
                                    if (day in marked) {
                                        Box(
                                            Modifier
                                                .padding(top = 2.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) scheme.onPrimary else scheme.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.m3eScrollItem(listState, 3)) {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${selected.monthValue} 月 ${selected.dayOfMonth} 日 · ${weekdayCN(selected)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (courses.isEmpty()) "没有课程" else "${courses.size} 节课",
                        color = scheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    WavyDivider(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .width(42.dp),
                        color = scheme.primary.copy(alpha = 0.60f),
                        amplitude = 1.6.dp,
                        wavelength = 9.dp,
                        strokeWidth = 1.8.dp
                    )
                }
                IconButton(onClick = onAdd) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "添加课程",
                        tint = scheme.primary,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(OrganicShapes.blob)
                            .background(scheme.primaryContainer)
                            .padding(8.dp)
                    )
                }
            }
            }
        }
        if (courses.isEmpty()) {
            item {
                Box(Modifier.m3eScrollItem(listState, 4)) {
                    Text(
                        "这一天没有课。",
                        color = scheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        } else {
            items(courses.size, key = { courses[it].id }) { index ->
                val course = courses[index]
                CourseRow(
                    course, false, false,
                    onClick = { onOpenCourse(course) },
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
