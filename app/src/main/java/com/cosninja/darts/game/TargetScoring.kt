package com.cosninja.darts.game

import com.cosninja.darts.model.MatchWinner
import kotlin.math.hypot

/**
 * Pure geometric ring scoring and dart flight timing calculations.
 *
 * Normalized target coordinates:
 * - x in [0.0, 1.0] (0 = left edge, 0.5 = center, 1 = right edge)
 * - y in [0.0, 1.0] (0 = top edge, 0.5 = center, 1 = bottom edge)
 * - speed in [0.0, 1.0] (0 = slow throw, 1 = fast throw)
 */
object TargetScoring {

    data class RingSpec(
        val radius: Float,
        val points: Int
    )

    const val CENTER_X = 0.5f
    const val CENTER_Y = 0.5f

    const val RING_10_RADIUS = 0.06f
    const val RING_8_RADIUS = 0.14f
    const val RING_5_RADIUS = 0.24f
    const val RING_2_RADIUS = 0.34f
    const val RING_1_RADIUS = 0.44f

    /** Ordered from outermost to innermost for Canvas painting. */
    val RINGS_OUTER_TO_INNER: List<RingSpec> = listOf(
        RingSpec(RING_1_RADIUS, 1),
        RingSpec(RING_2_RADIUS, 2),
        RingSpec(RING_5_RADIUS, 5),
        RingSpec(RING_8_RADIUS, 8),
        RingSpec(RING_10_RADIUS, 10)
    )

    /**
     * Calculates geometric ring score: 10 / 8 / 5 / 2 / 1 / 0 (miss).
     */
    fun calculatePoints(x: Float, y: Float): Int {
        val clampedX = x.coerceIn(0f, 1f)
        val clampedY = y.coerceIn(0f, 1f)
        val distance = hypot(
            (clampedX - CENTER_X).toDouble(),
            (clampedY - CENTER_Y).toDouble()
        ).toFloat()

        return when {
            distance <= RING_10_RADIUS -> 10
            distance <= RING_8_RADIUS -> 8
            distance <= RING_5_RADIUS -> 5
            distance <= RING_2_RADIUS -> 2
            distance <= RING_1_RADIUS -> 1
            else -> 0
        }
    }

    /**
     * Maps normalized throw speed [0f..1f] to dart flight animation duration in milliseconds.
     * Faster flings produce shorter, sharper flight times.
     */
    fun flightDurationMs(speed: Float): Int {
        val normalized = speed.coerceIn(0f, 1f)
        return (720f - normalized * 500f).toInt().coerceIn(220, 720)
    }

    /**
     * Determines the match winner once both players have finished all darts.
     */
    fun determineWinner(p1Score: Int, p2Score: Int): MatchWinner = when {
        p1Score > p2Score -> MatchWinner.P1
        p2Score > p1Score -> MatchWinner.P2
        else -> MatchWinner.DRAW
    }
}
