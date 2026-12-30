package com.jielu.timetable.wear.ui

import kotlinx.coroutines.delay

import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.layout.size

import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.foundation.layout.Row

import androidx.compose.foundation.lazy.rememberLazyListState

import kotlinx.coroutines.launch

import androidx.wear.compose.material3.RevealValue

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.runtime.mutableStateListOf

import androidx.compose.foundation.layout.width

import androidx.compose.animation.core.LinearEasing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.jielu.timetable.wear.data.CrashCenter
import com.jielu.timetable.wear.data.SettingsStore

private val LabEase = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * 动画实验室：只播动画，不动课表。
 *
 * 进度环、加载环、覆盖层转场、滚动条阻尼都能在这儿重播，
 * 不用等到真的上课、真的慢网才看见效果。
 */
@Composable
fun DebugLabScreen(onPush: (SettingsRoute) -> Unit, onBack: () -> Unit) {
    val settings by SettingsStore.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var crashing by remember { mutableStateOf(false) }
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
                Text(text = "调试中心", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "动画测试 · 交互测试 · 实验选项",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
            }
        }

        item { SectionLabel("动画测试") }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("加载动画") },
                secondaryLabel = { Text("圆点绕透明圆轨道 · 尾迹等粗缓慢伸缩") },
                onClick = { onPush(SettingsRoute.DebugLoading) }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("进度条 0→100%") },
                secondaryLabel = { Text("10 秒内从 0 走到 100") },
                onClick = { onPush(SettingsRoute.DebugProgress) }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("覆盖层转场") },
                secondaryLabel = { Text("进一层，再右滑回来") },
                onClick = { onPush(SettingsRoute.DebugOverlay) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("滚动条") },
                secondaryLabel = { Text("一整页假条目，随便滑") },
                onClick = { onPush(SettingsRoute.DebugScroll) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }

        item { SectionLabel("交互测试") }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("时间滚动条测试") },
                secondaryLabel = { Text("小时 / 分钟滚轮 · 惯性滑动") },
                onClick = { onPush(SettingsRoute.DebugWheel) }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("左滑删除测试") },
                secondaryLabel = { Text("左滑示例行，点删除移除") },
                onClick = { onPush(SettingsRoute.DebugSwipe) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("二级确认测试") },
                secondaryLabel = { Text("弹出 Wraive 风格确认框") },
                onClick = { onPush(SettingsRoute.DebugConfirm) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }

        item { SectionLabel("实验与引导") }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = settings.warmupAll,
                onCheckedChange = { SettingsStore.setWarmupAll(it) },
                label = { Text("启动时预热所有页面") },
                secondaryLabel = {
                    Text(
                        if (settings.warmupAll) {
                            "进入软件时一次性渲染四个主页面"
                        } else {
                            "关闭 · 只预渲染相邻页"
                        }
                    )
                }
            )
        }
        item {
            Text(
                text = "试试在系统还没完成编译时，能不能靠提前渲染所有页面减少首次翻页的卡顿；对启动速度可能有影响。",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("重看新手引导") },
                secondaryLabel = { Text("立刻再走一遍：鱼眼 → 进度条样式") },
                onClick = { SettingsStore.resetHint() },
                colors = ChipDefaults.secondaryChipColors()
            )
        }

        item { SectionLabel("异常测试") }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (crashing) "正在模拟卡死…" else "崩溃测试") },
                secondaryLabel = { Text("模拟错误卡死并跳转错误报告") },
                onClick = {
                    if (!crashing) {
                        crashing = true
                        CrashCenter.log("调试中心：点击崩溃测试")
                        scope.launch {
                            delay(800)
                            CrashCenter.simulateCrash(context)
                        }
                    }
                },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
        item { BackChip("返回设置", onBack) }
    }
}

/** 一层空的覆盖页，专门用来感受进入 / 返回 / 拖动中的预测性返回。 */
@Composable
fun DebugOverlayScreen(onBack: () -> Unit) {
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "覆盖层", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "这一页从右边滑进来",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
            }
        }
        item {
            Text(
                text = "从屏幕左缘往右拖，页面会跟着手指走；\n松手过半就返回，没过半就弹回去。",
                style = MaterialTheme.typography.bodySmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { BackChip("返回上一级", onBack) }
    }
}

