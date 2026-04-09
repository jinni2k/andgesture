package com.jinni.andgesture.engine

import kotlin.math.abs
import kotlin.math.min

/**
 * Dynamic Time Warping (DTW) matcher for tap-interval sequences.
 *
 * DTW measures similarity between two temporal sequences that may vary in speed.
 * e.g., 337 박수 tapped slightly faster still matches the stored reference.
 */
object DtwMatcher {

    /**
     * Computes the DTW distance between [reference] and [candidate] interval lists.
     * Lower = closer match.
     */
    fun distance(reference: List<Long>, candidate: List<Long>): Double {
        val n = reference.size
        val m = candidate.size
        if (n == 0 || m == 0) return Double.MAX_VALUE

        val dtw = Array(n + 1) { DoubleArray(m + 1) { Double.MAX_VALUE } }
        dtw[0][0] = 0.0

        for (i in 1..n) {
            for (j in 1..m) {
                val cost = abs(reference[i - 1] - candidate[j - 1]).toDouble()
                dtw[i][j] = cost + min(
                    dtw[i - 1][j],
                    min(dtw[i][j - 1], dtw[i - 1][j - 1])
                )
            }
        }
        return dtw[n][m]
    }

    /**
     * Returns true if [candidate] matches [reference] within [tolerancePercent].
     *
     * Size check: candidate length must be within ±1 of reference.
     * Distance check: DTW distance < (avgInterval * count * tolerance).
     */
    fun isMatch(
        reference: List<Long>,
        candidate: List<Long>,
        tolerancePercent: Float = 0.4f
    ): Boolean {
        if (reference.isEmpty() || candidate.isEmpty()) return false
        if (kotlin.math.abs(reference.size - candidate.size) > 1) return false

        val maxAllowedDistance = reference.average() * reference.size * tolerancePercent
        return distance(reference, candidate) < maxAllowedDistance
    }
}
