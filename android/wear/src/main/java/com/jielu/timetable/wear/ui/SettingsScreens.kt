package com.jielu.timetable.wear.ui

import androidx.compose.animation.core.tween

import androidx.compose.animation.togetherWith

import androidx.compose.animation.scaleIn

import androidx.compose.animation.fadeOut

import androidx.compose.animation.fadeIn

import androidx.compose.animation.AnimatedContent

import kotlinx.coroutines.delay

import androidx.compose.runtime.derivedStateOf

import com.jielu.timetable.wear.data.cleanReleaseBody
import com.jielu.timetable.wear.data.parseChangelog

import com.jielu.timetable.wear.data.UpdateInfo

import com.jielu.timetable.wear.data.UpdateChecker

import kotlin.math.roundToInt

import kotlin.math.exp

import kotlin.math.abs

import kotlinx.coroutines.Job

import androidx.compose.runtime.withFrameNanos

import androidx.compose.foundation.gestures.rememberDraggableState

import androidx.compose.foundation.gestures.draggable

import androidx.compose.foundation.gestures.Orientation

import androidx.compose.animation.core.animate

import kotlinx.coroutines.CoroutineStart

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.animation.core.spring

import androidx.compose.animation.core.Animatable

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RevealState
import androidx.wear.compose.material3.RevealValue
import androidx.wear.compose.material3.Text
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.jielu.timetable.wear.BuildConfig
import com.jielu.timetable.wear.R
import com.jielu.timetable.wear.data.Adjustment
import com.jielu.timetable.wear.data.Course
import com.jielu.timetable.wear.data.LocalOverrides
import com.jielu.timetable.wear.data.Period
import com.jielu.timetable.wear.data.ScheduleData
import com.jielu.timetable.wear.data.ScheduleStore
import com.jielu.timetable.wear.data.SettingsStore
import com.jielu.timetable.wear.data.WearPalettes
import com.jielu.timetable.wear.data.weekdayCN
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface SettingsRoute {
    data object Root : SettingsRoute
    data object AdjustList : SettingsRoute
    data object AdjustNew : SettingsRoute
    data class AdjustEdit(val id: String) : SettingsRoute
    data object Term : SettingsRoute
    data object Periods : SettingsRoute
    data class PeriodEdit(val index: Int) : SettingsRoute
    data object Courses : SettingsRoute
    data class CourseDay(val date: LocalDate) : SettingsRoute
    data class CourseNew(val fromDay: LocalDate? = null) : SettingsRoute
    data class CourseEdit(val id: String) : SettingsRoute
    data object Import : SettingsRoute
    data object ImportFile : SettingsRoute
    data object RingStyle : SettingsRoute
    data object Debug : SettingsRoute
    data object DebugLoading : SettingsRoute
    data object DebugOverlay : SettingsRoute
    data object DebugScroll : SettingsRoute
    data object DebugProgress : SettingsRoute
    data object DebugWheel : SettingsRoute
    data object DebugSwipe : SettingsRoute
    data object DebugConfirm : SettingsRoute
    data object Appearance : SettingsRoute
    data object ScheduleHome : SettingsRoute
    data object Data : SettingsRoute
    data object About : SettingsRoute
    data object Update : SettingsRoute
    data object Changelog : SettingsRoute
    data class ChangelogDetail(val index: Int) : SettingsRoute
}

@Composable
fun SettingsScreen(
    data: ScheduleData?,
    notice: String,
    onOpen: (SettingsRoute) -> Unit,
    onNotice: (String) -> Unit
) {
    SettingsHome(data = data, notice = notice, onOpen = onOpen, onNotice = onNotice)
}

/**
 * 第二级及以下的设置页。
 *
 * 这些页面原先和第一级挤在同一个 Composable 里，于是 Pager 会把它们当成
 * 普通的一页 —— 左右一滑就滑去「此刻」了。现在它们由 [SettingsStackLayer]
 * 单独铺在 Pager 上层，Pager 的手势在栈非空时直接关掉。
 *
 * [onPush] 进下一级，[onReplace] 原地换掉当前级（保存后落到列表），
 * [onBack] 退一级，[onExit] 一路退回第一级。
 */
@Composable
fun SettingsDetailScreen(
    route: SettingsRoute,
    data: ScheduleData?,
    notice: String,
    onNotice: (String) -> Unit,
    onPush: (SettingsRoute) -> Unit,
    onReplace: (SettingsRoute) -> Unit,
    onBack: () -> Unit,
    onExit: () -> Unit
) {
    when (route) {
        SettingsRoute.Root -> Unit
        SettingsRoute.AdjustList -> AdjustmentListScreen(
            data = data,
            notice = notice,
            onNew = { onPush(SettingsRoute.AdjustNew) },
            onEdit = { onPush(SettingsRoute.AdjustEdit(it)) },
            onNotice = onNotice,
            onBack = onExit
        )
        is SettingsRoute.AdjustEdit -> AdjustmentEditScreen(
            data = data,
            id = route.id,
            onDone = { message ->
                onNotice(message)
                onBack()
            },
            onBack = onBack
        )
        SettingsRoute.AdjustNew -> AdjustmentWizard(
            onSaved = {
                onNotice(it)
                onBack()
            },
            onBack = onBack
        )
        SettingsRoute.Term -> TermScreen(
            data = data,
            onBack = onExit
        )
        SettingsRoute.Periods -> PeriodsScreen(
            data = data,
            onEdit = { onPush(SettingsRoute.PeriodEdit(it)) },
            onBack = onExit
        )
        is SettingsRoute.PeriodEdit -> PeriodEditScreen(
            data = data,
            index = route.index,
            onDone = { message ->
                onNotice(message)
                onBack()
            },
            onBack = onBack
        )
        SettingsRoute.Courses -> CoursesScreen(
            data = data,
            notice = notice,
            onPick = { onPush(SettingsRoute.CourseDay(it)) },
            onNew = { onPush(SettingsRoute.CourseNew()) },
            onBack = onExit
        )
        is SettingsRoute.CourseDay -> CourseDayScreen(
            data = data,
            date = route.date,
            notice = notice,
            onNotice = onNotice,
            onNew = { date -> onPush(SettingsRoute.CourseNew(date)) },
            onEditCourse = { onPush(SettingsRoute.CourseEdit(it)) },
            onBack = onBack
        )
        is SettingsRoute.CourseNew -> CourseNewScreen(
            data = data,
            presetDay = route.fromDay?.let(::weekdayIndex),
            onSaved = { message, day ->
                // 存完就落在那一天的列表上，方便接着加下一节
                onNotice(message)
                onReplace(SettingsRoute.CourseDay(weekDateOf(day)))
            },
            onBack = onBack
        )
        is SettingsRoute.CourseEdit -> CourseNewScreen(
            data = data,
            presetDay = null,
            edit = data?.courses?.firstOrNull { it.id == route.id },
            onSaved = { message, _ ->
                onNotice(message)
                onBack()
            },
            onBack = onBack
        )
        SettingsRoute.Import -> ImportScreen(
            onBack = onExit,
            onImported = {
                onNotice(it)
                onExit()
            }
        )
        SettingsRoute.ImportFile -> FileImportScreen(
            onBack = onExit,
            onImported = {
                onNotice(it)
                onExit()
            }
        )
        SettingsRoute.RingStyle -> RingStyleScreen(
            onNotice = onNotice,
            onBack = onExit
        )
        SettingsRoute.Debug -> DebugLabScreen(
            onPush = onPush,
            onBack = onBack
        )
        SettingsRoute.DebugLoading -> DebugLoadingScreen(onBack = onBack)
        SettingsRoute.DebugOverlay -> DebugOverlayScreen(onBack = onBack)
        SettingsRoute.DebugScroll -> DebugScrollScreen(onBack = onBack)
        SettingsRoute.DebugProgress -> DebugProgressScreen(onBack = onBack)
        SettingsRoute.DebugWheel -> DebugWheelScreen(onBack = onBack)
        SettingsRoute.DebugSwipe -> DebugSwipeScreen(onBack = onBack)
        SettingsRoute.DebugConfirm -> DebugConfirmScreen(onBack = onBack)
        SettingsRoute.Appearance -> AppearanceScreen(
            onOpenRing = { onPush(SettingsRoute.RingStyle) },
            onNotice = onNotice,
            onBack = onExit
        )
        SettingsRoute.ScheduleHome -> ScheduleHomeScreen(
            data = data,
            onOpen = onPush,
            onBack = onExit
        )
        SettingsRoute.Data -> DataScreen(
            data = data,
            notice = notice,
            onOpen = onPush,
            onNotice = onNotice,
            onBack = onExit
        )
        SettingsRoute.About -> AboutScreen(
            onOpen = onPush,
            onBack = onExit
        )
        SettingsRoute.Update -> UpdateScreen(onBack = onExit)
        SettingsRoute.Changelog -> ChangelogScreen(
            onOpen = { onPush(SettingsRoute.ChangelogDetail(it)) },
            onBack = onExit
        )
        is SettingsRoute.ChangelogDetail -> ChangelogDetailScreen(
            index = route.index,
            onBack = onBack
        )
    }
}

/* ---------- 设置首页 ---------- */

