package com.rockzz.music.ui.theme

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

data class ArtworkAmbientColors(
    val primary: Color = RockzzPrimary,
    val secondary: Color = RockzzSecondary
)

@Composable
fun rememberArtworkAmbientColors(artworkUrl: String?): ArtworkAmbientColors {
    val context = LocalContext.current
    var targetColors by remember { mutableStateOf(ArtworkAmbientColors()) }

    LaunchedEffect(artworkUrl) {
        if (artworkUrl.isNullOrBlank()) {
            targetColors = ArtworkAmbientColors()
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val loader = SingletonImageLoader.get(context)
                val request = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(64, 64)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
                extractVibrantPair(result.image.toBitmap())
            }.getOrNull()
        }
        if (extracted != null) {
            targetColors = extracted
        }
    }

    val primary by animateColorAsState(
        targetValue = targetColors.primary,
        animationSpec = tween(750),
        label = "ambientPrimary"
    )
    val secondary by animateColorAsState(
        targetValue = targetColors.secondary,
        animationSpec = tween(750),
        label = "ambientSecondary"
    )
    return ArtworkAmbientColors(primary, secondary)
}

private fun extractVibrantPair(bitmap: Bitmap): ArtworkAmbientColors {
    val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
    val hsv = FloatArray(3)
    var bestPrimary = RockzzPrimary
    var bestPrimaryScore = -1f
    var bestSecondary = RockzzSecondary
    var bestSecondaryScore = -1f

    for (y in 0 until scaled.height) {
        for (x in 0 until scaled.width) {
            val pixel = scaled.getPixel(x, y)
            android.graphics.Color.colorToHSV(pixel, hsv)
            val sat = hsv[1]
            val value = hsv[2]
            if (value < 0.2f || (sat < 0.18f && value > 0.85f)) continue
            val score = sat * 1.4f + (1f - kotlin.math.abs(value - 0.62f))
            if (score > bestPrimaryScore) {
                bestSecondary = bestPrimary
                bestSecondaryScore = bestPrimaryScore
                bestPrimary = Color(pixel)
                bestPrimaryScore = score
            } else if (score > bestSecondaryScore && Color(pixel) != bestPrimary) {
                bestSecondary = Color(pixel)
                bestSecondaryScore = score
            }
        }
    }
    return ArtworkAmbientColors(
        primary = bestPrimary,
        secondary = if (bestSecondaryScore > 0f) bestSecondary else RockzzSecondary
    )
}

@Composable
fun LiquidMeshBackground(
    primaryGlow: Color = RockzzPrimary,
    secondaryGlow: Color = RockzzSecondary,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquidMesh")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = RockzzBg)

        val orb1Center = Offset(
            x = size.width * (0.18f + 0.11f * cos(phase)),
            y = size.height * (0.14f + 0.06f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow.copy(alpha = 0.34f), Color.Transparent),
                center = orb1Center,
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = orb1Center
        )

        val orb2Center = Offset(
            x = size.width * (0.85f + 0.09f * sin(phase * 0.8f)),
            y = size.height * (0.28f + 0.08f * cos(phase * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(RockzzTertiary.copy(alpha = 0.25f), Color.Transparent),
                center = orb2Center,
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = orb2Center
        )

        val orb3Center = Offset(
            x = size.width * (0.22f + 0.10f * sin(phase + 2.1f)),
            y = size.height * (0.62f + 0.07f * cos(phase + 2.1f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryGlow.copy(alpha = 0.28f), Color.Transparent),
                center = orb3Center,
                radius = size.width * 0.68f
            ),
            radius = size.width * 0.68f,
            center = orb3Center
        )

        val orb4Center = Offset(
            x = size.width * (0.78f + 0.10f * cos(phase + 1.1f)),
            y = size.height * (0.84f + 0.05f * sin(phase + 1.1f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    RockzzAmber.copy(alpha = 0.16f),
                    RockzzMint.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = orb4Center,
                radius = size.width * 0.62f
            ),
            radius = size.width * 0.62f,
            center = orb4Center
        )
    }
}

fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    accent: Color = RockzzPrimary,
    secondaryAccent: Color = RockzzTertiary,
    fillAlpha: Float = 0.60f,
    borderWidth: Dp = 1.dp
): Modifier = composed {
    this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF232C46).copy(alpha = fillAlpha),
                    Color(0xFF101524).copy(alpha = (fillAlpha + 0.16f).coerceAtMost(0.90f))
                )
            ),
            shape = shape
        )
        .background(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.13f),
                    secondaryAccent.copy(alpha = 0.09f),
                    accent.copy(alpha = 0.11f),
                    RockzzSecondary.copy(alpha = 0.07f)
                )
            ),
            shape = shape
        )
        .border(
            border = BorderStroke(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.44f),
                        secondaryAccent.copy(alpha = 0.40f),
                        accent.copy(alpha = 0.36f),
                        RockzzAmber.copy(alpha = 0.24f)
                    )
                )
            ),
            shape = shape
        )
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accent: Color = MaterialTheme.colorScheme.primary,
    secondaryAccent: Color = RockzzTertiary,
    fillAlpha: Float = 0.62f,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    CompositionLocalProvider(LocalContentColor provides RockzzTextPrimary) {
        Box(
            modifier = modifier.liquidGlass(
                shape = shape,
                accent = accent,
                secondaryAccent = secondaryAccent,
                fillAlpha = fillAlpha
            ),
            content = content
        )
    }
}

@Composable
fun LiquidFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentColor: Color = RockzzTertiary,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) primary.copy(alpha = 0.34f) else Color(0xFF1A2238).copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            brush = if (selected) {
                Brush.linearGradient(listOf(Color.White.copy(0.65f), accentColor, primary))
            } else {
                Brush.linearGradient(
                    listOf(Color.White.copy(0.30f), accentColor.copy(0.22f), Color.White.copy(0.10f))
                )
            }
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else RockzzTextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun LiquidShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shift"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.05f),
                        RockzzTertiary.copy(alpha = 0.14f),
                        RockzzPrimary.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.05f)
                    ),
                    start = Offset(shift * 400f, 0f),
                    end = Offset(shift * 400f + 260f, 220f)
                )
            )
            .border(
                1.dp,
                Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(cornerRadius)
            )
    )
}

@Composable
fun AnimatedAudioBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.tertiary,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "audioBars")
    val b1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "b3"
    )

    val heights = if (isPlaying) listOf(b1, b2, b3) else listOf(0.35f, 0.55f, 0.35f)
    val colors = listOf(color, RockzzPrimary, RockzzMint)
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEachIndexed { idx, frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16.dp * frac).coerceAtLeast(4.dp))
                    .clip(CircleShape)
                    .background(colors[idx % colors.size])
            )
        }
    }
}
