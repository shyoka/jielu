package com.jielu.timetable.wear

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.jielu.timetable.wear.data.CrashCenter
import com.jielu.timetable.wear.data.ScheduleStore
import com.jielu.timetable.wear.data.SettingsStore
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val importer = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 兜底：部分完整 Android 手表 / 国产 ROM 会在主题之外再补一个标题栏，
        // 这里主动隐藏，避免顶部一直挂着应用名。
        actionBar?.hide()
        window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        CrashCenter.install(this)
        CrashCenter.log("启动 节律 ${com.jielu.timetable.wear.BuildConfig.VERSION_NAME}")
        SettingsStore.init(this)
        // 只挂上 context，真正的读盘与 JSON 解析在 IO 线程做，
        // 首帧不必等课表解析完再画
        ScheduleStore.init(this)
        importFromIntent(intent)
        setContent {
            WearApp()
        }
    }

    override fun onResume() {
        super.onResume()
        CrashCenter.log("界面回到前台")
    }

    override fun onPause() {
        CrashCenter.log("界面退到后台")
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        importFromIntent(intent)
    }

    /**
     * 从文件管理器或分享面板「用节律打开」JSON：直接读 URI 导入，
     * 不依赖应用内文件选择器（系统选择器在部分 Wear 上只列媒体文件，JSON 点不了）。
     */
    private fun importFromIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) return
        val uri = when {
            action == Intent.ACTION_VIEW -> intent.data
            else -> {
                @Suppress("DEPRECATION")
                (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
        } ?: return
        val app = applicationContext
        importer.launch {
            val raw = runCatching { readLimited(app, uri) }.getOrNull()
            val count = if (raw != null) ScheduleStore.importAsync(raw, "file") else -1
            withContext(Dispatchers.Main) {
                val message = when {
                    count > 0 -> "已导入 $count 门课"
                    count == 0 -> "文件里没有 courses，不是课表"
                    else -> "这个文件读不出来"
                }
                Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** 读外部 FileProvider / 文件管理器给的 URI，超过 4 MB 直接放弃。 */
    private fun readLimited(context: Context, uri: Uri): String? {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read <= 0) break
                total += read
                if (total > 4L * 1024 * 1024) return null
                out.write(buffer, 0, read)
            }
            return out.toString("UTF-8")
        }
        return null
    }
}
