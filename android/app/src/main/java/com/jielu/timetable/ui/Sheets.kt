package com.jielu.timetable.ui

import androidx.compose.foundation.layout.navigationBarsPadding

import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.ui.layout.onSizeChanged

import androidx.compose.ui.input.pointer.positionChange

import androidx.compose.ui.input.pointer.PointerEventPass

import androidx.compose.foundation.layout.systemBarsPadding

import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.layout.BoxWithConstraints

import androidx.compose.foundation.interaction.MutableInteractionSource

import androidx.compose.foundation.gestures.awaitFirstDown

import androidx.compose.foundation.gestures.awaitEachGesture

import androidx.compose.runtime.snapshotFlow

import androidx.compose.material3.SheetValue

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.activity.compose.BackHandler

import androidx.compose.animation.core.tween

import com.jielu.timetable.data.UpdateInfo

import com.jielu.timetable.data.UpdateChecker

import com.jielu.timetable.data.WatchSender

import com.jielu.timetable.data.UiPrefs

import androidx.compose.material3.Switch

import androidx.compose.animation.core.animateFloatAsState

import androidx.compose.animation.animateColorAsState

import androidx.compose.runtime.derivedStateOf

import kotlin.math.roundToInt

import kotlin.math.exp

import kotlin.math.abs

import kotlinx.coroutines.Job

import androidx.compose.runtime.withFrameNanos

import androidx.compose.foundation.gestures.rememberDraggableState

import androidx.compose.foundation.gestures.draggable

import androidx.compose.foundation.gestures.Orientation

import androidx.compose.animation.core.animate

import kotlinx.coroutines.launch

import kotlinx.coroutines.CoroutineStart

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.animation.core.spring

import androidx.compose.animation.core.Animatable

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.jielu.timetable.R
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jielu.timetable.BuildConfig
import com.jielu.timetable.data.Adjustment
import com.jielu.timetable.data.AppPrefs
import com.jielu.timetable.data.Course
import com.jielu.timetable.data.CrashCenter
import com.jielu.timetable.data.Period
import com.jielu.timetable.data.ScheduleData
import com.jielu.timetable.data.ScheduleStore
import com.jielu.timetable.data.parseChangelog
import com.jielu.timetable.data.weekdayCN
import java.time.LocalDate
import java.time.YearMonth

/** 手机端所有二级面板的统一入口。 */
sealed interface SheetHost {
    data class CourseDetail(val course: Course, val date: LocalDate) : SheetHost
    data class CourseEdit(val course: Course?, val date: LocalDate?) : SheetHost
    data object Courses : SheetHost
    data object Adjust : SheetHost
    data class AdjustEdit(val kind: String, val id: String? = null) : SheetHost
    data object Periods : SheetHost
    data object Term : SheetHost
    data object Backup : SheetHost
    data object Debug : SheetHost
    data object About : SheetHost
    data object Credits : SheetHost
    data object Changelog : SheetHost
    data object Appearance : SheetHost
    data object ScheduleHub : SheetHost
    data object WatchHub : SheetHost
    data object AboutHub : SheetHost
}

@Composable
fun SheetLayer(
    sheet: SheetHost?,
    onDismiss: () -> Unit,
    onReplace: (SheetHost?) -> Unit,
    onToast: (String) -> Unit,
    onDebugLoading: () -> Unit,
    onDebugProgress: () -> Unit,
    onDebugPages: () -> Unit,
    onDebugRing: () -> Unit
) {
    if (sheet == null) return
    val data by ScheduleStore.data.collectAsState()
    val prefs by AppPrefs.prefs.collectAsState()
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    // 提示条由 App 顶层统一绘制在弹层之上，这里直接用全局提示
    val notify: (String) -> Unit = onToast

    // 0 = 原来的底部弹层高度（最高 620dp）；1 = 全屏二级页形态（锁定，不能再下滑）
    var expand by remember { mutableFloatStateOf(0f) }
    var naturalPx by remember { mutableIntStateOf(0) }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(220, easing = M3EEffects))
    }
    BackHandler(enabled = true) { onDismiss() }

    Box(Modifier.fillMaxSize()) {
        // 遮罩：只有还没进入全屏时点一下可以关闭
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = appear.value }
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { if (expand < 0.5f) onDismiss() }
        )
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val fullPx = constraints.maxHeight.toFloat()
            val density = LocalDensity.current
            // 弹簧动画可能轻微过冲，所有和尺寸、圆角相关的计算都先夹在 0..1
            val progress = expand.coerceIn(0f, 1f)
            val corner = 28f * (1f - progress)
            val heightModifier = if (progress > 0f && naturalPx > 0) {
                val h = naturalPx + (fullPx - naturalPx) * progress
                if (h.isFinite() && h > 0f) Modifier.height(with(density) { h.toDp() }) else Modifier
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(heightModifier)
                    .graphicsLayer { translationY = (1f - appear.value) * fullPx }
                    .clip(RoundedCornerShape(topStart = corner.dp, topEnd = corner.dp))
                    .background(scheme.surfaceContainerLow)
                    // 在 Initial 阶段只接管向上的竖滑：慢慢把弹层拉成全屏。
                    // 到过全屏（expand=1）后完全不再接管，交给内容自己滚动，也绝不下滑退回。
                    .pointerInput(Unit) {
                        runCatching {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            if (expand >= 1f) return@awaitEachGesture
                            var tracking = false
                            var totalDy = 0f
                            val slop = viewConfiguration.touchSlop
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dy = change.positionChange().y
                                if (!tracking) {
                                    totalDy += dy
                                    if (abs(totalDy) > slop) {
                                        if (!fullPx.isFinite() || fullPx <= naturalPx) break
                                        if (totalDy < 0f) {
                                            tracking = true
                                            CrashCenter.log("底部弹层开始上滑展开")
                                            change.consume()
                                            expand = (expand - totalDy / (fullPx - naturalPx)).coerceIn(0f, 1f)
                                        } else if (expand > 0f) {
                                            tracking = true
                                            change.consume()
                                            expand = (expand - totalDy / (fullPx - naturalPx)).coerceIn(0f, 1f)
                                        } else {
                                            // 正常高度的下滑交给内容滚动
                                            break
                                        }
                                    }
                                } else {
                                    change.consume()
                                    if (fullPx > naturalPx) {
                                        expand = (expand - dy / (fullPx - naturalPx)).coerceIn(0f, 1f)
                                    }
                                }
                            }
                            if (tracking) {
                                val target = if (expand >= 0.22f) 1f else 0f
                                scope.launch {
                                    animate(
                                        initialValue = expand,
                                        targetValue = target,
                                        animationSpec = spring(dampingRatio = 1f, stiffness = 420f)
                                    ) { value, _ -> expand = value.coerceIn(0f, 1f) }
                                }
                            }
                        }
                        }.onFailure { CrashCenter.log("上滑手势异常：${it.javaClass.simpleName}: ${it.message}") }
                    }
            ) {
                // 拖动手柄
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(scheme.outlineVariant)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (progress > 0f) Modifier.fillMaxHeight() else Modifier.heightIn(max = 620.dp))
                        .then(if (progress > 0f) Modifier.statusBarsPadding() else Modifier)
                        .navigationBarsPadding()
                        .onSizeChanged { if (expand == 0f) naturalPx = it.height }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 20.dp, bottom = 28.dp)
                ) {
            when (sheet) {
                is SheetHost.CourseDetail -> CourseDetailContent(
                    course = sheet.course,
                    date = sheet.date,
                    onEdit = { onReplace(SheetHost.CourseEdit(sheet.course, sheet.date)) },
                    onDelete = {
                        ScheduleStore.deleteCourses(setOf(sheet.course.id))
                        notify("课程已删除")
                        onDismiss()
                    },
                    onClose = onDismiss
                )
                is SheetHost.CourseEdit -> CourseEditContent(
                    course = sheet.course,
                    date = sheet.date,
                    onClose = onDismiss,
                    onToast = notify
                )
                SheetHost.Courses -> CoursesContent(
                    data = data,
                    onEdit = { onReplace(SheetHost.CourseEdit(it, null)) },
                    onNew = { onReplace(SheetHost.CourseEdit(null, null)) },
                    onToast = notify,
                    onClose = onDismiss
                )
                SheetHost.Adjust -> AdjustContent(
                    data = data,
                    onNew = { onReplace(SheetHost.AdjustEdit(it)) },
                    onEdit = { onReplace(SheetHost.AdjustEdit(it.kind, it.id)) },
                    onToast = notify,
                    onClose = onDismiss
                )
                is SheetHost.AdjustEdit -> AdjustEditContent(
                    data = data,
                    kind = sheet.kind,
                    editingId = sheet.id,
                    onClose = onDismiss,
                    onToast = notify
                )
                SheetHost.Periods -> PeriodsContent(data = data, onToast = notify, onClose = onDismiss)
                SheetHost.Term -> TermContent(data = data, onToast = notify, onClose = onDismiss)
                SheetHost.Backup -> BackupContent(data = data, onToast = notify, onClose = onDismiss)
                SheetHost.Debug -> DebugContent(
                    onDebugLoading = onDebugLoading,
                    onDebugProgress = onDebugProgress,
                    onDebugPages = onDebugPages,
                    onDebugRing = onDebugRing,
                    onNotify = notify,
                    onClose = onDismiss
                )
                SheetHost.About -> AboutContent(onClose = onDismiss, onCredits = { onReplace(SheetHost.Credits) })
                SheetHost.Credits -> CreditsContent(onClose = onDismiss)
                SheetHost.Changelog -> ChangelogContent(onClose = onDismiss)
                SheetHost.Appearance -> AppearanceContent(prefs = prefs, onClose = onDismiss)
                SheetHost.ScheduleHub -> ScheduleHubContent(
                    data = data,
                    onOpen = { onReplace(it) },
                    onClose = onDismiss
                )
                SheetHost.WatchHub -> WatchHubContent(
                    onToast = notify,
                    onClose = onDismiss
                )
                SheetHost.AboutHub -> AboutHubContent(
                    prefs = prefs,
                    onOpen = { onReplace(it) },
                    onToast = notify,
                    onClose = onDismiss
                )
            }
                }
            }
        }
    }
}