@Composable
private fun SettingsHome(
    data: ScheduleData?,
    notice: String,
    onOpen: (SettingsRoute) -> Unit,
    onNotice: (String) -> Unit
) {
    val syncedAt by ScheduleStore.syncedAt.collectAsState()
    val source by ScheduleStore.source.collectAsState()
    val localEdited by ScheduleStore.localEdited.collectAsState()
    val settings by SettingsStore.settings.collectAsState()

    val sourceLabel = when {
        data == null -> "还没有课表"
        source == "phone" -> "手机同步 ${formatTime(syncedAt)}"
        source == "text" -> "文本导入 ${formatTime(syncedAt)}"
        source == "file" -> "文件导入 ${formatTime(syncedAt)}"
        source == "sample" -> "示例课表"
        else -> "本机课表"
    } + if (localEdited) " · 本机已改" else ""

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "设置", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${settings.palette.label} · $sourceLabel",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (notice.isNotBlank()) {
            item {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            NavChip(
                title = "外观与显示",
                detail = "${settings.palette.label} · 进度条 ${RingStyles.labelOf(settings.ringStyle)} · 鱼眼${if (settings.fisheye) "开" else "关"}",
                onClick = { onOpen(SettingsRoute.Appearance) }
            )
        }
        item {
            NavChip(
                title = "课表与作息",
                detail = if (data == null) {
                    "课程、调休、作息与学期"
                } else {
                    "${data.courses.size} 门课 · ${data.periods.size} 节 · ${data.adjustments.size} 条调整"
                },
                onClick = { onOpen(SettingsRoute.ScheduleHome) }
            )
        }
        item {
            NavChip(
                title = "数据与同步",
                detail = sourceLabel,
                onClick = { onOpen(SettingsRoute.Data) }
            )
        }
        item {
            NavChip(
                title = "调试中心",
                detail = "动画实验室 · 交互测试 · 实验选项",
                onClick = { onOpen(SettingsRoute.Debug) }
            )
        }
        item {
            NavChip(
                title = "关于与更新",
                detail = "v${BuildConfig.VERSION_NAME} · 检查更新 · 更新日志",
                onClick = { onOpen(SettingsRoute.About) }
            )
        }
        item {
            Text(
                text = "节律 ${BuildConfig.VERSION_NAME} · 点击查看历代更新",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clickable { onOpen(SettingsRoute.Changelog) }
            )
        }
    }
}

@Composable
private fun AppearanceScreen(
    onOpenRing: () -> Unit,
    onNotice: (String) -> Unit,
    onBack: () -> Unit
) {
    val settings by SettingsStore.settings.collectAsState()
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "外观与显示", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "配色、进度条与阅读偏好",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item { SectionLabel("配色") }
        item { PaletteRow(settings.palette.key) }
        item { SectionLabel("显示") }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = settings.hideFinished,
                onCheckedChange = { SettingsStore.setHideFinished(it) },
                label = { Text("折叠已结束") },
                secondaryLabel = {
                    Text(if (settings.hideFinished) "今日只看要上的课" else "今日显示全部课程")
                }
            )
        }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = settings.fisheye,
                onCheckedChange = { SettingsStore.setFisheye(it) },
                label = { Text("列表鱼眼") },
                secondaryLabel = {
                    Text(if (settings.fisheye) "中间条目放大，上下渐小" else "关闭后所有条目一样大")
                }
            )
        }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = settings.showRing,
                onCheckedChange = { SettingsStore.setShowRing(it) },
                label = { Text("表盘进度环") },
                secondaryLabel = {
                    Text(if (settings.showRing) "沿表盘一圈显示进度" else "只留文字，更省电")
                }
            )
        }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = settings.secondsLastMinute,
                onCheckedChange = { SettingsStore.setSecondsLastMinute(it) },
                label = { Text("最后一分钟显示秒") },
                secondaryLabel = {
                    Text(if (settings.secondsLastMinute) "课程结束前 60 秒按秒倒计时" else "只显示剩余分钟")
                }
            )
        }
        item {
            NavChip(
                title = "进度条样式",
                detail = "当前 ${RingStyles.labelOf(settings.ringStyle)} · 实时预览",
                onClick = onOpenRing
            )
        }
        item { SectionLabel("加载动画颜色") }
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                LoadingColorRow(settings.loadingColor) { SettingsStore.setLoadingColor(it) }
                val label = LoadingColors.all.firstOrNull { it.key == settings.loadingColor }?.label ?: "跟随主题"
                Text(
                    text = "当前：$label",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
            }
        }
        item { BackChip("返回设置", onBack) }
    }
}

@Composable
private fun ScheduleHomeScreen(
    data: ScheduleData?,
    onOpen: (SettingsRoute) -> Unit,
    onBack: () -> Unit
) {
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "课表与作息", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "课程、调休、作息和学期",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            NavChip(
                title = "调休与调课",
                detail = if (data == null) "先建一份课表" else "${data.adjustments.size} 条调整",
                onClick = { onOpen(SettingsRoute.AdjustList) }
            )
        }
        item {
            NavChip(
                title = "学期与周次",
                detail = if (data == null) {
                    "开学日与总周数"
                } else {
                    "开学 ${monthDay(data.termStart)} · 共 ${data.term.weeks} 周"
                },
                onClick = { onOpen(SettingsRoute.Term) }
            )
        }
        item {
            NavChip(
                title = "作息时间",
                detail = data?.periods?.firstOrNull()?.let { "第 1 节 ${it.start} 开始" } ?: "上下课时间",
                onClick = { onOpen(SettingsRoute.Periods) }
            )
        }
        item {
            NavChip(
                title = "课程管理",
                detail = if (data == null) "在表上直接加课" else "${data.courses.size} 门课 · 可增删",
                onClick = { onOpen(SettingsRoute.Courses) }
            )
        }
        item { BackChip("返回设置", onBack) }
    }
}

@Composable
private fun DataScreen(
    data: ScheduleData?,
    notice: String,
    onOpen: (SettingsRoute) -> Unit,
    onNotice: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val syncedAt by ScheduleStore.syncedAt.collectAsState()
    val source by ScheduleStore.source.collectAsState()
    val localEdited by ScheduleStore.localEdited.collectAsState()
    var confirmClearEdits by remember { mutableStateOf(false) }
    var confirmReloadSample by remember { mutableStateOf(false) }
    val sourceLabel = when {
        data == null -> "还没有课表"
        source == "phone" -> "手机同步 ${formatTime(syncedAt)}"
        source == "text" -> "文本导入 ${formatTime(syncedAt)}"
        source == "file" -> "文件导入 ${formatTime(syncedAt)}"
        source == "sample" -> "示例课表"
        else -> "本机课表"
    } + if (localEdited) " · 本机已改" else ""

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "数据与同步", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (notice.isNotBlank()) {
            item {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            NavChip(
                title = "粘贴课表文本",
                detail = "没手机也能导入 JSON",
                onClick = { onOpen(SettingsRoute.Import) }
            )
        }
        item {
            NavChip(
                title = "从文件导入",
                detail = "不经过剪贴板，整份一次读完",
                onClick = { onOpen(SettingsRoute.ImportFile) }
            )
        }
        if (localEdited) {
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("清除本机改动") },
                    secondaryLabel = { Text("回到手机推送或导入的原样") },
                    onClick = { confirmClearEdits = true },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("重新载入示例") },
                secondaryLabel = { Text("覆盖当前课表") },
                onClick = { confirmReloadSample = true },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        item { BackChip("返回设置", onBack) }
    }

    ConfirmActionDialog(
        visible = confirmClearEdits,
        title = "清除本机改动？",
        message = "会丢弃在本机做的修改，回到手机推送或导入时的原样，且无法撤销。",
        confirmLabel = "确认清除",
        onDismiss = { confirmClearEdits = false },
        onConfirm = {
            confirmClearEdits = false
            ScheduleStore.resetLocalEdits()
            onNotice("已回到推送或导入的原样")
        }
    )
    ConfirmActionDialog(
        visible = confirmReloadSample,
        title = "重新载入示例课表？",
        message = "当前课表会被清空并替换为示例课表，且无法撤销。",
        confirmLabel = "确认载入",
        onDismiss = { confirmReloadSample = false },
        onConfirm = {
            confirmReloadSample = false
            ScheduleStore.clear()
            ScheduleStore.ensureSample(context)
            onNotice("已重新载入示例课表")
        }
    )
}

@Composable
private fun AboutScreen(
    onOpen: (SettingsRoute) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "关于与更新", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "节律 ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            NavChip(
                title = "检查更新",
                detail = "当前 v${BuildConfig.VERSION_NAME} · 手动检查 GitHub Release",
                onClick = { onOpen(SettingsRoute.Update) }
            )
        }
        item {
            NavChip(
                title = "更新日志",
                detail = "查看历代版本更新内容",
                onClick = { onOpen(SettingsRoute.Changelog) }
            )
        }
        item { SectionLabel("开发者") }
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { openProfile(context) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.avatar),
                    contentDescription = "shyoka 的头像",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "shyoka",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "手表可独立使用，不强制配对手机",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "由 DeepSeek 和 MiniMax 编译",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "UI 参考：Wraive · Material3Expressive--Typecho",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
                Text(
                    text = "节律 ${BuildConfig.VERSION_NAME} · 点击查看历代更新",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onOpen(SettingsRoute.Changelog) }
                )
            }
        }
        item { BackChip("返回设置", onBack) }
    }
}

/* ---------- 进度条样式 ---------- */

@Composable
private fun RingStyleScreen(onNotice: (String) -> Unit, onBack: () -> Unit) {
    val settings by SettingsStore.settings.collectAsState()

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "进度条样式", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "选一个，上面的圆环立刻换样",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                ProgressRing(
                    progress = { 0.68f },
                    color = MaterialTheme.colorScheme.primary,
                    stroke = 7.dp,
                    style = settings.ringStyle,
                    modifier = Modifier.size(84.dp)
                )
            }
        }
        items(RingStyles.all.size) { index ->
            val (key, label) = RingStyles.all[index]
            val active = settings.ringStyle == key
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(label) },
                secondaryLabel = { Text(ringStyleHint(key)) },
                onClick = {
                    SettingsStore.setRingStyle(key)
                    onNotice("进度条已切换为「$label」")
                },
                colors = if (active) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors()
            )
        }
        item { BackChip("返回设置", onBack) }
    }
}

