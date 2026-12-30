package com.jielu.timetable.wear.ui

import androidx.lifecycle.LifecycleEventObserver

import androidx.lifecycle.Lifecycle

import androidx.compose.ui.platform.LocalLifecycleOwner

import androidx.compose.runtime.mutableIntStateOf

import androidx.compose.runtime.DisposableEffect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScrollProgress
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.RevealDirection
import androidx.wear.compose.material3.RevealState
import androidx.wear.compose.material3.RevealValue
import androidx.wear.compose.material3.SwipeToReveal
import androidx.wear.compose.material3.rememberRevealState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.TransformedContainerPainterScope
import androidx.wear.compose.material3.lazy.transformedHeight
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** 每分钟整点刷新一次的「现在」，放在页内读取，避免整棵 Pager 一起重组。 */
@Composable
fun rememberNowState(secondsTick: Boolean = false): State<LocalDateTime> {
    val state = remember { mutableStateOf(LocalDateTime.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeKey by remember { mutableIntStateOf(0) }
    // 退到后台再回来时立即按当前时间刷新，并重新对齐计时，避免进度停在退后台前
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.value = LocalDateTime.now()
                resumeKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(secondsTick, resumeKey) {
        state.value = LocalDateTime.now()
        while (true) {
            val current = LocalDateTime.now()
            val wait = if (secondsTick) {
                // 最后一分钟按秒刷新：对齐到整秒再加一点余量
                1_000L - (current.nano / 1_000_000L) + 20L
            } else {
                60_000L - (current.second * 1000L + current.nano / 1_000_000L) + 40L
            }
            delay(wait)
            state.value = LocalDateTime.now()
        }
    }
    return state
}

/**
 * 旧版 ScalingLazyColumn 那种连续的鱼眼：
 * 屏幕中线上的条目最大，越往上下两端缩得越小，同时轻轻淡出。
 *
 * M3 默认的 ResponsiveTransformationSpec 只在上下过渡区里做变换，条目偏高时
 * 几乎整屏都停在 1.0×，看不出「中间放大、上下缩小」；这里按条目中心到
 * 屏幕中线的距离连续计算缩放，高度变换与图层缩放用同一个函数，排布不会错位。
 *
 * 曲线取 d^1.1 的近线性变化：中线 1.08×、上下边缘 0.72×。之前方表因为
 * 圆屏判断没套上变换，所以 1.08 / 0.72 这组参数其实一直没在方表上出现过；
 * 1.12 / 0.52 在方表上又缩得太狠，边缘文字偏小，这里回调到温和的一档。
 */
private object FisheyeSpec : TransformationSpec {
    private fun distance(progress: TransformingLazyColumnItemScrollProgress): Float {
        if (progress.isUnspecified) return 1f
        val center = (progress.topOffsetFraction + progress.bottomOffsetFraction) / 2f
        return (abs(center - 0.5f) * 2f).coerceIn(0f, 1f)
    }

    private fun scaleAt(d: Float): Float {
        val eased = d.pow(1.1f)
        return 1.08f - 0.36f * eased
    }

    override fun getTransformedHeight(
        measuredHeight: Int,
        scrollProgress: TransformingLazyColumnItemScrollProgress
    ): Int = (measuredHeight * scaleAt(distance(scrollProgress))).roundToInt().coerceAtLeast(1)

    override fun GraphicsLayerScope.applyContentTransformation(
        scrollProgress: TransformingLazyColumnItemScrollProgress
    ) = Unit

    override fun GraphicsLayerScope.applyContainerTransformation(
        scrollProgress: TransformingLazyColumnItemScrollProgress
    ) {
        if (scrollProgress.isUnspecified) return
        val d = distance(scrollProgress)
        val scale = scaleAt(d)
        compositingStrategy = CompositingStrategy.Offscreen
        translationY = -size.height * (1f - scale) / 2f
        scaleX = scale
        scaleY = scale
        alpha = 1f - 0.24f * d
    }

    override fun TransformedContainerPainterScope.createTransformedContainerPainter(
        painter: Painter,
        shape: Shape,
        border: BorderStroke?
    ): Painter = painter
}

/**
 * Wear M3 鱼眼列表的作用域：和原来的 ScalingLazyListScope 一样写 `item {}` / `items()`，
 * 内部给每一项套上 TransformingLazyColumn 的高度变换和缩放，滚到表盘边缘自然变小。
 */
class JieluListScope internal constructor(
    private val scope: TransformingLazyColumnScope,
    private val spec: TransformationSpec?
) {
    fun item(key: Any? = null, content: @Composable () -> Unit) {
        scope.item(key = key) {
            JieluItemFrame(spec, content)
        }
    }

    fun items(count: Int, key: ((Int) -> Any)? = null, content: @Composable (Int) -> Unit) {
        scope.items(count = count, key = key) { index ->
            JieluItemFrame(spec) { content(index) }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.JieluItemFrame(
    spec: TransformationSpec?,
    content: @Composable () -> Unit
) {
    // 关掉鱼眼时退回普通列表：只占满宽度，不做高度变换也不缩放
    val modifier = if (spec == null) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
            .graphicsLayer {
                with(spec) { applyContainerTransformation(scrollProgress) }
            }
    }
    Box(modifier) { content() }
}

/** 列表是否启用鱼眼：WearApp 按设置提供；预览 / 测试里默认开启。 */
val LocalFisheye = staticCompositionLocalOf { true }

/**
 * 圆表上的标准滚动容器。
 *
 * 换成 Wear Material 3 的 [TransformingLazyColumn]：越靠近屏幕边缘的条目越小越淡，
 * 像 Wraive 那样有鱼眼纵深；滚动条用 Wear M3 的 [ScrollIndicator]（ScreenScaffold 默认）。
 */
@Composable
fun ScrollColumn(
    state: TransformingLazyColumnState,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 26.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(4.dp),
    content: JieluListScope.() -> Unit
) {
    // ScreenScaffold 默认用 Wear M3 的 ScrollIndicator（和 Wraive 同一个），
    // 同时负责和 AppScaffold 协作，滚动时收起顶部时间
    ScreenScaffold(
        scrollState = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding
    ) { padding ->
        val fisheye = LocalFisheye.current
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            verticalArrangement = verticalArrangement,
            contentPadding = padding,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            with(JieluListScope(this, if (fisheye) FisheyeSpec else null)) { content() }
        }
    }
}

/** 进度环的样式，两端设置里共用同一组 key。 */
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

    fun labelOf(key: String): String = all.firstOrNull { it.first == key }?.second ?: "圆弧"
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
    trackColor: Color = JieluColors.SurfaceHigh,
    style: String = RingStyles.ARC
) {
    // 只有会动的样式才开无限动画；圆弧 / 静态波浪环平时零帧开销，照顾低端表
    val animated = style == RingStyles.FLOW || style == RingStyles.LIQUID
    val phase: State<Float> = if (animated) {
        rememberInfiniteTransition(label = "ring-wave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
            label = "ring-phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Canvas(modifier = modifier) {
        val width = stroke.toPx()
        val inset = width / 2f + 3.dp.toPx()
        val diameter = min(size.width, size.height) - inset * 2f
        if (diameter <= 0f) return@Canvas
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = diameter / 2f
        val value = progress().coerceIn(0f, 1f)
        val turn = phase.value * 2f * PI.toFloat()

        // 圆弧 / 波浪环 / 波浪动效共用同一段弧线；差别只在是否沿半径叠加正弦波、是否流动
        if (style == RingStyles.WAVY || style == RingStyles.FLOW) {
            val amp = width * 0.52f
            val waves = 13f
            fun wavyPath(fromDeg: Float, sweepDeg: Float, progressOnly: Boolean): Path {
                val path = Path()
                if (sweepDeg <= 0.5f) return path
                val steps = maxOf(20, (sweepDeg / 3f).toInt()).coerceAtMost(160)
                for (i in 0..steps) {
                    val frac = i / steps.toFloat()
                    val deg = fromDeg + sweepDeg * frac
                    val rad = Math.toRadians(deg.toDouble())
                    // 波浪环不流动；波浪动效沿圆周跑
                    val wobble = sin(rad.toFloat() * waves - (if (style == RingStyles.FLOW) turn else 0f)) * amp
                    val r = radius + wobble
                    val x = center.x + kotlin.math.cos(rad).toFloat() * r
                    val y = center.y + kotlin.math.sin(rad).toFloat() * r
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                return path
            }
            drawPath(
                wavyPath(-90f, 360f, false),
                trackColor,
                style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (value > 0.002f) {
                drawPath(
                    wavyPath(-90f, 360f * value, true),
                    color,
                    style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            return@Canvas
        }

        if (style == RingStyles.LIQUID) {
            // 液面：外圈淡轨道 + 圆内从底部涨到当前进度的两层波浪
            drawCircle(
                color = trackColor,
                radius = radius,
                center = center,
                style = Stroke(width = width * 0.55f)
            )
            if (value <= 0.004f) return@Canvas
            val inner = radius - width * 0.5f
            val circle = Path().apply {
                addOval(Rect(center.x - inner, center.y - inner, center.x + inner, center.y + inner))
            }
            val level = center.y + inner - 2f * inner * value
            val amp = inner * 0.075f
            val waveLen = inner * 1.1f
            fun surfacePath(yOffset: Float, shift: Float): Path {
                val path = Path()
                val stepsN = 40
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
                drawPath(surfacePath(0f, 0f), color.copy(alpha = 0.32f))
                drawPath(surfacePath(width * 0.35f, 1.6f), color.copy(alpha = 0.18f))
            }
            return@Canvas
        }

        // 圆弧：原来的样式
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = width, cap = StrokeCap.Round)
        )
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

val LocalLoadingColor = androidx.compose.runtime.staticCompositionLocalOf<Color?> { null }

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


/**
 * M3E 的不规则实心加载动画：去掉圆形，只在圆角方形、三角形、五边形、六边形之间切换；
 * 平时缓慢旋转，每过 1 秒快速旋转一圈，并用渐变融合的方式变形到下一个图形。
 *
 * 保留原来的签名（modifier / diameter / stroke），调用处不用改；
 * 全部在 Canvas 里画，动画在绘制阶段读取，低端表上也只重绘这一小块。
 */
@Composable
fun LoadingRing(
    modifier: Modifier = Modifier,
    diameter: Dp = 22.dp,
    @Suppress("UNUSED_PARAMETER") stroke: Dp = 2.5.dp
) {
    val accent = LocalLoadingColor.current ?: MaterialTheme.colorScheme.primary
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
    Canvas(modifier = modifier.size(diameter)) {
        val half = min(size.width, size.height) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val shapeA = shapeIndex % LOADING_SHAPES
        val shapeB = (shapeIndex + 1) % LOADING_SHAPES
        val blend = LoadingBlend.transform(morph.value.coerceIn(0f, 1f))
        val base = half * 0.72f
        val pathA = buildLoadingPath(shapeA, center, base, 1f)
        val pathB = buildLoadingPath(shapeB, center, base, 0.88f + 0.12f * blend)
        rotate(baseSpin * 360f + quickSpin.value * 360f, pivot = center) {
            if (blend <= 0.001f) {
                drawPath(pathA, accent)
            } else if (blend >= 0.999f) {
                drawPath(pathB, accent)
            } else {
                drawPath(pathA, accent.copy(alpha = 1f - blend))
                drawPath(pathB, accent.copy(alpha = blend))
            }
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

/**
 * 左滑露出「更改 / 删除」的列表项，和 Wraive 一样用 Wear M3 的 [SwipeToReveal]。
 *
 * 删除不在这里直接执行：只把 [RevealState] 交给调用方打开确认框，
 * 确认框关掉/确认后再由页面收回收起状态，避免滑到一半条目被移除导致动画错位。
 */
@Composable
fun SwipeActionRow(
    onEdit: (() -> Unit)?,
    onRequestDelete: (RevealState) -> Unit,
    modifier: Modifier = Modifier,
    listState: TransformingLazyColumnState? = null,
    content: @Composable () -> Unit
) {
    val revealState = rememberRevealState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(listState?.isScrollInProgress) {
        if (listState?.isScrollInProgress == true && revealState.currentValue != RevealValue.Covered) {
            revealState.animateTo(RevealValue.Covered)
        }
    }
    SwipeToReveal(
        revealState = revealState,
        revealDirection = RevealDirection.RightToLeft,
        onSwipePrimaryAction = { onRequestDelete(revealState) },
        primaryAction = {
            PrimaryActionButton(
                onClick = { onRequestDelete(revealState) },
                icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                text = { Text("删除") },
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        },
        secondaryAction = if (onEdit != null) {
            {
                SecondaryActionButton(
                    onClick = {
                        scope.launch {
                            revealState.snapTo(RevealValue.Covered)
                            onEdit()
                        }
                    },
                    icon = { Icon(Icons.Filled.Edit, contentDescription = "更改") }
                )
            }
        } else {
            null
        },
        modifier = modifier
    ) {
        content()
    }
}

/** Wraive 同款确认框：Wear M3 AlertDialog，确认是红色删除图标、取消是关闭图标。 */
@Composable
fun ConfirmDeleteDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmLabel: String = "确认删除",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = onConfirm,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Icon(Icons.Filled.Delete, contentDescription = confirmLabel)
            }
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "取消")
            }
        }
    )
}


/** Wraive 风格的普通确认弹窗（非删除类高风险操作），确认按钮用主色。 */
@Composable
fun ConfirmActionDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = onConfirm,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Filled.Check, contentDescription = confirmLabel)
            }
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "取消")
            }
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
