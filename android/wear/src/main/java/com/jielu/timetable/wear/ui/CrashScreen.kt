package com.jielu.timetable.wear.ui

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.jielu.timetable.wear.data.CrashCenter
import com.jielu.timetable.wear.data.CrashReport

/** 手表端错误报告页：Wraive 风格，精简文字 + 可滚动日志，可退出或清除恢复。 */
@Composable
fun CrashReportScreen(report: CrashReport) {
    val context = LocalContext.current
    ScrollColumn(
        state = rememberTransformingLazyColumnState(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 24.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "应用出错了", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = report.time,
                    style = MaterialTheme.typography.bodyExtraSmall,
                    color = JieluColors.Muted,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Text(
                text = "错误报告：${report.summary}",
                style = MaterialTheme.typography.bodyExtraSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text(
                text = report.detail,
                style = MaterialTheme.typography.bodyExtraSmall,
                fontFamily = FontFamily.Monospace,
                color = JieluColors.Muted,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text(
                text = "日志",
                style = MaterialTheme.typography.bodyExtraSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text(
                text = report.log.ifBlank { "（暂无日志）" },
                style = MaterialTheme.typography.bodyExtraSmall,
                fontFamily = FontFamily.Monospace,
                color = JieluColors.Muted,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("退出应用") },
                secondaryLabel = { Text("关闭节律") },
                onClick = { (context as? Activity)?.finishAffinity() },
                colors = ChipDefaults.primaryChipColors()
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                label = { Text("清除报告并继续") },
                secondaryLabel = { Text("删除错误报告，恢复正常界面") },
                onClick = { CrashCenter.clear(context) },
                colors = ChipDefaults.secondaryChipColors()
            )
        }
    }
}