@Composable
private fun PaletteRow(selectedKey: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        WearPalettes.all.forEach { palette ->
            val selected = palette.key == selectedKey
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { SettingsStore.setPalette(palette.key) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (selected) 23.dp else 19.dp)
                        .clip(CircleShape)
                        .background(Color(palette.accent))
                ) {
                    if (selected) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = Color(palette.onAccent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LoadingColorRow(selectedKey: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LoadingColors.all.forEach { option ->
            val selected = option.key == selectedKey
            val color = option.color ?: MaterialTheme.colorScheme.primary
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable { onSelect(option.key) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (selected) 21.dp else 17.dp)
                        .clip(CircleShape)
                        .background(color)
                ) {
                    if (selected) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = if (option.color == null) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                Color.White
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavChip(title: String, detail: String, onClick: () -> Unit) {
    Chip(
        modifier = Modifier.fillMaxWidth(),
        label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        secondaryLabel = { Text(detail, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        onClick = onClick,
        colors = ChipDefaults.secondaryChipColors()
    )
}

/* ---------- 调休与调课 ---------- */

@Composable
private fun AdjustmentListScreen(
    data: ScheduleData?,
    notice: String,
    onNew: () -> Unit,
    onEdit: (String) -> Unit,
    onNotice: (String) -> Unit,
    onBack: () -> Unit
) {
    val adjustments = data?.adjustments.orEmpty()
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<Adjustment?>(null) }
    var pendingReveal by remember { mutableStateOf<RevealState?>(null) }
    ScrollColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "调休与调课", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "在表上直接改，手机再推送也不覆盖",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (notice.isNotBlank()) {
            item {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("新建调整") },
                secondaryLabel = { Text("放假一天，或把课挪到另一天") },
                onClick = onNew
            )
        }
        if (adjustments.isEmpty()) {
            item {
                Text(
                    text = "还没有临时调整",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            adjustments.forEach { adjustment ->
                val from = adjustment.fromDate
                val to = adjustment.toDate
                val title = when {
                    adjustment.kind == "off" && from != null ->
                        "${from.monthValue}/${from.dayOfMonth} · 放假"
                    from != null && to != null ->
                        "${from.monthValue}/${from.dayOfMonth} → ${to.monthValue}/${to.dayOfMonth}"
                    else -> "临时调整"
                }
                val detail = when {
                    adjustment.kind == "off" && from != null -> "${weekdayCN(from)} · 左滑更改或删除"
                    from != null && to != null -> "${weekdayCN(from)} → ${weekdayCN(to)}"
                    else -> "左滑更改或删除"
                }
                item(key = adjustment.id) {
                    SwipeActionRow(
                        onEdit = { onEdit(adjustment.id) },
                        onRequestDelete = { reveal ->
                            pendingDelete = adjustment
                            pendingReveal = reveal
                        },
                        modifier = Modifier.fillMaxWidth(),
                        listState = listState
                    ) {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            secondaryLabel = { Text(detail, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = { onEdit(adjustment.id) },
                            colors = ChipDefaults.secondaryChipColors()
                        )
                    }
                }
            }
        }
        item { BackChip("返回设置", onBack) }
    }

    val target = pendingDelete
    ConfirmDeleteDialog(
        visible = target != null,
        title = "删除这条调整？",
        message = target?.let {
            val date = it.fromDate
            if (date != null) "删除后 ${monthDay(date)} 会恢复原课表。" else "删除后恢复原课表。"
        } ?: "",
        onDismiss = {
            val reveal = pendingReveal
            pendingDelete = null
            pendingReveal = null
            scope.launch { reveal?.animateTo(RevealValue.Covered) }
        },
        onConfirm = {
            val item = pendingDelete
            val reveal = pendingReveal
            pendingDelete = null
            pendingReveal = null
            reveal?.let { state -> scope.launch { state.snapTo(RevealValue.Covered) } }
            if (item != null && ScheduleStore.removeAdjustment(item.id)) {
                val date = item.fromDate
                onNotice("已删除 · ${date?.let(::monthDay) ?: "调整"}")
            }
        }
    )
}

@Composable
private fun AdjustmentEditScreen(
    data: ScheduleData?,
    id: String,
    onDone: (String) -> Unit,
    onBack: () -> Unit
) {
    val existing = data?.adjustments?.firstOrNull { it.id == id }
    if (existing == null) {
        ScrollColumn(
            state = rememberTransformingLazyColumnState(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            item {
                Text(
                    text = "这条调整已经不在了",
                    style = MaterialTheme.typography.bodySmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item { BackChip("返回", onBack) }
        }
        return
    }

    var kind by remember(id) { mutableStateOf(existing.kind) }
    var from by remember(id) { mutableStateOf(existing.fromDate ?: LocalDate.now()) }
    var to by remember(id) {
        mutableStateOf(existing.toDate ?: (existing.fromDate ?: LocalDate.now()).plusDays(1))
    }
    var error by remember(id) { mutableStateOf("") }
    // 0 = 表单，1 = 选原日期 / 放假日期，2 = 选调到哪天
    var picking by remember(id) { mutableStateOf(0) }
    var weekOffset by remember(id) { mutableStateOf(0) }

    if (picking != 0) {
        val pickingTo = picking == 2
        DayPickerScreen(
            title = when {
                pickingTo -> "调到哪天"
                kind == "off" -> "哪天放假"
                else -> "把哪天的课调过来"
            },
            hint = if (picking == 1 && kind == "off") "放假当天显示无课" else "点一天替换原来的日期",
            weekOffset = weekOffset,
            onWeekOffsetChange = { weekOffset = it },
            blocked = { date -> pickingTo && date == from },
            onPick = { date ->
                if (pickingTo) {
                    to = date
                } else {
                    from = date
                    if (kind == "swap" && to == date) to = date.plusDays(1)
                }
                error = ""
                picking = 0
            },
            onBack = { picking = 0 }
        )
        return
    }

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "更改调整", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = error.ifBlank { "改类型或日期，保存后马上生效" },
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = if (error.isBlank()) JieluColors.Muted else MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (existing.note.isNotBlank()) {
            item {
                Text(
                    text = "备注 · ${existing.note}",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("放假一天") },
                secondaryLabel = { Text("这天不用上课") },
                onClick = { kind = "off"; error = "" },
                colors = if (kind == "off") {
                    ChipDefaults.primaryChipColors()
                } else {
                    ChipDefaults.secondaryChipColors()
                }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("调课到另一天") },
                secondaryLabel = { Text("把这天的课挪到另一天") },
                onClick = {
                    kind = "swap"
                    if (to == from) to = from.plusDays(1)
                    error = ""
                },
                colors = if (kind == "swap") {
                    ChipDefaults.primaryChipColors()
                } else {
                    ChipDefaults.secondaryChipColors()
                }
            )
        }
        item { SectionLabel(if (kind == "off") "放假日期" else "原日期") }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("${monthDay(from)} ${weekdayCN(from)}") },
                secondaryLabel = { Text("点按改日期") },
                onClick = {
                    weekOffset = weekOffsetOf(from)
                    picking = 1
                }
            )
        }
        if (kind == "swap") {
            item { SectionLabel("调到") }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("${monthDay(to)} ${weekdayCN(to)}") },
                    secondaryLabel = { Text("目标日按原日期的课表上") },
                    onClick = {
                        weekOffset = weekOffsetOf(to)
                        picking = 2
                    }
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("保存修改") },
                secondaryLabel = { Text("更新这条调整") },
                onClick = {
                    if (kind == "swap" && to == from) {
                        error = "调到的日期不能和原日期同一天"
                    } else if (
                        ScheduleStore.updateAdjustment(
                            oldId = id,
                            kind = kind,
                            from = from,
                            to = if (kind == "swap") to else null,
                            note = existing.note
                        )
                    ) {
                        onDone(
                            if (kind == "off") "已更新为 ${monthDay(from)} 放假"
                            else "已更新调课 · ${monthDay(from)} → ${monthDay(to)}"
                        )
                    } else {
                        error = "保存失败，检查一下日期"
                    }
                },
                colors = ChipDefaults.primaryChipColors()
            )
        }
        item { BackChip("取消", onBack) }
    }
}

@Composable
private fun AdjustmentWizard(
    onSaved: (String) -> Unit,
    onBack: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    var kind by remember { mutableStateOf("off") }
    var target by remember { mutableStateOf<LocalDate?>(null) }
    var sourceDate by remember { mutableStateOf<LocalDate?>(null) }
    var weekOffset by remember { mutableStateOf(0) }
    BackHandler(enabled = step > 0) { step -= 1 }

    // 每一步之间按 Wraive 的方式缩放淡入切换，而不是硬切
    AnimatedContent(
        targetState = step,
        transitionSpec = {
            (
                fadeIn(tween(150)) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = tween(180, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.2f, 1f))
                )
                ).togetherWith(fadeOut(tween(80)))
        },
        label = "adjust-wizard"
    ) { currentStep ->
    when (currentStep) {
        0 -> ScrollColumn(
            state = rememberTransformingLazyColumnState(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "新建调整", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "选一种，再选日期",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted
                    )
                }
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("放假一天") },
                    secondaryLabel = { Text("这天不用上课") },
                    onClick = { kind = "off"; step = 1 }
                )
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("调课到另一天") },
                    secondaryLabel = { Text("把这天的课挪到另一天") },
                    onClick = { kind = "swap"; step = 1 }
                )
            }
            item { BackChip("返回", onBack) }
        }

        1 -> DayPickerScreen(
            title = if (kind == "off") "哪天放假" else "调到哪天",
            hint = if (kind == "off") "放假当天显示无课" else "目标日按源当天的课表上",
            weekOffset = weekOffset,
            onWeekOffsetChange = { weekOffset = it },
            blocked = { false },
            onPick = { date ->
                target = date
                if (kind == "off") {
                    if (ScheduleStore.addAdjustment("off", date, null)) {
                        onSaved("已加 · ${monthDay(date)} 放假")
                    }
                } else {
                    step = 2
                }
            },
            onBack = { step = 0 }
        )

        2 -> DayPickerScreen(
            title = "把哪天的课调过来",
            hint = "选源日期，目标日会按它的课表上",
            weekOffset = weekOffset,
            onWeekOffsetChange = { weekOffset = it },
            blocked = { it == target },
            onPick = { date ->
                sourceDate = date
                step = 3
            },
            onBack = { step = 1 }
        )

        else -> {
            val from = sourceDate
            val to = target
            ScrollColumn(
                state = rememberTransformingLazyColumnState(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "确认调整", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "检查一下再保存",
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = JieluColors.Muted
                        )
                    }
                }
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(JieluColors.SurfaceHigh)
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    ) {
                        Text(
                            text = from?.let { "${monthDay(it)} ${weekdayCN(it)}" } ?: "—",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "↓ 把课调到这里",
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = JieluColors.Muted
                        )
                        Text(
                            text = to?.let { "${monthDay(it)} ${weekdayCN(it)}" } ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("保存调整") },
                        onClick = {
                            if (from != null && to != null &&
                                ScheduleStore.addAdjustment("swap", from, to)
                            ) {
                                onSaved("已调课 · ${monthDay(from)} → ${monthDay(to)}")
                            }
                        }
                    )
                }
                item {
                    BackChip("重选", { step = 1 })
                }
            }
        }
    }
    }
}

