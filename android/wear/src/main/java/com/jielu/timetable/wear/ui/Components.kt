package com.jielu.timetable.wear.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter

/** 每分钟整点刷新一次的「现在」，放在页内读取，避免整棵 Pager 一起重组。 */
@Composable
fun rememberNowState(): State<LocalDateTime> {
    val state = remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = LocalDateTime.now()
            val wait = 60_000L - (current.second * 1000L + current.nano / 1_000_000L) + 40L
            delay(wait)
            state.value = LocalDateTime.now()
        }
    }
    return state
}

/**
 * Wear M3 鱼眼列表的作用域：和原来的 ScalingLazyListScope 一样写 `item {}` / `items()`，
 * 内部给每一项套上 TransformingLazyColumn 的高度变换和缩放，滚到表盘边缘自然变小。
 */
class JieluListScope internal constructor(
    private val scope: TransformingLazyColumnScope,
    private val spec: TransformationSpec,
    private val isRound: Boolean
) {
    fun item(key: Any? = null, content: @Composable () -> Unit) {
        scope.item(key = key) {
            JieluItemFrame(spec, isRound, content)
        }
    }

    fun items(count: Int, key: ((Int) -> Any)? = null, content: @Composable (Int) -> Unit) {
        scope.items(count = count, key = key) { index ->
            JieluItemFrame(spec, isRound) { content(index) }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.JieluItemFrame(
    spec: TransformationSpec,
    isRound: Boolean,
    content: @Composable () -> Unit
) {
    val modifier = if (isRound) {
        Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
            .graphicsLayer {
                with(spec) { applyContainerTransformation(scrollProgress) }
            }
    } else {
        Modifier.fillMaxWidth()
    }
    Box(modifier) { content() }
}

/**
 * 圆表上的标准滚动容器。
 *
 * 换成 Wear Material 3 的 [TransformingLazyColumn]：越靠近屏幕边缘的条目越小越淡，
 * 像 Wraive 那样有鱼眼纵深；滚动条仍然用 [ArcScrollIndicator]（只在滚动时出现）。
 */
@Composable
fun ScrollColumn(
    state: TransformingLazyColumnState,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 26.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(4.dp),
    content: JieluListScope.() -> Unit
) {
    val spec = rememberTransformationSpec()
    val isRound = LocalConfiguration.current.isScreenRound
    // ScreenScaffold 负责和 AppScaffold 协作：滚动时把顶部时间收起、把弧形滚动条对齐到表盘边缘
    ScreenScaffold(
        scrollState = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        scrollIndicator = { ArcScrollIndicator(state) }
    ) { padding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            verticalArrangement = verticalArrangement,
            contentPadding = padding,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            with(JieluListScope(this, spec, isRound)) { content() }
        }
    }
}

/**
 * M3 for Wear OS 风格的弧形滚动指示器。
 *
 * 三条规则：
 * - 平时不出现，手指一动才亮，停手 1.7 秒后淡出；
 * - 指示块用「阻尼跟随」追目标位置，不直接把每一帧的像素值画出来 ——
 *   低帧率表上原来那种一跳一跳的感觉就是这么来的；
 * - 弧线沿表盘右缘、以 3 点钟方向为中心左右对称，比之前更粗一点。
 *
 * 位置和透明度都在绘制阶段读取，滚动时只重绘这一小块，不牵动整页重组。
 */
@Composable
fun ArcScrollIndicator(state: TransformingLazyColumnState, modifier: Modifier = Modifier) {
    val thumbColor = MaterialTheme.colorScheme.primary
    val follow = remember { ScrollFollow() }

    // 滚动时亮，松手后再挂一会儿
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collectLatest { scrolling ->
            if (scrolling) {
                revealed = true
            } else {
                delay(1700)
                revealed = false
            }
        }
    }
    val alpha = animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = if (revealed) 150 else 380),
        label = "arc-alpha"
    )

    // 只在真的滚动时跑帧循环，松手后补完最后一段就停，不常驻空转
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }
            .filter { it }
            .collect {
                var last = withFrameNanos { it }
                while (true) {
                    val frame = withFrameNanos { it }
                    if (!follow.measure(state)) break
                    if (!follow.initialised) follow.snap()
                    val done = follow.step(frame - last)
                    last = frame
                    if (!state.isScrollInProgress && done) break
                }
            }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val a = alpha.value
        if (a < 0.01f) return@Canvas
        if (state.layoutInfo.totalItemsCount <= 0) return@Canvas
        // 一屏就能看全（前后都滚不动）时不画指示器
        if (!state.canScrollBackward && !state.canScrollForward) return@Canvas

        val radius = min(size.width, size.height) / 2f - 4.dp.toPx()
        if (radius <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        // 沿表盘右缘、以 3 点钟方向为中心，左右各 19°
        val arcStart = -19f
        val arcSweep = 38f

        val thumbSweep = arcSweep * follow.fraction
        val thumbStart = arcStart + (arcSweep - thumbSweep) * follow.progress
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // 轨道：细、淡，只在拇指经过的地方有存在感
        drawArc(
            color = JieluColors.OnSurface.copy(alpha = 0.10f * a),
            startAngle = arcStart,
            sweepAngle = arcSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        // 拇指：一枚饱满的小胶囊，外圈压一层同色低透明度做柔和边缘
        drawArc(
            color = thumbColor.copy(alpha = 0.16f * a),
            startAngle = thumbStart,
            sweepAngle = thumbSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = thumbColor.copy(alpha = 0.94f * a),
            startAngle = thumbStart,
            sweepAngle = thumbSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * 滚动位置 + 阻尼跟随。
 *
 * 用可见项在视口里的比例算进度（TransformingLazyColumn 给出的是未变换前的比例），
 * 条目交接时连续，不会因为边缘缩放而抖；跟随用指数阻尼，画出来的值慢半拍。
 */
private class ScrollFollow {
    var progress by mutableFloatStateOf(0f)
    var fraction by mutableFloatStateOf(0.36f)
    private var targetProgress = 0f
    private var targetFraction = 0.36f
    var initialised = false

    /** @return 列表里有没有可用的测量结果 */
    fun measure(state: TransformingLazyColumnState): Boolean {
        val info = state.layoutInfo
        val total = info.totalItemsCount
        val visible = info.visibleItems
        if (total <= 1 || visible.isEmpty()) return false
        val first = visible.minByOrNull { it.index } ?: return false
        val top = first.scrollProgress.topOffsetFraction
        val bottom = first.scrollProgress.bottomOffsetFraction
        if (top.isNaN() || bottom.isNaN()) return false
        val extent = (bottom - top).coerceAtLeast(0.0001f)
        val within = (-top / extent).coerceIn(0f, 0.999f)
        val span = (total - visible.size).coerceAtLeast(1)
        val raw = ((first.index + within) / span).coerceIn(0f, 1f)
        targetProgress = when {
            !state.canScrollBackward -> 0f
            !state.canScrollForward -> 1f
            else -> raw
        }
        targetFraction = (visible.size.toFloat() / total).coerceIn(0.26f, 0.5f)
        return true
    }

    fun snap() {
        progress = targetProgress
        fraction = targetFraction
        initialised = true
    }

    /** @return 是否已经追上目标（可以停帧了） */
    fun step(dtNanos: Long): Boolean {
        // 时间常数 55ms：停下时软软地收尾，不会拖泥带水
        val k = 1f - exp(-(dtNanos / 1_000_000_000f) / 0.055f)
        progress += (targetProgress - progress) * k
        fraction += (targetFraction - fraction) * k
        val done = abs(targetProgress - progress) < 0.0008f &&
            abs(targetFraction - fraction) < 0.0008f
        if (done) {
            progress = targetProgress
            fraction = targetFraction
        }
        return done
    }
}

/**
 * 表盘式的进度圆环。直径取短边，任何屏幕比例下都是正圆。
 *
 * [progress] 用 lambda 传，读值发生在绘制阶段：动画每一帧只重绘，
 * 不会带着整个「此刻」页一起重组。
 */
@Composable
fun ProgressRing(
    progress: () -> Float,
    color: Color,
    modifier: Modifier = Modifier,
    stroke: Dp = 6.dp,
    trackColor: Color = JieluColors.SurfaceHigh
) {
    Canvas(modifier = modifier) {
        val width = stroke.toPx()
        val inset = width / 2f + 3.dp.toPx()
        val diameter = min(size.width, size.height) - inset * 2f
        if (diameter <= 0f) return@Canvas
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = width, cap = StrokeCap.Round)
        )
        val value = progress().coerceIn(0f, 1f)
        if (value <= 0.002f) return@Canvas
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * value,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = width, cap = StrokeCap.Round)
        )
    }
}

