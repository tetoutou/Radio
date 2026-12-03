package com.tetoutou.ondes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF0B0B12)
val Coral = Color(0xFFFF5E7E)
val Violet = Color(0xFF7C4DFF)
val Mint = Color(0xFF2DD4BF)
val Amber = Color(0xFFFFB547)
val Sky = Color(0xFF38BDF8)

val BrandGradient = Brush.linearGradient(listOf(Coral, Violet))

private val OndesColors = darkColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3B1726),
    onPrimaryContainer = Color(0xFFFFD9E1),
    secondary = Violet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2A1F4D),
    onSecondaryContainer = Color(0xFFE6DEFF),
    tertiary = Mint,
    onTertiary = Color(0xFF00201C),
    background = Ink,
    onBackground = Color(0xFFF3F2F8),
    surface = Ink,
    onSurface = Color(0xFFF3F2F8),
    surfaceVariant = Color(0xFF1E1E2B),
    onSurfaceVariant = Color(0xFFA6A5B7),
    surfaceContainerLowest = Color(0xFF07070C),
    surfaceContainerLow = Color(0xFF101018),
    surfaceContainer = Color(0xFF15151F),
    surfaceContainerHigh = Color(0xFF1C1C28),
    surfaceContainerHighest = Color(0xFF262634),
    outline = Color(0xFF3B3B4C),
    outlineVariant = Color(0xFF282836),
    error = Color(0xFFFF6B6B),
)

private val base = Typography()

private val OndesTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-1).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun OndesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = OndesColors, typography = OndesTypography, content = content)
}
