package com.example.golfpose.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object GolfColors {
    val steady = Color(0xFF7BD88F)
    val warning = Color(0xFFFF8A75)
    val warningPanel = Color(0xF25C1A12)
    val skeleton = Color(0xFFB9E8F5)
}

object Spacing {
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
}

private val colors = darkColorScheme(
    primary = GolfColors.steady,
    onPrimary = Color(0xFF06270F),
    secondaryContainer = Color(0xFF2C4A35),
    onSecondaryContainer = Color(0xFFEEF3EE),
    background = Color(0xFF0C120E),
    onBackground = Color(0xFFEEF3EE),
    surface = Color(0xFF161F19).copy(alpha = 0.9f),
    onSurface = Color(0xFFEEF3EE),
    onSurfaceVariant = Color(0xFFB4C1B7),
    outlineVariant = Color(0xFF46544A),
    surfaceContainerHigh = Color(0xFF1F2A23),
    error = GolfColors.warning,
)

private val typography = Typography(
    displaySmall = TextStyle(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
)

private val shapes = Shapes(large = RoundedCornerShape(20.dp))

@Composable
fun GolfTheme(content: @Composable () -> Unit) {
    MaterialTheme(colors, shapes = shapes, typography = typography, content = content)
}
