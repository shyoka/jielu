package com.jielu.timetable.wear.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.jielu.timetable.wear.BuildConfig
import com.jielu.timetable.wear.data.ReleaseNote
import com.jielu.timetable.wear.data.ReleaseNotes
import com.jielu.timetable.wear.data.SettingsStore

/**
 * 初次启动 / 更新后的三步引导，放在二级页栈里：
 * 欢迎 → 列表鱼眼 → 进度条样式，走完最后一步才标记本版本已看过、进入主界面。
 *
 * 步骤状态直接写进 [SettingsStore]，每一步改完就是最终设置；
 * 调试中心重置提示版本后会再走一遍。
 */
@Composable
fun WearOnboarding(onFinish: () -> Unit) {
    val settings by SettingsStore.settings.collectAsState()
    // 0 表示首次启动；非 0 且不是当前版本表示版本更新
    val previous = settings.hintVersion
    val isUpdate = previous != 0 && previous != BuildConfig.VERSION_CODE
    val notes = if (isUpdate) ReleaseNotes.since(previous) else emptyList()
    // 只有版本更新时，引导走完或跳过后再看一页更新内容；首次启动没有这一页
    val whatsNew = isUpdate && notes.isNotEmpty()
    val whatsNewStep = 3
    val stack = remember { mutableStateListOf(0) }
    val progress = remember { Animatable(0f) }
    val finish: () -> Unit = { if (whatsNew) stack.add(whatsNewStep) else onFinish() }
    // 只有版本更新才显示「跳过引导」；首次启动没有跳过
    val skip: (() -> Unit)? = if (isUpdate) {
        ({ if (whatsNew) stack.add(whatsNewStep) else onFinish() } as () -> Unit)
    } else null

    StackLayer(
        stack = stack,
        progress = progress,
        canPop = stack.size > 1 && stack.last() != whatsNewStep,
        onPop = {
            if (stack.size > 1 && stack.last() != whatsNewStep) stack.removeAt(stack.lastIndex)
        },
        onClear = {}
    ) { step, back, _ ->
        when (step) {
            0 -> WelcomeStep(
                onNext = { stack.add(1) },
                onSkip = skip,
                updating = isUpdate
            )
            1 -> FisheyeStep(
                checked = settings.fisheye,
                onCheckedChange = { SettingsStore.setFisheye(it) },
                onNext = { stack.add(2) },
                onBack = back,
                onSkip = skip
            )
            2 -> RingStyleStep(
                style = settings.ringStyle,
                onPick = { SettingsStore.setRingStyle(it) },
                onFinish = finish,
                onBack = back,
                onSkip = skip,
                finishLabel = if (whatsNew) "完成，查看更新内容" else "完成，进入主界面"
            )
            else -> WhatsNewStep(
                notes = notes,
                onDone = onFinish
            )
        }
    }
}

@Composable
private fun WhatsNewStep(
    notes: List<ReleaseNote>,
    onDone: () -> Unit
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
                Text(text = "这一版更新了什么", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · 相对上一版本的更新",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        notes.forEach { note ->
            if (notes.size > 1) {
                item {
                    Text(
                        text = note.versionName,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            note.items.forEach { line ->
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
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("进入节律") },
                secondaryLabel = { Text("以上都能在设置里调整") },
                onClick = onDone,
                colors = ChipDefaults.primaryChipColors()
            )
        }
    }
}

@Composable
private fun WelcomeStep(
    onNext: () -> Unit,
    onSkip: (() -> Unit)? = null,
    updating: Boolean = false
) {
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (updating) "欢迎回来" else "欢迎使用节律",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (updating) "版本已更新" else "第一次运行会有些卡顿",
                    style = MaterialTheme.typography.bodySmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Text(
                text = "系统正在后台做编译优化，放上充电座闲置一会儿，之后就会顺畅很多。",
                style = MaterialTheme.typography.bodySmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text(
                text = "接下来只选两件事：列表鱼眼、进度条样式。选完就进主界面，之后也能在设置里改。",
                style = MaterialTheme.typography.bodySmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("开始设置") },
                secondaryLabel = { Text("共两步 · 随时可改") },
                onClick = onNext,
                colors = ChipDefaults.primaryChipColors()
            )
        }
        if (onSkip != null) {
            item { BackChip("跳过引导", onSkip) }
        }
    }
}

@Composable
private fun FisheyeStep(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: (() -> Unit)? = null
) {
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
                Text(text = "列表鱼眼", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "上下滑动时，中间的条目放大、上下渐渐缩小",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = checked,
                onCheckedChange = onCheckedChange,
                label = { Text("开启鱼眼") },
                secondaryLabel = {
                    Text(if (checked) "中间放大，越靠边越小" else "关闭后所有条目一样大")
                }
            )
        }
        item {
            Text(
                text = "方屏默认关闭，圆屏默认开启。之后可在「设置 → 显示」里随时切换。",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("继续") },
                secondaryLabel = { Text("下一步：进度条样式") },
                onClick = onNext,
                colors = ChipDefaults.primaryChipColors()
            )
        }
        item { BackChip("上一步", onBack) }
        if (onSkip != null) {
            item { BackChip("跳过引导", onSkip) }
        }
    }
}

@Composable
private fun RingStyleStep(
    style: String,
    onPick: (String) -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    onSkip: (() -> Unit)? = null,
    finishLabel: String = "完成，进入主界面"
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
                Text(text = "进度条样式", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "选一个喜欢的，上面立刻换样",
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
                    .height(78.dp)
            ) {
                ProgressRing(
                    progress = { 0.68f },
                    color = MaterialTheme.colorScheme.primary,
                    stroke = 6.dp,
                    style = style,
                    modifier = Modifier.size(68.dp)
                )
            }
        }
        items(RingStyles.all.size) { index ->
            val (key, label) = RingStyles.all[index]
            val active = style == key
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(label) },
                secondaryLabel = { Text(ringStyleHint(key)) },
                onClick = { onPick(key) },
                colors = if (active) ChipDefaults.primaryChipColors() else ChipDefaults.secondaryChipColors()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(finishLabel) },
                secondaryLabel = { Text("以上都能在设置里随时改") },
                onClick = onFinish,
                colors = ChipDefaults.primaryChipColors()
            )
        }
        item { BackChip("上一步", onBack) }
        if (onSkip != null) {
            item { BackChip("跳过引导", onSkip) }
        }
    }
}

internal fun ringStyleHint(key: String): String = when (key) {
    RingStyles.WAVY -> "圆环本身起伏成波浪"
    RingStyles.FLOW -> "波浪沿圆环流动"
    RingStyles.LIQUID -> "圆内液面涨到当前进度"
    else -> "默认的平滑进度弧"
}
