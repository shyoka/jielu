package com.jielu.timetable.wear.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 与手机端深色色板同源的四套配色。 */
data class WearPalette(
    val key: String,
    val label: String,
    val accent: Long,
    val accentDeep: Long,
    val secondary: Long,
    val onAccent: Long
)

object WearPalettes {
    val clay = WearPalette("clay", "陶土", 0xFFFFB4A4, 0xFF703528, 0xFFE4BEB4, 0xFF2B1410)
    val moss = WearPalette("moss", "苔绿", 0xFFA6D2B8, 0xFF264F3C, 0xFFB8CDC0, 0xFF10301F)
    val iris = WearPalette("iris", "鸢尾", 0xFFCFBEF9, 0xFF453463, 0xFFCDC1D9, 0xFF2A1C42)
    val tide = WearPalette("tide", "潮汐", 0xFFA1CEE5, 0xFF234C5F, 0xFFB8C9D3, 0xFF0E2D3A)
    // M3E 柔和低饱和配色
    val peach = WearPalette("peach", "蜜桃", 0xFFFFC6B8, 0xFF6E3A2E, 0xFFE6C9C1, 0xFF35150F)
    val sakura = WearPalette("sakura", "樱粉", 0xFFF4C2D0, 0xFF6B3A4A, 0xFFE4CAD2, 0xFF351A23)
    val sand = WearPalette("sand", "燕麦", 0xFFEAD6B8, 0xFF5E4C33, 0xFFDED0BE, 0xFF2E2313)
    val aqua = WearPalette("aqua", "薄荷", 0xFFB8E3D5, 0xFF2C584B, 0xFFC4DBD4, 0xFF0E2A21)

    val all = listOf(clay, moss, iris, tide, peach, sakura, sand, aqua)

    fun byKey(key: String?): WearPalette = all.firstOrNull { it.key == key } ?: clay
}

/** 手表端可调的几项：配色、今日是否折叠已结束的课、首页是否画进度环、调试模式。 */
data class WearSettings(
    val palette: WearPalette = WearPalettes.clay,
    val hideFinished: Boolean = false,
    val showRing: Boolean = true,
    val debug: Boolean = false,
    /** 列表鱼眼：方屏默认关闭、圆屏默认开启，可在设置里改。 */
    val fisheye: Boolean = true,
    /** 实验性：进入软件时一次性渲染所有主页面，试着减轻未编译时的卡顿。 */
    val warmupAll: Boolean = false,
    /** 上次走完新手引导时应用的 versionCode；版本变了就再走一次。 */
    val hintVersion: Int = 0,
    /** 首页进度环样式：arc | wavy | flow | liquid。 */
    val ringStyle: String = "arc",
    /** 课程结束前最后一分钟改用秒倒计时。 */
    val secondsLastMinute: Boolean = true
)

object SettingsStore {
    private const val PREFS = "jielu.wear.settings"
    private const val KEY_PALETTE = "palette"
    private const val KEY_HIDE_FINISHED = "hideFinished"
    private const val KEY_SHOW_RING = "showRing"
    private const val KEY_DEBUG = "debug"
    private const val KEY_FISHEYE = "fisheye"
    private const val KEY_WARMUP_ALL = "warmupAll"
    private const val KEY_HINT_VERSION = "hintVersion"
    private const val KEY_RING_STYLE = "ringStyle"
    private const val KEY_SECONDS_LAST_MINUTE = "secondsLastMinute"

    private var appContext: Context? = null

    private val _settings = MutableStateFlow(WearSettings())
    val settings: StateFlow<WearSettings> = _settings

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // 方屏没有圆表那种「中间放大」的参照，默认关掉鱼眼；圆屏默认开
        val defaultFisheye = context.resources.configuration.isScreenRound
        _settings.value = WearSettings(
            palette = WearPalettes.byKey(prefs.getString(KEY_PALETTE, null)),
            hideFinished = prefs.getBoolean(KEY_HIDE_FINISHED, false),
            showRing = prefs.getBoolean(KEY_SHOW_RING, true),
            debug = prefs.getBoolean(KEY_DEBUG, false),
            fisheye = if (prefs.contains(KEY_FISHEYE)) {
                prefs.getBoolean(KEY_FISHEYE, defaultFisheye)
            } else {
                defaultFisheye
            },
            warmupAll = prefs.getBoolean(KEY_WARMUP_ALL, false),
            hintVersion = prefs.getInt(KEY_HINT_VERSION, 0),
            ringStyle = prefs.getString(KEY_RING_STYLE, "arc") ?: "arc",
            secondsLastMinute = prefs.getBoolean(KEY_SECONDS_LAST_MINUTE, true)
        )
    }

    fun setPalette(key: String) {
        update { it.copy(palette = WearPalettes.byKey(key)) }
        persist { putString(KEY_PALETTE, key) }
    }

    fun setHideFinished(value: Boolean) {
        update { it.copy(hideFinished = value) }
        persist { putBoolean(KEY_HIDE_FINISHED, value) }
    }

    fun setShowRing(value: Boolean) {
        update { it.copy(showRing = value) }
        persist { putBoolean(KEY_SHOW_RING, value) }
    }

    fun setDebug(value: Boolean) {
        update { it.copy(debug = value) }
        persist { putBoolean(KEY_DEBUG, value) }
    }

    fun setFisheye(value: Boolean) {
        update { it.copy(fisheye = value) }
        persist { putBoolean(KEY_FISHEYE, value) }
    }

    fun setWarmupAll(value: Boolean) {
        update { it.copy(warmupAll = value) }
        persist { putBoolean(KEY_WARMUP_ALL, value) }
    }

    fun setRingStyle(value: String) {
        update { it.copy(ringStyle = value) }
        persist { putString(KEY_RING_STYLE, value) }
    }

    fun setSecondsLastMinute(value: Boolean) {
        update { it.copy(secondsLastMinute = value) }
        persist { putBoolean(KEY_SECONDS_LAST_MINUTE, value) }
    }

    /** 这一版的提示已经看过了。 */
    fun markHintShown() {
        val code = com.jielu.timetable.wear.BuildConfig.VERSION_CODE
        update { it.copy(hintVersion = code) }
        persist { putInt(KEY_HINT_VERSION, code) }
    }

    /** 调试模式里重置：下一次回到主界面就会重新弹提示。 */
    fun resetHint() {
        update { it.copy(hintVersion = 0) }
        persist { putInt(KEY_HINT_VERSION, 0) }
    }

    private fun update(block: (WearSettings) -> WearSettings) {
        _settings.value = block(_settings.value)
    }

    private fun persist(block: android.content.SharedPreferences.Editor.() -> Unit) {
        val ctx = appContext ?: return
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply(block).apply()
    }
}
