package com.jielu.timetable.wear.data

import android.content.Context
import android.os.Build
import com.jielu.timetable.wear.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

data class CrashReport(
    val time: String,
    val summary: String,
    val log: String,
    val detail: String
) {
    fun fullText(): String = buildString {
        appendLine("时间：$time")
        appendLine("概要：$summary")
        appendLine()
        appendLine("===== 错误报告 =====")
        appendLine(detail)
        appendLine()
        appendLine("===== 日志 =====")
        appendLine(log.ifBlank { "（暂无日志）" })
    }
}

/**
 * 全局异常中心：
 * - 收集最近的操作日志；
 * - 未捕获异常时把错误报告写入文件，下次启动先展示错误报告页；
 * - 调试中心可以触发一次模拟崩溃，立即取消所有页面渲染并展示报告页。
 */
object CrashCenter {
    private const val FILE_NAME = "crash_report.json"
    private const val MAX_LOGS = 200
    private val logLines = ArrayDeque<String>()
    private var appContext: Context? = null
    private val _report = MutableStateFlow<CrashReport?>(null)
    val report: StateFlow<CrashReport?> = _report

    fun install(context: Context) {
        appContext = context.applicationContext
        loadPending()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val report = buildReport(context, error, thread.name)
                savePending(context, report)
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun log(message: String) {
        val line = "${SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())} $message"
        synchronized(logLines) {
            logLines.addLast(line)
            while (logLines.size > MAX_LOGS) logLines.removeFirst()
        }
    }

    private fun recentLogs(): String = synchronized(logLines) {
        logLines.joinToString("\n")
    }

    private fun buildReport(context: Context, error: Throwable, threadName: String): CrashReport {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val summary = "${error.javaClass.simpleName}: ${error.message ?: "无错误信息"}"
        val detail = buildString {
            appendLine(error.stackTraceToString())
            appendLine("设备：${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("系统：Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("应用：${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("线程：$threadName")
        }.trim()
        log("捕获异常：$summary")
        return CrashReport(time, summary, recentLogs(), detail)
    }

    private fun savePending(context: Context, report: CrashReport) {
        val json = JSONObject()
            .put("time", report.time)
            .put("summary", report.summary)
            .put("log", report.log)
            .put("detail", report.detail)
        File(context.filesDir, FILE_NAME).writeText(json.toString())
    }

    private fun loadPending() {
        val ctx = appContext ?: return
        runCatching {
            val file = File(ctx.filesDir, FILE_NAME)
            if (!file.exists()) return
            val json = JSONObject(file.readText())
            _report.value = CrashReport(
                time = json.optString("time"),
                summary = json.optString("summary"),
                log = json.optString("log"),
                detail = json.optString("detail")
            )
        }
    }

    /** 调试中心模拟错误卡死：不杀进程，直接切到错误报告页（取消所有页面渲染）。 */
    fun simulateCrash(context: Context) {
        val error = IllegalStateException("模拟崩溃：调试中心触发的错误卡死测试")
        log("调试中心：模拟错误卡死")
        val report = buildReport(context, error, Thread.currentThread().name)
        _report.value = report
    }

    /** 清除错误报告并恢复界面。 */
    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
        _report.value = null
    }
}
