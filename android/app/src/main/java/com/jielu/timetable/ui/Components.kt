package com.jielu.timetable.ui

import com.jielu.timetable.data.cleanReleaseBody

import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.rememberScrollState

import com.jielu.timetable.data.UpdateInfo

import com.jielu.timetable.BuildConfig

import androidx.compose.ui.platform.LocalContext

import android.net.Uri

import android.content.Intent

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

/** 每种形状切换各用一条慢到快的曲线，而不是所有变换共用一条。 */
private val ShapeEasings = listOf(
    CubicBezierEasing(0.55f, 0.04f, 0.90f, 0.62f),
    CubicBezierEasing(0.45f, 0.00f, 0.95f, 0.55f),
    CubicBezierEasing(0.62f, 0.02f, 0.85f, 0.68f),
    CubicBezierEasing(0.50f, 0.00f, 1.00f, 0.70f),
    CubicBezierEasing(0.60f, 0.05f, 0.92f, 0.58f)
)
private val LoadingBlend = CubicBezierEasing(0.2f, 0f, 0f, 1f)
/** 去掉圆形，只保留圆角方形（超椭圆）、三角形、五边形、六边形。 */
private const val LOADING_SHAPES = 4

public val LocalLoadingColor = androidx.compose.runtime.staticCompositionLocalOf<Color?> { null }

/** 单个采样角上的形状点：0 圆角方形、1 三角、2 五边形、3 六边形。 */
private fun loadingShapePoint(shape: Int, angle: Float, radius: Float): Offset {
    return when (shape) {
        0 -> {
            val c = cos(angle)
            val s = sin(angle)
            val e = 2f / 4.6f
            Offset(
                (if (c >= 0f) 1f else -1f) * abs(c).pow(e) * radius,
                (if (s >= 0f) 1f else -1f) * abs(s).pow(e) * radius
            )
        }
        else -> {
            val sides = when (shape) {
                1 -> 3
                2 -> 5
                else -> 6
            }
            val sector = 2f * PI.toFloat() / sides
            val start = -PI.toFloat() / 2f
            val t = ((angle - start) % sector + sector) % sector
            val delta = abs(t - sector / 2f)
            val r = radius * cos(sector / 2f) / cos(delta) * 0.95f
            Offset(cos(angle) * r, sin(angle) * r)
        }
    }
}

