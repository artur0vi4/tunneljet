package com.amurcanov.tgwsproxy.ui

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Палитра «Neon Cyberpunk» (вариант B из design/mockups/variant-b-neon.png):
 * глубокий сине-чёрный фон, неоновый циан + маджента + фиолетовый,
 * срезанные углы, глитч-заголовки. Текстовые цвета проверены на контраст >= 4.5:1.
 */
object Neon {
    val bgTop = Color(0xFF050510)
    val bgMid = Color(0xFF070818)
    val bgBottom = Color(0xFF04040C)
    val panelSolid = Color(0xFF070A1E)
    val panelBorder = Color(0xFF1A2550)

    val cyan = Color(0xFF00F0FF)
    val cyanSoft = Color(0xFF7FF6FF)
    val cyanText = Color(0xFFC9FBFF)
    val magenta = Color(0xFFFF2BD6)
    val violet = Color(0xFF7B5CFF)

    val text = Color(0xFFE6F7FF)
    val textDim = Color(0xFF8CA0E8)
    val textDim2 = Color(0xFF9FB0F0)
    val hint = Color(0xFF9FB0F0)

    val amber = Color(0xFFFFC857)
    val danger = Color(0xFFFF5C7A)
    val dangerSoft = Color(0xFFFF9AB6)

    val btnText = Color(0xFF070414)
    val secondaryBg = Color(0xD1060A1E)
}

val NeonMono: FontFamily = FontFamily.Monospace
val NeonDisplay: FontFamily = FontFamily.SansSerif

val NeonTypography = Typography(
    titleLarge = TextStyle(fontFamily = NeonDisplay, fontWeight = FontWeight.Black, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = 2.sp),
    titleMedium = TextStyle(fontFamily = NeonMono, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 1.2.sp),
    titleSmall = TextStyle(fontFamily = NeonMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 1.sp),
    bodyLarge = TextStyle(fontFamily = NeonMono, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp, letterSpacing = 0.3.sp),
    bodyMedium = TextStyle(fontFamily = NeonMono, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.25.sp),
    bodySmall = TextStyle(fontFamily = NeonMono, fontWeight = FontWeight.Normal, fontSize = 11.5.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelLarge = TextStyle(fontFamily = NeonDisplay, fontWeight = FontWeight.Black, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 1.8.sp),
    labelMedium = TextStyle(fontFamily = NeonMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp),
    labelSmall = TextStyle(fontFamily = NeonMono, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 1.sp),
)

private val NeonColorScheme = darkColorScheme(
    primary = Neon.cyan,
    onPrimary = Neon.btnText,
    primaryContainer = Color(0xFF0C2340),
    onPrimaryContainer = Neon.cyanText,
    secondary = Neon.magenta,
    onSecondary = Color(0xFF1A0416),
    secondaryContainer = Color(0xFF2A0A2A),
    onSecondaryContainer = Color(0xFFFFD6F6),
    tertiary = Neon.violet,
    onTertiary = Color(0xFFF0EBFF),
    background = Neon.bgTop,
    onBackground = Neon.text,
    surface = Neon.panelSolid,
    onSurface = Neon.text,
    surfaceVariant = Color(0xFF0B1030),
    onSurfaceVariant = Neon.textDim,
    outline = Color(0xFF2E6F9E),
    outlineVariant = Neon.panelBorder,
    error = Neon.danger,
    onError = Color(0xFF2A0510),
    errorContainer = Color(0xFF3A0A1C),
    onErrorContainer = Color(0xFFFFD6DF),
    inverseSurface = Neon.cyan,
    inverseOnSurface = Neon.bgTop,
    inversePrimary = Color(0xFF006B78),
    surfaceTint = Neon.cyan,
)

@Composable
fun TunneljetTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity
            val window = activity?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = Color.Transparent.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = Color.Transparent.toArgb()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    @Suppress("DEPRECATION")
                    window.isNavigationBarContrastEnforced = false
                    @Suppress("DEPRECATION")
                    window.isStatusBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }
    MaterialTheme(
        colorScheme = NeonColorScheme,
        typography = NeonTypography,
        content = content
    )
}
