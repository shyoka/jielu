package com.jielu.timetable.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 手机端的界面偏好：深浅模式、主题色、调试模式。 */
data class UiPrefs(
    val theme: String = "auto",   // auto | light | dark
    val palette: String = "clay",
    val debug: Boolean = false
)

object AppPrefs {
    private const val PREFS = "jielu.prefs"
    private const val KEY_THEME = "theme"
    private const val KEY_PALETTE = "palette"
    private const val KEY_DEBUG = "debug"

    private var appContext: Context? = null
    private val _prefs = MutableStateFlow(UiPrefs())
    val prefs: StateFlow<UiPrefs> = _prefs

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _prefs.value = UiPrefs(
            theme = sp.getString(KEY_THEME, "auto") ?: "auto",
            palette = sp.getString(KEY_PALETTE, "clay") ?: "clay",
            debug = sp.getBoolean(KEY_DEBUG, false)
        )
    }

    fun setTheme(value: String) = update { it.copy(theme = value) }
    fun setPalette(value: String) = update { it.copy(palette = value) }
    fun setDebug(value: Boolean) = update { it.copy(debug = value) }

    private fun update(block: (UiPrefs) -> UiPrefs) {
        val next = block(_prefs.value)
        _prefs.value = next
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_THEME, next.theme)
            ?.putString(KEY_PALETTE, next.palette)
            ?.putBoolean(KEY_DEBUG, next.debug)
            ?.apply()
    }
}