private fun buildLoadingPath(shape: Int, center: Offset, base: Float, scale: Float): Path {
    val steps = 72
    val path = Path()
    for (i in 0 until steps) {
        val angle = i / steps.toFloat() * 2f * PI.toFloat()
        val p = loadingShapePoint(shape, angle, base * scale)
        val x = center.x + p.x
        val y = center.y + p.y
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Material 3 Expressive 风格的不规则实心加载指示器。
 *
 * 实心多边形在圆角方形、三角形、五边形、六边形之间切换（不含圆形）；平常缓慢旋转，
 * 每过 1 秒快速旋转一整圈，同时用渐变融合的方式变成下一个图形。
 */
@Composable
fun ExpressiveLoading(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    size: Dp = 34.dp
) {
    val tint = if (color == Color.Unspecified) {
        LocalLoadingColor.current ?: MaterialTheme.colorScheme.primary
    } else color
    val morph = remember { Animatable(0f) }
    val quickSpin = remember { Animatable(0f) }
    var shapeIndex by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        var step = 0
        while (true) {
            delay(1000)
            val next = (shapeIndex + 1) % LOADING_SHAPES
            morph.snapTo(0f)
            quickSpin.snapTo(0f)
            val spinJob = launch {
                quickSpin.animateTo(1f, tween(420, easing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)))
            }
            morph.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 420,
                    easing = ShapeEasings[step % ShapeEasings.size]
                )
            )
            spinJob.join()
            shapeIndex = next
            step++
        }
    }
    val baseTransition = rememberInfiniteTransition(label = "m3e-loading-slow")
    val baseSpin by baseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "base-spin"
    )
    Canvas(modifier.size(size)) {
        val half = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val shapeA = shapeIndex % LOADING_SHAPES
        val shapeB = (shapeIndex + 1) % LOADING_SHAPES
        val blend = LoadingBlend.transform(morph.value.coerceIn(0f, 1f))
        val base = half * 0.72f
        val pathA = buildLoadingPath(shapeA, center, base, 1f)
        val pathB = buildLoadingPath(shapeB, center, base, 0.88f + 0.12f * blend)
        rotate(baseSpin * 360f + quickSpin.value * 360f, pivot = center) {
            if (blend <= 0.001f) {
                drawPath(pathA, tint)
            } else if (blend >= 0.999f) {
                drawPath(pathB, tint)
            } else {
                // 渐变融合：旧图形淡出，新图形从略小处淡入，交叠处自然融合
                drawPath(pathA, tint.copy(alpha = 1f - blend))
                drawPath(pathB, tint.copy(alpha = blend))
            }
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
    modifier: Modifier = Modifier,
    scrolling: Boolean = false
) {
    val count = items.size
    val fraction = remember { Animatable(page.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val currentPage by rememberUpdatedState(page)
    // 列表滚动时导航栏往下让一让并缩小一点，停下后用 M3E 空间弹簧弹回
    val dockScale by animateFloatAsState(
        targetValue = if (scrolling && !dragging) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "nav-dock-scale"
    )
    val dockDrop by animateDpAsState(
        targetValue = if (scrolling && !dragging) 12.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "nav-dock-drop"
    )
    // 按住拖动指示胶囊时，胶囊横向拉长一点（M3E 的弹性拉伸反馈）
    val dragStretch by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = tween(240, easing = M3ESpatial),
        label = "nav-dock-stretch"
    )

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
            // 列表滚动时 Dock 缩小并下沉，停下后弹簧归位
            .graphicsLayer {
                scaleX = dockScale
                scaleY = dockScale
                translationY = dockDrop.toPx()
            }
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
                        // 拖动期间只移动指示胶囊，不切换页面
                    },
                    onDragEnd = {
                        val target = fraction.value.roundToInt().coerceIn(0, count - 1)
                        dragging = false
                        scope.launch {
                            fraction.animateTo(target.toFloat(), spring(dampingRatio = 0.85f, stiffness = 380f))
                        }
                        // 松手那一刻才切页面
                        if (target != currentPage) onPage(target)
                    },
                    onDragCancel = {
                        dragging = false
                        scope.launch {
                            fraction.animateTo(currentPage.toFloat(), spring(dampingRatio = 0.85f, stiffness = 380f))
                        }
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val itemW = itemWidth()
                    scope.launch {
                        fraction.snapTo((fraction.value + dragAmount / itemW).coerceIn(0f, count - 1f))
                    }
                }
            }
    ) {
        // 指示胶囊
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(1f / count)
                .graphicsLayer {
                    translationX = fraction.value * size.width
                    val stretch = dragStretch
                    scaleX = 1f + 0.08f * stretch
                    scaleY = 1f - 0.10f * stretch
                }
                .padding(5.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(MaterialTheme.colorScheme.primary)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val active = fraction.value.roundToInt() == index
                val tint by animateColorAsState(
                    targetValue = if (active) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(160, easing = M3EEffects),
                    label = "nav-tint"
                )
                // 选中态：图标轻微放大并换色，不再画外圈描边
                val ring by animateFloatAsState(
                    targetValue = if (active) 1f else 0f,
                    animationSpec = tween(320, easing = M3ESpatial),
                    label = "nav-ring"
                )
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
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                val scale = 1f + 0.06f * ring
                                scaleX = scale
                                scaleY = scale
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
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

/** Typecho 主题里的 MD3E 曲线：空间变化带一点回弹，颜色/状态变化干脆。 */
/** Typecho 主题里的 M3E 空间弹簧：0.34, 1.32, 0.64, 1；颜色/状态用 effects 曲线。 */
internal val M3ESpatial = CubicBezierEasing(0.34f, 1.32f, 0.64f, 1f)
internal val M3EEffects = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val M3ESwipeSettle = tween<Float>(durationMillis = 320, easing = M3ESpatial)

/**
 * 手机端列表行的左滑操作，按 Material3Expressive--Typecho 的语言重做：
 * 向左滑露出两颗药丸按钮（tonal 更改 / error 删除），松手用带回弹的 M3E 空间曲线收尾；
 * 拖动过程中内容圆角从 22dp 收到 15dp、轻微缩小；点删除先弹 MD3E 圆角确认框。
 */
@Composable
fun SwipeRevealRow(
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    deleteTitle: String = "删除这一项？",
    deleteMessage: String = "删除后无法恢复。",
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var confirm by remember { mutableStateOf(false) }
    val buttonWidth = 64.dp
    val gap = 6.dp
    val actionsWidth = if (onEdit != null) buttonWidth * 2 + gap + 4.dp else buttonWidth + 4.dp
    val actionsPx = with(LocalDensity.current) { actionsWidth.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(scheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 4.dp, top = 4.dp, bottom = 4.dp)
                .graphicsLayer {
                    val reveal = (-offset.value / actionsPx).coerceIn(0f, 1f)
                    alpha = reveal
                    translationX = (1f - reveal) * 8.dp.toPx()
                },
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onEdit != null) {
                M3ESwipeAction(
                    label = "更改",
                    icon = Icons.Filled.Edit,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                    width = buttonWidth
                ) {
                    scope.launch { offset.animateTo(0f, M3ESwipeSettle) }
                    onEdit()
                }
                Spacer(Modifier.width(gap))
            }
            M3ESwipeAction(
                label = "删除",
                icon = Icons.Filled.Delete,
                containerColor = scheme.errorContainer,
                contentColor = scheme.onErrorContainer,
                width = buttonWidth
            ) {
                scope.launch { offset.animateTo(0f, M3ESwipeSettle) }
                confirm = true
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offset.value
                    val reveal = (-offset.value / actionsPx).coerceIn(0f, 1f)
                    // Typecho 的 Expressive 按钮：按下/拖动时圆角收紧并略微缩小
                    shape = RoundedCornerShape(22.dp - 7.dp * reveal)
                    clip = true
                    scaleX = 1f - 0.025f * reveal
                    scaleY = 1f - 0.025f * reveal
                }
                .background(scheme.surfaceContainerLow)
                .pointerInput(actionsPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val open = offset.value < -actionsPx * 0.36f
                                offset.animateTo(if (open) -actionsPx else 0f, M3ESwipeSettle)
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f, M3ESwipeSettle) } },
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

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = scheme.surfaceContainerHigh,
            titleContentColor = scheme.onSurface,
            textContentColor = scheme.onSurfaceVariant,
            title = { Text(deleteTitle, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    WavyDivider(
                        modifier = Modifier.width(44.dp),
                        color = scheme.primary.copy(alpha = 0.65f),
                        amplitude = 1.6.dp,
                        wavelength = 9.dp,
                        strokeWidth = 1.8.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(deleteMessage, fontSize = 14.sp, lineHeight = 20.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirm = false
                        onDelete()
                    },
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.error,
                        contentColor = scheme.onError
                    )
                ) { Text("确认删除", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { confirm = false },
                    shape = RoundedCornerShape(22.dp)
                ) { Text("取消") }
            }
        )
    }
}