/* ---------- 通用零件 ---------- */

@Composable
private fun SheetTitle(kicker: String, title: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(kicker, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "关闭") }
    }
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold
    )
    WavyDivider(
        modifier = Modifier
            .padding(top = 8.dp)
            .width(44.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
        amplitude = 1.7.dp,
        wavelength = 9.dp,
        strokeWidth = 1.8.dp
    )
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { if (placeholder.isNotBlank()) Text(placeholder, fontSize = 13.sp) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) scheme.secondaryContainer else Color.Transparent)
            .border(1.dp, if (selected) scheme.secondaryContainer else scheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            fontSize = 12.sp,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Picker(
    label: String,
    value: String,
    options: List<String>,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { open = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "$label：$value",
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { index, item ->
                DropdownMenuItem(
                    text = { Text(item, fontSize = 13.sp) },
                    onClick = { open = false; onPick(index) }
                )
            }
        }
    }
}

@Composable
private fun PickerButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (label.isBlank()) Alignment.CenterHorizontally else Alignment.Start
        ) {
            if (label.isNotBlank()) {
                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** 上下滑动选择的数字轮：整列跟着手指走，松手带惯性继续滑，停稳后轻轻弹一下。 */
@Composable
private fun NumberWheel(
    values: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowPx = with(LocalDensity.current) { 34.dp.toPx() }
    val containerPx = with(LocalDensity.current) { 110.dp.toPx() }
    val scope = rememberCoroutineScope()
    val first = 0
    val lastIndex = values.lastIndex
    // q 是连续的“条目位置”，整数部分表示选中项，小数表示滑动中的偏移
    var q by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var lastReported by remember { mutableIntStateOf(selectedIndex) }
    var dragging by remember { mutableStateOf(false) }
    var flingJob by remember { mutableStateOf<Job?>(null) }
    val idx by remember {
        derivedStateOf { q.roundToInt().coerceIn(first, lastIndex) }
    }
    val pop = remember { Animatable(1f) }
    val scheme = MaterialTheme.colorScheme
    val latestSelected by rememberUpdatedState(selectedIndex)
    // 父级外部改值（例如月份变化把日期收回）时同步；自己上报引起的回显不处理
    LaunchedEffect(selectedIndex) {
        delay(80)
        if (dragging || flingJob?.isActive == true) return@LaunchedEffect
        val target = latestSelected
        if (target != lastReported) {
            lastReported = target
            q = target.toFloat()
        }
    }

    fun publish(value: Float) {
        q = value
        val next = value.roundToInt().coerceIn(first, lastIndex)
        if (next != lastReported) {
            lastReported = next
            onSelect(next)
        }
    }

    suspend fun bounce() {
        pop.snapTo(0.86f)
        pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 520f))
    }

    fun jumpTo(target: Int) {
        flingJob?.cancel()
        flingJob = scope.launch {
            animate(
                initialValue = q,
                targetValue = target.toFloat(),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
            ) { value, _ -> publish(value) }
            bounce()
            flingJob = null
        }
    }

    val dragState = rememberDraggableState { delta ->
        flingJob?.cancel()
        flingJob = null
        val next = q - delta / rowPx
        publish(
            when {
                next < first -> first - minOf(first - next, 0.28f)
                next > lastIndex -> lastIndex + minOf(next - lastIndex, 0.28f)
                else -> next
            }
        )
    }
    // 五格内容居中铺开：中间一格对准容器中心，上下各两格用来在拖动时无缝补位
    val baseShift = -(2f * rowPx + rowPx / 2f - containerPx / 2f)
    Box(
        modifier = modifier
            .height(110.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStarted = {
                    flingJob?.cancel()
                    flingJob = null
                    dragging = true
                },
                onDragStopped = { velocity ->
                    dragging = false
                    var moved = false
                    val startIdx = q.roundToInt().coerceIn(first, lastIndex)
                    flingJob = scope.launch {
                        moved = true
                        var vq = -velocity / rowPx
                        if (abs(vq) > 0.25f) {
                            var lastT = 0L
                            while (abs(vq) > 0.3f) {
                                val t = withFrameNanos { it }
                                if (lastT == 0L) {
                                    lastT = t
                                    continue
                                }
                                val dt = ((t - lastT) / 1_000_000_000f).coerceAtMost(0.05f)
                                lastT = t
                                val next = q + vq * dt
                                if (next < first || next > lastIndex) {
                                    publish(next.coerceIn(first.toFloat(), lastIndex.toFloat()))
                                    break
                                }
                                publish(next)
                                vq *= exp(-12f * dt)
                            }
                        }
                        val target = q.roundToInt().coerceIn(first, lastIndex).toFloat()
                        animate(
                            initialValue = q,
                            targetValue = target,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                        ) { value, _ -> publish(value) }
                        if (moved || q.roundToInt().coerceIn(first, lastIndex) != startIdx) bounce()
                        flingJob = null
                    }
                }
            )
    ) {
        // 选中行的胶囊底
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.74f)
                .height(34.dp)
                .graphicsLayer {
                    val s = 0.86f + 0.14f * pop.value
                    scaleX = s
                    scaleY = s
                    alpha = 0.5f + 0.5f * ((pop.value - 0.84f) / 0.16f).coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.primary.copy(alpha = 0.12f))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = baseShift - (q - idx) * rowPx },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (slot in -2..2) {
                val index = idx + slot
                val text = values.getOrNull(index).orEmpty()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clickable(enabled = slot != 0 && index in values.indices) {
                            if (index in values.indices) jumpTo(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val center = slot == 0
                    val near = abs(slot) == 1
                    Text(
                        text = text,
                        fontSize = if (center) 24.sp else if (near) 15.sp else 12.sp,
                        fontWeight = if (center) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            center -> scheme.primary
                            near -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
                            else -> scheme.onSurfaceVariant.copy(alpha = 0.12f)
                        },
                        modifier = if (center) {
                            Modifier.graphicsLayer {
                                scaleX = pop.value
                                scaleY = pop.value
                            }
                        } else Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeWheelDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = initial.split(":")
    var hour by remember(initial) { mutableIntStateOf((parts.getOrNull(0)?.toIntOrNull() ?: 8).coerceIn(0, 23)) }
    var minute by remember(initial) { mutableIntStateOf((parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "%02d:%02d".format(hour, minute),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "上下滑动选择，左边小时、右边分钟",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumberWheel(
                        values = (0..23).map { "%02d".format(it) },
                        selectedIndex = hour,
                        onSelect = { hour = it },
                        modifier = Modifier.width(84.dp)
                    )
                    Text(
                        ":",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    NumberWheel(
                        values = (0..59).map { "%02d".format(it) },
                        selectedIndex = minute,
                        onSelect = { minute = it },
                        modifier = Modifier.width(84.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm("%02d:%02d".format(hour, minute)) },
                shape = RoundedCornerShape(20.dp)
            ) { Text("确定") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(20.dp)) { Text("取消") }
        }
    )
}

@Composable
private fun CalendarDateDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initialDate = remember(initial) {
        runCatching { LocalDate.parse(initial) }.getOrNull() ?: LocalDate.now()
    }
    val today = remember { LocalDate.now() }
    var month by remember(initial) { mutableStateOf(YearMonth.from(initialDate)) }
    var selected by remember(initial) { mutableStateOf(initialDate) }
    val scheme = MaterialTheme.colorScheme
    val cells = remember(month) {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - 1
        List(42) { first.minusDays(leading.toLong()).plusDays(it.toLong()) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = scheme.surfaceContainerHigh,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上个月")
                    }
                    Text(
                        text = "${month.year} 年 ${month.monthValue} 月",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下个月")
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { name ->
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            val inMonth = YearMonth.from(day) == month
                            val isSelected = day == selected
                            val isToday = day == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(OrganicShapes.cookie9)
                                        .then(
                                            when {
                                                isSelected -> Modifier.background(scheme.primary)
                                                isToday -> Modifier.border(1.2.dp, scheme.primary, OrganicShapes.cookie9)
                                                else -> Modifier
                                            }
                                        )
                                        .clickable {
                                            selected = day
                                            if (!inMonth) month = YearMonth.from(day)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${day.dayOfMonth}",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> scheme.onPrimary
                                            !inMonth -> scheme.onSurfaceVariant.copy(alpha = 0.4f)
                                            isToday -> scheme.primary
                                            else -> scheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "已选 ${selected.monthValue} 月 ${selected.dayOfMonth} 日 · ${weekdayCN(selected)}",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected.toString()) },
                shape = RoundedCornerShape(20.dp)
            ) { Text("确定") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(20.dp)) { Text("取消") }
        }
    )
}

private fun normalizeTime(raw: String): String? {
    val m = Regex("^(\\d{1,2}):(\\d{2})$").find(raw.trim()) ?: return null
    val hour = m.groupValues[1].toInt()
    val minute = m.groupValues[2].toInt()
    if (hour > 23 || minute > 59) return null
    return "%02d:%02d".format(hour, minute)
}

private fun courseKicker(course: Course): String {
    val parts = mutableListOf<String>()
    if (course.kind.isNotBlank()) parts += course.kind
    if (course.credits > 0) parts += "${course.credits} 学分"
    return parts.joinToString(" · ")
}

private fun weekLabel(course: Course): String {
    val range = if (course.weekStart == course.weekEnd) "第 ${course.weekStart} 周" else "${course.weekStart}–${course.weekEnd} 周"
    val parity = when (course.parity) {
        "odd" -> " · 单周"
        "even" -> " · 双周"
        else -> ""
    }
    val period = if (course.periodStart != null) {
        if (course.periodStart == course.periodEnd) " · 第 ${course.periodStart} 节"
        else " · 第 ${course.periodStart}–${course.periodEnd} 节"
    } else ""
    return "$range$parity$period"
}

/* ---------- 课程详情 ---------- */

@Composable
private fun CourseDetailContent(
    course: Course,
    date: LocalDate,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    SheetTitle(courseKicker(course).ifBlank { "课程" }, course.name, onClose)
    Text(
        "${course.start} – ${course.end} · ${weekLabel(course)}",
        fontSize = 13.sp,
        color = scheme.onSurfaceVariant
    )
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        DetailBox("上课地点", course.room.ifBlank { "未填写" }, Modifier.weight(1f))
        DetailBox("授课教师", course.teacher.ifBlank { "未填写" }, Modifier.weight(1f))
    }
    if (course.note.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(14.dp)
        ) {
            Text("备注", fontSize = 11.sp, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(course.note, fontSize = 14.sp)
        }
    }
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onEdit,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text("编辑") }
        OutlinedButton(
            onClick = onDelete,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.error),
            modifier = Modifier.weight(1f)
        ) { Text("删除", fontSize = 13.sp) }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "${date.monthValue} 月 ${date.dayOfMonth} 日 · ${weekdayCN(date)}",
        fontSize = 11.sp,
        color = scheme.onSurfaceVariant
    )
}

