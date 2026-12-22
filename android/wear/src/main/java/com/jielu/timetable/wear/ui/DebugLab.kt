package com.jielu.timetable.wear.ui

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
    var replay by remember { mutableIntStateOf(0) }
    val ring = remember { Animatable(0f) }

    LaunchedEffect(replay) {
        ring.snapTo(0f)
        ring.animateTo(0.72f, tween(durationMillis = 1200, easing = LabEase))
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
                Text(text = "调试中心", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "只播动画、改实验选项，不动课表",
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted
                )
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(JieluColors.Surface),
                contentAlignment = Alignment.Center
            ) {
                ProgressRing(
                    progress = { ring.value },
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                )
            }
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("重播进度环") },
                secondaryLabel = { Text("从 0 转到 72%") },
                onClick = { replay += 1 }
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("加载动画") },
                secondaryLabel = { Text("进入二级页一直看") },
                onClick = { onPush(SettingsRoute.DebugLoading) },
                colors = ChipDefaults.secondaryChipColors()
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
        item { SectionLabel("实验性") }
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
        item { SectionLabel("引导") }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("重看新手引导") },
                secondaryLabel = { Text("立刻再走一遍：鱼眼 → 进度条样式") },
                onClick = { SettingsStore.resetHint() },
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

/** 一直显示加载动画的二级页：空心多边形 + 绕边框奔跑的加载线条。 */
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
                    text = "空心描边 · 加载线绕边框跑",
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
                text = "每次形状变换单独用一条慢到快的曲线，加载线沿轮廓一直绕圈。这一页会一直显示，返回调试中心即可离开。",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = JieluColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { BackChip("返回调试中心", onBack) }
    }
}