@Composable
private fun M3ESwipeAction(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    width: Dp,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(200, easing = M3ESpatial),
        label = "swipe-action-scale"
    )
    val radius by animateDpAsState(
        targetValue = if (pressed) 12.dp else 22.dp,
        animationSpec = tween(240, easing = M3ESpatial),
        label = "swipe-action-radius"
    )
    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(radius))
            .background(containerColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * 列表项滑到视口边缘时的 M3E 滚动动效：被裁掉得越多，缩得越小、越淡，
 * 并顺着滚动方向轻微位移；整项都在视口里时保持原样，所以静止时不乱动。
 */
fun Modifier.m3eScrollItem(state: LazyListState, index: Int): Modifier = graphicsLayer {
    val layout = state.layoutInfo
    val viewportStart = layout.viewportStartOffset
    val viewportEnd = layout.viewportEndOffset
    if (layout.viewportSize.height > 0) {
        val info = layout.visibleItemsInfo.firstOrNull { it.index == index }
        if (info != null && info.size > 0) {
            val topOverflow = (viewportStart - info.offset).coerceAtLeast(0)
            val bottomOverflow = (info.offset + info.size - viewportEnd).coerceAtLeast(0)
            val overflow = maxOf(topOverflow, bottomOverflow)
            if (overflow > 0) {
                val t = (overflow.toFloat() / info.size).coerceIn(0f, 1f)
                val eased = t * t * (3f - 2f * t)
                val s = 1f - 0.07f * eased
                scaleX = s
                scaleY = s
                alpha = 1f - 0.62f * eased
                translationY = (if (topOverflow >= bottomOverflow) -1f else 1f) * overflow * 0.10f
            }
        }
    }
}

/** M3E 风格的高风险操作确认弹窗：圆角 28dp、波浪线正文、圆角按钮。 */
@Composable
fun ConfirmActionDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    if (!visible) return
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = scheme.surfaceContainerHigh,
        titleContentColor = scheme.onSurface,
        textContentColor = scheme.onSurfaceVariant,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                WavyDivider(
                    modifier = Modifier.width(44.dp),
                    color = scheme.primary.copy(alpha = 0.65f),
                    amplitude = 1.6.dp,
                    wavelength = 9.dp,
                    strokeWidth = 1.8.dp
                )
                Spacer(Modifier.height(8.dp))
                Text(message, fontSize = 14.sp, lineHeight = 20.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.error,
                    contentColor = scheme.onError
                )
            ) { Text(confirmLabel, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(22.dp)) { Text("取消") }
        }
    )
}

