package com.gemmgpt.app.presentation.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.gemmgpt.app.domain.model.ThemeMode

// Custom dark color scheme — deep space purple/blue palette
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7B8CFF),
    onPrimary = Color(0xFF0D0F2E),
    primaryContainer = Color(0xFF1E2050),
    onPrimaryContainer = Color(0xFFB8C1FF),
    secondary = Color(0xFF9B72FF),
    onSecondary = Color(0xFF1A0040),
    secondaryContainer = Color(0xFF2A1060),
    onSecondaryContainer = Color(0xFFD4BAFF),
    tertiary = Color(0xFF00D4AA),
    onTertiary = Color(0xFF003527),
    background = Color(0xFF0D0D14),
    onBackground = Color(0xFFE8E8F5),
    surface = Color(0xFF13131F),
    onSurface = Color(0xFFE8E8F5),
    surfaceVariant = Color(0xFF1E1E2E),
    onSurfaceVariant = Color(0xFFB0B0C8),
    outline = Color(0xFF3A3A55),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3D0000),
)

// Light color scheme — clean and modern
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4A56CC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE1FF),
    onPrimaryContainer = Color(0xFF0D1360),
    secondary = Color(0xFF6B44CC),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9DDFF),
    onSecondaryContainer = Color(0xFF22005D),
    tertiary = Color(0xFF006B56),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFF),
    onBackground = Color(0xFF1A1A2E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A2E),
    surfaceVariant = Color(0xFFF0F0FF),
    onSurfaceVariant = Color(0xFF44447A),
    outline = Color(0xFFB0B0CC),
)

// AMOLED — true black background
private val AmoledColorScheme = DarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF080808),
    surfaceVariant = Color(0xFF111118),
)

@Composable
fun GemmaGPTTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val colorScheme = when (themeMode) {
        ThemeMode.AMOLED -> AmoledColorScheme
        ThemeMode.SYSTEM -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val context = LocalContext.current
                if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (systemDark) DarkColorScheme else LightColorScheme
            }
        }
        ThemeMode.DARK -> DarkColorScheme
        ThemeMode.LIGHT -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GemmaTypography,
        content = content
    )
}
