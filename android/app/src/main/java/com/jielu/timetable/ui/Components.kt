package com.jielu.timetable.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Material 3 Expressive 风格的不规则加载指示器。
 *
 * 不是一个匀速转的圆环：轮廓在圆 → 方圆形 → 圆之间连续变形（超椭圆指数变化），
 * 同时整体旋转，两条节奏错开，所以每一下看起来都不一样。
 * 全部用 Canvas 画，没有额外的布局节点。
 */
@Composable
fun ExpressiveLoading(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 34.dp
) {
    val transition = rememberInfiniteTransition(label = "m3e-loading")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing)),
        label = "t"
    )
    Canvas(modifier.size(size)) {
        val half = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        // 形状：2 是正圆，5 接近圆角方形；在两个节拍之间来回变
        val morph = 0.5f + 0.5f * sin(t * 2f * PI.toFloat() * 2f)
        val exponent = 2f + 3.2f * morph
        val stretch = 1f + 0.10f * sin(t * 2f * PI.toFloat())
        val rx = half * 0.84f * stretch
        val ry = half * 0.84f / stretch
        val path = Path()
        val steps = 56
        for (i in 0..steps) {
            val angle = i / steps.toFloat() * 2f * PI.toFloat()
            val c = cos(angle)
            val s = sin(angle)
            val x = (if (c >= 0f) 1f else -1f) * abs(c).pow(2f / exponent) * rx
            val y = (if (s >= 0f) 1f else -1f) * abs(s).pow(2f / exponent) * ry
            if (i == 0) path.moveTo(center.x + x, center.y + y) else path.lineTo(center.x + x, center.y + y)
        }
        path.close()
        rotate(t * 360f, pivot = center) {
            drawPath(path, color)
        }
    }
}

/** 进度条的样式（手机 / 手表共用一组 key）。 */
object RingStyles {
    const val ARC = "arc"
    const val WAVY = "wavy"
    const val FLOW = "flow"
    const val LIQUID = "liquid"

    val all = listOf(
        ARC to "圆弧",
        WAVY to "波浪环",
        FLOW to "波浪动效",
        LIQUID to "液面"
    )
}

/**
 * 首页课程进度环：进入这一节课时从 0 长到当前进度，之后每分钟的小变化只做短补间。
 * [style] 由设置里的「进度条样式」决定：圆弧 / 波浪环 / 波浪动效 / 液面。
 */
