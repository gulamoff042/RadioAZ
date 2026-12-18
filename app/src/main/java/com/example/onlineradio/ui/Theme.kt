package com.example.onlineradio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppColors {
    val Ink = Color(0xFF071320)
    val InkSoft = Color(0xFF0B1A2A)
    val Surface = Color(0xFF0F2032)
    val Card = Color(0xFF14283D)
    val CardHigh = Color(0xFF1A3049)
    val Stroke = Color(0xFF243C55)
    val Teal = Color(0xFF21C7B7)
    val TealDim = Color(0xFF14867C)
    val Text = Color(0xFFEDF4FA)
    val TextDim = Color(0xFF93A9BE)
    val FlagBlue = Color(0xFF00B5E2)
    val FlagRed = Color(0xFFE62235)
    val FlagGreen = Color(0xFF00AF66)
    val Danger = Color(0xFFFF6B6B)
}

private val Scheme = darkColorScheme(
    primary = AppColors.Teal,
    onPrimary = Color(0xFF03211F),
    primaryContainer = AppColors.TealDim,
    onPrimaryContainer = Color(0xFFE8FFFC),
    secondary = AppColors.FlagBlue,
    onSecondary = Color(0xFF001E28),
    background = AppColors.Ink,
    onBackground = AppColors.Text,
    surface = AppColors.Surface,
    onSurface = AppColors.Text,
    surfaceVariant = AppColors.Card,
    onSurfaceVariant = AppColors.TextDim,
    surfaceContainer = AppColors.Surface,
    surfaceContainerHigh = AppColors.Card,
    surfaceContainerHighest = AppColors.CardHigh,
    outline = AppColors.Stroke,
    outlineVariant = AppColors.Stroke,
    error = AppColors.Danger,
    onError = Color(0xFF2A0505),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
    ),
)

@Composable
fun RadioAzTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
}
