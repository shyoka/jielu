package com.jielu.timetable.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 手机端的界面偏好：深浅模式、主题色、调试模式。 */
data class UiPrefs(
    val theme: String = "auto",   // auto | light | dark
    val palette: String = "berry",
    val debug: Boolean = false,
    /** Android 12+ 跟随系统壁纸取色（Material You）。 */
    val dynamicColor: Boolean = true,
    /** 首页进度条样式：arc | wavy | flow | liquid（见 RingStyles）。 */
    val ringStyle: String = "arc",
    /** 今日列表里不显示已经上完的课。 */
    val hideFinished: Boolean = false,
    /** 课程结束前最后一分钟改用秒倒计时。 */
    val secondsLastMinute: Boolean = true,
    /** 加载动画颜色：auto 跟随主题，其余见 LoadingColors。 */
    val loadingColor: String = "auto",
    /** 进入软件时自动检查 GitHub 是否有新版本。 */
    val autoCheckUpdate: Boolean = true,
    /** 上次走完新手引导的 versionCode；版本变了或重置后会再出现一次。 */
    val onboardingVersion: Int = 0
)

object AppPrefs {
    private const val PREFS = "jielu.prefs"
    private const val KEY_THEME = "theme"
    private const val KEY_PALETTE = "palette"
    private const val KEY_DEBUG = "debug"
    private const val KEY_DYNAMIC = "dynamicColor"
    private const val KEY_RING_STYLE = "ringStyle"
    private const val KEY_HIDE_FINISHED = "hideFinished"
    private const val KEY_SECONDS_LAST_MINUTE = "secondsLastMinute"
    private const val KEY_LOADING_COLOR = "loadingColor"
    private const val KEY_ONBOARDING_VERSION = "onboardingVersion"
    private const val KEY_AUTO_CHECK_UPDATE = "autoCheckUpdate"

    private var appContext: Context? = null
    private val _prefs = MutableStateFlow(UiPrefs())
    val prefs: StateFlow<UiPrefs> = _prefs

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _prefs.value = UiPrefs(
            theme = sp.getString(KEY_THEME, "auto") ?: "auto",
            palette = sp.getString(KEY_PALETTE, "berry") ?: "berry",
            debug = sp.getBoolean(KEY_DEBUG, false),
            dynamicColor = sp.getBoolean(KEY_DYNAMIC, true),
            ringStyle = sp.getString(KEY_RING_STYLE, "arc") ?: "arc",
            hideFinished = sp.getBoolean(KEY_HIDE_FINISHED, false),
            secondsLastMinute = sp.getBoolean(KEY_SECONDS_LAST_MINUTE, true),
            loadingColor = sp.getString(KEY_LOADING_COLOR, "auto") ?: "auto",
            autoCheckUpdate = sp.getBoolean(KEY_AUTO_CHECK_UPDATE, true),
            onboardingVersion = sp.getInt(KEY_ONBOARDING_VERSION, 0)
        )
    }

    fun setTheme(value: String) = update { it.copy(theme = value) }
    fun setPalette(value: String) = update { it.copy(palette = value) }
    fun setDebug(value: Boolean) = update { it.copy(debug = value) }
    fun setDynamicColor(value: Boolean) = update { it.copy(dynamicColor = value) }
    fun setRingStyle(value: String) = update { it.copy(ringStyle = value) }
    fun setHideFinished(value: Boolean) = update { it.copy(hideFinished = value) }
    fun setSecondsLastMinute(value: Boolean) = update { it.copy(secondsLastMinute = value) }
    fun setLoadingColor(value: String) = update { it.copy(loadingColor = value) }
    fun setAutoCheckUpdate(value: Boolean) = update { it.copy(autoCheckUpdate = value) }

    /** 这一版的新手引导已经走完了。 */
    fun markOnboardingDone() = update {
        it.copy(onboardingVersion = com.jielu.timetable.BuildConfig.VERSION_CODE)
    }

    /** 调试中心用：下次进入界面重新走一遍引导。 */
    fun resetOnboarding() = update { it.copy(onboardingVersion = 0) }

    private fun update(block: (UiPrefs) -> UiPrefs) {
        val next = block(_prefs.value)
        _prefs.value = next
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_THEME, next.theme)
            ?.putString(KEY_PALETTE, next.palette)
            ?.putBoolean(KEY_DEBUG, next.debug)
            ?.putBoolean(KEY_DYNAMIC, next.dynamicColor)
            ?.putString(KEY_RING_STYLE, next.ringStyle)
            ?.putBoolean(KEY_HIDE_FINISHED, next.hideFinished)
            ?.putBoolean(KEY_SECONDS_LAST_MINUTE, next.secondsLastMinute)
            ?.putString(KEY_LOADING_COLOR, next.loadingColor)
            ?.putBoolean(KEY_AUTO_CHECK_UPDATE, next.autoCheckUpdate)
            ?.putInt(KEY_ONBOARDING_VERSION, next.onboardingVersion)
            ?.apply()
    }
}
