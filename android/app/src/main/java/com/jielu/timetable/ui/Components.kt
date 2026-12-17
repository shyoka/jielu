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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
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

/**
 * 首页课程进度环：每次进入时从 0 长到当前进度，长出来的过程带一圈沿圆周传播的波浪，
 * 停稳后波浪衰减成一条平滑的圆弧。进度用 Canvas 直接画，不依赖布局。
 */
@Composable
fun WaveProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = color.copy(alpha = 0.16f),
    strokeWidth: Dp = 12.dp,
    restartKey: Any? = Unit
) {
    val animated = remember { Animatable(0f) }
    val wave = remember { Animatable(0f) }
    val latest = rememberUpdatedState(progress)
    val phase by rememberInfiniteTransition(label = "wave-phase").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "phase"
    )

    // 进入这一节课时从 0 长到当前进度，之后每分钟的小变化只做短补间，不重播
    LaunchedEffect(restartKey) {
        animated.snapTo(0f)
        wave.snapTo(1.0f)
        animated.animateTo(
            latest.value.coerceIn(0f, 1f),
            tween(1100, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))
        )
        wave.animateTo(0f, tween(900, easing = LinearEasing))
        snapshotFlow { latest.value.coerceIn(0f, 1f) }.collect { target ->
            animated.animateTo(target, tween(520, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)))
        }
    }

    // 每隔一会儿再来一次小波浪，进度不变，只是圆环表面荡一下
    LaunchedEffect(Unit) {
        while (true) {
            delay(6000)
            if (wave.value <= 0.02f) {
                wave.animateTo(0.7f, tween(300, easing = LinearEasing))
                wave.animateTo(0f, tween(1500, easing = LinearEasing))
            }
        }
    }

    Canvas(modifier) {
        val stroke = strokeWidth.toPx()
        val radius = (size.minDimension - stroke) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(trackColor, radius = radius, center = center, style = Stroke(stroke, cap = StrokeCap.Round))

        val p = animated.value
        if (p <= 0.004f) return@Canvas
        val sweep = 360f * p
        val steps = (sweep / 3f).toInt().coerceAtLeast(8)
        // 波幅压到半径方向不到 3dp：只是表面轻轻荡一下，不再把圆环拧成波浪线
        val amplitude = wave.value * stroke * 0.34f
        val path = Path()
        for (i in 0..steps) {
            val frac = i / steps.toFloat()
            val angle = -90f + sweep * frac
            val rad = Math.toRadians(angle.toDouble())
            val wobble = if (amplitude > 0.01f) {
                sin(rad * 6.5 - phase.toDouble()).toFloat() * amplitude * frac
            } else 0f
            val r = radius + wobble
            val x = center.x + cos(rad).toFloat() * r
            val y = center.y + sin(rad).toFloat() * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // 弧线末端的小圆点，让"走到哪了"更清楚
        val endRad = Math.toRadians((-90f + sweep).toDouble())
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
                        .clickable {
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
