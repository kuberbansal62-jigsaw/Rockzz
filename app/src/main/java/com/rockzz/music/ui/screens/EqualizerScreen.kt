package com.rockzz.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rockzz.music.domain.model.EqBand
import com.rockzz.music.domain.model.EqualizerState
import com.rockzz.music.ui.theme.LiquidFilterPill
import com.rockzz.music.ui.theme.LiquidGlassCard
import com.rockzz.music.ui.theme.LiquidPrismPalette
import com.rockzz.music.ui.theme.RockzzAmber
import com.rockzz.music.ui.theme.RockzzMint
import com.rockzz.music.ui.theme.RockzzTertiary
import com.rockzz.music.ui.theme.liquidGlass
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    eqState: EqualizerState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 190.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Equalizer",
                    style = MaterialTheme.typography.headlineMedium
                )
                val statusText = when {
                    eqState.audioSessionId == 0 -> "Play a track to attach audio session"
                    !eqState.isHardwareReady -> "AudioEffect unavailable on this output"
                    eqState.isEnabled -> "Active (Session #${eqState.audioSessionId})"
                    else -> "Bypassed (Session #${eqState.audioSessionId})"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (eqState.isEnabled && eqState.isHardwareReady) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidGlass(
                        shape = CircleShape,
                        accent = RockzzTertiary,
                        secondaryAccent = RockzzMint,
                        fillAlpha = 0.72f
                    )
                    .clickable {
                        onSelectPreset(0)
                        onBassBoostChange(0)
                        onVirtualizerChange(0)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.RestartAlt,
                    contentDescription = "Reset EQ",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = eqState.isEnabled,
                onCheckedChange = onToggleEnabled
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(eqState.presets) { index, preset ->
                LiquidFilterPill(
                    label = preset.name,
                    selected = eqState.selectedPresetIndex == index,
                    onClick = { onSelectPreset(index) }
                )
            }
            if (eqState.selectedPresetIndex == EqualizerState.CUSTOM_PRESET_INDEX) {
                item {
                    LiquidFilterPill(
                        label = "Custom",
                        selected = true,
                        onClick = {}
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            fillAlpha = 0.62f
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Frequency Response",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))

                FrequencyCurveGraph(
                    bands = eqState.bands,
                    enabled = eqState.isEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    eqState.bands.forEach { band ->
                        BandColumn(
                            band = band,
                            enabled = eqState.isEnabled,
                            onLevelChange = { level -> onBandLevelChange(band.index, level) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            accent = RockzzAmber,
            secondaryAccent = RockzzTertiary,
            fillAlpha = 0.68f
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                EffectSliderRow(
                    title = "Bass Boost",
                    value = eqState.bassBoostStrength,
                    enabled = eqState.isEnabled && (!eqState.isHardwareReady || eqState.bassBoostSupported),
                    supported = !eqState.isHardwareReady || eqState.bassBoostSupported,
                    onValueChange = onBassBoostChange
                )
                Spacer(modifier = Modifier.height(14.dp))
                EffectSliderRow(
                    title = "Virtualizer (3D Surround)",
                    value = eqState.virtualizerStrength,
                    enabled = eqState.isEnabled && (!eqState.isHardwareReady || eqState.virtualizerSupported),
                    supported = !eqState.isHardwareReady || eqState.virtualizerSupported,
                    onValueChange = onVirtualizerChange
                )
            }
        }
    }
}

@Composable
private fun FrequencyCurveGraph(
    bands: List<EqBand>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedFractions = bands.map { band ->
        val target = if (band.maxLevelMb > band.minLevelMb) {
            ((band.currentLevelMb - band.minLevelMb).toFloat() /
                (band.maxLevelMb - band.minLevelMb).toFloat()).coerceIn(0f, 1f)
        } else {
            0.5f
        }
        val anim by animateFloatAsState(
            targetValue = target,
            animationSpec = tween(220),
            label = "eqCurve_${band.index}"
        )
        anim
    }

    val primary = if (enabled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f)
    val secondary = if (enabled) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.30f)
    val tertiary = if (enabled) MaterialTheme.colorScheme.tertiary else Color.White.copy(alpha = 0.25f)

    Canvas(modifier = modifier) {
        if (animatedFractions.isEmpty()) return@Canvas

        val w = size.width
        val h = size.height
        val padX = 18.dp.toPx()
        val padY = 10.dp.toPx()
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        drawLine(
            color = Color.White.copy(alpha = 0.14f),
            start = Offset(0f, h / 2f),
            end = Offset(w, h / 2f),
            strokeWidth = 1.dp.toPx()
        )

        val points = animatedFractions.mapIndexed { idx, frac ->
            val x = if (animatedFractions.size == 1) w / 2f
            else padX + usableW * (idx.toFloat() / (animatedFractions.size - 1))
            val y = padY + usableH * (1f - frac)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    primary.copy(alpha = 0.34f),
                    tertiary.copy(alpha = 0.14f),
                    Color.Transparent
                )
            )
        )

        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                listOf(primary, secondary, tertiary, RockzzMint)
            ),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(color = Color.White, radius = 4.dp.toPx(), center = pt)
            drawCircle(color = tertiary, radius = 2.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun BandColumn(
    band: EqBand,
    enabled: Boolean,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val dbText = if (band.currentDb >= 0f) {
            String.format("+%.1f", band.currentDb)
        } else {
            String.format("%.1f", band.currentDb)
        }
        Text(
            text = "${dbText}dB",
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        VerticalEqFader(
            value = band.currentLevelMb,
            min = band.minLevelMb,
            max = band.maxLevelMb,
            enabled = enabled,
            bandColor = LiquidPrismPalette[band.index % LiquidPrismPalette.size],
            onValueChange = onLevelChange,
            modifier = Modifier
                .width(44.dp)
                .height(170.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = band.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VerticalEqFader(
    value: Int,
    min: Int,
    max: Int,
    enabled: Boolean,
    bandColor: Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (enabled) bandColor else Color.White.copy(alpha = 0.30f)
    val accentColor = if (enabled) Color.White else Color.White.copy(alpha = 0.50f)
    val trackColor = Color.White.copy(alpha = 0.10f)
    val centerLineColor = Color.White.copy(alpha = 0.24f)

    val fraction = if (max > min) {
        ((value - min).toFloat() / (max - min).toFloat()).coerceIn(0f, 1f)
    } else {
        0.5f
    }

    fun updateFromOffsetY(y: Float, heightPx: Float) {
        if (!enabled || heightPx <= 0f) return
        val clampedRatio = (1f - (y / heightPx)).coerceIn(0f, 1f)
        val newValue = (min + clampedRatio * (max - min)).roundToInt()
        onValueChange(newValue)
    }

    Canvas(
        modifier = modifier
            .pointerInput(enabled, min, max) {
                detectTapGestures { offset ->
                    updateFromOffsetY(offset.y, size.height.toFloat())
                }
            }
            .pointerInput(enabled, min, max) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    updateFromOffsetY(change.position.y, size.height.toFloat())
                }
            }
    ) {
        val trackWidth = 8.dp.toPx()
        val thumbRadius = 11.dp.toPx()
        val usableHeight = (size.height - thumbRadius * 2).coerceAtLeast(1f)
        val centerX = size.width / 2f
        val thumbY = thumbRadius + usableHeight * (1f - fraction)
        val zeroY = thumbRadius + usableHeight * 0.5f

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(centerX - trackWidth / 2f, thumbRadius),
            size = Size(trackWidth, usableHeight),
            cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
        )

        drawLine(
            color = centerLineColor,
            start = Offset(centerX - 13.dp.toPx(), zeroY),
            end = Offset(centerX + 13.dp.toPx(), zeroY),
            strokeWidth = 1.5.dp.toPx()
        )

        val fillTop = minOf(thumbY, zeroY)
        val fillHeight = kotlin.math.abs(zeroY - thumbY)
        if (fillHeight > 1f) {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(accentColor, activeColor)),
                topLeft = Offset(centerX - trackWidth / 2f, fillTop),
                size = Size(trackWidth, fillHeight),
                cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
            )
        }

        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = Offset(centerX, thumbY)
        )
        drawCircle(
            color = accentColor,
            radius = thumbRadius * 0.55f,
            center = Offset(centerX, thumbY)
        )
    }
}

@Composable
private fun EffectSliderRow(
    title: String,
    value: Int,
    enabled: Boolean,
    supported: Boolean,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (supported) "${(value / 10)}%" else "Unsupported",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..1000f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}
