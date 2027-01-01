package com.cosninja.darts.game

import com.cosninja.darts.model.AiDifficulty
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class AiTargetPoint(
    val x: Float,
    val y: Float,
    val targetPoints: Int
)

data class AiGeneratedShot(
    val target: AiTargetPoint,
    val x: Float,
    val y: Float,
    val speed: Float
)

/**
 * Geometric AI dart opponent with difficulty-scaled 2D Gaussian dispersion around strategic targets.
 *
 * All scores are still evaluated geometrically by [TargetScoring.calculatePoints] from the actual
 * landing coordinates `(x, y)` — never by directly rolling random point values.
 */
object DartAiOpponent {

    const val MIN_COORD = 0.04f
    const val MAX_COORD = 0.96f

    // Ring midpoint radii matching TargetScoring geometric bands
    private const val RING_10_MID_RADIUS = 0.0f
    private const val RING_8_MID_RADIUS = 0.10f
    private const val RING_5_MID_RADIUS = 0.19f
    private const val RING_2_MID_RADIUS = 0.29f
    private const val RING_1_MID_RADIUS = 0.39f

    /**
     * Standard deviation (in normalized [0..1] board units) per AI difficulty.
     * Easy has the widest dispersion, Normal is balanced, Hard is tightest.
     */
    fun spreadSigma(difficulty: AiDifficulty): Float = when (difficulty) {
        AiDifficulty.EASY -> 0.145f
        AiDifficulty.NORMAL -> 0.075f
        AiDifficulty.HARD -> 0.032f
    }

    /**
     * Chooses the strategic target ring point value for a 301/501 countdown remaining score:
     * - Remaining >= 12: aim for Bullseye (10) for fastest scoring without bust risk.
     * - Direct 1-dart checkout (10, 8, 5, 2): aim directly for that exact ring to hit 0.
     * - Low non-checkout score (11, 9, 7, 6, 4, 3): choose a safe ring that neither busts (< 0)
     *   nor leaves 1 (which is an immediate bust under SoloCountdownEngine rules) and sets up
     *   a clean next-dart checkout.
     */
    fun chooseTargetPoints(remainingScore: Int): Int = when {
        remainingScore >= 12 -> 10
        remainingScore == 10 -> 10
        remainingScore == 8 -> 8
        remainingScore == 5 -> 5
        remainingScore == 2 -> 2
        remainingScore == 11 -> 1 // leaves 10 (bullseye checkout), avoids 10 -> 1 bust
        remainingScore == 9 -> 1  // leaves 8 (1-dart checkout), avoids 8 -> 1 bust
        remainingScore == 7 -> 2  // leaves 5 (1-dart checkout); adjacent 5 also leaves 2
        remainingScore == 6 -> 1  // leaves 5 (1-dart checkout), avoids 5 -> 1 bust
        remainingScore == 4 -> 2  // leaves 2 (1-dart checkout), avoids 5 -> -1 bust
        remainingScore == 3 -> 1  // only legal scoring ring; leaves 2 (1-dart checkout)
        else -> 1
    }

    fun chooseTargetPoint(
        remainingScore: Int,
        random: Random = Random.Default
    ): AiTargetPoint {
        val targetPoints = chooseTargetPoints(remainingScore)
        val radius = when (targetPoints) {
            10 -> RING_10_MID_RADIUS
            8 -> RING_8_MID_RADIUS
            5 -> RING_5_MID_RADIUS
            2 -> RING_2_MID_RADIUS
            else -> RING_1_MID_RADIUS
        }
        if (radius == 0f) {
            return AiTargetPoint(
                x = TargetScoring.CENTER_X,
                y = TargetScoring.CENTER_Y,
                targetPoints = targetPoints
            )
        }
        val angle = random.nextDouble() * 2.0 * PI
        val tx = (TargetScoring.CENTER_X + radius * cos(angle).toFloat()).coerceIn(MIN_COORD, MAX_COORD)
        val ty = (TargetScoring.CENTER_Y + radius * sin(angle).toFloat()).coerceIn(MIN_COORD, MAX_COORD)
        return AiTargetPoint(x = tx, y = ty, targetPoints = targetPoints)
    }

    /**
     * Generates a single AI throw using 2D Gaussian dispersion around the strategic target point,
     * clamped to playable board bounds [MIN_COORD, MAX_COORD].
     */
    fun generateShot(
        remainingScore: Int,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): AiGeneratedShot {
        val target = chooseTargetPoint(remainingScore, random)
        val sigma = spreadSigma(difficulty)
        val (gx, gy) = nextGaussianPair(random)

        val landedX = (target.x + gx * sigma).coerceIn(MIN_COORD, MAX_COORD)
        val landedY = (target.y + gy * sigma).coerceIn(MIN_COORD, MAX_COORD)
        val speed = (0.58f + random.nextFloat() * 0.28f).coerceIn(0.45f, 0.92f)

        return AiGeneratedShot(
            target = target,
            x = landedX,
            y = landedY,
            speed = speed
        )
    }

    private fun nextGaussianPair(random: Random): Pair<Float, Float> {
        var u1 = random.nextDouble()
        while (u1 <= 1e-12) {
            u1 = random.nextDouble()
        }
        val u2 = random.nextDouble()
        val mag = sqrt(-2.0 * ln(u1))
        val z0 = mag * cos(2.0 * PI * u2)
        val z1 = mag * sin(2.0 * PI * u2)
        return z0.toFloat() to z1.toFloat()
    }
}
