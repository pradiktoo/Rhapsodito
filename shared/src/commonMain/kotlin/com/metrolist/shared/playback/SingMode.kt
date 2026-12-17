/**
 * Rhapsodito, based on Metrolist (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Karaoke ("Nyanyi") state shared between the player UI and the platform audio pipeline.
 * [vocalLevel] is 1 for the original mix and 0 for the strongest vocal reduction.
 */
object SingMode {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private val _vocalLevel = MutableStateFlow(1f)
    val vocalLevel: StateFlow<Float> = _vocalLevel.asStateFlow()

    // Remembered while the session lasts, so reopening Sing mode restores the last slider position.
    private var lastSingLevel = 0.2f

    fun open() {
        _active.value = true
        _vocalLevel.value = lastSingLevel
    }

    fun close() {
        _active.value = false
        _vocalLevel.value = 1f
    }

    fun setVocalLevel(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        lastSingLevel = clamped
        if (_active.value) _vocalLevel.value = clamped
    }
}
