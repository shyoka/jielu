package com.jielu.timetable.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jielu.timetable.data.CrashCenter
import com.jielu.timetable.data.CrashReport

/** 全局错误报告页：所有页面渲染被取消后展示错误详情、最近日志与退出/恢复操作。 */
@Composable
fun CrashReportScreen(report: CrashReport) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "应用出错了",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${report.time} · 已暂停所有页面渲染，下面保留了错误报告与最近日志。",
            fontSize = 12.sp,
            color = scheme.onSurfaceVariant
        )
        WavyDivider(
            modifier = Modifier
                .padding(top = 8.dp)
                .height(8.dp)
                .fillMaxWidth(0.35f),
            color = scheme.primary.copy(alpha = 0.65f),
            amplitude = 1.8.dp,
            wavelength = 10.dp,
            strokeWidth = 2.dp
        )
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(scheme.surfaceContainer)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            Text("错误报告", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${report.summary}\n\n${report.detail}",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                fontFamily = FontFamily.Monospace,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(14.dp))
            Text("日志", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = report.log.ifBlank { "（暂无日志）" },
                fontSize = 11.sp,
                lineHeight = 16.sp,
                fontFamily = FontFamily.Monospace,
                color = scheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { clipboard.setText(AnnotatedString(report.fullText())) },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f)
            ) { Text("复制报告", fontSize = 13.sp) }
            Button(
                onClick = { (context as? Activity)?.finishAffinity() },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f)
            ) { Text("退出应用", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { CrashCenter.clear(context) },
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("清除报告并继续", fontSize = 13.sp) }
    }
}
