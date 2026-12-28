package com.jielu.timetable.ui

import kotlinx.coroutines.launch

import com.jielu.timetable.data.UpdateInfo

import com.jielu.timetable.data.UpdateChecker

import androidx.compose.runtime.setValue

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.runtime.mutableStateOf

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jielu.timetable.BuildConfig
import com.jielu.timetable.data.AppPrefs
import com.jielu.timetable.data.ScheduleData
import com.jielu.timetable.data.ScheduleStore
import com.jielu.timetable.data.UiPrefs
import com.jielu.timetable.data.WatchSender
import java.time.LocalDate

@Composable
fun SettingsScreen(
    data: ScheduleData?,
    prefs: UiPrefs,
    onOpen: (SheetHost) -> Unit,
    onToast: (String) -> Unit,
    onScrollActive: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateFound by remember { mutableStateOf<UpdateInfo?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(listState, onScrollActive) {
        snapshotFlow { listState.isScrollInProgress }.collect { onScrollActive(it) }
    }
    DisposableEffect(listState) {
        onDispose { onScrollActive(false) }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 0)) {
            Column {
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text("让节律更像你的节奏。", color = scheme.onSurfaceVariant, fontSize = 14.sp)
                WavyDivider(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .width(58.dp),
                    color = scheme.primary.copy(alpha = 0.72f),
                    amplitude = 1.8.dp,
                    wavelength = 10.dp,
                    strokeWidth = 2.dp
                )
            }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 1)) {
            Section("外观") {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val supportsDynamic = android.os.Build.VERSION.SDK_INT >= 31
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("跟随壁纸取色", fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
                    Text(
                        "主题颜色" + if (prefs.dynamicColor && supportsDynamic) "（已跟随壁纸）" else "",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (prefs.dynamicColor && supportsDynamic) scheme.onSurfaceVariant else scheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Palettes.all.forEach { palette ->
                            val active = !prefs.dynamicColor && palette.key == prefs.palette
                            // Typecho 的选中色板：放大 1.06 并轻轻转 10°
                            val stamp by animateFloatAsState(
                                targetValue = if (active) 1f else 0f,
                                animationSpec = tween(480, easing = M3ESpatial),
                                label = "palette-stamp"
                            )
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .graphicsLayer {
                                        rotationZ = 10f * stamp
                                        val scale = 1f + 0.06f * stamp
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    // MD3E 有机形状：色块用九瓣曲奇轮廓，不再是正圆
                                    .clip(OrganicShapes.cookie9)
                                    .background(palette.seed.copy(alpha = if (prefs.dynamicColor) 0.45f else 1f))
                                    .then(if (active) Modifier.border(3.dp, scheme.onSurface, OrganicShapes.cookie9) else Modifier)
                                    .clickable {
                                        AppPrefs.setDynamicColor(false)
                                        AppPrefs.setPalette(palette.key)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color.White))
                                }
                            }
                        }
                    }
                    Text("深浅模式", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    // MD3E 的连接式按钮组：三档收进同一颗胶囊里，选中项填色并加粗
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.surfaceContainerHighest)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("auto" to "跟随系统", "light" to "浅色", "dark" to "深色").forEach { (key, label) ->
                            val active = prefs.theme == key
                            val activeScale by animateFloatAsState(
                                targetValue = if (active) 1.03f else 1f,
                                animationSpec = tween(320, easing = M3ESpatial),
                                label = "theme-btn"
                            )
                            val bg by animateColorAsState(
                                targetValue = if (active) scheme.secondaryContainer else Color.Transparent,
                                animationSpec = tween(160, easing = M3EEffects),
                                label = "theme-bg"
                            )
                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = activeScale
                                        scaleY = activeScale
                                    }
                                    .clip(RoundedCornerShape(50))
                                    .background(bg)
                                    .clickable {
                                        AppPrefs.setTheme(key)
                                        onToast(
                                            when (key) {
                                                "auto" -> "已跟随系统"
                                                "light" -> "已切换为浅色"
                                                else -> "已切换为深色"
                                            }
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    label,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text("进度条样式", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    // 和深浅模式同一套连接式按钮组：圆弧 / 波浪环 / 波浪动效 / 液面
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(scheme.surfaceContainerHighest)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        RingStyles.all.forEach { (key, label) ->
                            val active = prefs.ringStyle == key
                            val activeScale by animateFloatAsState(
                                targetValue = if (active) 1.03f else 1f,
                                animationSpec = tween(320, easing = M3ESpatial),
                                label = "ring-btn"
                            )
                            val bg by animateColorAsState(
                                targetValue = if (active) scheme.secondaryContainer else Color.Transparent,
                                animationSpec = tween(160, easing = M3EEffects),
                                label = "ring-bg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = activeScale
                                        scaleY = activeScale
                                    }
                                    .clip(RoundedCornerShape(50))
                                    .background(bg)
                                    .clickable {
                                        AppPrefs.setRingStyle(key)
                                        onToast("进度条已切换为「$label」")
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (key == RingStyles.FLOW) "波浪动效" else label,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("最后一分钟显示秒", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(
                                "课程结束前 60 秒改用秒倒计时",
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.secondsLastMinute,
                            onCheckedChange = { AppPrefs.setSecondsLastMinute(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("不显示已上完的课程", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(
                                "今日列表里收起已经下课的课",
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.hideFinished,
                            onCheckedChange = {
                                AppPrefs.setHideFinished(it)
                                onToast(if (it) "已收起上完的课程" else "已显示全部课程")
                            }
                        )
                    }
                }
            }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 2)) {
            Section("我的课表") {
                Column {
                    SettingRow(Icons.Filled.List, "课程管理", "${data?.courses?.size ?: 0} 门课程") {
                        onOpen(SheetHost.Courses)
                    }
                    val adjustCount = data?.adjustments?.size ?: 0
                    SettingRow(
                        Icons.Filled.DateRange,
                        "调休与调课",
                        if (adjustCount > 0) "$adjustCount 条临时调整" else "临时调课、放假与补课"
                    ) { onOpen(SheetHost.Adjust) }
                    val periodList = data?.periods?.takeIf { it.isNotEmpty() } ?: emptyList()
                    SettingRow(
                        Icons.Filled.Refresh,
                        "作息时间",
                        if (periodList.isEmpty()) "还没有节次" else "${periodList.size} 节 · ${periodList[0].start} 开始"
                    ) { onOpen(SheetHost.Periods) }
                    val term = data?.term
                    SettingRow(
                        Icons.Filled.DateRange,
                        "学期设置",
                        if (term == null) "未设置" else "${term.start} · ${term.weeks} 周"
                    ) { onOpen(SheetHost.Term) }
                    SettingRow(Icons.Filled.Star, "备份与恢复", "导入、导出与备份") { onOpen(SheetHost.Backup) }
                }
            }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 3)) {
            Section("手表") {
                Column {
                    SettingRow(Icons.Filled.Share, "发送课表到手表", "蓝牙直连 · 不用登录") {
                        val payload = ScheduleStore.exportJson()
                        if (payload.isEmpty()) {
                            onToast("课表是空的")
                        } else {
                            onToast("正在发给手表…")
                            WatchSender.send(context, payload) { status ->
                                val message = when (status) {
                                    "ok" -> "课表已发送到手表"
                                    "no-node" -> "没找到手表，先在表上打开节律"
                                    "no-gms" -> "这台设备缺少 Google Play 服务"
                                    else -> "发送失败，检查蓝牙后再试"
                                }
                                onToast(message)
                            }
                        }
                    }
                    SettingRow(Icons.Filled.Star, "下载手表版", "Wear OS 3+ · 独立安装") {
                        openUrl(context, "https://github.com/shyoka/jielu/releases/latest")
                    }
                }
            }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 4)) {
            Section("调试") {
                Column {
                    SettingRow(
                        Icons.Filled.Notifications,
                        "调试中心",
                        "动画实验室 · 新手引导 · 实验选项"
                    ) { onOpen(SheetHost.Debug) }
                }
            }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 5)) {
            Section("更新") {
                Column {
                    SettingRow(
                        Icons.Filled.Refresh,
                        if (checking) "正在检查更新…" else "检查更新",
                        "当前 v${BuildConfig.VERSION_NAME} · 从 GitHub 核对最新版本"
                    ) {
                        if (!checking) {
                            checking = true
                            scope.launch {
                                val latest = UpdateChecker.fetchLatest()
                                checking = false
                                when {
                                    latest == null -> onToast("检查更新失败，请检查网络后重试")
                                    UpdateChecker.isNewer(latest.version, BuildConfig.VERSION_NAME) -> updateFound = latest
                                    else -> onToast("已是最新版本 v${BuildConfig.VERSION_NAME}")
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("自动检查更新", fontSize = 15.sp)
                            Text(
                                "进入软件时自动检查一次，超时不重试",
                                fontSize = 12.sp,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.autoCheckUpdate,
                            onCheckedChange = {
                                AppPrefs.setAutoCheckUpdate(it)
                                onToast(if (it) "已开启自动检查更新" else "已关闭自动检查更新")
                            }
                        )
                    }
                    SettingRow(Icons.Filled.Refresh, "版本更新记录", "查看历代版本更新内容") {
                        onOpen(SheetHost.Changelog)
                    }
                }
            }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 6)) {
            Section("关于") {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("节律", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            Text("为小屏和手表而生的课程表。", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                        }
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            fontSize = 13.sp,
                            color = scheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpen(SheetHost.Changelog) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    SettingRow(Icons.Filled.Person, "关于作者", "shyoka · WorkBuddy · 由 DeepSeek 和 MiniMax 编译") {
                        onOpen(SheetHost.About)
                    }
                    SettingRow(Icons.Filled.Lock, "隐私说明", "数据只在这台设备上") {
                        onToast("课程和偏好只保存在本机，不会上传。")
                    }
                    SettingRow(Icons.Filled.Star, "开源信息", "MIT · github.com/shyoka/jielu") {
                        openUrl(context, "https://github.com/shyoka/jielu")
                    }
                    SettingRow(Icons.Filled.Star, "开源项目使用说明", "UI 参考：Wraive · Material3Expressive--Typecho") {
                        onOpen(SheetHost.Credits)
                    }
                    SettingRow(Icons.Filled.Notifications, "意见反馈", "去 GitHub 提 issue") {
                        openUrl(context, "https://github.com/shyoka/jielu/issues")
                    }
                }
            }
            }
        }

        item {
            Text(
                "节律 ${BuildConfig.VERSION_NAME} · 数据只存在这台设备",
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .m3eScrollItem(listState, 7)
                    .clickable { onOpen(SheetHost.Changelog) }
                    .padding(vertical = 4.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
    updateFound?.let { info ->
        UpdateDialog(info = info, onDismiss = { updateFound = null })
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp)
        )
        WavyDivider(
            modifier = Modifier
                .padding(start = 6.dp, top = 3.dp, bottom = 7.dp)
                .width(26.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            amplitude = 1.4.dp,
            wavelength = 8.dp,
            strokeWidth = 1.6.dp
        )
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) { content() }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Typecho 的图标按钮：按下缩到 0.88 并轻轻歪一下，松手用空间弹簧弹回
    val iconScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = tween(160, easing = M3ESpatial),
        label = "setting-icon-scale"
    )
    val iconTilt by animateFloatAsState(
        targetValue = if (pressed) 8f else 0f,
        animationSpec = tween(320, easing = M3ESpatial),
        label = "setting-icon-tilt"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    rotationZ = iconTilt
                }
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
