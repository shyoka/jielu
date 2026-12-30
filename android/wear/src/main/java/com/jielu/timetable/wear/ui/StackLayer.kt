package com.jielu.timetable.wear.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.util.lerp
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 二级及以下的页面栈，作为独立的一层盖在 Pager 之上。
 *
 * 转场按 Wraive 使用的 Wear 导航（SwipeDismissableNavHost）来做：
 *
 * - **进入 / 弹出**：新页面从 0.75× 放大到 1×、透明度 0.1→1，耗时 400ms，
 *   用 standard 曲线（0.4, 0, 0.2, 1）分「缩放」「淡入」两段推进；同时叠一层
 *   7% 白色闪光（Wear 打开新页面时的 flash）。背景原样不动，不再整页平移。
 * - **预测式返回**：和 Wear 的 SwipeToDismissBox 一样，向右拖时当前页缩到 0.7×
 *   并稍微往右挤，圆屏收成圆形、叠加最多 30% 的黑色内容遮罩；背景页同时从 50%
 *   压暗渐变到 0。松手超过一半进度就完成返回，否则按 200ms LinearOutSlowInEasing 弹回。
 * - **系统预测返回**（Android 14+）：交给 PredictiveBackHandler，系统手势的进度直接
 *   驱动同一个缩放/遮罩效果，手感和上面前景拖动一致。
 *
 * 页面栈里的所有页面仍按索引保留在组合里（深层透明隐藏），推入 / 返回不会重建
 * 页面状态，列表滚动位置、输入内容都能保住。
 */
