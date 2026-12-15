/**
 * Rhapsodito, based on Metrolist (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// One soft blob of light: it drifts on a slow Lissajous path around its anchor and breathes a little.
private class AuraBlob(
    val cx: Float,
    val cy: Float,
    val ax: Float,
    val ay: Float,
    val fx: Float,
    val fy: Float,
    val phase: Float,
    val radius: Float,
    val colorSlot: Int,
)

// Fixed seeds keep the layout calm and identical between songs; only the colours follow the artwork.
private val AuraBlobs =
    listOf(
        AuraBlob(0.15f, 0.12f, 0.18f, 0.10f, 0.070f, 0.050f, 0.0f, 0.55f, 0),
        AuraBlob(0.85f, 0.25f, 0.16f, 0.14f, -0.060f, 0.045f, 1.7f, 0.50f, 1),
        AuraBlob(0.30f, 0.55f, 0.22f, 0.12f, 0.050f, -0.060f, 3.1f, 0.48f, 2),
        AuraBlob(0.75f, 0.70f, 0.20f, 0.16f, -0.045f, 0.055f, 4.4f, 0.52f, 0),
        AuraBlob(0.50f, 0.92f, 0.25f, 0.08f, 0.040f, 0.035f, 5.6f, 0.46f, 1),
    )

private const val AuraColorCrossfadeMs = 1_200

/**
 * The player's "aura": large, very soft blobs in the artwork's colours that drift slowly behind the player.
 * Time only advances while [animate] is true, so the aura rests when playback pauses or the player is hidden.
 */
@Composable
internal fun PlayerAuraBackground(
    colors: List<Color>,
    animate: Boolean,
    strength: Float,
    speed: Float,
    baseColor: Color,
    modifier: Modifier = Modifier,
) {
    val source = colors.ifEmpty { listOf(baseColor) }
    val slot0 by animateColorAsState(source[0], tween(AuraColorCrossfadeMs), label = "aura0")
    val slot1 by animateColorAsState(source.getOrElse(1) { source[0] }, tween(AuraColorCrossfadeMs), label = "aura1")
    val slot2 by animateColorAsState(source.getOrElse(2) { source.last() }, tween(AuraColorCrossfadeMs), label = "aura2")
    val latestSpeed by rememberUpdatedState(speed.coerceIn(0.1f, 3f))
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                time += (now - last) / 1_000_000_000f * latestSpeed
                last = now
            }
        }
    }
    val alpha = strength.coerceIn(0f, 1f) * 0.55f

    Canvas(modifier.fillMaxSize()) {
        drawRect(baseColor)
        if (alpha <= 0f) return@Canvas
        val span = max(size.width, size.height)
        val t = time
        for (blob in AuraBlobs) {
            val color =
                when (blob.colorSlot) {
                    0 -> slot0
                    1 -> slot1
                    else -> slot2
                }
            val center =
                Offset(
                    (blob.cx + sin(t * blob.fx * 6f + blob.phase) * blob.ax) * size.width,
                    (blob.cy + cos(t * blob.fy * 6f + blob.phase * 1.3f) * blob.ay) * size.height,
                )
            val radius = blob.radius * span * (0.92f + 0.08f * sin(t * 0.3f + blob.phase))
            drawCircle(
                brush =
                    Brush.radialGradient(
                        0f to color.copy(alpha = alpha),
                        0.45f to color.copy(alpha = alpha * 0.45f),
                        1f to Color.Transparent,
                        center = center,
                        radius = radius,
                    ),
                radius = radius,
                center = center,
                blendMode = BlendMode.Screen,
            )
        }
        // Keeps the title and controls readable over the brightest part of the aura.
        drawRect(
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.10f),
                0.55f to Color.Black.copy(alpha = 0.20f),
                1f to Color.Black.copy(alpha = 0.45f),
            ),
        )
    }
}
