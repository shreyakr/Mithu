package com.mithuseekho.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val MithuColorScheme = lightColorScheme(
    primary = MithuGreen,
    onPrimary = PureWhite,
    primaryContainer = MithuGreenLight,
    onPrimaryContainer = MithuGreenDark,

    secondary = SunshineYellow,
    onSecondary = WarmBrown,
    secondaryContainer = SunshineYellowLight,
    onSecondaryContainer = WarmBrown,

    tertiary = CoralOrange,
    onTertiary = PureWhite,
    tertiaryContainer = SunshineYellowLight,
    onTertiaryContainer = WarmBrown,

    background = CreamWhite,
    onBackground = WarmBrown,

    surface = PureWhite,
    onSurface = WarmBrown,
    surfaceVariant = SunshineYellowLight,
    onSurfaceVariant = WarmBrownLight,

    error = SoftRed,
    onError = PureWhite,

    outline = WarmBrownLight
)

/**
 * Mithu Seekho app theme.
 *
 * Applies the playful, kid-friendly color scheme, typography, and shapes
 * that define the visual identity of the app. Uses a warm sunshine palette
 * with extra-rounded shapes and oversized typography for tiny fingers.
 */
@Composable
fun MithuSeekhoTheme(content: @Composable () -> Unit) {
    val view = LocalView.current

    // Set status bar color to match our warm theme.
    // statusBarColor is deprecated on API 35+ but needed for backward compatibility (minSdk 26).
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = MithuGreenDark.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = MithuColorScheme,
        typography = MithuTypography,
        shapes = MithuShapes,
        content = content
    )
}
