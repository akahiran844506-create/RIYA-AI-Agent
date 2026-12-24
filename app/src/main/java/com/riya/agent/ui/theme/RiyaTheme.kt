package com.riya.agent.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object RiyaColors {
    val Obsidian = Color(0xFF050814)
    val DeepSpace = Color(0xFF0B1126)
    val CardSurface = Color(0xFF101833)
    val CardBorder = Color(0xFF2B3E70)
    val GlassFill = Color(0x1AFFFFFF)
    val GlassFillStrong = Color(0x26FFFFFF)
    val GlassFillDark = Color(0x73090E22)
    val GlassBorderTop = Color(0x52FFFFFF)
    val GlassBorderBottom = Color(0x1FFFFFFF)
    val NeonCyan = Color(0xFF00F0FF)
    val NeonViolet = Color(0xFF9B5CFF)
    val NeonMagenta = Color(0xFFFF2E97)
    val NeonGreen = Color(0xFF00FF9C)
    val WarningAmber = Color(0xFFFFC857)
    val TextPrimary = Color(0xFFF5F8FF)
    val TextSecondary = Color(0xFFB3C0DE)
}

private val RiyaDarkScheme = darkColorScheme(
    primary = RiyaColors.NeonCyan,
    onPrimary = RiyaColors.Obsidian,
    secondary = RiyaColors.NeonViolet,
    onSecondary = Color.White,
    tertiary = RiyaColors.NeonMagenta,
    background = RiyaColors.Obsidian,
    onBackground = RiyaColors.TextPrimary,
    surface = RiyaColors.DeepSpace,
    onSurface = RiyaColors.TextPrimary,
    surfaceVariant = RiyaColors.CardSurface,
    onSurfaceVariant = RiyaColors.TextSecondary,
    outline = RiyaColors.CardBorder
)

@Composable
fun RiyaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RiyaDarkScheme,
        content = content
    )
}
