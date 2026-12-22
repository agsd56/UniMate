package com.unimate.campus.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.unimate.campus.data.prefs.ColorSeed
import com.unimate.campus.data.prefs.ThemeMode

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun UniMateTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorSeed: ColorSeed = ColorSeed.INDIGO,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        colorSeed == ColorSeed.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        colorSeed == ColorSeed.TEAL -> {
            if (darkTheme) TealDarkColors else TealLightColors
        }
        colorSeed == ColorSeed.TERRACOTTA -> {
            if (darkTheme) TerracottaDarkColors else TerracottaLightColors
        }
        else -> {
            if (darkTheme) IndigoDarkColors else IndigoLightColors
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UniMateTypography,
            content = content
        )
    }
}

@Composable
fun courseCardPalette(colorIndex: Int): CourseCardPalette {
    val isDark = LocalIsDarkTheme.current
    val palettes = if (isDark) CourseDarkPalettes else CourseLightPalettes
    val safeIndex = ((colorIndex % palettes.size) + palettes.size) % palettes.size
    return palettes[safeIndex]
}
