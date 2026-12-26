package com.example.golfpose.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.golfpose.R

private val geist = FontFamily(
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

private fun geist(size: Int, lineHeight: Int, weight: FontWeight, spacing: Float) = TextStyle(
    fontFamily = geist,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    letterSpacing = spacing.em,
)

internal val golfTypography = Typography(
    displayLarge = geist(64, 64, FontWeight.Bold, -0.056f),
    displaySmall = geist(40, 44, FontWeight.Bold, -0.05f),
    headlineMedium = geist(30, 34, FontWeight.Bold, -0.045f),
    headlineSmall = geist(26, 32, FontWeight.SemiBold, -0.037f),
    titleMedium = geist(19, 24, FontWeight.SemiBold, -0.032f),
    bodyLarge = geist(17, 24, FontWeight.Medium, -0.022f),
    bodyMedium = geist(15, 20, FontWeight.Medium, -0.015f),
    labelLarge = geist(18, 24, FontWeight.Bold, -0.03f),
)
