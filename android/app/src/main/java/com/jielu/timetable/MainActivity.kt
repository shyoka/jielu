package com.jielu.timetable

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jielu.timetable.data.AppPrefs
import com.jielu.timetable.data.CrashCenter
import com.jielu.timetable.data.ScheduleStore
import com.jielu.timetable.ui.JieluApp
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
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.BLACK))
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        CrashCenter.install(this)
        CrashCenter.log("启动 节律 ${com.jielu.timetable.BuildConfig.VERSION_NAME}")
        ScheduleStore.init(this)
        AppPrefs.init(this)
        importFromIntent(intent)
        setContent { JieluApp() }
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
     * 从文件管理器 / 分享面板「用节律打开」课表 JSON：
     * 直接读 URI 导入，不经过应用内的文件选择流程。
     */
    private fun importFromIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) return
        val uri: Uri = when {
            action == Intent.ACTION_VIEW -> intent.data ?: return
            else -> {
                @Suppress("DEPRECATION")
                (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                    ?: return
            }
        }
        val app = applicationContext
        importer.launch {
            val raw = runCatching { readLimited(app, uri) }.getOrNull()
            // 解析和写回放在主线程，和界面自己的导入保持同一线程顺序
            withContext(Dispatchers.Main) {
                val count = if (raw != null) ScheduleStore.importJson(raw) else -1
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
