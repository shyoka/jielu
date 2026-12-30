package com.jielu.timetable.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jielu.timetable.BuildConfig
import com.jielu.timetable.data.ScheduleData
import com.jielu.timetable.data.ScheduleStore
import com.jielu.timetable.data.UiPrefs

@Composable
fun SettingsScreen(
    data: ScheduleData?,
    prefs: UiPrefs,
    onOpen: (SheetHost) -> Unit,
    onToast: (String) -> Unit,
    onScrollActive: (Boolean) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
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
                    Text("按类型收进二级菜单，互不干扰。", color = scheme.onSurfaceVariant, fontSize = 14.sp)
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
                Section("外观与课表") {
                    Column {
                        SettingRow(
                            Icons.Filled.Settings,
                            "外观与显示",
                            "配色 · 深浅 · 进度条样式 · 今日列表"
                        ) { onOpen(SheetHost.Appearance) }
                        SettingRow(
                            Icons.Filled.List,
                            "课表与作息",
                            if (data == null) "课程管理 · 调休 · 作息 · 学期 · 备份"
                            else "${data.courses.size} 门课 · ${data.periods.size} 节作息 · ${data.adjustments.size} 条调整"
                        ) { onOpen(SheetHost.ScheduleHub) }
                    }
                }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 2)) {
                Section("设备与更新") {
                    Column {
                        SettingRow(Icons.Filled.Share, "手表与同步", "发送课表到手表 · 下载手表版") {
                            onOpen(SheetHost.WatchHub)
                        }
                        SettingRow(
                            Icons.Filled.Refresh,
                            "更新与关于",
                            "v${BuildConfig.VERSION_NAME} · 检查更新 · 更新日志 · 关于"
                        ) { onOpen(SheetHost.AboutHub) }
                    }
                }
            }
        }

        item {
            Box(Modifier.fillMaxWidth().m3eScrollItem(listState, 3)) {
                Section("调试") {
                    Column {
                        SettingRow(
                            Icons.Filled.Star,
                            "调试中心",
                            "动画实验室 · 交互测试 · 新手引导"
                        ) { onOpen(SheetHost.Debug) }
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
                    .m3eScrollItem(listState, 4)
                    .clickable { onOpen(SheetHost.Changelog) }
                    .padding(vertical = 4.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .clip(RoundedCornerShape(50))
                .background(scheme.surfaceContainerHigh)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant)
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
