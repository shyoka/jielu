package com.jielu.timetable.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.Typography
import com.jielu.timetable.wear.data.WearPalette
import com.jielu.timetable.wear.data.WearPalettes

/**
 * 纯黑底让 OLED 像素真正熄灭；表面用带一点主色调的深灰分层，
 * 参考 Wraive 的深色容器语言（背景纯黑 / 表面低、中、高三层）。
 */
object JieluColors {
    val Background = Color(0xFF000000)
    var Surface = Color(0xFF15131A)
        private set
    var SurfaceHigh = Color(0xFF221F28)
        private set
    var OnSurface = Color(0xFFECE6F0)
        private set
    var Muted = Color(0xFFA9A2B4)
        private set

    /** 用当前配色给三层深色表面染一点色，切换配色时一起变。 */
    fun tint(accent: Long) {
        val seed = Color(accent)
        Surface = lerp(Color(0xFF121016), seed, 0.05f)
        SurfaceHigh = lerp(Color(0xFF1D1A22), seed, 0.10f)
        OnSurface = lerp(Color(0xFFECE6F0), seed, 0.06f)
        Muted = lerp(Color(0xFFA9A2B4), seed, 0.08f)
    }

    fun course(tone: String): Color = when (tone) {
        "sage" -> Color(0xFFA9D5B3)
        "sky" -> Color(0xFF9FCFE8)
        "iris" -> Color(0xFFCFBDF8)
        "amber" -> Color(0xFFEBC77E)
        "rose" -> Color(0xFFF1B7C2)
        else -> Color(0xFFFFB4A4)
    }
}

/** 把四套配色映射成 Wear Material 3 的 [ColorScheme]。 */
private fun jieluScheme(palette: WearPalette): ColorScheme {
    val accent = Color(palette.accent)
    val accentDeep = Color(palette.accentDeep)
    val secondary = Color(palette.secondary)
    return ColorScheme(
        primary = accent,
        primaryDim = lerp(accent, Color.Black, 0.18f),
        primaryContainer = accentDeep,
        onPrimary = Color(palette.onAccent),
        onPrimaryContainer = lerp(accent, Color.White, 0.12f),
        secondary = secondary,
        secondaryDim = lerp(secondary, Color.Black, 0.18f),
        secondaryContainer = lerp(JieluColors.SurfaceHigh, secondary, 0.18f),
        onSecondary = Color(0xFF1A1A1A),
        onSecondaryContainer = secondary,
        tertiary = Color(0xFFF1B7C2),
        tertiaryDim = Color(0xFFD69AA6),
        tertiaryContainer = lerp(JieluColors.SurfaceHigh, Color(0xFFF1B7C2), 0.20f),
        onTertiary = Color(0xFF3A0B14),
        onTertiaryContainer = Color(0xFFFFD9E0),
        surfaceContainerLow = JieluColors.Surface,
        surfaceContainer = JieluColors.Surface,
        surfaceContainerHigh = JieluColors.SurfaceHigh,
        onSurface = JieluColors.OnSurface,
        onSurfaceVariant = JieluColors.Muted,
        outline = JieluColors.Muted.copy(alpha = 0.72f),
        outlineVariant = JieluColors.SurfaceHigh,
        background = JieluColors.Background,
        onBackground = JieluColors.OnSurface,
        error = Color(0xFFFFB4AB),
        errorDim = Color(0xFFF2B8B5),
        errorContainer = Color(0xFF8C1D18),
        onError = Color(0xFF690005),
        onErrorContainer = Color(0xFFFFDAD6)
    )
}

/** 沿用原先的字号阶梯，挂到 Wear M3 的排版语义名上。 */
private val JieluTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Light, fontSize = 40.sp, lineHeight = 44.sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Light, fontSize = 34.sp, lineHeight = 38.sp),
    displaySmall = TextStyle(fontWeight = FontWeight.Light, fontSize = 28.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 15.sp),
    bodyExtraSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun JieluWearTheme(
    palette: WearPalette = WearPalettes.clay,
    content: @Composable () -> Unit
) {
    remember(palette) { JieluColors.tint(palette.accent) }
    MaterialTheme(
        colorScheme = remember(palette) { jieluScheme(palette) },
        typography = JieluTypography,
        motionScheme = remember { MotionScheme.expressive() },
        content = content
    )
}