@Composable
private fun DayPickerScreen(
    title: String,
    hint: String,
    weekOffset: Int,
    onWeekOffsetChange: (Int) -> Unit,
    blocked: (LocalDate) -> Boolean,
    onPick: (LocalDate) -> Unit,
    onBack: () -> Unit
) {
    val today = LocalDate.now()
    val thisMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val monday = thisMonday.plusWeeks(weekOffset.toLong())
    val sunday = monday.plusDays(6)
    val week = weekOffset

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                StepButton("‹", { onWeekOffsetChange(weekOffset - 1) })
                Text(
                    text = "${monday.monthValue}/${monday.dayOfMonth}\n– ${sunday.monthValue}/${sunday.dayOfMonth}",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    maxLines = 2,
                    color = if (week == 0) MaterialTheme.colorScheme.primary else JieluColors.OnSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )
                StepButton("›", { onWeekOffsetChange(weekOffset + 1) })
            }
        }
        items(7) { index ->
            val date = monday.plusDays(index.toLong())
            val disabled = blocked(date)
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(
                        text = if (date == today) "今天 · ${weekdayCN(date)}" else weekdayCN(date),
                        color = when {
                            disabled -> JieluColors.Muted.copy(alpha = 0.45f)
                            date == today -> MaterialTheme.colorScheme.primary
                            else -> JieluColors.OnSurface
                        }
                    )
                },
                secondaryLabel = {
                    Text(
                        text = "${date.monthValue} 月 ${date.dayOfMonth} 日" +
                            if (disabled) " · 与目标日相同" else "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                onClick = { if (!disabled) onPick(date) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        item { BackChip("返回", onBack) }
    }
}

/* ---------- 学期 ---------- */

@Composable
private fun TermScreen(data: ScheduleData?, onBack: () -> Unit) {
    val start = data?.termStart ?: LocalDate.parse(LocalOverrides.DEFAULT_TERM_START)
    val weeks = data?.term?.weeks ?: LocalOverrides.DEFAULT_TERM_WEEKS
    val today = LocalDate.now()
    val currentWeek = data?.weekOf(today) ?: 0
    var hint by remember { mutableStateOf("") }

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "学期与周次", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "开学日定单双周，周末数会一起收回课程",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item { SectionLabel("开学第一周的周一") }
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${start.year}年${start.monthValue}月${start.dayOfMonth}日",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1
                )
                Text(
                    text = weekdayCN(start) + if (start.dayOfWeek.value != 1) " · 不是周一" else "",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = if (start.dayOfWeek.value == 1) {
                        JieluColors.Muted
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepButton("−1", { ScheduleStore.setTermStart(start.minusDays(1)) }, size = 40)
                Spacer(modifier = Modifier.width(6.dp))
                StepButton(
                    text = "周一",
                    accent = true,
                    size = 40,
                    onClick = {
                        ScheduleStore.setTermStart(
                            start.minusDays((start.dayOfWeek.value - 1).toLong())
                        )
                    }
                )
                Spacer(modifier = Modifier.width(6.dp))
                StepButton("+1", { ScheduleStore.setTermStart(start.plusDays(1)) }, size = 40)
            }
        }
        item { SectionLabel("总周数") }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                StepButton("−", {
                    val synced = ScheduleStore.setTermWeeks(weeks - 1)
                    hint = if (synced > 0) "已把 $synced 门课程的周次收进新学期" else ""
                })
                Text(
                    text = "$weeks 周",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )
                StepButton("+", {
                    val synced = ScheduleStore.setTermWeeks(weeks + 1)
                    hint = if (synced > 0) "已把 $synced 门课程的周次收进新学期" else ""
                })
            }
        }
        item {
            Text(
                text = when {
                    currentWeek <= 0 -> "还没开学"
                    currentWeek % 2 == 1 -> "现在是第 $currentWeek 周 · 单周"
                    else -> "现在是第 $currentWeek 周 · 双周"
                },
                style = MaterialTheme.typography.bodyExtraSmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (hint.isNotBlank()) {
            item {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item { BackChip("返回设置", onBack) }
    }
}

/* ---------- 作息时间 ---------- */

@Composable
private fun PeriodsScreen(
    data: ScheduleData?,
    onEdit: (Int) -> Unit,
    onBack: () -> Unit
) {
    val periods = data?.periods?.takeIf { it.isNotEmpty() } ?: LocalOverrides.DEFAULT_PERIODS
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    var hint by remember { mutableStateOf("") }
    var confirmRestore by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Int?>(null) }
    var pendingReveal by remember { mutableStateOf<RevealState?>(null) }
    ScrollColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "作息时间", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = hint.ifBlank { "点一节修改 · 左滑更改或删除" },
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = if (hint.isBlank()) JieluColors.Muted else MaterialTheme.colorScheme.primary
                )
            }
        }
        items(periods.size) { index ->
            val period = periods[index]
            SwipeActionRow(
                onEdit = { onEdit(index) },
                onRequestDelete = { reveal ->
                    pendingDelete = index
                    pendingReveal = reveal
                },
                modifier = Modifier.fillMaxWidth(),
                listState = listState
            ) {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("第 ${index + 1} 节") },
                    secondaryLabel = { Text("${period.start} – ${period.end}") },
                    onClick = { onEdit(index) },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("添加一节") },
                secondaryLabel = { Text("接在最后一节之后，默认 45 分钟") },
                onClick = {
                    val synced = ScheduleStore.addPeriod()
                    hint = if (synced < 0) {
                        "时间排不下了，先改最后一节"
                    } else {
                        "已添加第 ${(data?.periods?.size ?: 0) + 1} 节" +
                            if (synced > 0) " · $synced 门课程同步" else ""
                    }
                }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("恢复默认作息") },
                onClick = { confirmRestore = true },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        item { BackChip("返回设置", onBack) }
    }

    ConfirmActionDialog(
        visible = confirmRestore,
        title = "恢复默认作息？",
        message = "所有节次时间会被重置为默认作息，绑定节次的课程会跟着调整，且无法撤销。",
        confirmLabel = "确认恢复",
        onDismiss = { confirmRestore = false },
        onConfirm = {
            confirmRestore = false
            val synced = ScheduleStore.setPeriods(LocalOverrides.DEFAULT_PERIODS)
            hint = "已恢复默认作息" + if (synced > 0) " · $synced 门课程同步" else ""
        }
    )

    val targetIndex = pendingDelete
    ConfirmDeleteDialog(
        visible = targetIndex != null,
        title = "删除第 ${(targetIndex ?: 0) + 1} 节？",
        message = "删除后这一节会从作息里移除，后面的节次与绑定课程会跟着调整。",
        onDismiss = {
            val reveal = pendingReveal
            pendingDelete = null
            pendingReveal = null
            scope.launch { reveal?.animateTo(RevealValue.Covered) }
        },
        onConfirm = {
            val index = targetIndex
            val reveal = pendingReveal
            pendingDelete = null
            pendingReveal = null
            reveal?.let { state -> scope.launch { state.snapTo(RevealValue.Covered) } }
            if (index != null) {
                val synced = ScheduleStore.removePeriod(index)
                hint = if (synced >= 0) {
                    "已删除第 ${index + 1} 节" + if (synced > 0) " · $synced 门课程同步" else ""
                } else {
                    "至少保留一节作息"
                }
            }
        }
    )
}

/** 上下滑动选择数字：整列跟手滚动、松手带惯性滑行，停稳后轻轻弹一下；也能点上下几条。 */
@Composable
internal fun WheelNumberColumn(
    range: IntRange,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowPx = with(LocalDensity.current) { 24.dp.toPx() }
    val containerPx = with(LocalDensity.current) { 82.dp.toPx() }
    val scope = rememberCoroutineScope()
    val first = range.first
    val last = range.last
    var q by remember { mutableFloatStateOf(selected.toFloat()) }
    var lastReported by remember { mutableIntStateOf(selected) }
    var dragging by remember { mutableStateOf(false) }
    var flingJob by remember { mutableStateOf<Job?>(null) }
    val idx by remember {
        derivedStateOf { q.roundToInt().coerceIn(first, last) }
    }
    val pop = remember { Animatable(1f) }
    val primary = MaterialTheme.colorScheme.primary
    val muted = JieluColors.Muted
    val latestSelected by rememberUpdatedState(selected)

    LaunchedEffect(selected) {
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
        val next = value.roundToInt().coerceIn(first, last)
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
                next > last -> last + minOf(next - last, 0.28f)
                else -> next
            }
        )
    }
    val baseShift = -(2f * rowPx + rowPx / 2f - containerPx / 2f)
    Box(
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(JieluColors.Surface)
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
                    flingJob = scope.launch {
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
                                if (next < first || next > last) {
                                    publish(next.coerceIn(first.toFloat(), last.toFloat()))
                                    break
                                }
                                publish(next)
                                vq *= exp(-12f * dt)
                            }
                        }
                        val target = q.roundToInt().coerceIn(first, last).toFloat()
                        animate(
                            initialValue = q,
                            targetValue = target,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                        ) { value, _ -> publish(value) }
                        bounce()
                        flingJob = null
                    }
                }
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.7f)
                .height(28.dp)
                .graphicsLayer {
                    val s = 0.86f + 0.14f * pop.value
                    scaleX = s
                    scaleY = s
                    alpha = 0.5f + 0.5f * ((pop.value - 0.84f) / 0.16f).coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(10.dp))
                .background(primary.copy(alpha = 0.12f))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationY = baseShift - (q - idx) * rowPx },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (slot in -2..2) {
                val index = idx + slot
                val inRange = index in range
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clickable(enabled = slot != 0 && inRange) {
                            if (inRange) jumpTo(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val center = slot == 0
                    val near = abs(slot) == 1
                    Text(
                        text = if (inRange) "%02d".format(index) else "",
                        style = if (center) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyExtraSmall,
                        fontWeight = if (center) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            center -> primary
                            near -> muted.copy(alpha = 0.5f)
                            else -> muted.copy(alpha = 0.15f)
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

/** 小时 / 分钟双列滚轮选择界面（左小时、右分钟，上下滑动）。 */
@Composable
private fun TimePickerScreen(
    title: String,
    initial: String,
    onConfirm: (String) -> Unit,
    onBack: () -> Unit
) {
    val parts = initial.split(":")
    var hour by remember(initial) {
        mutableIntStateOf((parts.getOrNull(0)?.toIntOrNull() ?: 8).coerceIn(0, 23))
    }
    var minute by remember(initial) {
        mutableIntStateOf((parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59))
    }
    val value = "%02d:%02d".format(hour, minute)
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "上下滑动选择 · 左边小时，右边分钟",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheelNumberColumn(0..23, hour, { hour = it }, Modifier.width(62.dp))
                Text(
                    text = ":",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 5.dp)
                )
                WheelNumberColumn(0..59, minute, { minute = it }, Modifier.width(62.dp))
            }
        }
        item {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("确定") },
                secondaryLabel = { Text("使用 $value") },
                onClick = { onConfirm(value) },
                colors = ChipDefaults.primaryChipColors()
            )
        }
        item { BackChip("取消", onBack) }
    }
}

