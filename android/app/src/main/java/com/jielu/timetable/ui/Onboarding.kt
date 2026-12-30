package com.jielu.timetable.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jielu.timetable.BuildConfig
import com.jielu.timetable.data.AppPrefs
import com.jielu.timetable.data.ReleaseNote
import com.jielu.timetable.data.ReleaseNotes
import com.jielu.timetable.data.UiPrefs

/**
 * 手机端新手引导：初次启动或更新后出现一次，走完才进主界面。
 *
 * 四步：欢迎 → 选颜色 → 选进度条样式 → 不显示已上完的课程。
 * 每一步改完就写进偏好，最后一步点「完成」才记下本版本已看过；
 * 调试中心里可以重置再走一遍。
 */
@Composable
fun PhoneOnboarding(prefs: UiPrefs, onDone: () -> Unit) {
    // 0 表示还没走过引导（首次启动）；非 0 且不等于当前 versionCode 表示版本更新
    val previous = prefs.onboardingVersion
    val isUpdate = previous != 0 && previous != BuildConfig.VERSION_CODE
    val notes = if (isUpdate) ReleaseNotes.since(previous) else emptyList()
    // 版本更新时，引导走完或跳过后还要再看一页更新内容；首次启动没有这一页
    val whatsNew = isUpdate && notes.isNotEmpty()
    val whatsNewStep = 4
    var step by rememberSaveable { mutableIntStateOf(0) }
    val finishConfig: () -> Unit = { if (whatsNew) step = whatsNewStep else onDone() }
    // 只有版本更新才允许跳过；首次启动没有跳过按钮
    val skip: (() -> Unit)? = if (isUpdate) ({ if (whatsNew) step = whatsNewStep else onDone() }) else null

    BackHandler(enabled = step > 0) {
        if (step == whatsNewStep) onDone() else step -= 1
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                // M3E fade through：新页轻轻放大淡入，旧页淡出，不做左右滑动
                (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.94f)) togetherWith
                    (fadeOut(tween(100)) + scaleOut(tween(120), targetScale = 1.02f))
            },
            label = "phone-onboarding"
        ) { current ->
            Box(Modifier.fillMaxSize()) {
                when {
                    current == whatsNewStep -> OnboardingWhatsNew(
                        notes = notes,
                        onDone = onDone
                    )
                    current == 0 -> OnboardingIntro(
                        onNext = { step = 1 },
                        onSkip = skip,
                        updating = isUpdate
                    )
                    current == 1 -> OnboardingColor(
                        prefs = prefs,
                        onNext = { step = 2 },
                        onBack = { step = 0 },
                        onSkip = skip
                    )
                    current == 2 -> OnboardingRing(
                        prefs = prefs,
                        onNext = { step = 3 },
                        onBack = { step = 1 },
                        onSkip = skip
                    )
                    else -> OnboardingFinishedCourses(
                        prefs = prefs,
                        onBack = { step = 2 },
                        onDone = finishConfig,
                        onSkip = skip,
                        finishLabel = if (whatsNew) "完成，查看更新内容" else "完成，进入节律"
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingWhatsNew(
    notes: List<ReleaseNote>,
    onDone: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = "发现新版本",
            color = scheme.primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "这一版更新了什么",
            color = scheme.onBackground,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.SemiBold
        )
        WavyDivider(
            modifier = Modifier
                .padding(top = 10.dp)
                .width(64.dp),
            color = scheme.primary.copy(alpha = 0.72f),
            amplitude = 2.dp,
            wavelength = 11.dp,
            strokeWidth = 2.2.dp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "版本 ${BuildConfig.VERSION_NAME} · 相对于上一版本的更新内容",
            color = scheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            notes.forEach { note ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(scheme.surfaceContainer)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (notes.size > 1) {
                        Text(
                            text = "版本 ${note.versionName}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary
                        )
                    }
                    note.items.forEach { item ->
                        Row {
                            Box(
                                Modifier
                                    .padding(top = 6.dp)
                                    .size(8.dp)
                                    .clip(OrganicShapes.cookie9)
                                    .background(scheme.primary)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = item,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            }
            Text(
                text = "以上都能在设置里随时调整，现在可以进入节律了。",
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
        Column(
            modifier = Modifier.padding(bottom = 22.dp)
        ) {
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("进入节律", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun OnboardingScaffold(
    step: Int,
    eyebrow: String,
    title: String,
    subtitle: String,
    onSkip: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
    footer: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        StepDots(step, onSkip)
        Spacer(Modifier.height(20.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = eyebrow,
                color = scheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = scheme.onBackground,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold
            )
            WavyDivider(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .width(64.dp),
                color = scheme.primary.copy(alpha = 0.72f),
                amplitude = 2.dp,
                wavelength = 11.dp,
                strokeWidth = 2.2.dp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = subtitle,
                color = scheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
            Spacer(Modifier.height(20.dp))
            content()
            Spacer(Modifier.height(16.dp))
        }
        Column(
            modifier = Modifier.padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = footer
        )
    }
}

@Composable
private fun StepDots(step: Int, onSkip: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(4) { index ->
            val active = index == step
            val done = index < step
            Box(
                modifier = Modifier
                    .size(if (active) 20.dp else 10.dp)
                    // MD3E 有机形状：当前步骤是九瓣曲奇，其余是小圆点
                    .clip(if (active) OrganicShapes.cookie9 else CircleShape)
                    .background(
                        when {
                            active -> scheme.primary
                            done -> scheme.primary.copy(alpha = 0.45f)
                            else -> scheme.outlineVariant
                        }
                    )
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "${step + 1} / 4",
            color = scheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        if (onSkip != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = "跳过",
                color = scheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(scheme.primaryContainer.copy(alpha = 0.7f))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun StepButtons(
    nextLabel: String,
    onBack: (() -> Unit)?,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(0.38f)
                    .height(52.dp)
            ) {
                Text("上一步", fontSize = 15.sp)
            }
        }
        Button(
            onClick = onNext,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .weight(if (onBack != null) 0.62f else 1f)
                .height(52.dp)
        ) {
            Text(nextLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/* ---------- 1. 欢迎 ---------- */

@Composable
private fun OnboardingIntro(
    onNext: () -> Unit,
    onSkip: (() -> Unit)? = null,
    updating: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    OnboardingScaffold(
        step = 0,
        eyebrow = if (updating) "节律 · 版本更新" else "节律 · 第一次见面",
        title = if (updating) "顺手再调一下偏好" else "把节奏调成你喜欢的样子",
        subtitle = "先挑颜色和进度条样式，再决定要不要收起已经上完的课。不用纠结，之后都能在设置里随时改。",
        onSkip = onSkip,
        content = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .clip(OrganicShapes.clover)
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "节律",
                        color = scheme.onPrimaryContainer,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 22.dp)
                        .size(42.dp)
                        .clip(OrganicShapes.cookie9)
                        .background(scheme.secondaryContainer)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 26.dp, bottom = 10.dp)
                        .size(30.dp)
                        .clip(OrganicShapes.flower)
                        .background(scheme.primary.copy(alpha = 0.28f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 46.dp, bottom = 24.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(scheme.secondary.copy(alpha = 0.55f))
                )
            }
        },
        footer = {
            Button(
                onClick = onNext,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text("开始设置", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = if (updating) "四步 · 半分钟 · 可随时跳过" else "四步 · 半分钟 · 随时可改",
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

/* ---------- 2. 主题色 ---------- */

@Composable
private fun OnboardingColor(
    prefs: UiPrefs,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val supportsDynamic = android.os.Build.VERSION.SDK_INT >= 31
    OnboardingScaffold(
        step = 1,
        onSkip = onSkip,
        eyebrow = "第 1 步 · 颜色",
        title = "选一个顺眼的颜色",
        subtitle = "可以跟随壁纸动态取色，也可以从多套柔和配色里挑一套。深浅模式会继续跟着系统走。",
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("跟随壁纸取色", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        if (supportsDynamic) "Android 12+ · Material You 动态配色"
                        else "需要 Android 12 及以上",
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.dynamicColor && supportsDynamic,
                    enabled = supportsDynamic,
                    onCheckedChange = { AppPrefs.setDynamicColor(it) }
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "主题颜色" + if (prefs.dynamicColor && supportsDynamic) "（已跟随壁纸）" else "",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (prefs.dynamicColor && supportsDynamic) scheme.onSurfaceVariant else scheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Palettes.all.chunked(5).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { palette ->
                            val active = !prefs.dynamicColor && palette.key == prefs.palette
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        AppPrefs.setDynamicColor(false)
                                        AppPrefs.setPalette(palette.key)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(OrganicShapes.cookie9)
                                        .background(palette.seed.copy(alpha = if (prefs.dynamicColor) 0.45f else 1f))
                                        .then(
                                            if (active) {
                                                Modifier.border(3.dp, scheme.onSurface, OrganicShapes.cookie9)
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (active) {
                                        Box(
                                            Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = palette.label,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) scheme.primary else scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        footer = { StepButtons(nextLabel = "下一步", onBack = onBack, onNext = onNext) }
    )
}

/* ---------- 3. 进度条样式 ---------- */

@Composable
private fun OnboardingRing(
    prefs: UiPrefs,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    OnboardingScaffold(
        step = 2,
        onSkip = onSkip,
        eyebrow = "第 2 步 · 进度条",
        title = "上课进度想怎么看",
        subtitle = "四种样式随时能换。选中上面立刻播放一段，看看它动起来的样子。",
        content = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(scheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                    WaveProgressRing(
                        progress = 0.68f,
                        color = scheme.primary,
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 12.dp,
                        restartKey = prefs.ringStyle,
                        style = prefs.ringStyle
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("68%", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        Text("进行中", fontSize = 11.sp, color = scheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RingStyles.all.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (key, label) ->
                            val active = prefs.ringStyle == key
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        if (active) scheme.secondaryContainer else scheme.surfaceContainerHigh
                                    )
                                    .clickable { AppPrefs.setRingStyle(key) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) scheme.onSecondaryContainer else scheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = ringStyleSummary(key),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (active) {
                                        scheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        scheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        footer = { StepButtons(nextLabel = "下一步", onBack = onBack, onNext = onNext) }
    )
}

private fun ringStyleSummary(key: String): String = when (key) {
    RingStyles.WAVY -> "圆环起伏成波浪"
    RingStyles.FLOW -> "波纹沿圆环流动"
    RingStyles.LIQUID -> "圆内液面涨到进度"
    else -> "顺滑的进度弧线"
}

/* ---------- 4. 不显示已上完的课程 ---------- */

@Composable
private fun OnboardingFinishedCourses(
    prefs: UiPrefs,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onSkip: (() -> Unit)? = null,
    finishLabel: String = "完成，进入节律"
) {
    val scheme = MaterialTheme.colorScheme
    OnboardingScaffold(
        step = 3,
        onSkip = onSkip,
        eyebrow = "第 3 步 · 今日列表",
        title = "上完的课要不要收起",
        subtitle = "开启后，今天已经下课的课会从列表里收起来，只留下正在上、还没上的课。之后可以在设置里随时改。",
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(OrganicShapes.cookie9)
                            .background(scheme.primary)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "高等数学",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.alpha(if (prefs.hideFinished) 0.45f else 1f)
                        )
                        Text(
                            text = "08:00 – 09:40 · 已上完",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.alpha(if (prefs.hideFinished) 0.45f else 1f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.surfaceContainerHighest)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (prefs.hideFinished) "已收起" else "会显示",
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                WavyDivider(
                    modifier = Modifier.fillMaxWidth(),
                    color = scheme.onSurfaceVariant.copy(alpha = 0.28f),
                    amplitude = 1.4.dp,
                    wavelength = 12.dp,
                    strokeWidth = 1.5.dp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(OrganicShapes.cookie9)
                            .background(scheme.secondary)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("线性代数", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("10:00 – 11:40 · 还没开始", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.secondaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "会显示",
                            fontSize = 11.sp,
                            color = scheme.onSecondaryContainer
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(scheme.surfaceContainerHigh)
                    .clickable { AppPrefs.setHideFinished(!prefs.hideFinished) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("不显示已上完的课程", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        if (prefs.hideFinished) "今日列表只留还没上完的课" else "今日列表仍显示全部课程",
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.hideFinished,
                    onCheckedChange = { AppPrefs.setHideFinished(it) }
                )
            }
        },
        footer = {
            StepButtons(nextLabel = finishLabel, onBack = onBack, onNext = onDone)
        }
    )
}
