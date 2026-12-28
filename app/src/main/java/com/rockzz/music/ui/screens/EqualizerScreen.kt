package com.rockzz.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rockzz.music.domain.model.EqBand
import com.rockzz.music.domain.model.EqualizerState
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
            .padding(bottom = 120.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
            IconButton(
                onClick = {
                    onSelectPreset(0)
                    onBassBoostChange(0)
                    onVirtualizerChange(0)
                }
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset EQ")
            }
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
                FilterChip(
                    selected = eqState.selectedPresetIndex == index,
                    onClick = { onSelectPreset(index) },
                    label = { Text(preset.name) }
                )
            }
            if (eqState.selectedPresetIndex == EqualizerState.CUSTOM_PRESET_INDEX) {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Custom",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Frequency Bands",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(16.dp))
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

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        VerticalEqFader(
            value = band.currentLevelMb,
            min = band.minLevelMb,
            max = band.maxLevelMb,
            enabled = enabled,
            onValueChange = onLevelChange,
            modifier = Modifier
                .width(44.dp)
                .height(180.dp)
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
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val centerLineColor = MaterialTheme.colorScheme.outline
    val thumbColor = if (enabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant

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
            start = Offset(centerX - 14.dp.toPx(), zeroY),
            end = Offset(centerX + 14.dp.toPx(), zeroY),
            strokeWidth = 1.5.dp.toPx()
        )

        val fillTop = minOf(thumbY, zeroY)
        val fillHeight = kotlin.math.abs(zeroY - thumbY)
        if (fillHeight > 1f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(centerX - trackWidth / 2f, fillTop),
                size = Size(trackWidth, fillHeight),
                cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
            )
        }

        drawCircle(
            color = thumbColor,
            radius = thumbRadius,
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
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..1000f,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