@Composable
private fun PeriodEditScreen(
    data: ScheduleData?,
    index: Int,
    onDone: (String) -> Unit,
    onBack: () -> Unit
) {
    val periods = data?.periods?.takeIf { it.isNotEmpty() } ?: LocalOverrides.DEFAULT_PERIODS
    val period = periods.getOrNull(index) ?: Period("08:00", "08:45")
    var start by remember(index, period.start) { mutableStateOf(period.start) }
    var end by remember(index, period.end) { mutableStateOf(period.end) }
    var picking by remember(index) { mutableStateOf<String?>(null) }
    val valid = start < end
    val canDelete = periods.size > 1

    if (picking != null) {
        BackHandler(enabled = true) { picking = null }
        TimePickerScreen(
            title = if (picking == "start") "选择上课时间" else "选择下课时间",
            initial = if (picking == "start") start else end,
            onConfirm = { value ->
                if (picking == "start") start = value else end = value
                picking = null
            },
            onBack = { picking = null }
        )
        return
    }

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "第 ${index + 1} 节", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (valid) "$start – $end" else "下课要晚于上课",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = if (valid) JieluColors.Muted else MaterialTheme.colorScheme.primary
                )
            }
        }
        item { SectionLabel("上课") }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(start) },
                secondaryLabel = { Text("点按上下滑动选择") },
                onClick = { picking = "start" }
            )
        }
        item { SectionLabel("下课") }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(end) },
                secondaryLabel = { Text("点按上下滑动选择") },
                onClick = { picking = "end" }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("完成") },
                secondaryLabel = { Text("保存到这一节") },
                onClick = {
                    if (valid) {
                        val synced = ScheduleStore.updatePeriod(index, start, end)
                        onDone(
                            "第 ${index + 1} 节已更新" +
                                if (synced > 0) " · $synced 门课程同步" else ""
                        )
                    }
                },
                colors = ChipDefaults.primaryChipColors(
                    backgroundColor = if (valid) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        JieluColors.SurfaceHigh
                    },
                    contentColor = if (valid) MaterialTheme.colorScheme.onPrimary else JieluColors.Muted,
                    secondaryContentColor = if (valid) MaterialTheme.colorScheme.onPrimary else JieluColors.Muted
                )
            )
        }
        if (canDelete) {
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("删除这一节") },
                    secondaryLabel = { Text("只影响作息，不动已有课程") },
                    onClick = {
                        val synced = ScheduleStore.removePeriod(index)
                        if (synced >= 0) {
                            onDone(
                                "已删除第 ${index + 1} 节" +
                                    if (synced > 0) " · $synced 门课程同步" else ""
                            )
                        }
                    },
                    colors = ChipDefaults.secondaryChipColors(
                        contentColor = MaterialTheme.colorScheme.error,
                        secondaryContentColor = MaterialTheme.colorScheme.error
                    )
                )
            }
        }
        item { BackChip("取消", onBack) }
    }
}

@Composable
private fun TimeStepper(time: String, onShift: (Int) -> Unit) {
    // 两列两行，小屏（约 136dp 可用宽）也放得下
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                StepButton("−5", { onShift(-5) }, size = 38)
                StepButton("+5", { onShift(5) }, size = 38)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                StepButton("−1", { onShift(-1) }, size = 38)
                StepButton("+1", { onShift(1) }, size = 38)
            }
        }
    }
}

private fun shift(time: String, delta: Int): String {
    val total = (ScheduleData.minutesOf(time) + delta).coerceIn(0, 23 * 60 + 59)
    return "%02d:%02d".format(total / 60, total % 60)
}

/* ---------- 课程管理 ---------- */

@Composable
private fun CoursesScreen(
    data: ScheduleData?,
    notice: String,
    onPick: (LocalDate) -> Unit,
    onNew: () -> Unit,
    onBack: () -> Unit
) {
    val today = LocalDate.now()
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val days = remember(data, monday) {
        (0..6).map { index ->
            val date = monday.plusDays(index.toLong())
            WeekDay(date, data?.coursesOn(date).orEmpty())
        }
    }

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "课程管理", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (data == null) "还没有课程，先加一节" else "点一天查看、增删课程",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
            }
        }
        if (notice.isNotBlank()) {
            item {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("新增课程") },
                secondaryLabel = { Text("选星期、节次，再起名字") },
                onClick = onNew
            )
        }
        items(7) { index ->
            val day = days[index]
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text(
                        text = if (day.date == today) "今天 · ${weekdayCN(day.date)}" else weekdayCN(day.date),
                        color = if (day.date == today) MaterialTheme.colorScheme.primary else JieluColors.OnSurface
                    )
                },
                secondaryLabel = {
                    Text(
                        text = if (day.courses.isEmpty()) {
                            "${day.date.monthValue}/${day.date.dayOfMonth} · 无课"
                        } else {
                            "${day.date.monthValue}/${day.date.dayOfMonth} · ${day.courses.size} 节"
                        }
                    )
                },
                onClick = { onPick(day.date) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        item { BackChip("返回设置", onBack) }
    }
}

