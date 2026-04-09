package com.jinni.andgesture.model

import java.util.UUID

/**
 * Represents a saved tap-rhythm pattern linked to an action.
 * @param tapIntervals  Milliseconds between consecutive taps (n-1 values for n taps).
 * @param tolerancePercent  DTW tolerance ratio (0.4 = 40% timing slack allowed).
 */
data class GestureProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tapIntervals: List<Long>,
    val action: GestureAction,
    val tolerancePercent: Float = 0.4f,
    val isEnabled: Boolean = true
)
