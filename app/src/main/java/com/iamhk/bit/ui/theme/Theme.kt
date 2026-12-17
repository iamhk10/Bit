package com.iamhk.bit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Bit has exactly one look: pure-black AMOLED with a serif typeface. */
object BitColors {
    val Bg = Color(0xFF000000)
    val Card = Color(0xFF16171A)
    val CardHi = Color(0xFF212226)
    val Sheet = Color(0xFF0E0F11)
    val Line = Color(0xFF2A2B30)
    val Text = Color(0xFFF5F5F6)
    val TextDim = Color(0xFF9B9CA5)
    val Mint = Color(0xFF2BE0AE)
    val MintLight = Color(0xFF4CF2C8)
    val Violet = Color(0xFF7C5CFF)
    val Red = Color(0xFFFF4D5E)
    val Income = Color(0xFF2BE0AE)
    val Expense = Color(0xFFFF5470)
    val Gold = Color(0xFFFFD93D)

    val MintBrush = Brush.linearGradient(listOf(Color(0xFF1FCFA2), Color(0xFF4CF2C8)))
    val VioletBrush = Brush.linearGradient(listOf(Color(0xFF5B3FFF), Color(0xFF8C70FF)))
    val SilverBrush = Brush.linearGradient(listOf(Color(0xFFF2F2F4), Color(0xFF9A9AA2)))
}

val BitSerif: FontFamily = FontFamily.Serif

private fun serif(size: Int, weight: FontWeight, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = BitSerif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

private val BitTypography = Typography(
    displayLarge = serif(52, FontWeight.Bold, 58),
    displayMedium = serif(42, FontWeight.Bold, 48),
    displaySmall = serif(34, FontWeight.Bold, 40),
    headlineLarge = serif(30, FontWeight.Bold, 36),
    headlineMedium = serif(26, FontWeight.Bold, 32),
    headlineSmall = serif(22, FontWeight.Bold, 28),
    titleLarge = serif(21, FontWeight.Bold, 27),
    titleMedium = serif(17, FontWeight.Bold, 23, 0.1),
    titleSmall = serif(15, FontWeight.Bold, 20, 0.1),
    bodyLarge = serif(16, FontWeight.Medium, 23, 0.2),
    bodyMedium = serif(14, FontWeight.Medium, 20, 0.2),
    bodySmall = serif(12, FontWeight.Medium, 16, 0.2),
    labelLarge = serif(14, FontWeight.Bold, 20, 0.1),
    labelMedium = serif(12, FontWeight.Bold, 16, 0.3),
    labelSmall = serif(11, FontWeight.Bold, 16, 0.3),
)

private val BitScheme = darkColorScheme(
    primary = BitColors.Mint,
    onPrimary = Color.Black,
    secondary = BitColors.Violet,
    onSecondary = Color.White,
    background = BitColors.Bg,
    onBackground = BitColors.Text,
    surface = BitColors.Bg,
    onSurface = BitColors.Text,
    surfaceVariant = BitColors.Card,
    onSurfaceVariant = BitColors.TextDim,
    surfaceContainer = BitColors.Card,
    surfaceContainerHigh = BitColors.CardHi,
    surfaceContainerHighest = BitColors.CardHi,
    outline = BitColors.Line,
    outlineVariant = BitColors.Line,
    error = BitColors.Red,
)

@Composable
fun BitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BitScheme, typography = BitTypography, content = content)
}
