package com.mithuseekho.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Use Noto Sans Devanagari for Hindi support + friendly appearance.
// For MVP, use system default with fallback. Real fonts will be added in the polish phase.
val NotoSansDevanagari = FontFamily.Default

val MithuTypography = Typography(
    // Big bold headers for lesson titles
    displayLarge = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        color = WarmBrown
    ),
    // Hindi word display (large, prominent)
    displayMedium = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        color = WarmBrown
    ),
    // Lesson card titles
    headlineLarge = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        color = WarmBrown
    ),
    headlineMedium = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        color = WarmBrown
    ),
    // Button text
    titleLarge = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = WarmBrown
    ),
    // Body text (parent dashboard)
    bodyLarge = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = WarmBrown
    ),
    bodyMedium = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = WarmBrownLight
    ),
    // Labels
    labelLarge = TextStyle(
        fontFamily = NotoSansDevanagari,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        color = WarmBrown
    )
)