@Composable
fun WaveProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = color.copy(alpha = 0.16f),
    strokeWidth: Dp = 12.dp,
    restartKey: Any? = Unit,
    style: String = RingStyles.ARC
) {
    val animated = remember { Animatable(0f) }
    val latest = rememberUpdatedState(progress)

    LaunchedEffect(restartKey) {
        animated.snapTo(0f)
        animated.animateTo(
            latest.value.coerceIn(0f, 1f),
            tween(1100, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))
        )
        snapshotFlow { latest.value.coerceIn(0f, 1f) }.collect { target ->
            animated.animateTo(target, tween(520, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)))
        }
    }

    // 只有会动的样式才开无限动画；圆弧 / 静态波浪环零额外开销
    val autoAnimated = style == RingStyles.FLOW || style == RingStyles.LIQUID
    val phase: State<Float> = if (autoAnimated) {
        rememberInfiniteTransition(label = "ring-wave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
            label = "ring-phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Canvas(modifier) {
        val stroke = strokeWidth.toPx()
        val radius = (size.minDimension - stroke) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val value = animated.value.coerceIn(0f, 1f)
        val turn = phase.value * 2f * PI.toFloat()

        if (style == RingStyles.WAVY || style == RingStyles.FLOW) {
            val amp = stroke * 0.42f
            val waves = 12f
            fun wavyPath(fromDeg: Float, sweepDeg: Float): Path {
                val path = Path()
                if (sweepDeg <= 0.5f) return path
                val steps = maxOf(28, (sweepDeg / 3f).toInt()).coerceAtMost(160)
                for (i in 0..steps) {
                    val frac = i / steps.toFloat()
                    val rad = Math.toRadians((fromDeg + sweepDeg * frac).toDouble())
                    val wobble = sin(rad.toFloat() * waves - (if (style == RingStyles.FLOW) turn else 0f)) * amp
                    val r = radius + wobble
                    val x = center.x + cos(rad).toFloat() * r
                    val y = center.y + sin(rad).toFloat() * r
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                return path
            }
            drawPath(
                wavyPath(-90f, 360f),
                trackColor,
                style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (value <= 0.004f) return@Canvas
            drawPath(
                wavyPath(-90f, 360f * value),
                color,
                style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            return@Canvas
        }

        if (style == RingStyles.LIQUID) {
            drawCircle(trackColor, radius = radius, center = center, style = Stroke(stroke * 0.55f, cap = StrokeCap.Round))
            if (value <= 0.004f) return@Canvas
            val inner = radius - stroke * 0.35f
            val circle = Path().apply {
                addOval(Rect(center.x - inner, center.y - inner, center.x + inner, center.y + inner))
            }
            val level = center.y + inner - 2f * inner * value
            val amp = inner * 0.075f
            val waveLen = inner * 1.1f
            fun surfacePath(yOffset: Float, shift: Float): Path {
                val path = Path()
                val stepsN = 44
                for (i in 0..stepsN) {
                    val x = center.x - inner + inner * 2f * i / stepsN
                    val y = level + yOffset +
                        sin((x - center.x) / waveLen * 2f * PI.toFloat() + turn + shift) * amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.lineTo(center.x + inner, center.y + inner)
                path.lineTo(center.x - inner, center.y + inner)
                path.close()
                return path
            }
            clipPath(circle) {
                drawPath(surfacePath(0f, 0f), color.copy(alpha = 0.62f))
                drawPath(surfacePath(stroke * 0.25f, 1.6f), color.copy(alpha = 0.34f))
            }
            drawCircle(
                color = color.copy(alpha = 0.55f),
                radius = radius,
                center = center,
                style = Stroke(width = stroke * 0.35f)
            )
            return@Canvas
        }

        // 圆弧：原样式 + 末端圆点
        drawCircle(trackColor, radius = radius, center = center, style = Stroke(stroke, cap = StrokeCap.Round))
        if (value <= 0.004f) return@Canvas
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * value,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        val endRad = Math.toRadians((-90f + 360f * value).toDouble())
        drawCircle(
            color = color,
            radius = stroke * 0.55f,
            center = Offset(
                center.x + cos(endRad).toFloat() * radius,
                center.y + sin(endRad).toFloat() * radius
            )
        )
    }
}

data class NavItem(val label: String, val icon: ImageVector)

/**
 * 底部导航胶囊：所有导航收进一个圆角胶囊里。
 *
 * 胶囊里的指示块可以按住拖着走 —— 拖到哪一项，那一页就立刻换上来（页面切换没有横向平移动画）；
 * 松手时用弹簧吸附到最近的一项。点一下某一项也能直接切。
 */
@Composable
fun NavCapsule(
    page: Int,
    items: List<NavItem>,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val count = items.size
    val fraction = remember { Animatable(page.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val currentPage by rememberUpdatedState(page)

    LaunchedEffect(page) {
        if (!dragging) {
            fraction.animateTo(page.toFloat(), spring(dampingRatio = 0.82f, stiffness = 420f))
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 12.dp)
            .height(62.dp)
            .onSizeChanged { width = it.width }
            // 悬浮 Dock：带一层柔和投影，像参考主题里的 Floating Navigation Dock
            .shadow(14.dp, RoundedCornerShape(31.dp), clip = false)
            .clip(RoundedCornerShape(31.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .pointerInput(count) {
                fun itemWidth() = size.width / count.toFloat()
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        val itemW = itemWidth()
                        val target = ((offset.x - itemW / 2f) / itemW).coerceIn(0f, count - 1f)
                        scope.launch { fraction.snapTo(target) }
                        val nearest = target.roundToInt().coerceIn(0, count - 1)
                        if (nearest != currentPage) onPage(nearest)
                    },
                    onDragEnd = {
                        val target = fraction.value.roundToInt().coerceIn(0, count - 1)
                        scope.launch {
                            fraction.animateTo(target.toFloat(), spring(dampingRatio = 0.85f, stiffness = 380f))
                            dragging = false
                            if (target != currentPage) onPage(target)
                        }
                    },
                    onDragCancel = {
                        val target = fraction.value.roundToInt().coerceIn(0, count - 1)
                        scope.launch {
                            fraction.animateTo(target.toFloat(), spring(dampingRatio = 0.85f, stiffness = 380f))
                            dragging = false
                            if (target != currentPage) onPage(target)
                        }
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val itemW = itemWidth()
                    scope.launch {
                        fraction.snapTo((fraction.value + dragAmount / itemW).coerceIn(0f, count - 1f))
                    }
                    val nearest = fraction.value.roundToInt().coerceIn(0, count - 1)
                    if (nearest != currentPage) onPage(nearest)
                }
            }
    ) {
        // 指示胶囊
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(1f / count)
                .graphicsLayer { translationX = fraction.value * size.width }
                .padding(5.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(MaterialTheme.colorScheme.primary)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val active = fraction.value.roundToInt() == index
                val tint = if (active) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // 不显示方形水波纹，也不触发触觉反馈 —— 导航是个圆胶囊，方形反馈会露出来
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            scope.launch {
                                dragging = false
                                fraction.animateTo(index.toFloat(), spring(dampingRatio = 0.82f, stiffness = 420f))
                                if (index != page) onPage(index)
                            }
                        },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint
                    )
                }
            }
        }
    }
}

/* ---------- M3E 有机形状与波浪线 ---------- */

/**
 * 极坐标下带 n 个瓣的有机轮廓：半径随角度做余弦起伏。
 * 用来做参考主题里的「曲奇 / 四叶草 / 六瓣花」日期戳与色块。
 */
class OrganicShape(
    private val lobes: Int,
    private val depth: Float,
    private val rotationDeg: Float = 0f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rot = Math.toRadians(rotationDeg.toDouble())
        val steps = 160
        for (i in 0..steps) {
            val a = i / steps.toFloat() * 2f * PI.toFloat()
            val r = 1f - depth + depth * cos(lobes * a)
            val x = cos(a + rot).toFloat() * cx * r
            val y = sin(a + rot).toFloat() * cy * r
            if (i == 0) path.moveTo(cx + x, cy + y) else path.lineTo(cx + x, cy + y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

object OrganicShapes {
    /** 九瓣曲奇：缓波纹边缘，作日期戳和色块。 */
    val cookie9 = OrganicShape(lobes = 9, depth = 0.055f, rotationDeg = 8f)
    /** 四叶草：更深的四个瓣。 */
    val clover = OrganicShape(lobes = 4, depth = 0.15f, rotationDeg = 45f)
    /** 六瓣花。 */
    val flower = OrganicShape(lobes = 6, depth = 0.11f, rotationDeg = 15f)
    /** 五瓣柔波，用作小图标底。 */
    val blob = OrganicShape(lobes = 5, depth = 0.09f, rotationDeg = 20f)
}

/**
 * MD3E 的波浪分隔线。参考主题在标题下、文章里用这种细浪线做节奏分隔。
 * 宽高全部由调用方给，低端设备上就是一条 Path。
 */
@Composable
fun WavyDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
    amplitude: Dp = 2.dp,
    wavelength: Dp = 11.dp,
    strokeWidth: Dp = 2.dp
) {
    Canvas(modifier.height(amplitude * 2f + strokeWidth)) {
        val amp = amplitude.toPx()
        val len = wavelength.toPx().coerceAtLeast(1f)
        val stroke = strokeWidth.toPx()
        val mid = size.height / 2f
        val path = Path()
        val steps = (size.width / 2f).toInt().coerceIn(24, 400)
        for (i in 0..steps) {
            val x = size.width * i / steps
            val y = mid + sin(x / len * 2f * PI.toFloat()) * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path,
            color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * 手机端列表行的左滑操作：向左滑露出「更改 / 删除」两个按钮。
 * 内容本身照常点击，滑开后点操作按钮会自动收回。
 */
@Composable
fun SwipeRevealRow(
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val buttonWidth = 70.dp
    val actionsWidth = if (onEdit != null) buttonWidth * 2 else buttonWidth
    val actionsPx = with(LocalDensity.current) { actionsWidth.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.matchParentSize(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onEdit != null) {
                Column(
                    modifier = Modifier
                        .width(buttonWidth)
                        .fillMaxHeight()
                        .background(scheme.secondaryContainer)
                        .clickable {
                            scope.launch { offset.snapTo(0f) }
                            onEdit()
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("更改", color = scheme.onSecondaryContainer, fontSize = 11.sp)
                }
            }
            Column(
                modifier = Modifier
                    .width(buttonWidth)
                    .fillMaxHeight()
                    .background(scheme.errorContainer)
                    .clickable {
                        scope.launch { offset.snapTo(0f) }
                        onDelete()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = null,
                    tint = scheme.onErrorContainer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text("删除", color = scheme.onErrorContainer, fontSize = 11.sp)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offset.value }
                .background(scheme.surfaceContainerLow)
                .pointerInput(actionsPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                offset.animateTo(if (offset.value < -actionsPx * 0.35f) -actionsPx else 0f)
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                offset.snapTo((offset.value + dragAmount).coerceIn(-actionsPx, 0f))
                            }
                        }
                    )
                }
        ) {
            content()
        }
    }
}
