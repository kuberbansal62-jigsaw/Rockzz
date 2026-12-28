package com.rockzz.music.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val RockzzBg = Color(0xFF06080E)
val RockzzSurface = Color(0xFF13192B)
val RockzzSurfaceVariant = Color(0xFF1E2640)
val RockzzPrimary = Color(0xFFFF3B7F)
val RockzzSecondary = Color(0xFF9D6BFF)
val RockzzTertiary = Color(0xFF2CE6FF)
val RockzzMint = Color(0xFF34F5C5)
val RockzzAmber = Color(0xFFFFB84D)
val RockzzTextPrimary = Color(0xFFF8FAFF)
val RockzzTextSecondary = Color(0xFFC8D1E8)

val LiquidPrismPalette = listOf(
    RockzzTertiary,
    RockzzPrimary,
    RockzzSecondary,
    RockzzAmber,
    RockzzMint
)

private val RockzzDarkColorScheme = darkColorScheme(
    primary = RockzzPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF56132E),
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = RockzzSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2F1F6B),
    onSecondaryContainer = Color(0xFFE7DEFF),
    tertiary = RockzzTertiary,
    onTertiary = Color(0xFF002026),
    background = RockzzBg,
    onBackground = RockzzTextPrimary,
    surface = RockzzSurface,
    onSurface = RockzzTextPrimary,
    surfaceVariant = RockzzSurfaceVariant,
    onSurfaceVariant = RockzzTextSecondary,
    outline = Color(0xFF475375),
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
        typography = RockzzTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides RockzzTextPrimary) {
            content()
        }
    }
}
