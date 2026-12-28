package com.rockzz.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val RockzzBg = Color(0xFF0A0C12)
val RockzzSurface = Color(0xFF131722)
val RockzzSurfaceVariant = Color(0xFF1D2333)
val RockzzPrimary = Color(0xFFFF3366)
val RockzzSecondary = Color(0xFF7C4DFF)
val RockzzTertiary = Color(0xFF00E5FF)
val RockzzTextPrimary = Color(0xFFF4F6FB)
val RockzzTextSecondary = Color(0xFF9AA3B8)

private val RockzzDarkColorScheme = darkColorScheme(
    primary = RockzzPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A1026),
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = RockzzSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2B1C5C),
    onSecondaryContainer = Color(0xFFE7DEFF),
    tertiary = RockzzTertiary,
    onTertiary = Color(0xFF002026),
    background = RockzzBg,
    onBackground = RockzzTextPrimary,
    surface = RockzzSurface,
    onSurface = RockzzTextPrimary,
    surfaceVariant = RockzzSurfaceVariant,
    onSurfaceVariant = RockzzTextSecondary,
    outline = Color(0xFF2E3548),
    error = Color(0xFFFF5C77),
    onError = Color.White
)

private val RockzzTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun RockzzTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RockzzDarkColorScheme,
        typography = RockzzTypography,
        content = content
    )
}
