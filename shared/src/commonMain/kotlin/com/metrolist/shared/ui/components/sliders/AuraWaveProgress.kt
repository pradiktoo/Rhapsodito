/**
 * Rhapsodito, based on Metrolist (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.components.sliders

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val AURA_BAR_COUNT = 48
private const val AURA_GROW_SPREAD = 0.6f
private const val AURA_PULSE_REACH = 2.5f
private const val AURA_PULSE_DEPTH = 0.35f
private val AuraWaveHeight = 36.dp
private val AuraMaxBarWidth = 3.dp

// Bar heights are seeded from the song so each track keeps its own waveform shape.
private fun auraBarHeights(songId: String?): FloatArray {
    var seed = (songId?.hashCode() ?: 0).toLong() and 0x7fffffffL
    val heights = FloatArray(AURA_BAR_COUNT)
    for (i in 0 until AURA_BAR_COUNT) {
        seed = (seed * 1_103_515_245L + 12_345L) and 0x7fffffffL
        val noise = (seed % 1_000L) / 1_000f
        val envelope = 0.35f + 0.65f * sin(PI.toFloat() * (i + 0.5f) / AURA_BAR_COUNT)
        heights[i] = (envelope * (0.45f + 0.55f * noise)).coerceIn(0.18f, 1f)
    }
    return heights
}

private fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val x = t - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}

@Composable
internal fun AuraWaveProgress(
    progress: () -> Float,
    color: Color,
    isPlaying: Boolean,
    isDragging: Boolean,
    animate: Boolean,
    songId: String?,
    modifier: Modifier = Modifier,
) {
    val heights = remember(songId) { auraBarHeights(songId) }
    val grow = remember(songId) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(songId, animate) {
        if (animate) grow.animateTo(1f, tween(durationMillis = 900, easing = LinearEasing)) else grow.snapTo(1f)
    }
    val pulsing = animate && isPlaying && !isDragging
    val phase =
        if (pulsing) {
            rememberInfiniteTransition(label = "auraPulse")
                .animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(durationMillis = 760, easing = LinearEasing), RepeatMode.Restart),
                    label = "auraPulsePhase",
                )
        } else {
            null
        }

    Canvas(modifier.fillMaxWidth().height(AuraWaveHeight)) {
        val slot = size.width / AURA_BAR_COUNT
        val barWidth = minOf(slot * 0.5f, AuraMaxBarWidth.toPx())
        val head = progress().coerceIn(0f, 1f) * AURA_BAR_COUNT
        val growth = grow.value
        val pulse = phase?.value
        val unplayed = color.copy(alpha = color.alpha * 0.3f)
        scale(scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, scaleY = 1f) {
            for (i in 0 until AURA_BAR_COUNT) {
                // Bars grow in from the start of the track so a new song visibly redraws its wave.
                val local = (growth * (1f + AURA_GROW_SPREAD) - AURA_GROW_SPREAD * i / AURA_BAR_COUNT).coerceIn(0f, 1f)
                var height = heights[i] * size.height * easeOutBack(local)
                val distance = abs(i + 0.5f - head)
                if (pulse != null && distance < AURA_PULSE_REACH) {
                    val weight = 1f - distance / AURA_PULSE_REACH
                    height *= 1f + AURA_PULSE_DEPTH * weight * sin(2f * PI.toFloat() * (pulse + i * 0.17f))
                }
                height = height.coerceIn(barWidth, size.height)
                val x = slot * i + slot / 2f
                drawLine(
                    color = if (i + 0.5f <= head) color else unplayed,
                    start = Offset(x, center.y - height / 2f),
                    end = Offset(x, center.y + height / 2f),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