@Composable
private fun DetailBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(14.dp)
    ) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/* ---------- 课程编辑 ---------- */

private val TONE_KEYS = listOf("clay", "sage", "sky", "iris", "amber", "rose")
private val TONE_NAMES = mapOf(
    "clay" to "陶土", "sage" to "苔绿", "sky" to "天蓝", "iris" to "鸢尾", "amber" to "琥珀", "rose" to "玫红"
)

@Composable
private fun CourseEditContent(
    course: Course?,
    date: LocalDate?,
    onClose: () -> Unit,
    onToast: (String) -> Unit
) {
    val data = ScheduleStore.data.value
    val scheme = MaterialTheme.colorScheme
    val termWeeks = data?.term?.weeks ?: 18
    val periods = data?.periods.orEmpty()

    var name by remember { mutableStateOf(course?.name ?: "") }
    var day by remember {
        mutableStateOf(course?.day ?: ((date?.dayOfWeek?.value ?: 1) % 7))
    }
    var start by remember { mutableStateOf(course?.start ?: periods.firstOrNull()?.start ?: "08:00") }
    var end by remember { mutableStateOf(course?.end ?: periods.firstOrNull()?.end ?: "09:40") }
    var periodStart by remember { mutableStateOf(course?.periodStart ?: 0) }
    var periodEnd by remember { mutableStateOf(course?.periodEnd ?: 0) }
    var room by remember { mutableStateOf(course?.room ?: "") }
    var teacher by remember { mutableStateOf(course?.teacher ?: "") }
    var kind by remember { mutableStateOf(course?.kind ?: "") }
    var credits by remember { mutableStateOf(course?.credits?.let { if (it > 0) it.toString() else "" } ?: "") }
    var weekStart by remember { mutableStateOf(course?.weekStart ?: 1) }
    var weekEnd by remember { mutableStateOf(course?.weekEnd ?: termWeeks) }
    var parity by remember { mutableStateOf(course?.parity ?: "all") }
    var tone by remember { mutableStateOf(course?.tone?.takeIf { it in TONE_KEYS } ?: "clay") }
    var note by remember { mutableStateOf(course?.note ?: "") }
    var error by remember { mutableStateOf("") }
    var conflict by remember { mutableStateOf("") }
    var timeTarget by remember { mutableStateOf<String?>(null) }

    SheetTitle(if (course == null) "新课程" else "编辑课程", if (course == null) "添加课程" else "编辑课程", onClose)

    FormField("课程名称", name, { name = it }, "例如：高等数学 A")
    Spacer(Modifier.height(10.dp))
    Text("星期", fontSize = 12.sp, color = scheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("一" to 1, "二" to 2, "三" to 3, "四" to 4, "五" to 5, "六" to 6, "日" to 0).forEach { (label, value) ->
            SelectChip(label, day == value) { day = value }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PickerButton("上课", start, { timeTarget = "start" }, Modifier.weight(1f))
        PickerButton("下课", end, { timeTarget = "end" }, Modifier.weight(1f))
    }
    if (periods.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        val periodOptions = listOf("不绑定") + periods.indices.map { "第 ${it + 1} 节 · ${periods[it].start}" }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Picker(
                label = "起始节",
                value = if (periodStart > 0) "第 $periodStart 节" else "不绑定",
                options = periodOptions,
                onPick = { index ->
                    if (index == 0) {
                        periodStart = 0
                        periodEnd = 0
                    } else {
                        periodStart = index
                        if (periodEnd < periodStart) periodEnd = periodStart
                        val p = periods.getOrNull(index - 1)
                        if (p != null) {
                            start = p.start
                            val e = periods.getOrNull((periodEnd.takeIf { it >= periodStart } ?: index) - 1)
                            if (e != null) end = e.end
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Picker(
                label = "结束节",
                value = if (periodEnd > 0) "第 $periodEnd 节" else "未选",
                options = periodOptions,
                onPick = { index ->
                    if (index == 0) {
                        periodStart = 0
                        periodEnd = 0
                    } else {
                        periodEnd = index
                        if (periodStart == 0) periodStart = index
                        val s = periods.getOrNull(periodStart - 1)
                        val e = periods.getOrNull(index - 1)
                        if (s != null) start = s.start
                        if (e != null) end = e.end
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormField("上课地点", room, { room = it }, "教学楼 201", Modifier.weight(1f))
        FormField("授课教师", teacher, { teacher = it }, "教师姓名", Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormField("课程类型", kind, { kind = it }, "专业必修", Modifier.weight(1f))
        FormField("学分", credits, { credits = it.filter { c -> c.isDigit() || c == '.' } }, "2", Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Text("上课周次", fontSize = 12.sp, color = scheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    val weekOptions = (1..termWeeks.coerceAtLeast(1)).map { "第 $it 周" }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Picker("起始", "第 $weekStart 周", weekOptions, { weekStart = it + 1 }, Modifier.weight(1f))
        Picker("结束", "第 $weekEnd 周", weekOptions, { weekEnd = it + 1 }, Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("all" to "每周", "odd" to "单周", "even" to "双周").forEach { (key, label) ->
            SelectChip(label, parity == key) { parity = key }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text("课程颜色", fontSize = 12.sp, color = scheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TONE_KEYS.forEach { key ->
            val active = tone == key
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(courseColor(key, false))
                    .then(if (active) Modifier.border(2.5.dp, scheme.onSurface, CircleShape) else Modifier)
                    .clickable { tone = key }
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    FormField("备注（可选）", note, { note = it }, "本周要带的东西、作业提醒……")
    if (error.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Text(error, color = scheme.error, fontSize = 12.sp)
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onClose, shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
            Text("取消")
        }
        Button(
            onClick = {
                error = ""
                if (name.isBlank()) {
                    error = "请填写课程名称。"
                    return@Button
                }
                val s = normalizeTime(start)
                val e = normalizeTime(end)
                if (s == null || e == null) {
                    error = "时间格式不对，请用 08:00 这样的写法。"
                    return@Button
                }
                if (s >= e) {
                    error = "下课时间要晚于上课时间。"
                    return@Button
                }
                if (weekStart > weekEnd) {
                    error = "起始周不能晚于结束周。"
                    return@Button
                }
                val ws = weekStart.coerceIn(1, termWeeks)
                val we = weekEnd.coerceIn(ws, termWeeks)
                val id = course?.id ?: ScheduleStore.newCourseId()
                val built = Course(
                    id = id,
                    name = name.trim(),
                    day = day,
                    start = s,
                    end = e,
                    room = room.trim(),
                    teacher = teacher.trim(),
                    kind = kind.trim(),
                    tone = tone,
                    credits = credits.toDoubleOrNull() ?: 0.0,
                    weekStart = ws,
                    weekEnd = we,
                    parity = parity,
                    note = note.trim(),
                    periodStart = periodStart.takeIf { it > 0 && periodEnd > 0 },
                    periodEnd = periodEnd.takeIf { it > 0 && periodStart > 0 }
                )
                val list = ScheduleStore.data.value?.courses.orEmpty()
                val clash = list.firstOrNull { other ->
                    other.id != built.id &&
                        other.day == built.day &&
                        overlapWeeks(other, built) &&
                        parityOverlap(other.parity, built.parity) &&
                        ScheduleData.minutesOf(other.start) < ScheduleData.minutesOf(built.end) &&
                        ScheduleData.minutesOf(built.start) < ScheduleData.minutesOf(other.end)
                }
                if (clash != null && conflict != clash.name) {
                    conflict = clash.name
                    error = "与「${clash.name}」时间重叠，再点一次保存仍要继续。"
                    return@Button
                }
                if (course == null) ScheduleStore.addCourse(built) else ScheduleStore.updateCourse(built)
                onToast(if (course == null) "课程已添加" else "课程已更新")
                onClose()
            },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text(if (course == null) "添加课程" else "保存修改") }
    }
    timeTarget?.let { target ->
        TimeWheelDialog(
            title = if (target == "start") "选择上课时间" else "选择下课时间",
            initial = if (target == "start") start else end,
            onDismiss = { timeTarget = null },
            onConfirm = { value ->
                if (target == "start") start = value else end = value
                periodStart = 0
                periodEnd = 0
                timeTarget = null
            }
        )
    }
}

private fun parityOverlap(a: String, b: String): Boolean = a == "all" || b == "all" || a == b

private fun overlapWeeks(a: Course, b: Course): Boolean =
    maxOf(a.weekStart, b.weekStart) <= minOf(a.weekEnd, b.weekEnd)

/* ---------- 课程管理 ---------- */

@Composable
private fun CoursesContent(
    data: ScheduleData?,
    onEdit: (Course) -> Unit,
    onNew: () -> Unit,
    onToast: (String) -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val courses = remember(data) {
        data?.courses.orEmpty().sortedWith(compareBy({ it.day }, { it.start }))
    }
    SheetTitle("我的课表", "课程管理（${courses.size} 门）", onClose)
    Button(onClick = onNew, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("添加课程")
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "左滑一行可更改或删除；课程详情里也能编辑。",
        fontSize = 11.sp,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        courses.forEach { course ->
            SwipeRevealRow(
                onEdit = { onEdit(course) },
                onDelete = {
                    ScheduleStore.deleteCourses(setOf(course.id))
                    onToast("已删除 ${course.name}")
                },
                modifier = Modifier.fillMaxWidth(),
                deleteTitle = "删除「${course.name}」？",
                deleteMessage = "这门课会从课表里移除，删除后无法恢复。"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainerLow)
                        .clickable { onEdit(course) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(courseColor(course.tone, scheme.surface.isDarkSurface()))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(course.name, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${weekdayCN(LocalDate.of(2026, 1, 5).plusDays(((course.day + 6) % 7).toLong()))} ${course.start}–${course.end}",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/* ---------- 调休 ---------- */

private fun adjustmentTitle(a: Adjustment): String {
    val from = runCatching { LocalDate.parse(a.from) }.getOrNull() ?: return a.from
    return if (a.kind == "off") {
        "${from.monthValue}/${from.dayOfMonth} ${weekdayCN(from)} · 放假"
    } else {
        val to = runCatching { LocalDate.parse(a.to) }.getOrNull()
        "${from.monthValue}/${from.dayOfMonth} ${weekdayCN(from)} → " +
            (to?.let { "${it.monthValue}/${it.dayOfMonth} ${weekdayCN(it)}" } ?: "")
    }
}

@Composable
private fun AdjustContent(
    data: ScheduleData?,
    onNew: (String) -> Unit,
    onEdit: (Adjustment) -> Unit,
    onToast: (String) -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val items = data?.adjustments.orEmpty()
    SheetTitle("临时安排", "调休与调课", onClose)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { onNew("swap") }, shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
            Text("新建调课")
        }
        OutlinedButton(onClick = { onNew("off") }, shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
            Text("标记放假")
        }
    }
    Spacer(Modifier.height(10.dp))
    if (items.isEmpty()) {
        Text("还没有临时调整。", fontSize = 13.sp, color = scheme.onSurfaceVariant)
    }
    if (items.isNotEmpty()) {
        Text(
            "左滑一行可更改或删除。",
            fontSize = 11.sp,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEach { item ->
            SwipeRevealRow(
                onEdit = { onEdit(item) },
                onDelete = {
                    ScheduleStore.removeAdjustment(item.id)
                    onToast("已恢复原课表")
                },
                modifier = Modifier.fillMaxWidth(),
                deleteTitle = "删除这条调整？",
                deleteMessage = "删除后这一天会恢复原课表。"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainerLow)
                        .clickable { onEdit(item) }
                        .padding(vertical = 10.dp, horizontal = 6.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(adjustmentTitle(item), fontSize = 14.sp)
                        if (item.note.isNotBlank()) {
                            Text(item.note, fontSize = 12.sp, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustEditContent(
    data: ScheduleData?,
    kind: String,
    editingId: String?,
    onClose: () -> Unit,
    onToast: (String) -> Unit
) {
    val editing = editingId?.let { id -> data?.adjustments?.firstOrNull { it.id == id } }
    val swap = (editing?.kind ?: kind) == "swap"
    var from by remember(editingId) { mutableStateOf(editing?.from ?: LocalDate.now().toString()) }
    var to by remember(editingId) {
        mutableStateOf(
            editing?.to?.takeIf { it.isNotBlank() } ?: LocalDate.now().plusDays(1).toString()
        )
    }
    var note by remember(editingId) { mutableStateOf(editing?.note ?: "") }
    var error by remember(editingId) { mutableStateOf("") }
    var dateTarget by remember(editingId) { mutableStateOf<String?>(null) }
    SheetTitle(
        if (editing != null) {
            if (swap) "更改调课" else "更改放假"
        } else {
            if (swap) "临时调课" else "标记放假"
        },
        if (swap) "把某天的课挪到另一天" else "让某天不上课",
        onClose
    )
    PickerButton(if (swap) "原日期" else "放假日期", from, { dateTarget = "from" })
    if (swap) {
        Spacer(Modifier.height(8.dp))
        PickerButton("调到", to, { dateTarget = "to" })
    }
    Spacer(Modifier.height(8.dp))
    FormField("备注（可选）", note, { note = it })
    if (error.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
    }
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = {
            val f = runCatching { LocalDate.parse(from.trim()) }.getOrNull()
            val t = runCatching { LocalDate.parse(to.trim()) }.getOrNull()
            if (f == null) {
                error = "请填写有效日期，格式 2026-12-01。"
                return@Button
            }
            if (swap && (t == null || t == f)) {
                error = "调到的日期要有效，且不能是同一天。"
                return@Button
            }
            if (editing != null) {
                ScheduleStore.updateAdjustment(editing.id, if (swap) "swap" else "off", f, if (swap) t else null, note)
                onToast("调整已更新")
            } else {
                ScheduleStore.addAdjustment(kind, f, if (swap) t else null, note)
                onToast(if (swap) "调课已生效" else "已标记放假")
            }
            onClose()
        },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            when {
                editing != null -> "保存修改"
                swap -> "保存调课"
                else -> "保存"
            }
        )
    }
    dateTarget?.let { target ->
        CalendarDateDialog(
            title = if (target == "from") {
                if (swap) "选择原日期" else "选择放假日期"
            } else {
                "选择调到哪一天"
            },
            initial = if (target == "from") from else to,
            onDismiss = { dateTarget = null },
            onConfirm = { value ->
                if (target == "from") from = value else to = value
                dateTarget = null
            }
        )
    }
}

/* ---------- 作息 ---------- */

@Composable
private fun PeriodsContent(data: ScheduleData?, onToast: (String) -> Unit, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val list = remember {
        mutableStateListOf<Period>().apply {
            addAll(data?.periods?.takeIf { it.isNotEmpty() } ?: defaultPeriods())
        }
    }
    var error by remember { mutableStateOf("") }
    var timeEdit by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    SheetTitle("作息时间", "每天的时间骨架", onClose)
    Text("改时间会同步绑定节次的课程。", fontSize = 12.sp, color = scheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    list.forEachIndexed { index, period ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("${index + 1}", fontSize = 13.sp, color = scheme.onSurfaceVariant, modifier = Modifier.width(18.dp))
            PickerButton("上课", period.start, { timeEdit = index to true }, Modifier.weight(1f))
            Text(" – ", fontSize = 12.sp, color = scheme.onSurfaceVariant)
            PickerButton("下课", period.end, { timeEdit = index to false }, Modifier.weight(1f))
            IconButton(
                onClick = { if (list.size > 1) list.removeAt(index) },
                enabled = list.size > 1
            ) { Icon(Icons.Filled.Delete, contentDescription = "删除这一节", tint = scheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(4.dp))
    }
    OutlinedButton(
        onClick = {
            val last = list.lastOrNull()
            if (last != null) {
                val end = ScheduleData.minutesOf(last.end).coerceAtLeast(0)
                val start = (end + 10).coerceAtMost(23 * 60 + 30)
                list.add(Period("%02d:%02d".format(start / 60, start % 60), "%02d:%02d".format((start + 45) / 60, (start + 45) % 60)))
            }
        },
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) { Text("添加一节") }
    if (error.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(error, color = scheme.error, fontSize = 12.sp)
    }
    Spacer(Modifier.height(10.dp))
    Button(
        onClick = {
            error = ""
            val clean = list.map { Period(normalizeTime(it.start) ?: "", normalizeTime(it.end) ?: "") }
            if (clean.any { it.start.isEmpty() || it.end.isEmpty() }) {
                error = "时间格式不对，请用 08:00 这样的写法。"
                return@Button
            }
            if (clean.any { it.start >= it.end }) {
                error = "下课时间要晚于上课时间。"
                return@Button
            }
            val bound = ScheduleStore.data.value?.courses.orEmpty().count { it.periodStart != null }
            ScheduleStore.setPeriods(clean)
            onToast(if (bound > 0) "作息已更新 · $bound 门课程同步" else "作息已更新")
            onClose()
        },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) { Text("保存作息") }
    timeEdit?.let { (index, isStart) ->
        val period = list.getOrNull(index)
        if (period != null) {
            TimeWheelDialog(
                title = if (isStart) "选择第 ${index + 1} 节上课时间" else "选择第 ${index + 1} 节下课时间",
                initial = if (isStart) period.start else period.end,
                onDismiss = { timeEdit = null },
                onConfirm = { value ->
                    list[index] = if (isStart) period.copy(start = value) else period.copy(end = value)
                    timeEdit = null
                }
            )
        }
    }
}

private fun defaultPeriods(): List<Period> = listOf(
    Period("08:00", "08:45"), Period("08:55", "09:40"), Period("10:00", "10:45"),
    Period("10:55", "11:40"), Period("14:00", "14:45"), Period("14:55", "15:40")
)

/* ---------- 学期 ---------- */

@Composable
private fun TermContent(data: ScheduleData?, onToast: (String) -> Unit, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var start by remember { mutableStateOf(data?.term?.start ?: "2026-08-31") }
    var weeks by remember { mutableStateOf(data?.term?.weeks ?: 18) }
    var error by remember { mutableStateOf("") }
    var datePick by remember { mutableStateOf(false) }
    SheetTitle("学期设置", "第几周，由你定义", onClose)
    PickerButton("开学日期（第一周的周一）", start, { datePick = true })
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { weeks = (weeks - 1).coerceAtLeast(1) }, shape = RoundedCornerShape(16.dp)) {
            Text("−")
        }
        Text(
            "$weeks 周",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        OutlinedButton(onClick = { weeks = (weeks + 1).coerceAtMost(40) }, shape = RoundedCornerShape(16.dp)) {
            Text("+")
        }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "学期改长，原本上到学期末的课程跟着延长；改短则把超出新学期的周次夹回来。",
        fontSize = 12.sp,
        color = scheme.onSurfaceVariant
    )
    if (error.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(error, color = scheme.error, fontSize = 12.sp)
    }
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = {
            val date = runCatching { LocalDate.parse(start.trim()) }.getOrNull()
            if (date == null) {
                error = "请选择有效的开学日期，格式 2026-12-01。"
                return@Button
            }
            ScheduleStore.setTerm(date, weeks)
            onToast("学期设置已保存")
            onClose()
        },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) { Text("保存设置") }
    if (datePick) {
        CalendarDateDialog(
            title = "选择开学日期",
            initial = start,
            onDismiss = { datePick = false },
            onConfirm = { value ->
                start = value
                datePick = false
            }
        )
    }
}

/* ---------- 备份与恢复 ---------- */

@Composable
private fun BackupContent(data: ScheduleData?, onToast: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    var confirmReset by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(ScheduleStore.exportJson().toByteArray(Charsets.UTF_8))
                }
            }.isSuccess
            onToast(if (ok) "课表已存成文件" else "保存失败，请重试")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes().toString(Charsets.UTF_8)
                }
            }.getOrNull()
            val count = text?.let { ScheduleStore.importJson(it) } ?: -1
            onToast(if (count >= 0) "已导入 $count 门课程" else "这个文件读不出来")
        }
    }

    SheetTitle("备份与恢复", "把课表收好", onClose)
    Text(
        "${data?.courses?.size ?: 0} 门课程 · ${data?.periods?.size ?: 0} 节作息 · 保存为 JSON 文件",
        fontSize = 12.sp,
        color = scheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = {
                val date = LocalDate.now().toString()
                exportLauncher.launch("节律课表-$date.json")
            },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text("导出为文件") }
        OutlinedButton(
            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text("从文件导入") }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = {
                val json = ScheduleStore.exportJson()
                if (json.isBlank()) {
                    onToast("没有可复制的课表")
                } else {
                    clipboard.setText(AnnotatedString(json))
                    onToast("已复制课表 JSON，存到备忘录即可备份")
                }
            },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text("复制课表 JSON", fontSize = 13.sp) }
        OutlinedButton(
            onClick = {
                val text = clipboard.getText()?.text?.trim().orEmpty()
                if (text.isEmpty()) {
                    onToast("剪贴板里没有文字")
                } else {
                    val count = ScheduleStore.importJson(text)
                    onToast(if (count >= 0) "已导入 $count 门课程" else "剪贴板里不是完整的课表 JSON")
                }
            },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text("从剪贴板导入", fontSize = 13.sp) }
    }
    Spacer(Modifier.height(14.dp))
    OutlinedButton(
        onClick = { confirmReset = true },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) { Text("恢复示例课表") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { confirmClear = true },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) { Text("清空所有课程") }

    ConfirmActionDialog(
        visible = confirmReset,
        title = "恢复成示例课表？",
        message = "当前全部课程、作息和调休都会被示例课表覆盖，且无法撤销。",
        confirmLabel = "确认恢复",
        onDismiss = { confirmReset = false },
        onConfirm = {
            confirmReset = false
            if (ScheduleStore.resetSample(context)) onToast("已恢复示例课表") else onToast("恢复失败，请重试")
            onClose()
        }
    )
    ConfirmActionDialog(
        visible = confirmClear,
        title = "清空所有课程？",
        message = "所有课程都会被删除，且无法恢复。",
        confirmLabel = "确认清空",
        onDismiss = { confirmClear = false },
        onConfirm = {
            confirmClear = false
            ScheduleStore.clearCourses()
            onToast("课表已清空")
            onClose()
        }
    )
}

/* ---------- 调试弹窗 / 关于 ---------- */

@Composable
private fun DebugContent(
    onDebugLoading: () -> Unit,
    onDebugProgress: () -> Unit,
    onDebugPages: () -> Unit,
    onDebugRing: () -> Unit,
    onNotify: (String) -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val also: (String) -> Unit = { message ->
        onNotify(message)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showWheel by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var deleteDemo by remember { mutableStateOf("示例课程（左滑试一下）") }
    var crashing by remember { mutableStateOf(false) }
    SheetTitle("调试中心", "动画实验室与交互测试", onClose)
    Text(
        "下面这些只播动画、测试交互或改引导，不会改动课表数据。",
        fontSize = 13.sp,
        color = scheme.onSurfaceVariant
    )
    Spacer(Modifier.height(14.dp))

    Text("动画测试", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
    Spacer(Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DebugRow("加载动画", "圆点绕透明圆轨道旋转 · 带拖尾") {
            onClose()
            onDebugLoading()
        }
        DebugRow("进度条 0→100%", "10 秒内从 0 走到 100，点按返回") {
            onClose()
            onDebugProgress()
        }
        DebugRow("页面转场", "课表 → 日历 → 设置，自动演示一遍") {
            onClose()
            onDebugPages()
        }
        DebugRow("进度环重播", "回到课表，看圆环从零转起") {
            onClose()
            onDebugRing()
        }
        DebugRow("提示条", "底部浮现 · 2.2 秒自动消失") {
            also("一条会自己消失的提示")
        }
    }

    Spacer(Modifier.height(14.dp))
    Text("交互测试", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
    Spacer(Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DebugRow("时间滚动条测试", "小时 / 分钟双列滚轮，感受惯性与吸附") {
            showWheel = true
        }
        SwipeRevealRow(
            onEdit = { also("点了更改（测试）") },
            onDelete = {
                deleteDemo = "已确认删除示例课程，可点上方再试"
                also("左滑删除测试完成")
            },
            modifier = Modifier.fillMaxWidth(),
            deleteTitle = "删除示例课程？",
            deleteMessage = "这是左滑删除测试，确认后不会改动课表。"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("左滑删除测试", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(deleteDemo, fontSize = 12.sp, color = scheme.onSurfaceVariant)
                }
            }
        }
        DebugRow("二级确认测试", "弹出一个 M3E 风格确认框") {
            showConfirm = true
        }
    }

    Spacer(Modifier.height(14.dp))
    Text("引导", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
    Spacer(Modifier.height(6.dp))
    DebugRow("重看新手引导", "颜色 → 进度条样式 → 隐藏上完的课") {
        onClose()
        AppPrefs.resetOnboarding()
    }

    Spacer(Modifier.height(14.dp))
    Text("异常测试", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
    Spacer(Modifier.height(6.dp))
    DebugRow(
        if (crashing) "正在模拟卡死…" else "崩溃测试",
        "模拟错误卡死，然后取消页面渲染并跳转错误报告"
    ) {
        if (!crashing) {
            crashing = true
            CrashCenter.log("调试中心：点击崩溃测试")
            scope.launch {
                delay(800)
                onClose()
                CrashCenter.simulateCrash(context)
            }
        }
    }

    if (showWheel) {
        TimeWheelDialog(
            title = "时间滚动条测试",
            initial = "08:00",
            onDismiss = { showWheel = false },
            onConfirm = { showWheel = false; also("时间滚动条测试完成") }
        )
    }
    if (showConfirm) {
        ConfirmActionDialog(
            visible = true,
            title = "确认执行测试操作？",
            message = "这是二级确认测试，不会改动课表数据。",
            confirmLabel = "确认执行",
            onDismiss = { showConfirm = false; also("已取消") },
            onConfirm = { showConfirm = false; also("已确认执行") }
        )
    }
}

@Composable
private fun DebugRow(title: String, subtitle: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 12.sp, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AboutContent(onClose: () -> Unit, onCredits: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var privacy by remember { mutableStateOf(false) }
    SheetTitle("关于", "节律", onClose)
    Text(
        "为小屏和手表而生的课程表。进入即课表，少一点翻找，多一点从容。",
        fontSize = 13.sp,
        color = scheme.onSurfaceVariant
    )
    Spacer(Modifier.height(14.dp))
    AuthorRow("shyoka", "https://github.com/shyoka", context)
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .padding(14.dp)
    ) {
        Text("WorkBuddy", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("由 DeepSeek 和 MiniMax 编译", fontSize = 12.sp, color = scheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = { openUrl(context, "https://github.com/shyoka/jielu") },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text("在 GitHub 打开") }
        OutlinedButton(
            onClick = { privacy = !privacy },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.weight(1f)
        ) { Text("隐私说明") }
    }
    if (privacy) {
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(14.dp)
        ) {
            Text("隐私说明", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "节律不申请网络权限。课程表、作息、学期设置和界面偏好只保存在这台设备的本地存储里，不会上传到任何服务器。导出文件、发送给手表都由你主动触发。",
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable(onClick = onCredits)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("开源项目使用说明", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("界面参考的两个开源项目", fontSize = 12.sp, color = scheme.onSurfaceVariant)
        }
        Text("查看", fontSize = 12.sp, color = scheme.primary)
    }
    Spacer(Modifier.height(8.dp))
    Text(
        "节律 ${BuildConfig.VERSION_NAME} · MIT License",
        fontSize = 11.sp,
        color = scheme.onSurfaceVariant
    )
}

@Composable
private fun AuthorRow(name: String, url: String, context: Context) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable { openUrl(context, url) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.avatar),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
    }
}

@Composable
private fun CreditsContent(onClose: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    SheetTitle("开源项目", "UI 参考与致谢", onClose)
    Text(
        "这一版的界面参考了下面两个开源项目，点击任意一项可以跳转到 GitHub 仓库。",
        fontSize = 13.sp,
        color = scheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    CreditRow(
        title = "Wraive",
        desc = "手表端 UI 参考 · 为 Wear OS 打造的 AI 助手",
        url = "https://github.com/youshen2/Wraive",
        context = context
    )
    Spacer(Modifier.height(10.dp))
    CreditRow(
        title = "Material3Expressive--Typecho",
        desc = "手机端 UI 参考 · Material 3 Expressive 风格博客主题",
        url = "https://github.com/youshen2/Material3Expressive--Typecho",
        context = context
    )
}

@Composable
private fun CreditRow(title: String, desc: String, url: String, context: Context) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable { openUrl(context, url) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
            Spacer(Modifier.height(2.dp))
            Text(desc, fontSize = 12.sp, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(url.removePrefix("https://"), fontSize = 11.sp, color = scheme.onSurfaceVariant)
        }
        Text("打开 ↗", fontSize = 12.sp, color = scheme.primary)
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}


@Composable
private fun ChangelogContent(onClose: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val sections = remember {
        runCatching {
            parseChangelog(context.assets.open("changelog.md").bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList())
    }
    SheetTitle("更新日志", "历代版本更新内容", onClose)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        sections.forEach { section ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = section.version,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary
                    )
                    if (section.platform.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(scheme.primary.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(section.platform, fontSize = 10.sp, color = scheme.primary)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.secondaryContainer)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${section.compiler} 编译",
                            fontSize = 10.sp,
                            color = scheme.onSecondaryContainer
                        )
                    }
                }
                if (section.date.isNotBlank()) {
                    Text(
                        text = section.date,
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                WavyDivider(
                    modifier = Modifier.width(34.dp),
                    color = scheme.primary.copy(alpha = 0.55f),
                    amplitude = 1.4.dp,
                    wavelength = 8.dp,
                    strokeWidth = 1.6.dp
                )
                section.groups.forEach { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (group.label.isNotBlank()) {
                            Text(
                                text = group.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        group.items.forEach { item ->
                            Row {
                                Box(
                                    Modifier
                                        .padding(top = 6.dp)
                                        .size(6.dp)
                                        .clip(OrganicShapes.cookie9)
                                        .background(scheme.primary.copy(alpha = 0.75f))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
        if (sections.isEmpty()) {
            Text("读取更新日志失败。", color = scheme.onSurfaceVariant, fontSize = 13.sp)
        }
    }
}


/* ---------- 第二级设置菜单 ---------- */

@Composable
private fun AppearanceContent(prefs: UiPrefs, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val supportsDynamic = android.os.Build.VERSION.SDK_INT >= 31
    SheetTitle("外观与显示", "配色、进度条与今日列表", onClose)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(scheme.surfaceContainerHigh)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("跟随壁纸取色", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (supportsDynamic) "Android 12+ · Material You 动态配色" else "需要 Android 12 及以上",
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.dynamicColor && supportsDynamic,
                enabled = supportsDynamic,
                onCheckedChange = { AppPrefs.setDynamicColor(it) }
            )
        }
        Text(
            "主题颜色" + if (prefs.dynamicColor && supportsDynamic) "（已跟随壁纸）" else "",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Palettes.all.chunked(5).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { palette ->
                        val active = !prefs.dynamicColor && palette.key == prefs.palette
                        val stamp by animateFloatAsState(
                            targetValue = if (active) 1f else 0f,
                            animationSpec = tween(360, easing = M3ESpatial),
                            label = "palette-stamp"
                        )
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer {
                                    rotationZ = 10f * stamp
                                    val scale = 1f + 0.06f * stamp
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(OrganicShapes.cookie9)
                                .background(palette.seed.copy(alpha = if (prefs.dynamicColor) 0.45f else 1f))
                                .then(if (active) Modifier.border(3.dp, scheme.onSurface, OrganicShapes.cookie9) else Modifier)
                                .clickable {
                                    AppPrefs.setDynamicColor(false)
                                    AppPrefs.setPalette(palette.key)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Box(Modifier.size(11.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                }
            }
        }
        Text("深浅模式", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(scheme.surfaceContainerHighest)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("auto" to "跟随系统", "light" to "浅色", "dark" to "深色").forEach { (key, label) ->
                val active = prefs.theme == key
                val scale by animateFloatAsState(
                    targetValue = if (active) 1.03f else 1f,
                    animationSpec = tween(280, easing = M3ESpatial),
                    label = "theme-btn"
                )
                val bg by animateColorAsState(
                    targetValue = if (active) scheme.secondaryContainer else Color.Transparent,
                    animationSpec = tween(140, easing = M3EEffects),
                    label = "theme-bg"
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .clickable { AppPrefs.setTheme(key) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                    )
                }
            }
        }
        Text("进度条样式", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(scheme.surfaceContainerHighest)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            RingStyles.all.forEach { (key, label) ->
                val active = prefs.ringStyle == key
                val scale by animateFloatAsState(
                    targetValue = if (active) 1.03f else 1f,
                    animationSpec = tween(280, easing = M3ESpatial),
                    label = "ring-btn"
                )
                val bg by animateColorAsState(
                    targetValue = if (active) scheme.secondaryContainer else Color.Transparent,
                    animationSpec = tween(140, easing = M3EEffects),
                    label = "ring-bg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .clickable { AppPrefs.setRingStyle(key) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        maxLines = 1,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("最后一分钟显示秒", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("课程结束前 60 秒改用秒倒计时", fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
            Switch(
                checked = prefs.secondsLastMinute,
                onCheckedChange = { AppPrefs.setSecondsLastMinute(it) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("不显示已上完的课程", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("今日列表里收起已经下课的课", fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
            Switch(
                checked = prefs.hideFinished,
                onCheckedChange = { AppPrefs.setHideFinished(it) }
            )
        }
    }
}

@Composable
private fun ScheduleHubContent(
    data: ScheduleData?,
    onOpen: (SheetHost) -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    SheetTitle("课表与作息", "课程、调休、作息、学期与备份", onClose)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DebugRow("课程管理", "${data?.courses?.size ?: 0} 门课程 · 可增删改") { onOpen(SheetHost.Courses) }
        val adjustCount = data?.adjustments?.size ?: 0
        DebugRow(
            "调休与调课",
            if (adjustCount > 0) "$adjustCount 条临时调整" else "临时调课、放假与补课"
        ) { onOpen(SheetHost.Adjust) }
        val periodList = data?.periods?.takeIf { it.isNotEmpty() } ?: emptyList()
        DebugRow(
            "作息时间",
            if (periodList.isEmpty()) "还没有节次" else "${periodList.size} 节 · ${periodList[0].start} 开始"
        ) { onOpen(SheetHost.Periods) }
        val term = data?.term
        DebugRow(
            "学期设置",
            if (term == null) "未设置" else "${term.start} · ${term.weeks} 周"
        ) { onOpen(SheetHost.Term) }
        DebugRow("备份与恢复", "导入、导出与备份") { onOpen(SheetHost.Backup) }
    }
}

@Composable
private fun WatchHubContent(onToast: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    SheetTitle("手表与同步", "蓝牙直连，不用登录", onClose)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DebugRow("发送课表到手表", "蓝牙直连 · 不用登录") {
            val payload = ScheduleStore.exportJson()
            if (payload.isEmpty()) {
                onToast("课表是空的")
            } else {
                onToast("正在发给手表…")
                WatchSender.send(context, payload) { status ->
                    val message = when (status) {
                        "ok" -> "课表已发送到手表"
                        "no-node" -> "没找到手表，先在表上打开节律"
                        "no-gms" -> "这台设备缺少 Google Play 服务"
                        else -> "发送失败，检查蓝牙后再试"
                    }
                    onToast(message)
                }
            }
        }
        DebugRow("下载手表版", "Wear OS 3+ · 独立安装") {
            openUrl(context, "https://github.com/shyoka/jielu/releases/latest")
        }
    }
}

@Composable
private fun AboutHubContent(
    prefs: UiPrefs,
    onOpen: (SheetHost) -> Unit,
    onToast: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateFound by remember { mutableStateOf<UpdateInfo?>(null) }
    SheetTitle("更新与关于", "节律 v${BuildConfig.VERSION_NAME}", onClose)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DebugRow(
            if (checking) "正在检查更新…" else "检查更新",
            "当前 v${BuildConfig.VERSION_NAME} · 从 GitHub 核对最新版本"
        ) {
            if (!checking) {
                checking = true
                scope.launch {
                    val latest = UpdateChecker.fetchLatest()
                    checking = false
                    when {
                        latest == null -> onToast("检查更新失败，请检查网络后重试")
                        UpdateChecker.isNewer(latest.version, BuildConfig.VERSION_NAME) -> updateFound = latest
                        else -> onToast("已是最新版本 v${BuildConfig.VERSION_NAME}")
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(scheme.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("自动检查更新", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("进入软件时自动检查一次，超时不重试", fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
            Switch(
                checked = prefs.autoCheckUpdate,
                onCheckedChange = {
                    AppPrefs.setAutoCheckUpdate(it)
                    onToast(if (it) "已开启自动检查更新" else "已关闭自动检查更新")
                }
            )
        }
        DebugRow("版本更新记录", "查看历代版本更新内容") { onOpen(SheetHost.Changelog) }
        DebugRow("关于作者与使用说明", "作者 · 隐私 · 开源信息 · 意见反馈") { onOpen(SheetHost.About) }
    }
    updateFound?.let { info ->
        UpdateDialog(info = info, onDismiss = { updateFound = null })
    }
}
