package com.example.golfpose.ui.theme

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Colors that are the same on every screen. Use the color scheme for everything else. */
object GolfColors {
    val lime = Color(0xFFB8FA69)
    val ink = Color(0xFF101916)
    val paper = Color(0xFFF6F8F2)
    val warningPanel = Color(0xF2551A10)
}

object Spacing {
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
}

private val lightColors = lightColorScheme(
    primary = Color(0xFF125641),
    onPrimary = Color.White,
    secondaryContainer = GolfColors.ink,
    onSecondaryContainer = Color.White,
    background = GolfColors.paper,
    onBackground = GolfColors.ink,
    surface = Color(0xFFE9EEE5),
    onSurface = GolfColors.ink,
    surfaceVariant = Color(0xFFDFE5DB),
    onSurfaceVariant = Color(0xFF59675F),
    outline = Color(0xFF7A877F),
    outlineVariant = Color(0xFFC5CEC3),
    surfaceContainerHigh = GolfColors.paper,
    surfaceContainerHighest = Color(0xFFDFE5DB),
    error = Color(0xFFAA341A),
)

private val cameraColors = darkColorScheme(
    primary = GolfColors.lime,
    onPrimary = GolfColors.ink,
    secondaryContainer = Color(0xFF2A4036),
    onSecondaryContainer = Color.White,
    background = Color(0xFF0B1B15),
    onBackground = Color.White,
    surface = Color(0xF20B1B15),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB9C6BE),
    outline = Color(0xFF819087),
    outlineVariant = Color(0xFF516058),
    surfaceContainerHigh = Color(0xFF2A4036),
    error = Color(0xFFFF7655),
)

private val shapes = Shapes(large = RoundedCornerShape(24.dp))

/** Screens in the hand are light. The camera screen is dark, to stand out from a few meters. */
@Composable
fun GolfTheme(isCamera: Boolean = false, content: @Composable () -> Unit) {
    SystemBarIcons(dark = !isCamera)
    MaterialTheme(
        colorScheme = if (isCamera) cameraColors else lightColors,
        shapes = shapes,
        typography = golfTypography,
        content = content,
    )
}

@Composable
private fun SystemBarIcons(dark: Boolean) {
    val window = LocalActivity.current?.window ?: return
    SideEffect {
        with(WindowCompat.getInsetsController(window, window.decorView)) {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}
