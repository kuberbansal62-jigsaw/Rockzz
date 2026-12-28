package com.rockzz.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val RockzzBg = Color(0xFF06080E)
val RockzzSurface = Color(0xFF111624)
val RockzzSurfaceVariant = Color(0xFF1A2136)
val RockzzPrimary = Color(0xFFFF3B6B)
val RockzzSecondary = Color(0xFF8A5CFF)
val RockzzTertiary = Color(0xFF2CE6FF)
val RockzzTextPrimary = Color(0xFFF6F8FF)
val RockzzTextSecondary = Color(0xFFA2ACC4)

private val RockzzDarkColorScheme = darkColorScheme(
    primary = RockzzPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF52122A),
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = RockzzSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2D1E63),
    onSecondaryContainer = Color(0xFFE7DEFF),
    tertiary = RockzzTertiary,
    onTertiary = Color(0xFF002026),
    background = RockzzBg,
    onBackground = RockzzTextPrimary,
    surface = RockzzSurface,
    onSurface = RockzzTextPrimary,
    surfaceVariant = RockzzSurfaceVariant,
    onSurfaceVariant = RockzzTextSecondary,
    outline = Color(0xFF333C54),
    error = Color(0xFFFF5C77),
    onError = Color.White
)

private val RockzzTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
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