/** 发现新版本时的提示弹窗，可直接跳转到 GitHub 下载。 */
@Composable
fun UpdateDialog(info: UpdateInfo, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val lines = remember(info.body) { cleanReleaseBody(info.body) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = scheme.surfaceContainerHigh,
        titleContentColor = scheme.onSurface,
        textContentColor = scheme.onSurfaceVariant,
        title = { Text("发现新版本", fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                WavyDivider(
                    modifier = Modifier.width(44.dp),
                    color = scheme.primary.copy(alpha = 0.65f),
                    amplitude = 1.6.dp,
                    wavelength = 9.dp,
                    strokeWidth = 1.8.dp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "当前版本 v${BuildConfig.VERSION_NAME}，GitHub 上已有 v${info.version}。是否前往 GitHub 下载？",
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                if (lines.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 230.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        lines.forEachIndexed { index, line ->
                            Text(
                                text = line,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = if (index == lines.lastIndex) 0.dp else 5.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(info.url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(22.dp)
            ) { Text("前往 GitHub 下载", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(22.dp)) { Text("稍后") }
        }
    )
}

/** 加载动画可选颜色：默认跟随主题，也可以单独选一套 M3E 配色。 */
data class LoadingColorOption(val key: String, val label: String, val color: Color?)

object LoadingColors {
    val all = listOf(
        LoadingColorOption("auto", "跟随主题", null),
        LoadingColorOption("mint", "薄荷", Color(0xFF2E9B79)),
        LoadingColorOption("peach", "蜜桃", Color(0xFFD97757)),
        LoadingColorOption("sky", "晴空", Color(0xFF4B8FD9)),
        LoadingColorOption("lemon", "柠檬", Color(0xFFD9A21B)),
        LoadingColorOption("lilac", "丁香", Color(0xFF8B72D6))
    )

    fun resolve(key: String, fallback: Color): Color =
        all.firstOrNull { it.key == key }?.color ?: fallback
}