@Composable
private fun CourseDayScreen(
    data: ScheduleData?,
    date: LocalDate,
    notice: String,
    onNotice: (String) -> Unit,
    onNew: (LocalDate) -> Unit,
    onEditCourse: (String) -> Unit,
    onBack: () -> Unit
) {
    // 直接按当前 data 计算：删除课程后 data 一变，计数和列表同一帧更新，
    // 不经过 remember 缓存，避免偶发的「删了但数目不变」。
    val courses = data?.coursesOn(date).orEmpty()
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<Course?>(null) }
    var pendingReveal by remember { mutableStateOf<RevealState?>(null) }

    ScrollColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${date.monthValue}/${date.dayOfMonth} ${weekdayCN(date)}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (courses.isEmpty()) "没有课" else "${courses.size} 节课 · 左滑更改或删除",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
            }
        }
        if (notice.isNotBlank()) {
            item {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        // 像 Wraive 一样逐项用稳定的课程 id 作为 key：
        // 删除后对应那一项连同它的 SwipeToReveal 状态一起移除，后面的条目自动补位，
        // 不会因为按位置取 key 把滑开的旧状态错位到别的课程上。
        courses.forEach { course ->
            item(key = course.id) {
                SwipeActionRow(
                    onEdit = { onEditCourse(course.id) },
                    onRequestDelete = { reveal ->
                        pendingDelete = course
                        pendingReveal = reveal
                    },
                    modifier = Modifier.fillMaxWidth(),
                    listState = listState
                ) {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(course.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        secondaryLabel = {
                            Text(
                                text = "${course.start} · ${course.room}".trim().trimEnd('·', ' '),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        onClick = { onEditCourse(course.id) },
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            }
        }
        if (courses.isEmpty()) {
            item {
                Text(
                    text = "这天还没有课",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("在这天加一节课") },
                onClick = { onNew(date) }
            )
        }
        item { BackChip("返回课程列表", onBack) }
    }

    val target = pendingDelete
    ConfirmDeleteDialog(
        visible = target != null,
        title = "删除这门课？",
        message = target?.let { "「${it.name}」会从课表里移除，无法恢复。" } ?: "",
        onDismiss = {
            val reveal = pendingReveal
            pendingDelete = null
            pendingReveal = null
            scope.launch { reveal?.animateTo(RevealValue.Covered) }
        },
        onConfirm = {
            val item = pendingDelete
            val reveal = pendingReveal
            pendingDelete = null
            pendingReveal = null
            // 先把滑开的行收起再删数据，避免移除瞬间残留展开的偏移动画
            reveal?.let { state -> scope.launch { state.snapTo(RevealValue.Covered) } }
            if (item != null && ScheduleStore.deleteCourse(item.id)) {
                onNotice("已删除 ${item.name}")
            }
        }
    )
}

@Composable
private fun CourseNewScreen(
    data: ScheduleData?,
    presetDay: Int?,
    onSaved: (String, Int) -> Unit,
    onBack: () -> Unit,
    edit: Course? = null
) {
    val periods = data?.periods?.takeIf { it.isNotEmpty() } ?: LocalOverrides.DEFAULT_PERIODS
    val editing = edit != null
    // 从某一天进来时直接跳到选节次，少一步；编辑则直接落在详情页
    var step by remember { mutableStateOf(if (editing) 2 else if (presetDay == null) 0 else 1) }
    var day by remember { mutableStateOf(edit?.day ?: presetDay ?: 1) }
    var periodIndex by remember {
        mutableStateOf(
            edit?.let { course ->
                periods.indexOfFirst { it.start == course.start && it.end == course.end }
                    .takeIf { it >= 0 } ?: 0
            } ?: 0
        )
    }
    var name by remember { mutableStateOf(edit?.name ?: "") }
    var room by remember { mutableStateOf(edit?.room ?: "") }
    var teacher by remember { mutableStateOf(edit?.teacher ?: "") }
    var tone by remember { mutableStateOf(edit?.tone ?: "") }
    var parity by remember { mutableStateOf(edit?.parity ?: "all") }
    var error by remember { mutableStateOf("") }
    // 不再强制按作息时间：可以选某一节，也可以自定义上下课时间
    var usePeriod by remember {
        mutableStateOf(
            edit == null || periods.any { it.start == edit.start && it.end == edit.end }
        )
    }
    var customStart by remember { mutableStateOf(edit?.start ?: periods.firstOrNull()?.start ?: "08:00") }
    var customEnd by remember { mutableStateOf(edit?.end ?: periods.firstOrNull()?.end ?: "09:40") }
    var pickingTime by remember { mutableStateOf<String?>(null) }

    if (pickingTime != null) {
        BackHandler(enabled = true) { pickingTime = null }
        TimePickerScreen(
            title = if (pickingTime == "start") "选择上课时间" else "选择下课时间",
            initial = if (pickingTime == "start") customStart else customEnd,
            onConfirm = { value ->
                if (pickingTime == "start") customStart = value else customEnd = value
                usePeriod = false
                pickingTime = null
            },
            onBack = { pickingTime = null }
        )
        return
    }

    BackHandler(enabled = editing || step > 0) {
        if (editing) {
            // 编辑时返回直接回上一页；在改星期/节次的子步骤里则回到编辑详情
            if (step == 2) onBack() else step = 2
        } else if (step == 1 && presetDay != null) {
            onBack()
        } else {
            step -= 1
        }
    }

    when (step) {
        0 -> ScrollColumn(
            state = rememberTransformingLazyColumnState(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (editing) "编辑课程" else "新增课程",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (editing) "改星期" else "第 1 步 · 选星期",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted
                    )
                }
            }
            items(7) { index ->
                val weekday = if (index == 6) 0 else index + 1
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(weekdayLabel(weekday)) },
                    onClick = {
                        day = weekday
                        step = if (editing) 2 else 1
                    },
                    colors = if (editing && weekday == day) {
                        ChipDefaults.primaryChipColors()
                    } else {
                        ChipDefaults.secondaryChipColors()
                    }
                )
            }
            item {
                BackChip(if (editing) "返回编辑" else "取消") {
                    if (editing) step = 2 else onBack()
                }
            }
        }

        1 -> ScrollColumn(
            state = rememberTransformingLazyColumnState(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = weekdayLabel(day), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = when {
                            editing -> "改时间"
                            presetDay == null -> "第 2 步 · 选时间"
                            else -> "选时间"
                        },
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted
                    )
                }
            }
            items(periods.size) { index ->
                val period = periods[index]
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("第 ${index + 1} 节") },
                    secondaryLabel = { Text("${period.start} – ${period.end}") },
                    onClick = {
                        periodIndex = index
                        usePeriod = true
                        step = 2
                    },
                    colors = if (usePeriod && index == periodIndex) {
                        ChipDefaults.primaryChipColors()
                    } else {
                        ChipDefaults.secondaryChipColors()
                    }
                )
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("自定义时间") },
                    secondaryLabel = { Text("$customStart – $customEnd · 不按作息时间") },
                    onClick = {
                        usePeriod = false
                        step = 2
                    },
                    colors = if (!usePeriod) {
                        ChipDefaults.primaryChipColors()
                    } else {
                        ChipDefaults.secondaryChipColors()
                    }
                )
            }
            item {
                BackChip(if (editing) "返回编辑" else "返回") {
                    when {
                        editing -> step = 2
                        presetDay == null -> step = 0
                        else -> onBack()
                    }
                }
            }
        }

        else -> ScrollColumn(
            state = rememberTransformingLazyColumnState(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = weekdayLabel(day), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = error.ifBlank {
                            (if (usePeriod) {
                                "第 ${periodIndex + 1} 节"
                            } else {
                                "$customStart – $customEnd"
                            }) + " · " + if (editing) "修改这门课" else "起个名字"
                        },
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = if (error.isBlank()) JieluColors.Muted else MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (editing) {
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("星期 · ${weekdayLabel(day)}") },
                        secondaryLabel = { Text("点按修改星期") },
                        onClick = { step = 0 }
                    )
                }
                item {
                    val period = periods.getOrNull(periodIndex) ?: periods.first()
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(
                                if (usePeriod) "节次 · 第 ${periodIndex + 1} 节" else "时间 · 自定义"
                            )
                        },
                        secondaryLabel = {
                            Text(
                                (if (usePeriod) "${period.start} – ${period.end}" else "$customStart – $customEnd") +
                                    " · 点按修改"
                            )
                        },
                        onClick = { step = 1 }
                    )
                }
            }
            if (!usePeriod) {
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("上课 · $customStart") },
                        secondaryLabel = { Text("点按上下滑动选择") },
                        onClick = { pickingTime = "start" }
                    )
                }
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("下课 · $customEnd") },
                        secondaryLabel = { Text("点按上下滑动选择") },
                        onClick = { pickingTime = "end" }
                    )
                }
            }
            item {
                EditField(
                    value = name,
                    onChange = { name = it.take(20) },
                    placeholder = "课程名，如 数学",
                    height = 40.dp,
                    fontSize = 14.sp
                )
            }
            item {
                EditField(
                    value = room,
                    onChange = { room = it.take(16) },
                    placeholder = "地点（可不填）",
                    height = 36.dp,
                    fontSize = 12.sp
                )
            }
            item {
                EditField(
                    value = teacher,
                    onChange = { teacher = it.take(16) },
                    placeholder = "老师（可不填）",
                    height = 36.dp,
                    fontSize = 12.sp
                )
            }
            item { SectionLabel("颜色 · 不选就自动") }
            item {
                ToneRow(selected = tone, onSelect = { tone = it })
            }
            item { SectionLabel("单双周") }
            item {
                ParityRow(selected = parity, onSelect = { parity = it })
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (editing) "保存修改" else "保存课程") },
                    onClick = {
                        val period = periods.getOrNull(periodIndex) ?: periods.first()
                        val start = if (usePeriod) period.start else customStart
                        val end = if (usePeriod) period.end else customEnd
                        if (name.isBlank()) {
                            error = "先给课程起个名字"
                        } else if (start >= end) {
                            error = "下课时间要晚于上课时间"
                        } else if (edit != null) {
                            val updated = edit.copy(
                                day = day,
                                name = name.trim(),
                                start = start,
                                end = end,
                                room = room.trim(),
                                teacher = teacher.trim(),
                                tone = tone.ifBlank { edit.tone },
                                parity = parity,
                                periodStart = if (usePeriod) edit.periodStart else null,
                                periodEnd = if (usePeriod) edit.periodEnd else null
                            )
                            if (ScheduleStore.updateCourse(updated)) {
                                onSaved("已更新 ${name.trim()}", day)
                            } else {
                                error = "保存失败，课程可能已被删除"
                            }
                        } else if (
                            ScheduleStore.addCourse(
                                day = day,
                                name = name,
                                start = start,
                                end = end,
                                room = room,
                                teacher = teacher,
                                tone = tone,
                                parity = parity
                            )
                        ) {
                            onSaved("已添加 ${name.trim()}", day)
                        } else {
                            error = "保存失败，检查一下时间"
                        }
                    },
                    colors = ChipDefaults.primaryChipColors(
                        backgroundColor = if (name.isBlank()) {
                            JieluColors.SurfaceHigh
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (name.isBlank()) JieluColors.Muted else MaterialTheme.colorScheme.onPrimary,
                        secondaryContentColor = JieluColors.Muted
                    )
                )
            }
            item {
                if (editing) {
                    BackChip("返回", onBack)
                } else {
                    BackChip("返回", { step = 1 })
                }
            }
        }
    }
}


/* ---------- 课程表单里的小控件 ---------- */

private val TONE_KEYS = listOf("clay", "sage", "sky", "iris", "amber", "rose")

@Composable
private fun EditField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    height: androidx.compose.ui.unit.Dp,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(JieluColors.SurfaceHigh)
            .padding(horizontal = 10.dp, vertical = if (height > 38.dp) 10.dp else 9.dp),
        textStyle = TextStyle(color = JieluColors.OnSurface, fontSize = fontSize),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        singleLine = true,
        decorationBox = { inner ->
            if (value.isBlank()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    maxLines = 1
                )
            }
            inner()
        }
    )
}

/** 六个色块横排，选中的那块实心并打勾，其余压暗。 */
@Composable
private fun ToneRow(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TONE_KEYS.forEach { key ->
            val active = key == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(JieluColors.course(key).copy(alpha = if (active) 1f else 0.40f))
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center
            ) {
                if (active) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Background,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** 每周 / 单周 / 双周，三段等宽，不做成 Chip —— 三个 Chip 一行在 176dp 里放不下。 */
@Composable
private fun ParityRow(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        listOf("all" to "每周", "odd" to "单周", "even" to "双周").forEach { (key, label) ->
            val active = key == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) MaterialTheme.colorScheme.primary else JieluColors.SurfaceHigh)
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (active) MaterialTheme.colorScheme.onPrimary else JieluColors.Muted,
                    maxLines = 1
                )
            }
        }
    }
}

/* ---------- 导入 ---------- */

@Composable
private fun ImportScreen(onBack: () -> Unit, onImported: (String) -> Unit) {
    var draft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "粘贴课表", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "从手机复制 JSON 后贴进来",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
            }
        }
        if (error.isNotBlank()) {
            item {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(JieluColors.SurfaceHigh)
                    .padding(10.dp),
                textStyle = TextStyle(color = JieluColors.OnSurface, fontSize = 11.sp),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    if (draft.isBlank()) {
                        Text(
                            text = "在这里粘贴 {\"courses\":[…]}",
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = JieluColors.Muted
                        )
                    }
                    inner()
                }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (busy) "正在解析…" else "导入") },
                onClick = {
                    if (busy) return@Chip
                    if (draft.isBlank()) {
                        error = "先粘贴课表 JSON"
                        return@Chip
                    }
                    error = ""
                    busy = true
                    // 几十 KB 的 JSON 在表上解析要百来毫秒，放到后台，别把界面钉住
                    scope.launch {
                        val count = ScheduleStore.importAsync(draft, "text")
                        busy = false
                        if (count > 0) {
                            onImported("已导入 $count 门课")
                        } else {
                            error = "格式不对，需要含 courses 的 JSON"
                        }
                    }
                }
            )
        }
        item { BackChip("取消", onBack) }
    }
}

/* ---------- 从文件导入 ---------- */

/** 一份课表也就几十 KB。超过 4 MB 的多半选错了文件，直接拒绝，别把表上那点内存吃掉。 */
private const val MAX_IMPORT_BYTES = 4L * 1024 * 1024

