package com.linguaforge.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.linguaforge.R

val ArabicFontFamily = FontFamily(
    Font(R.font.ibmplexsansarabic_regular, FontWeight.Normal),
    Font(R.font.ibmplexsansarabic_medium, FontWeight.Medium),
    Font(R.font.ibmplexsansarabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibmplexsansarabic_bold, FontWeight.Bold)
)

/** Cyrillic, Hangul and Latin target-language text. Keeps the platform font so scripts stay complete. */
val TargetFontFamily = FontFamily.Default

private fun ui(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = ArabicFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp
)

val ForgeTypography = Typography(
    displayLarge = ui(40, 56, FontWeight.Bold),
    displayMedium = ui(34, 48, FontWeight.Bold),
    displaySmall = ui(30, 44, FontWeight.SemiBold),
    headlineLarge = ui(28, 42, FontWeight.Bold),
    headlineMedium = ui(24, 36, FontWeight.SemiBold),
    headlineSmall = ui(22, 34, FontWeight.SemiBold),
    titleLarge = ui(20, 32, FontWeight.SemiBold),
    titleMedium = ui(16, 28, FontWeight.SemiBold),
    titleSmall = ui(14, 24, FontWeight.SemiBold),
    bodyLarge = ui(16, 29, FontWeight.Normal),
    bodyMedium = ui(14, 25, FontWeight.Normal),
    bodySmall = ui(12, 21, FontWeight.Normal),
    labelLarge = ui(14, 21, FontWeight.SemiBold),
    labelMedium = ui(12, 18, FontWeight.Medium),
    labelSmall = ui(11, 17, FontWeight.Medium)
)

/** Style for target-language (Russian) words: LTR, target font, no Arabic shaping. */
fun targetStyle(style: TextStyle) = style.copy(fontFamily = TargetFontFamily)
