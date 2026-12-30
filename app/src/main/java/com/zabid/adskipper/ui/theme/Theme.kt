package com.zabid.adskipper.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object LiquidColors {
    val Obsidian = Color(0xFF050814)
    val DeepNavy = Color(0xFF0B1226)
    val GlassFillDark = Color(0x940E172E)
    val GlassBorderBright = Color(0x6BFFFFFF)
    val GlassBorderSoft = Color(0x1EFFFFFF)

    val CyanGlow = Color(0xFF22D3EE)
    val AquaSpecular = Color(0xFF67E8F9)
    val CobaltGlow = Color(0xFF3B82F6)
    val VioletGlow = Color(0xFF8B5CF6)
    val EmeraldActive = Color(0xFF34D399)
    val AmberWarn = Color(0xFFFBBF24)
    val RoseAccent = Color(0xFFFB7185)
    val SlatePaused = Color(0xFF94A3B8)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val LiquidDarkScheme = darkColorScheme(
    primary = LiquidColors.CyanGlow,
    onPrimary = LiquidColors.Obsidian,
    secondary = LiquidColors.VioletGlow,
    onSecondary = LiquidColors.TextPrimary,
    tertiary = LiquidColors.EmeraldActive,
    background = LiquidColors.Obsidian,
    onBackground = LiquidColors.TextPrimary,
    surface = LiquidColors.DeepNavy,
    onSurface = LiquidColors.TextPrimary,
    surfaceVariant = Color(0xFF131D36),
    onSurfaceVariant = LiquidColors.TextSecondary,
    outline = LiquidColors.GlassBorderSoft
)

private val LiquidTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        color = LiquidColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        color = LiquidColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = LiquidColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = LiquidColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = LiquidColors.TextSecondary
    )
)

@Composable
fun AdSkipperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LiquidDarkScheme,
        typography = LiquidTypography,
        content = content
    )
}
