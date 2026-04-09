package com.jinni.andgesture.engine

/**
 * Collects tap timestamps in real-time and converts them to an interval sequence.
 * Used in [PatternRegisterActivity] for recording new gesture profiles.
 *
 * A pattern is "complete" when:
 *  - [MAX_TAPS] is reached, OR
 *  - [finalizePattern] is called explicitly (user presses Done)
 *
 * After [PATTERN_TIMEOUT_MS] of silence, the buffer auto-resets so the user
 * can start fresh without pressing Reset.
 */
class PatternRecorder {

    companion object {
        private const val PATTERN_TIMEOUT_MS = 2500L
        private const val MIN_TAPS = 2
        private const val MAX_TAPS = 30
    }

    private val tapTimestamps = mutableListOf<Long>()
    private var lastTapTimeMs = 0L

    /** Called when a complete pattern interval list is ready for saving. */
    var onPatternComplete: ((intervals: List<Long>) -> Unit)? = null

    fun recordTap(timestampMs: Long) {
        // Auto-reset if too much silence has passed
        if (lastTapTimeMs > 0 && (timestampMs - lastTapTimeMs) > PATTERN_TIMEOUT_MS) {
            tapTimestamps.clear()
        }

        tapTimestamps.add(timestampMs)
        lastTapTimeMs = timestampMs

        if (tapTimestamps.size >= MAX_TAPS) {
            finalizePattern()
        }
    }

    /** Explicitly ends the recording and fires [onPatternComplete]. */
    fun finalizePattern() {
        if (tapTimestamps.size >= MIN_TAPS) {
            val intervals = tapTimestamps.zipWithNext { a, b -> b - a }
            onPatternComplete?.invoke(intervals)
        }
        reset()
    }

    fun reset() {
        tapTimestamps.clear()
        lastTapTimeMs = 0L
    }

    fun getTapCount(): Int = tapTimestamps.size
}
