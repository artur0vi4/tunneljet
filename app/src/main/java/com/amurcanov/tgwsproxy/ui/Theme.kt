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
 * Палитра «CRT-терминал»: фосфорно-зелёный на почти чёрном.
 * Используется шрифт Monospace из системы — ничего не нужно бандлить.
 */
object Hack {
    val bgDeep = Color(0xFF010503)
    val bg = Color(0xFF030805)
    val panel = Color(0xFF06110A)
    val panelHeader = Color(0xFF0A1B10)
    val panelBorder = Color(0xFF1D5631)
    val grid = Color(0xFF0D3A1F)
    val green = Color(0xFF3CFF72)
    val greenBright = Color(0xFFC4FFD4)
    val greenDim = Color(0xFF1F9B4A)
    val greenMuted = Color(0xFF14602F)
    val textDim = Color(0xFF4C9E6C)
    val amber = Color(0xFFFFC857)
    val red = Color(0xFFFF5C5C)
}

val HackMono: FontFamily = FontFamily.Monospace

val HackTypography = Typography(
    displayLarge = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = 4.sp),
    displayMedium = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = 4.sp),
    displaySmall = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = 3.sp),
    headlineMedium = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = 2.sp),
    headlineSmall = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = 1.5.sp),
    titleLarge = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = 2.sp),
    titleMedium = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 1.6.sp),
    titleSmall = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 1.2.sp),
    bodyLarge = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.4.sp),
    bodyMedium = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.3.sp),
    bodySmall = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelLarge = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 1.8.sp),
    labelMedium = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 1.4.sp),
    labelSmall = TextStyle(fontFamily = HackMono, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 1.2.sp),
)

private val HackerColorScheme = darkColorScheme(
    primary = Hack.green,
    onPrimary = Color(0xFF001A08),
    primaryContainer = Color(0xFF0C3A1E),
    onPrimaryContainer = Hack.greenBright,
    secondary = Hack.greenDim,
    onSecondary = Color(0xFF001A08),
    secondaryContainer = Color(0xFF0A2414),
    onSecondaryContainer = Hack.greenBright,
    tertiary = Hack.amber,
    onTertiary = Color(0xFF1F1400),
    background = Hack.bg,
    onBackground = Hack.green,
    surface = Hack.panel,
    onSurface = Hack.greenBright,
    surfaceVariant = Color(0xFF0A1F13),
    onSurfaceVariant = Hack.textDim,
    outline = Hack.greenDim,
    outlineVariant = Hack.panelBorder,
    error = Hack.red,
    onError = Color(0xFF2A0000),
    errorContainer = Color(0xFF3A0A0A),
    onErrorContainer = Color(0xFFFFD4D4),
    inverseSurface = Hack.green,
    inverseOnSurface = Hack.bgDeep,
    inversePrimary = Hack.greenDim,
    surfaceTint = Hack.green,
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
        colorScheme = HackerColorScheme,
        typography = HackTypography,
        content = content
    )
}
