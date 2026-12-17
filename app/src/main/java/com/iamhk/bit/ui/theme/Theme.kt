package com.iamhk.bit.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import com.iamhk.bit.data.Prefs
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Bit looks: AMOLED black (default), Light, or follow the system. Serif typeface everywhere. */
object BitColors {
    var systemDark by mutableStateOf(true)

    val isDark: Boolean
        get() = when (Prefs.theme) {
            0 -> true
            1 -> false
            else -> systemDark
        }

    val Bg: Color get() = if (isDark) Color(0xFF000000) else Color(0xFFF4F5F8)
    val Card: Color get() = if (isDark) Color(0xFF16171A) else Color(0xFFFFFFFF)
    val CardHi: Color get() = if (isDark) Color(0xFF212226) else Color(0xFFE9EBF0)
    val Sheet: Color get() = if (isDark) Color(0xFF0E0F11) else Color(0xFFFFFFFF)
    val Line: Color get() = if (isDark) Color(0xFF2A2B30) else Color(0xFFD9DCE3)
    val Text: Color get() = if (isDark) Color(0xFFF5F5F6) else Color(0xFF121316)
    val TextDim: Color get() = if (isDark) Color(0xFF9B9CA5) else Color(0xFF686B76)

    val accents: List<Pair<String, Color>> = listOf(
        "Mint" to Color(0xFF2BE0AE),
        "Blue" to Color(0xFF3B9EFF),
        "Violet" to Color(0xFF8C70FF),
        "Pink" to Color(0xFFFF5C8A),
        "Orange" to Color(0xFFFF9F43),
        "Gold" to Color(0xFFF5C518),
    )
    private val accentBase: Color get() = accents[Prefs.accent.coerceIn(0, accents.lastIndex)].second

    /** Main accent colour (kept the name Mint from the first release). */
    val Mint: Color get() = if (isDark) accentBase else lerp(accentBase, Color.Black, 0.2f)
    val MintLight: Color get() = lerp(accentBase, Color.White, 0.25f)
    val MintBrush: Brush get() = Brush.linearGradient(listOf(lerp(accentBase, Color.Black, 0.08f), MintLight))
    val Income: Color get() = Mint

    val Violet = Color(0xFF7C5CFF)
    val Red = Color(0xFFFF4D5E)
    val Expense = Color(0xFFFF5470)
    val Gold = Color(0xFFFFD93D)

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

private fun bitScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = BitColors.Mint,
        onPrimary = Color.Black,
        secondary = BitColors.Violet,
        onSecondary = Color.White,
        background = BitColors.Bg,
        onBackground = BitColors.Text,
        surface = BitColors.Sheet,
        onSurface = BitColors.Text,
        surfaceVariant = BitColors.Card,
        onSurfaceVariant = BitColors.TextDim,
        surfaceContainer = BitColors.Sheet,
        surfaceContainerLow = BitColors.Sheet,
        surfaceContainerHigh = BitColors.CardHi,
        surfaceContainerHighest = BitColors.CardHi,
        surfaceTint = Color.Transparent,
        outline = BitColors.Line,
        outlineVariant = BitColors.Line,
        error = BitColors.Red,
    )
}

@Composable
fun BitTheme(content: @Composable () -> Unit) {
    val sys = isSystemInDarkTheme()
    SideEffect { BitColors.systemDark = sys }
    val dark = BitColors.isDark
    val scheme = bitScheme(dark)
    MaterialTheme(colorScheme = scheme, typography = BitTypography) {
        // Plain Text() without a colour must follow the theme (this was black-on-black before).
        CompositionLocalProvider(LocalContentColor provides BitColors.Text) {
            Box(Modifier.fillMaxSize().background(BitColors.Bg)) { content() }
        }
    }
}