/**
 * M3E 的不规则加载动画：轮廓在圆 → 圆角方形 → 圆之间连续变形，同时整体旋转。
 *
 * 保留了原来的签名（modifier / diameter / stroke），调用处不用改；
 * 全部在 Canvas 里画，动画在绘制阶段读取，低端表上也只重绘这一小块。
 */
@Composable
fun LoadingRing(
    modifier: Modifier = Modifier,
    diameter: Dp = 22.dp,
    stroke: Dp = 2.5.dp
) {
    val transition = rememberInfiniteTransition(label = "m3e-loading")
    val t = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing)),
        label = "morph"
    )
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.size(diameter)) {
        val half = min(size.width, size.height) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val p = t.value
        val morph = 0.5f + 0.5f * sin(p * 4f * PI.toFloat())
        val exponent = 2f + 3.2f * morph
        val stretch = 1f + 0.10f * sin(p * 2f * PI.toFloat())
        val rx = half * 0.82f * stretch
        val ry = half * 0.82f / stretch
        val path = Path()
        val steps = 44
        for (i in 0..steps) {
            val angle = i / steps.toFloat() * 2f * PI.toFloat()
            val c = cos(angle)
            val s2 = sin(angle)
            val x = (if (c >= 0f) 1f else -1f) * abs(c).pow(2f / exponent) * rx
            val y = (if (s2 >= 0f) 1f else -1f) * abs(s2).pow(2f / exponent) * ry
            if (i == 0) path.moveTo(center.x + x, center.y + y) else path.lineTo(center.x + x, center.y + y)
        }
        path.close()
        rotate(p * 360f, pivot = center) {
            drawPath(path, accent)
        }
    }
}