/**
 * 从文件导入课表。
 *
 * 部分手表会把剪贴板截断，一份几十 KB 的 JSON 贴进来常常缺一大截；走文件就没有这个限制。
 *
 * 手表上的系统文件选择器经常只认媒体文件，JSON 点不了（甚至直接被过滤掉），所以这里给三条路：
 *  1. 应用内文件浏览：授权「所有文件访问」后直接浏览手表存储（Download / Documents / 网盘下载目录等），
 *     和 Wraive 的 WearFilePicker 同一个思路；
 *  2. 系统文件选择器：MIME 同时给 json / 纯文本 / 二进制和 * / *，外加 GET_CONTENT 兼容入口；
 *  3. 应用自己的文件夹（外部专属目录 + 内部目录），不需要任何权限，文件管理器或 adb 放进来就能列出来。
 *
 * 读文件认内容（JSON）不认扩展名。
 */
@Composable
private fun FileImportScreen(onBack: () -> Unit, onImported: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var storageGranted by remember { mutableStateOf(hasStorageAccess(context)) }
    // null = 导入主页；非 null = 正在浏览手表存储里的这个目录
    var browserDir by remember { mutableStateOf<File?>(null) }
    val rootDir = remember {
        runCatching { Environment.getExternalStorageDirectory() }.getOrNull() ?: File("/storage/emulated/0")
    }
    // SAF 目录授权浏览器（不需要存储权限，但需要用户先选一次 Download / 任意目录完成授权）
    var treeUri by remember { mutableStateOf(savedImportTree(context)) }
    var safBrowsing by remember { mutableStateOf(false) }
    // 空 = 树根；非空 = 深入子目录的 (documentId, 显示名) 栈
    var safPath by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    // 读文件、解析都在后台；界面只转一个圈
    val runImport: (suspend () -> String?) -> Unit = { read ->
        busy = true
        error = ""
        scope.launch {
            val raw = withContext(Dispatchers.IO) { read() }
            if (raw == null) {
                busy = false
                error = "这个文件读不出来"
            } else {
                val count = ScheduleStore.importAsync(raw, "file")
                busy = false
                if (count > 0) {
                    onImported("已导入 $count 门课")
                } else {
                    error = "文件里没有 courses，不是课表"
                }
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runImport { readUriText(context, uri) }
    }
    // 少数 Wear ROM 只认 GET_CONTENT、不认 OPEN_DOCUMENT，作为兜底
    val compatPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runImport { readUriText(context, uri) }
    }
    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            treeUri = uri
            saveImportTree(context, uri)
            safPath = emptyList()
            safBrowsing = true
            error = ""
        }
    }
    val launchTreePicker: () -> Unit = {
        // 有些系统能带初始目录定位到 Download，没有也不影响用户自己点 Download
        val initial = runCatching {
            DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "primary:Download"
            )
        }.getOrNull()
        if (runCatching { treePicker.launch(initial) }.isFailure) {
            error = "这台手表没有目录授权页，试试应用文件夹或把文件放进去"
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        storageGranted = granted
        if (granted) {
            browserDir = rootDir
        } else {
            error = "没有拿到存储权限，可以先授权 Download 目录再挑文件"
        }
    }
    val storageSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        storageGranted = hasStorageAccess(context)
        if (storageGranted) {
            browserDir = rootDir
        } else {
            error = "还没有拿到「所有文件访问」，可以先授权 Download 目录再挑文件"
        }
    }
    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // 不同 ROM 的「所有文件访问」授权页 action 不一样，两个都试一下
            val appPage = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            val allPage = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            val opened = runCatching { storageSettings.launch(appPage) }.isSuccess ||
                runCatching { storageSettings.launch(allPage) }.isSuccess
            if (!opened) {
                // 没有授权页：改为走目录授权（同样要先授权目录才能看）
                error = "这台手表没有「所有文件访问」页，请先授权 Download 目录"
                launchTreePicker()
            }
        } else {
            permission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    // 应用专属文件夹不需要权限，随时列出来
    val files by produceState<List<File>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { localImportCandidates(context) }
    }

    val currentDir = browserDir
    // 浏览外部存储：列当前目录（目录优先，其次按名字排；目录里东西太多只取前 150 个）
    val listing by produceState<Pair<List<File>, String?>>(
        initialValue = emptyList<File>() to null,
        currentDir
    ) {
        val dir = currentDir ?: return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val children = dir.listFiles()
                    ?: error("读不了这个目录，需要文件访问权限或目录授权")
                children.asSequence()
                    .filter { !it.name.startsWith(".") }
                    .filter { it.isDirectory || (it.isFile && it.length() in 1..MAX_IMPORT_BYTES) }
                    .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                    .take(150)
                    .toList()
            }.fold(
                onSuccess = { it to null },
                onFailure = { emptyList<File>() to (it.message?.takeIf { msg -> msg.isNotBlank() } ?: "读不了这个目录，先授权文件访问") }
            )
        }
    }
    val goUp: () -> Unit = {
        val dir = browserDir
        browserDir = if (dir != null && dir != rootDir && dir.parentFile != null) {
            dir.parentFile
        } else {
            null
        }
    }
    BackHandler(enabled = browserDir != null) { goUp() }
    val safTree = treeUri
    val safParentId = safPath.lastOrNull()?.first
        ?: safTree?.let { DocumentsContract.getTreeDocumentId(it) }
    val safListing by produceState<Pair<List<SafEntry>, String?>>(
        initialValue = emptyList<SafEntry>() to null,
        safBrowsing, safTree, safParentId
    ) {
        val tree = safTree ?: return@produceState
        val parent = safParentId ?: return@produceState
        if (!safBrowsing) return@produceState
        value = withContext(Dispatchers.IO) {
            listSafDir(context, tree, parent).fold(
                onSuccess = { it to null },
                onFailure = { emptyList<SafEntry>() to "目录读不了，重新选一次 Download 目录" }
            )
        }
    }
    val safGoUp: () -> Unit = {
        if (safPath.isNotEmpty()) {
            safPath = safPath.dropLast(1)
        } else {
            safBrowsing = false
        }
        error = ""
    }
    BackHandler(enabled = browserDir == null && safBrowsing) { safGoUp() }

    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        if (safBrowsing) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = safPath.lastOrNull()?.second ?: "Download",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "已授权目录 · 点 JSON 直接导入",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (error.isNotBlank()) {
                item {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (busy) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) { LoadingRing() }
                }
            }
            if (safPath.isNotEmpty()) {
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("上一级") },
                        onClick = safGoUp,
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            }
            val (entries, safError) = safListing
            if (safError != null) {
                item {
                    Text(
                        text = safError,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("重新选择目录") },
                        secondaryLabel = { Text("重新授权 Download 或任意目录") },
                        onClick = launchTreePicker,
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            } else if (entries.isEmpty()) {
                item {
                    Text(
                        text = "这个目录里没有可选的课表文件",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                entries.forEach { entry ->
                    item(key = entry.id) {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    text = entry.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            secondaryLabel = {
                                Text(if (entry.isDir) "文件夹" else fileSizeLabel(entry.size))
                            },
                            enabled = !busy,
                            onClick = {
                                if (entry.isDir) {
                                    safPath = safPath + (entry.id to entry.name)
                                    error = ""
                                } else {
                                    val tree = safTree
                                    if (tree != null) {
                                        runImport { readSafText(context, tree, entry.id) }
                                    }
                                }
                            },
                            colors = if (entry.isDir) {
                                ChipDefaults.secondaryChipColors()
                            } else {
                                ChipDefaults.primaryChipColors()
                            }
                        )
                    }
                }
            }
            item { BackChip("返回", safGoUp) }
        } else if (browserDir == null) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "从文件导入", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "不经过剪贴板，整份一次读完",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (error.isNotBlank()) {
                item {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (busy) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) { LoadingRing() }
                }
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("授权并浏览 Download 目录") },
                    secondaryLabel = {
                        Text(
                            if (treeUri != null) {
                                "已授权 · 直接列目录挑 JSON"
                            } else {
                                "先授权 Download 目录，之后直接点里面的 JSON"
                            }
                        )
                    },
                    enabled = !busy,
                    onClick = {
                        if (treeUri != null) {
                            safPath = emptyList()
                            safBrowsing = true
                            error = ""
                        } else {
                            launchTreePicker()
                        }
                    },
                    colors = ChipDefaults.primaryChipColors()
                )
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (busy) "正在导入…" else "打开文件选择器") },
                    secondaryLabel = { Text("网盘或下载目录里的 JSON") },
                    enabled = !busy,
                    onClick = {
                        // 带上 json / 纯文本 / 二进制，再兜底 */*：只给 */* 时有些 ROM 的 picker 会把 json 过滤掉
                        val types = arrayOf(
                            "application/json",
                            "text/plain",
                            "application/octet-stream",
                            "*/*"
                        )
                        val started = runCatching { picker.launch(types) }.isSuccess
                        if (!started) {
                            val fallback = runCatching { compatPicker.launch("*/*") }.isSuccess
                            if (!fallback) error = "这台手表没有文件选择器，用下面的浏览或应用文件夹"
                        }
                    }
                )
            }
            item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (storageGranted) "浏览手表里的文件" else "授权并浏览手表文件") },
                    secondaryLabel = {
                        Text(
                            if (storageGranted) {
                                "直接进 Download、Documents 等目录挑"
                            } else {
                                "授权后可用应用内目录浏览，选不了 JSON 时也能用"
                            }
                        )
                    },
                    enabled = !busy,
                    onClick = {
                        if (storageGranted) {
                            browserDir = rootDir
                        } else {
                            requestStorageAccess()
                        }
                    }
                )
            }
            if (!storageGranted) {
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("只授权文件访问") },
                        secondaryLabel = { Text("授权后上方按钮就能浏览存储") },
                        enabled = !busy,
                        onClick = requestStorageAccess,
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            }

            item {
                Text(
                    text = "应用文件夹里的文件",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
            val list = files
            if (list == null) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) { LoadingRing(diameter = 16.dp, stroke = 2.dp) }
                }
            } else if (list.isEmpty()) {
                item {
                    Text(
                        text = "应用文件夹里还没有文件，可以放 JSON 到这里或改用上面的 Download / 目录授权",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                list.forEach { file ->
                    item {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    text = file.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            secondaryLabel = { Text(fileSizeLabel(file.length())) },
                            enabled = !busy,
                            onClick = { runImport { readFileText(file) } },
                            colors = ChipDefaults.secondaryChipColors()
                        )
                    }
                }
            }

            item { BackChip("取消", onBack) }
        } else {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = currentDir?.name?.ifBlank { "/" } ?: "/",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentDir?.absolutePath ?: "",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (error.isNotBlank()) {
                item {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (busy) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) { LoadingRing() }
                }
            }
            if (currentDir != null && currentDir != rootDir) {
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("上一级") },
                        onClick = goUp,
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            }
            val (children, listingError) = listing
            if (listingError != null) {
                item {
                    Text(
                        text = listingError,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("授权文件访问") },
                        secondaryLabel = { Text("允许浏览手表存储里的目录") },
                        onClick = requestStorageAccess,
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("选择 Download 目录（免存储权限）") },
                        secondaryLabel = { Text("用系统目录授权直接读里面的 JSON") },
                        onClick = launchTreePicker,
                        colors = ChipDefaults.secondaryChipColors()
                    )
                }
            } else if (children.isEmpty()) {
                item {
                    Text(
                        text = "这个目录里没有可导入的文件",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                children.forEach { child ->
                    item(key = child.absolutePath) {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    text = child.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            secondaryLabel = {
                                Text(if (child.isDirectory) "文件夹" else fileSizeLabel(child.length()))
                            },
                            enabled = !busy,
                            onClick = {
                                if (child.isDirectory) {
                                    browserDir = child
                                } else {
                                    runImport { readFileText(child) }
                                }
                            },
                            colors = if (child.isDirectory) {
                                ChipDefaults.secondaryChipColors()
                            } else {
                                ChipDefaults.primaryChipColors()
                            }
                        )
                    }
                }
            }
            item { BackChip("返回", goUp) }
        }
    }
}

