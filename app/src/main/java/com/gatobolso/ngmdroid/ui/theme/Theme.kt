package com.gatobolso.ngmdroid.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val NpmTeal = Color(0xFF0CA678)
val NpmBlue = Color(0xFF206BC4)
val NpmBlueLight = Color(0xFF4299E1)

val NpmProxyGreen = Color(0xFF2FB344)
val NpmRedirectOrange = Color(0xFFF59F00)
val NpmStreamBlue = Color(0xFF206BC4)
val NpmDeadRed = Color(0xFFD63939)
val NpmAccessCyan = Color(0xFF17A2B8)
val NpmCertPurple = Color(0xFFAE3EC9)

val StatusSuccess = Color(0xFF2FB344)
val StatusWarning = Color(0xFFF59F00)
val StatusError = Color(0xFFD63939)

private val LightColors = lightColorScheme(
    primary = NpmBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FA),
    onPrimaryContainer = Color(0xFF0E2F62),
    secondary = NpmTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F9ED),
    onSecondaryContainer = Color(0xFF064E3B),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF182433),
    surface = Color.White,
    onSurface = Color(0xFF182433),
    surfaceVariant = Color(0xFFE9EEF5),
    onSurfaceVariant = Color(0xFF5A687A),
    outline = Color(0xFFD0D7E2),
    error = StatusError,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = NpmBlueLight,
    onPrimary = Color(0xFF071B36),
    primaryContainer = Color(0xFF1B3A66),
    onPrimaryContainer = Color(0xFFDCE9FA),
    secondary = Color(0xFF20C997),
    onSecondary = Color(0xFF042F24),
    secondaryContainer = Color(0xFF123B31),
    onSecondaryContainer = Color(0xFFA7F3D0),
    background = Color(0xFF111824),
    onBackground = Color(0xFFE6ECF5),
    surface = Color(0xFF182232),
    onSurface = Color(0xFFE6ECF5),
    surfaceVariant = Color(0xFF222E42),
    onSurfaceVariant = Color(0xFF9BA8BC),
    outline = Color(0xFF314056),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun NGMDroidTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        content = content
    )
}