/** 居中的圆环 + 一行说明，用于页面首帧的等待态。 */
@Composable
fun LoadingBlock(text: String = "", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LoadingRing()
        if (text.isNotEmpty()) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyExtraSmall,
                color = JieluColors.Muted
            )
        }
    }
}

/** 设置页的分组小标题。 */
@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, top = 10.dp)
    )
}

/** 一行「标签 — 值」，用于详情与设置摘要。 */
@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyExtraSmall, color = JieluColors.Muted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 圆形步进按钮，用在一行里放三四个（时间加减、周数增减）。
 * 参考 Wear M3 的圆形按钮语言，命中区仍有 46dp。
 */
@Composable
fun StepButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    size: Int = 46
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                if (accent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = if (size <= 40) MaterialTheme.typography.bodyExtraSmall else MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            color = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else JieluColors.OnSurface
        )
    }
}

/* ---------- Chip 的 Wear M3 实现 ---------- */

/**
 * Chip 的配色。Wear Material 3 没有 Chip，这一版把原来的 Chip 换成 M3 的
 * 全圆角按钮：主色 Chip 用 [Button]（filled），次级 Chip 用 [FilledTonalButton]。
 */
data class JieluChipColors(
    internal val containerColor: Color,
    internal val contentColor: Color,
    internal val secondaryContentColor: Color,
    internal val primary: Boolean
)

object ChipDefaults {
    @Composable
    fun primaryChipColors(
        backgroundColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        secondaryContentColor: Color = Color.Unspecified
    ): JieluChipColors {
        val scheme = MaterialTheme.colorScheme
        val bg = if (backgroundColor == Color.Unspecified) scheme.primary else backgroundColor
        val fg = if (contentColor == Color.Unspecified) scheme.onPrimary else contentColor
        return JieluChipColors(
            containerColor = bg,
            contentColor = fg,
            secondaryContentColor = if (secondaryContentColor == Color.Unspecified) fg else secondaryContentColor,
            primary = true
        )
    }

    @Composable
    fun secondaryChipColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        secondaryContentColor: Color = Color.Unspecified
    ): JieluChipColors {
        val scheme = MaterialTheme.colorScheme
        return JieluChipColors(
            containerColor = if (containerColor == Color.Unspecified) scheme.surfaceContainerHigh else containerColor,
            contentColor = if (contentColor == Color.Unspecified) scheme.onSurface else contentColor,
            secondaryContentColor = if (secondaryContentColor == Color.Unspecified) scheme.onSurfaceVariant else secondaryContentColor,
            primary = false
        )
    }
}

/**
 * 兼容原先调用方式的 Chip：内部是 Wear M3 的圆角按钮，
 * 自动继承列表的鱼眼变换（因为整项在 JieluItemFrame 里已经缩放过，这里不再传 transformation）。
 */
@Composable
fun Chip(
    modifier: Modifier = Modifier,
    label: @Composable () -> Unit,
    secondaryLabel: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    colors: JieluChipColors = ChipDefaults.secondaryChipColors(),
    enabled: Boolean = true
) {
    val merged = modifier.heightIn(min = 52.dp)
    if (colors.primary) {
        Button(
            onClick = onClick,
            modifier = merged,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.containerColor,
                contentColor = colors.contentColor,
                secondaryContentColor = colors.secondaryContentColor,
                iconColor = colors.contentColor
            ),
            label = { label() },
            secondaryLabel = secondaryLabel?.let { { it() } }
        )
    } else {
        FilledTonalButton(
            onClick = onClick,
            modifier = merged,
            enabled = enabled,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.containerColor,
                contentColor = colors.contentColor,
                secondaryContentColor = colors.secondaryContentColor,
                iconColor = colors.contentColor
            ),
            label = { label() },
            secondaryLabel = secondaryLabel?.let { { it() } }
        )
    }
}

/** 兼容原先调用方式的 ToggleChip：内部是 Wear M3 的 [SwitchButton]。 */
@Composable
fun ToggleChip(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable () -> Unit,
    secondaryLabel: (@Composable () -> Unit)? = null,
    toggleControl: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    SwitchButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        label = { label() },
        secondaryLabel = secondaryLabel?.let { { it() } }
    )
}