/** SAF 目录授权（选一次 Download 目录，之后免存储权限也能直接读里面的 JSON）。 */
private const val IMPORT_TREE_PREF = "local.importTree"
private const val IMPORT_PREFS = "jielu.wear"

private fun savedImportTree(context: Context): Uri? {
    val raw = context.getSharedPreferences(IMPORT_PREFS, Context.MODE_PRIVATE)
        .getString(IMPORT_TREE_PREF, null) ?: return null
    val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
    val granted = runCatching {
        context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
    }.getOrDefault(false)
    return if (granted) uri else null
}

private fun saveImportTree(context: Context, uri: Uri) {
    context.getSharedPreferences(IMPORT_PREFS, Context.MODE_PRIVATE).edit()
        .putString(IMPORT_TREE_PREF, uri.toString())
        .apply()
}

private data class SafEntry(val id: String, val name: String, val isDir: Boolean, val size: Long)

/** 列出 SAF 目录授权树里的子项：认所有文件（不按 MIME 过滤），JSON 也能直接点。 */
private fun listSafDir(context: Context, tree: Uri, parentId: String): Result<List<SafEntry>> =
    runCatching {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )
        val out = mutableListOf<SafEntry>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                if (name.startsWith(".")) continue
                val mime = cursor.getString(2) ?: ""
                val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                if (isDir || size in 1..MAX_IMPORT_BYTES) {
                    out += SafEntry(id, name, isDir, size)
                }
            }
        }
        out.sortedWith(compareBy<SafEntry> { !it.isDir }.thenBy { it.name.lowercase() }).take(150)
    }

private fun readSafText(context: Context, tree: Uri, docId: String): String? = runCatching {
    val uri = DocumentsContract.buildDocumentUriUsingTree(tree, docId)
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_IMPORT_BYTES) return@runCatching null
            out.write(buffer, 0, read)
        }
        out.toString("UTF-8")
    }
}.getOrNull()

/** 是否已经能浏览公共存储（Android 11+ 看「所有文件访问」，更早的系统看读存储权限）。 */
private fun hasStorageAccess(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        // 个别 ROM / 测试环境拿不到 StorageVolume 列表时会抛异常，按未授权处理
        runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
    } else {
        context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

/** 读 SAF 给的 uri；超过上限就放弃。 */
private fun readUriText(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_IMPORT_BYTES) return@runCatching null
            out.write(buffer, 0, read)
        }
        out.toString("UTF-8")
    }
}.getOrNull()

/** 读自己文件夹里的文件；同样按上限卡住。 */
internal fun readFileText(file: File): String? = runCatching {
    if (!file.isFile || file.length() > MAX_IMPORT_BYTES) return null
    file.readText(Charsets.UTF_8)
}.getOrNull()

/**
 * 能直接读到的文件：外部专属目录 + 内部目录。
 * 这两处都不需要任何权限，文件管理器或 adb 放进来即可；公共 Download 目录在
 * Wear OS 4 上要 SAF 才能碰，所以不列。
 */
private fun localImportCandidates(context: Context): List<File> =
    importCandidates(listOfNotNull(context.getExternalFilesDir(null), context.filesDir))

/** 纯逻辑：扫目录、挑出能当课表读的文件，按修改时间倒序，最多 20 个。 */
internal fun importCandidates(dirs: List<File>): List<File> = dirs.asSequence()
    .flatMap { dir -> dir.listFiles()?.asSequence() ?: emptySequence() }
    .filter { it.isFile && it.length() in 1..MAX_IMPORT_BYTES }
    .sortedByDescending { it.lastModified() }
    .take(20)
    .toList()

internal fun fileSizeLabel(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

/* ---------- 小工具 ---------- */

@Composable
internal fun BackChip(text: String, onBack: () -> Unit) {
    Chip(
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text, maxLines = 1) },
        onClick = onBack,
        colors = ChipDefaults.secondaryChipColors()
    )
}

private fun monthDay(date: LocalDate): String = "${date.monthValue}/${date.dayOfMonth}"

/** 目标日期所在周相对本周的偏移，给日期选择页定位。 */
private fun weekOffsetOf(date: LocalDate): Int {
    val today = LocalDate.now()
    val thisMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val targetMonday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return (java.time.temporal.ChronoUnit.DAYS.between(thisMonday, targetMonday) / 7).toInt()
}

private fun weekdayIndex(date: LocalDate): Int {
    val value = date.dayOfWeek.value
    return if (value == 7) 0 else value
}

private fun weekDateOf(day: Int): LocalDate {
    val today = LocalDate.now()
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    return monday.plusDays(((day + 6) % 7).toLong())
}

private fun weekdayLabel(day: Int): String = when (day) {
    0 -> "周日"
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    else -> "周六"
}

private fun formatTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "未同步"
    val date = java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
    return "%02d:%02d".format(date.hour, date.minute)
}

private fun openProfile(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://github.com/shyoka")
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}


/* ---------- 检查更新 / 更新日志 ---------- */

private sealed interface UpdateUi {
    data object Loading : UpdateUi
    data object Latest : UpdateUi
    data object Failed : UpdateUi
    data class Newer(val info: UpdateInfo) : UpdateUi
}

@Composable
private fun UpdateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<UpdateUi>(UpdateUi.Loading) }
    LaunchedEffect(attempt) {
        state = UpdateUi.Loading
        val latest = UpdateChecker.fetchLatest()
        state = when {
            latest == null -> UpdateUi.Failed
            UpdateChecker.isNewer(latest.version, BuildConfig.VERSION_NAME) -> UpdateUi.Newer(latest)
            else -> UpdateUi.Latest
        }
    }
    val updateBody = (state as? UpdateUi.Newer)?.info?.body.orEmpty()
    val updateLines = remember(updateBody) { cleanReleaseBody(updateBody) }
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "检查更新", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "当前 v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        when (val now = state) {
            UpdateUi.Loading -> item {
                Text(
                    text = "正在检查 GitHub 上的最新版本…",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            UpdateUi.Latest -> item {
                Text(
                    text = "已是最新版本",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            UpdateUi.Failed -> item {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("重新检查") },
                    secondaryLabel = { Text("检查失败或超时，点此重试") },
                    onClick = { attempt++ }
                )
            }
            is UpdateUi.Newer -> {
                item {
                    Text(
                        text = "发现新版本 v${now.info.version}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(updateLines.size) { index ->
                    Text(
                        text = updateLines[index],
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = JieluColors.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Chip(
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("前往 GitHub 下载") },
                        secondaryLabel = { Text("在浏览器打开 Release 页面") },
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(now.info.url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        colors = ChipDefaults.primaryChipColors()
                    )
                }
            }
        }
        item { BackChip("返回设置", onBack) }
    }
}

@Composable
private fun ChangelogScreen(onOpen: (Int) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val sections = remember {
        runCatching {
            parseChangelog(context.assets.open("changelog.md").bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList())
    }
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "历代更新", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "先选版本，再看这一版改了什么",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (sections.isEmpty()) {
            item {
                Text(
                    text = "读取更新日志失败",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        items(sections.size) { index ->
            val section = sections[index]
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("${section.version} · ${section.platform}", maxLines = 1) },
                secondaryLabel = {
                    Text(
                        text = listOf(section.date, "${section.compiler} 编译")
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        maxLines = 1
                    )
                },
                onClick = { onOpen(index) }
            )
        }
        item { BackChip("返回设置", onBack) }
    }
}

@Composable
private fun ChangelogDetailScreen(index: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val sections = remember {
        runCatching {
            parseChangelog(context.assets.open("changelog.md").bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList())
    }
    val section = sections.getOrNull(index)
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = section?.version ?: "更新内容",
                    style = MaterialTheme.typography.titleSmall
                )
                if (section != null) {
                    Text(
                        text = "${section.platform} · ${section.compiler} 编译",
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    if (section.date.isNotBlank()) {
                        Text(
                            text = section.date,
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = JieluColors.Muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        if (section == null) {
            item {
                Text(
                    text = "读取更新日志失败",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            section.groups.forEach { group ->
                if (group.label.isNotBlank()) {
                    item {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.bodyExtraSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                group.items.forEach { line ->
                    item {
                        Text(
                            text = "· $line",
                            style = MaterialTheme.typography.bodyExtraSmall,
                            color = JieluColors.Muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        item { BackChip("返回版本列表", onBack) }
    }
}
