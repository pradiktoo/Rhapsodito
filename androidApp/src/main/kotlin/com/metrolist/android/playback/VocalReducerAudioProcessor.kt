/**
 * Rhapsodito, based on Metrolist (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.metrolist.shared.playback.SingMode
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val BASS_KEEP_HZ = 160.0
private const val SIDE_LIFT = 0.25f

/**
 * Sing mode's vocal reducer. Lead vocals usually sit in the centre of a stereo mix, so the processor
 * removes the centre (mid) signal above the bass range and keeps the sides untouched. Bass and kick drum,
 * also mixed in the centre, are kept by low-passing the mid channel and adding that part back.
 * Bypassed completely while Sing mode is off, and for anything that is not 16-bit stereo PCM.
 */
@OptIn(UnstableApi::class)
internal class VocalReducerAudioProcessor(
    private val vocalLevel: () -> Float = { SingMode.vocalLevel.value },
) : BaseAudioProcessor() {
    private var pendingInput = AudioProcessor.EMPTY_BUFFER
    private var pendingOutput = AudioProcessor.EMPTY_BUFFER
    private val passthrough = PassthroughView()
    private var samples = ShortArray(0)

    // Low-pass biquad (RBJ, Butterworth Q) on the mid channel.
    private var b0 = 0.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    // Reduction actually applied; eased toward the target to avoid clicks when the slider moves.
    private var currentReduction = 0f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount != 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val w0 = 2.0 * PI * BASS_KEEP_HZ / inputAudioFormat.sampleRate
        val alpha = sin(w0) / (2.0 / sqrt(2.0))
        val a0 = 1.0 + alpha
        val cosw = cos(w0)
        b0 = (1.0 - cosw) / 2.0 / a0
        b1 = (1.0 - cosw) / a0
        b2 = b0
        a1 = -2.0 * cosw / a0
        a2 = (1.0 - alpha) / a0
        resetFilter()
        return inputAudioFormat
    }

    private fun resetFilter() {
        x1 = 0.0
        x2 = 0.0
        y1 = 0.0
        y2 = 0.0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (pendingOutput.hasRemaining()) return
        if (pendingInput !== AudioProcessor.EMPTY_BUFFER) {
            pendingInput.position(pendingInput.limit())
            pendingInput = AudioProcessor.EMPTY_BUFFER
            pendingOutput = AudioProcessor.EMPTY_BUFFER
        }
        val size = inputBuffer.remaining()
        if (size == 0) return
        val target = 1f - vocalLevel().coerceIn(0f, 1f)
        if (target <= 0.001f && currentReduction <= 0.001f) {
            currentReduction = 0f
            resetFilter()
            pendingInput = inputBuffer
            pendingOutput = passthrough.of(inputBuffer)
            return
        }
        val count = size / 2
        if (samples.size < count) samples = ShortArray(count)
        inputBuffer.asShortBuffer().get(samples, 0, count)
        inputBuffer.position(inputBuffer.limit())

        val frames = count / 2
        val start = currentReduction
        val step = if (frames > 0) (target - start) / frames else 0f
        var reduction = start
        for (frame in 0 until frames) {
            reduction += step
            val i = frame * 2
            val left = samples[i].toDouble()
            val right = samples[i + 1].toDouble()
            val mid = (left + right) * 0.5
            val side = (left - right) * 0.5
            val low = b0 * mid + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = mid
            y2 = y1
            y1 = low
            val outMid = mid - reduction * (mid - low)
            val outSide = side * (1.0 + SIDE_LIFT * reduction)
            samples[i] = (outMid + outSide).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            samples[i + 1] = (outMid - outSide).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        currentReduction = target

        val output = replaceOutputBuffer(size)
        output.asShortBuffer().put(samples, 0, count)
        output.position(count * 2)
        output.flip()
    }

    override fun getOutput(): ByteBuffer {
        if (pendingInput !== AudioProcessor.EMPTY_BUFFER) {
            super.getOutput()
            return pendingOutput
        }
        return super.getOutput()
    }

    override fun isEnded(): Boolean = super.isEnded() && !pendingOutput.hasRemaining()

    override fun onQueueEndOfStream() {
        if (!pendingOutput.hasRemaining() && pendingInput !== AudioProcessor.EMPTY_BUFFER) {
            pendingInput.position(pendingInput.limit())
            pendingInput = AudioProcessor.EMPTY_BUFFER
            pendingOutput = AudioProcessor.EMPTY_BUFFER
        }
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        pendingInput = AudioProcessor.EMPTY_BUFFER
        pendingOutput = AudioProcessor.EMPTY_BUFFER
        resetFilter()
    }

    override fun onReset() {
        pendingInput = AudioProcessor.EMPTY_BUFFER
        pendingOutput = AudioProcessor.EMPTY_BUFFER
        passthrough.reset()
        resetFilter()
        currentReduction = 0f
    }
}