@Composable
fun <T : Any> StackLayer(
    stack: List<T>,
    progress: Animatable<Float, AnimationVector1D>,
    onPop: () -> Unit,
    onClear: () -> Unit,
    canPop: Boolean = true,
    content: @Composable (value: T, back: () -> Unit, exit: () -> Unit) -> Unit
) {
    val top = stack.lastOrNull() ?: return
    val scope = rememberCoroutineScope()
    val isRound = LocalConfiguration.current.isScreenRound

    // 记住上一次的层数，用来判断这次是「进」还是「原地换」
    var lastSize by remember { mutableIntStateOf(stack.size) }
    // 退场动画途中挡住重复触发
    var leaving by remember { mutableStateOf(false) }
    // true：正在拖动 / 退场，按 Wear 的 swipe-to-dismiss 渲染；false：进场按缩放淡入渲染
    var swiping by remember { mutableStateOf(false) }

    LaunchedEffect(stack.size, top) {
        val grew = stack.size > lastSize
        lastSize = stack.size
        if (grew) {
            // 进下一级：从 0.75× 淡入放大，Wraive 同款
            swiping = false
            progress.snapTo(0f)
            progress.animateTo(1f, EnterSpec)
        } else if (progress.value < 0.999f && !swiping) {
            // 首次打开，或拖动被打断后复位
            progress.animateTo(1f, EnterSpec)
        }
    }

    // 页面里的返回按钮、硬件返回键、右滑手势最终都走这里
    val requestBack: () -> Unit = {
        if (canPop && !leaving) {
            leaving = true
            swiping = true
            scope.launch {
                try {
                    progress.animateTo(0f, SwipeSpec)
                    // 只剩这一级时，退回后 Pager 就是背景，进度留在 0 正好
                    if (stack.size > 1) {
                        progress.snapTo(1f)
                        swiping = false
                    }
                    onPop()
                } finally {
                    leaving = false
                }
            }
        }
    }

    val requestExit: () -> Unit = {
        if (!leaving) {
            leaving = true
            swiping = true
            scope.launch {
                try {
                    progress.animateTo(0f, SwipeSpec)
                    onClear()
                } finally {
                    leaving = false
                }
            }
        }
    }

    BackHandler(enabled = canPop) { requestBack() }

    // Android 14+ 的系统预测式返回：系统手势进度直接驱动同一套缩放 / 遮罩效果
    if (canPop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        PredictiveBackHandler(enabled = !leaving) { events ->
            if (!canPop || leaving) return@PredictiveBackHandler
            swiping = true
            try {
                events.collect { event ->
                    val target = (1f - event.progress).coerceIn(0f, 1f)
                    progress.snapTo(target)
                }
                // 松手确认返回：把剩下的一段滑完再弹栈
                leaving = true
                try {
                    progress.animateTo(0f, SwipeSpec)
                    if (stack.size > 1) {
                        progress.snapTo(1f)
                        swiping = false
                    }
                    onPop()
                } finally {
                    leaving = false
                }
            } catch (cancel: CancellationException) {
                // 手势取消（往回滑 / 松手不够远）：弹回原位
                scope.launch {
                    if (!leaving) {
                        progress.animateTo(1f, SwipeSpec)
                        swiping = false
                    }
                }
                throw cancel
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 手势挂在不会位移的外层，拖动时坐标才稳定
            .pointerInput(stack.size, canPop) {
                // 最底层的引导页不允许右滑退出，必须走完流程
                if (!canPop) return@pointerInput
                // 在 Initial 阶段先看手指方向：只接管向右滑（返回），
                // 左滑 / 竖滑完全不消费，留给列表里的左滑选项和滚动。
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var tracking = false
                    var totalDx = 0f
                    var totalDy = 0f
                    val slop = viewConfiguration.touchSlop
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dx = change.positionChange().x
                        val dy = change.positionChange().y
                        if (!tracking) {
                            totalDx += dx
                            totalDy += dy
                            if (abs(totalDx) > slop || abs(totalDy) > slop) {
                                if (totalDx > 0f && abs(totalDx) > abs(totalDy) && !leaving) {
                                    tracking = true
                                    swiping = true
                                    change.consume()
                                    val delta = -totalDx / size.width.toFloat()
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        progress.snapTo((progress.value + delta).coerceIn(0f, 1f))
                                    }
                                } else if (abs(totalDx) > abs(totalDy)) {
                                    // 左滑交给子树（SwipeToReveal）
                                    break
                                } else {
                                    // 竖滑交给列表
                                    break
                                }
                            }
                        } else if (!leaving) {
                            change.consume()
                            swiping = true
                            val delta = -dx / size.width.toFloat()
                            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                progress.snapTo((progress.value + delta).coerceIn(0f, 1f))
                            }
                        }
                    }
                    if (tracking && !leaving) {
                        if (progress.value < 0.5f) {
                            requestBack()
                        } else {
                            scope.launch {
                                progress.animateTo(1f, SwipeSpec)
                                swiping = false
                            }
                        }
                    }
                }
            }
    ) {
        // 栈里只有这一级时，下面露出的是 Pager；滑动时给背景也铺一层背景遮罩
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (swiping) {
                        val swipe = (1f - progress.value).coerceIn(0f, 1f)
                        drawRect(Color.Black.copy(alpha = BackgroundScrimAlpha * (1f - swipe)))
                    }
                }
        )

        // 整个栈都留在同一个 key(index) 循环里渲染（更深的页透明保留）：
        // 推入 / 返回时原来的页面只是改变层级和透明度，Composable 的 key
        // 与传进去的回调实例都不变，列表滚动位置、输入状态都能保住，
        // 不会一进二级页再返回就跳回最顶上。
        val topIndex = stack.lastIndex
        for (index in 0..topIndex) {
            val entry = stack[index]
            val depth = topIndex - index
            val isTop = depth == 0
            key(index) {
                // 传给页面内容的是「每个槽位固定不变」的回调实例：
                // 页面在「当前级 / 上一级」之间换角色时参数实例不变，
                // 内部 remember（列表滚动位置、输入内容等）不会被重建。
                val isTopRef = rememberUpdatedState(isTop)
                val backRef = rememberUpdatedState(requestBack)
                val exitRef = rememberUpdatedState(requestExit)
                val pageBack: () -> Unit = remember {
                    { if (isTopRef.value) backRef.value() }
                }
                val pageExit: () -> Unit = remember {
                    { if (isTopRef.value) exitRef.value() }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            when {
                                depth > 1 -> alpha = 0f
                                isTop -> {
                                    val p = progress.value.coerceIn(0f, 1f)
                                    if (swiping) {
                                        // Wear 的 swipe-to-dismiss：缩到 0.7 并往右挤，
                                        // 滑过 70% 之后整体滑出屏幕
                                        val swipe = (1f - p).coerceIn(0f, 1f)
                                        val scale = lerp(1f, SHRINK_SCALE, swipe)
                                        val squeeze =
                                            ((1f - scale) * size.width / 2f).coerceAtLeast(0f)
                                        translationX = if (swipe <= 0.7f) {
                                            squeeze
                                        } else {
                                            lerp(
                                                squeeze,
                                                size.width,
                                                ((swipe - 0.7f) / 0.3f).coerceIn(0f, 1f)
                                            )
                                        }
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = 1f
                                        if (isRound && swipe > 0.001f) {
                                            shape = CircleShape
                                            clip = true
                                        } else {
                                            clip = false
                                        }
                                    } else {
                                        // 进场：0.75→1 缩放 + 0.1→1 淡入（Wraive 同款）
                                        val scaleProgress = EnterEasing.transform(
                                            (p / 0.75f).coerceIn(0f, 1f)
                                        )
                                        val alphaProgress = EnterEasing.transform(
                                            (p / 0.25f).coerceIn(0f, 1f)
                                        )
                                        val scale = lerp(0.75f, 1f, scaleProgress).coerceAtMost(1f)
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = lerp(0.1f, 1f, alphaProgress).coerceIn(0f, 1f)
                                        translationX = 0f
                                        clip = false
                                    }
                                }
                                else -> {
                                    // 背景页保持原样：Wraive 的背景不缩放
                                    scaleX = 1f
                                    scaleY = 1f
                                    alpha = 1f
                                }
                            }
                        }
                        .background(MaterialTheme.colorScheme.background)
                        .drawWithContent {
                            drawContent()
                            val p = progress.value.coerceIn(0f, 1f)
                            val swipe = (1f - p).coerceIn(0f, 1f)
                            when {
                                isTop && swiping -> {
                                    // 内容遮罩：最多 30% 黑
                                    val alpha = (swipe / 2f).coerceAtMost(ContentScrimMaxAlpha)
                                    if (alpha > 0f) {
                                        if (isRound) {
                                            drawCircle(Color.Black.copy(alpha = alpha))
                                        } else {
                                            drawRect(Color.Black.copy(alpha = alpha))
                                        }
                                    }
                                }
                                isTop && p < 1f -> {
                                    // 新页面打开时的白色闪光：7% → 0
                                    val eased = EnterEasing.transform(
                                        ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                                    )
                                    val alpha = lerp(0.07f, 0f, eased).coerceIn(0f, 1f)
                                    if (alpha > 0f) {
                                        if (isRound) {
                                            drawCircle(Color.White.copy(alpha = alpha))
                                        } else {
                                            drawRect(Color.White.copy(alpha = alpha))
                                        }
                                    }
                                }
                                depth == 1 && swiping -> {
                                    // 背景遮罩：0.5 → 0（随当前页滑走而变亮）
                                    val alpha = BackgroundScrimAlpha * (1f - swipe)
                                    if (alpha > 0f) drawRect(Color.Black.copy(alpha = alpha))
                                }
                            }
                        }
                ) {
                    // 被盖住的页面点不到，回调给空实现即可
                    content(entry, pageBack, pageExit)
                }
            }
        }
    }
}

/* Wraive（Wear 导航 SwipeDismissableNavHost）的转场参数 */
private val EnterEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
// 比 Wraive 的 400ms 再快一些（约 0.55×）：二级页点到即到，不再有拖沓感
private val EnterSpec = tween<Float>(durationMillis = 160, easing = LinearEasing)
private val SwipeSpec = tween<Float>(durationMillis = 100, easing = LinearOutSlowInEasing)
private const val SHRINK_SCALE = 0.7f
private const val ContentScrimMaxAlpha = 0.3f
private const val BackgroundScrimAlpha = 0.5f