/** 一页假条目：上下滑动，看 Wear M3 默认的 ScrollIndicator。 */
@Composable
fun DebugScrollScreen(onBack: () -> Unit) {
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "滚动条", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Wear M3 默认 ScrollIndicator",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        items(18) { index ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(JieluColors.SurfaceHigh),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "第 ${index + 1} 行",
                    style = MaterialTheme.typography.bodySmall,
                    color = JieluColors.OnSurface,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }
        item { BackChip("返回上一级", onBack) }
    }
}

/** 一直显示加载动画的二级页：圆点绕透明圆轨道旋转，带渐隐拖尾。 */
@Composable
fun DebugLoadingScreen(onBack: () -> Unit) {
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "加载动画", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "圆点绕透明圆轨道旋转 · 尾迹等粗缓慢伸缩",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                contentAlignment = Alignment.Center
            ) {
                LoadingRing(diameter = 64.dp, stroke = 4.5.dp)
            }
        }
        item {
            Text(
                text = "一个实心圆点绕着透明的圆轨道旋转，身后拖着与圆点等粗同色的尾巴，长度缓慢变长再慢慢恢复；这一页会一直显示，返回调试中心即可离开。",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { BackChip("返回调试中心", onBack) }
    }
}


/** 进度条测试：10 秒内从 0 走到 100%。 */
@Composable
fun DebugProgressScreen(onBack: () -> Unit) {
    val settings by SettingsStore.settings.collectAsState()
    var replay by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(replay) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 10_000, easing = LinearEasing))
    }
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "进度条测试", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "10 秒内从 0 到 100%",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                contentAlignment = Alignment.Center
            ) {
                ProgressRing(
                    progress = { progress.value },
                    color = MaterialTheme.colorScheme.primary,
                    style = settings.ringStyle,
                    modifier = Modifier.size(104.dp)
                )
                Text(
                    text = "${(progress.value * 100).toInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("重新播放") },
                secondaryLabel = { Text("再从 0 走到 100%") },
                onClick = { replay += 1 }
            )
        }
        item { BackChip("返回调试中心", onBack) }
    }
}

/** 时间滚动条测试：小时 / 分钟双列滚轮，感受惯性与吸附。 */
@Composable
fun DebugWheelScreen(onBack: () -> Unit) {
    var hour by remember { mutableIntStateOf(8) }
    var minute by remember { mutableIntStateOf(0) }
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
                Text(text = "时间滚动条测试", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "上下猛滑，看惯性与吸附",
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
        item { BackChip("返回调试中心", onBack) }
    }
}

/** 左滑删除测试：示例行左滑露出删除，点删除直接移除。 */
@Composable
fun DebugSwipeScreen(onBack: () -> Unit) {
    val items = remember { mutableStateListOf("示例课程一", "示例课程二", "示例课程三") }
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    var hint by remember { mutableStateOf("向左滑一行，点删除即可移除") }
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
                Text(text = "左滑删除测试", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        items(items.size) { index ->
            val title = items[index]
            SwipeActionRow(
                onEdit = { hint = "点了「$title」的更改" },
                onRequestDelete = { reveal ->
                    scope.launch {
                        reveal.snapTo(RevealValue.Covered)
                        if (items.remove(title)) hint = "已删除「$title」"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                listState = listState
            ) {
                Chip(
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = { Text("左滑更改或删除") },
                    onClick = { hint = "点了「$title」" },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }
        if (items.isEmpty()) {
            item {
                Text(
                    text = "示例条目已全部删除",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item { BackChip("返回调试中心", onBack) }
    }
}

/** 二级确认测试：弹出 Wraive 风格确认框并显示结果。 */
@Composable
fun DebugConfirmScreen(onBack: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("点下面的按钮弹出确认框") }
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
                Text(text = "二级确认测试", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = result,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("弹出确认框") },
                secondaryLabel = { Text("确认 / 取消都能点") },
                onClick = { show = true },
                colors = ChipDefaults.primaryChipColors()
            )
        }
        item { BackChip("返回调试中心", onBack) }
    }
    ConfirmActionDialog(
        visible = show,
        title = "确认执行测试操作？",
        message = "这是二级确认测试，不会改动任何课表数据。",
        confirmLabel = "确认执行",
        onDismiss = {
            show = false
            result = "已取消"
        },
        onConfirm = {
            show = false
            result = "已确认执行"
        }
    )
}
