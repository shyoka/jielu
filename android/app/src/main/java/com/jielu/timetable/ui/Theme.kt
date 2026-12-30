package com.jielu.timetable.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** 四套主题色，与手表端 / 网页版同源。 */
data class Palette(val key: String, val label: String, val seed: Color)

object Palettes {
    // 种子色取自参考主题 Material3Expressive--Typecho 的五套高饱和配色
    val all = listOf(
        Palette("berry", "莓果红", Color(0xFF9B2362)),
        Palette("violet", "电光紫", Color(0xFF5D3FD3)),
        Palette("lime", "青苔绿", Color(0xFF2D6B2E)),
        Palette("tangerine", "日光橘", Color(0xFFB03A16)),
        Palette("cobalt", "钴海蓝", Color(0xFF1556C9)),
        // 以下为 Material 3 Expressive 的柔和低饱和色
        Palette("matcha", "抹茶", Color(0xFF5F8A6E)),
        Palette("sea", "海盐", Color(0xFF5C7FA3)),
        Palette("lavender", "薰衣草", Color(0xFF8575B8)),
        Palette("peach", "蜜桃", Color(0xFFC07A6B)),
        Palette("oat", "燕麦", Color(0xFFA58A6F))
    )

    fun byKey(key: String?): Palette = all.firstOrNull { it.key == key } ?: all[0]
}

val LocalPalette = staticCompositionLocalOf { Palettes.all[0] }

/** 六种课程色：浅色 / 深色各一套，和网页版 tokens.css 一致。 */
private val TONES_LIGHT = mapOf(
    "clay" to Color(0xFFAD5841), "sage" to Color(0xFF56745B), "sky" to Color(0xFF477087),
    "iris" to Color(0xFF6E5B93), "amber" to Color(0xFF95702E), "rose" to Color(0xFFA15968)
)
private val TONES_DARK = mapOf(
    "clay" to Color(0xFFFFB4A4), "sage" to Color(0xFFA9D5B3), "sky" to Color(0xFF9FCFE8),
    "iris" to Color(0xFFCFBDF8), "amber" to Color(0xFFEBC77E), "rose" to Color(0xFFF1B7C2)
)

fun Color.isDarkSurface(): Boolean = (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

fun courseColor(tone: String, dark: Boolean): Color =
    (if (dark) TONES_DARK else TONES_LIGHT)[tone] ?: (if (dark) TONES_DARK else TONES_LIGHT).getValue("clay")

fun lightScheme(p: Palette): ColorScheme {
    val seed = p.seed
    return lightColorScheme(
        primary = seed,
        onPrimary = Color.White,
        primaryContainer = lerp(seed, Color.White, 0.78f),
        onPrimaryContainer = lerp(seed, Color.Black, 0.62f),
        secondary = lerp(seed, Color(0xFF8B8B8B), 0.35f),
        onSecondary = Color.White,
        secondaryContainer = lerp(seed, Color.White, 0.86f),
        onSecondaryContainer = lerp(seed, Color.Black, 0.6f),
        tertiary = lerp(seed, Color(0xFF8A7030), 0.5f),
        background = lerp(seed, Color(0xFFFDFAF7), 0.972f),
        onBackground = Color(0xFF201A18),
        surface = lerp(seed, Color(0xFFFDFAF7), 0.972f),
        onSurface = Color(0xFF201A18),
        surfaceVariant = lerp(seed, Color(0xFFEDE3DC), 0.93f),
        onSurfaceVariant = Color(0xFF5C4A44),
        outline = Color(0xFF8B7670),
        outlineVariant = lerp(seed, Color(0xFFDDD2CB), 0.82f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = lerp(seed, Color(0xFFFAF4EF), 0.955f),
        surfaceContainer = lerp(seed, Color(0xFFF5EDE7), 0.93f),
        surfaceContainerHigh = lerp(seed, Color(0xFFEFE5DE), 0.90f),
        surfaceContainerHighest = lerp(seed, Color(0xFFE9DFD8), 0.87f),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
}

fun darkScheme(p: Palette): ColorScheme {
    val seed = p.seed
    return darkColorScheme(
        primary = lerp(seed, Color.White, 0.55f),
        onPrimary = lerp(seed, Color.Black, 0.78f),
        primaryContainer = lerp(seed, Color(0xFF1A1210), 0.55f),
        onPrimaryContainer = lerp(seed, Color.White, 0.86f),
        secondary = lerp(seed, Color.White, 0.62f),
        onSecondary = lerp(seed, Color.Black, 0.72f),
        secondaryContainer = lerp(seed, Color(0xFF1A1210), 0.45f),
        onSecondaryContainer = lerp(seed, Color.White, 0.86f),
        tertiary = lerp(seed, Color(0xFFD8C78D), 0.45f),
        background = lerp(seed, Color(0xFF151110), 0.97f),
        onBackground = Color(0xFFF2E9E4),
        surface = lerp(seed, Color(0xFF151110), 0.97f),
        onSurface = Color(0xFFF2E9E4),
        surfaceVariant = lerp(seed, Color(0xFF2A2421), 0.9f),
        onSurfaceVariant = Color(0xFFD3C3BC),
        outline = Color(0xFFA08B83),
        outlineVariant = lerp(seed, Color(0xFF4B403B), 0.8f),
        surfaceContainerLowest = Color(0xFF0E0C0B),
        surfaceContainerLow = lerp(seed, Color(0xFF1B1715), 0.95f),
        surfaceContainer = lerp(seed, Color(0xFF211C1A), 0.92f),
        surfaceContainerHigh = lerp(seed, Color(0xFF2A2421), 0.89f),
        surfaceContainerHighest = lerp(seed, Color(0xFF332C29), 0.86f),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005)
    )
}

@Composable
fun JieluTheme(
    palette: Palette,
    dark: Boolean,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scheme = if (dynamicColor && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        if (dark) androidx.compose.material3.dynamicDarkColorScheme(context)
        else androidx.compose.material3.dynamicLightColorScheme(context)
    } else {
        if (dark) darkScheme(palette) else lightScheme(palette)
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
