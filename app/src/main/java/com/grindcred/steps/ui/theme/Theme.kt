package com.grindcred.steps.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary            = Emerald500,
    onPrimary          = Slate900,
    primaryContainer   = Emerald600,
    onPrimaryContainer = Slate50,

    secondary          = Teal400,
    onSecondary        = Slate900,
    secondaryContainer = Teal600,
    onSecondaryContainer = Slate50,

    tertiary           = Violet400,
    onTertiary         = Slate900,
    tertiaryContainer  = Violet500,
    onTertiaryContainer = Slate50,

    background         = Slate900,
    onBackground       = Slate100,

    surface            = Slate800,
    onSurface          = Slate100,
    surfaceVariant     = Slate700,
    onSurfaceVariant   = Slate300,

    error              = ErrorRed,
    onError            = Slate900,
    errorContainer     = ErrorRedDark,
    onErrorContainer   = Slate50,

    outline            = Slate600,
    outlineVariant     = Slate700,
)

@Composable
fun GrindCredTheme(content: @Composable () -> Unit) {
    val colorScheme = DarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Slate900.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
