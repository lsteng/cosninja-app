package com.cosninja.darts.game

import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.GameRules

enum class SoloShotOutcome {
    SCORED,
    ROUND_COMPLETE,
    BUST,
    CHECKOUT
}

data class SoloCountdownState(
    val gameMode: GameMode = GameMode.SOLO_301,
    val startingScore: Int = GameMode.SOLO_301.startingScore,
    val remainingScore: Int = GameMode.SOLO_301.startingScore,
    val roundStartScore: Int = GameMode.SOLO_301.startingScore,
    val roundNumber: Int = 1,
    val dartInRound: Int = 0,
    val dartsPerRound: Int = GameRules.SOLO_DARTS_PER_ROUND,
    val totalDartsThrown: Int = 0,
    val bustCount: Int = 0,
    val lastPoints: Int? = null,
    val lastOutcome: SoloShotOutcome? = null,
    val isFinished: Boolean = false
) {
    val roundsCompletedOrCurrent: Int
        get() = roundNumber
}

data class SoloShotResult(
    val state: SoloCountdownState,
    val points: Int,
    val outcome: SoloShotOutcome
)

/**
 * Pure 301 / 501 countdown dart rules engine:
 * - Starts at 301 or 501
 * - Each dart deducts its geometric ring score (10/8/5/2/1/0)
 * - Exact 0 wins immediately (CHECKOUT)
 * - Candidate score < 0 or == 1 triggers BUST: entire round is voided,
 *   score reverts to roundStartScore, and play advances to the next round.
 * - Every 3 valid darts completes a round and locks roundStartScore.
 */
object SoloCountdownEngine {

    fun createInitial(gameMode: GameMode): SoloCountdownState {
        val resolvedMode = if (gameMode.isSoloCountdown) gameMode else GameMode.SOLO_301
        val start = resolvedMode.startingScore
        return SoloCountdownState(
            gameMode = resolvedMode,
            startingScore = start,
            remainingScore = start,
            roundStartScore = start,
            roundNumber = 1,
            dartInRound = 0,
            dartsPerRound = GameRules.SOLO_DARTS_PER_ROUND,
            totalDartsThrown = 0,
            bustCount = 0,
            lastPoints = null,
            lastOutcome = null,
            isFinished = false
        )
    }

    fun applyPoints(current: SoloCountdownState, rawPoints: Int): SoloShotResult {
        if (current.isFinished) {
            return SoloShotResult(current, 0, SoloShotOutcome.CHECKOUT)
        }

        val points = rawPoints.coerceAtLeast(0)
        val totalThrown = current.totalDartsThrown + 1
        val nextDartInRound = current.dartInRound + 1
        val candidate = current.remainingScore - points

        return when {
            candidate == 0 -> {
                val updated = current.copy(
                    remainingScore = 0,
                    dartInRound = nextDartInRound,
                    totalDartsThrown = totalThrown,
                    lastPoints = points,
                    lastOutcome = SoloShotOutcome.CHECKOUT,
                    isFinished = true
                )
                SoloShotResult(updated, points, SoloShotOutcome.CHECKOUT)
            }

            candidate < 0 || candidate == 1 -> {
                // Bust: void current round, revert to roundStartScore, advance to next round
                val revertedScore = current.roundStartScore
                val updated = current.copy(
                    remainingScore = revertedScore,
                    roundStartScore = revertedScore,
                    roundNumber = current.roundNumber + 1,
                    dartInRound = 0,
                    totalDartsThrown = totalThrown,
                    bustCount = current.bustCount + 1,
                    lastPoints = points,
                    lastOutcome = SoloShotOutcome.BUST,
                    isFinished = false
                )
                SoloShotResult(updated, points, SoloShotOutcome.BUST)
            }

            nextDartInRound >= current.dartsPerRound -> {
                // Round complete: lock new score as next round's baseline
                val updated = current.copy(
                    remainingScore = candidate,
                    roundStartScore = candidate,
                    roundNumber = current.roundNumber + 1,
                    dartInRound = 0,
                    totalDartsThrown = totalThrown,
                    lastPoints = points,
                    lastOutcome = SoloShotOutcome.ROUND_COMPLETE,
                    isFinished = false
                )
                SoloShotResult(updated, points, SoloShotOutcome.ROUND_COMPLETE)
            }

            else -> {
                val updated = current.copy(
                    remainingScore = candidate,
                    dartInRound = nextDartInRound,
                    totalDartsThrown = totalThrown,
                    lastPoints = points,
                    lastOutcome = SoloShotOutcome.SCORED,
                    isFinished = false
                )
                SoloShotResult(updated, points, SoloShotOutcome.SCORED)
            }
        }
    }

    fun applyShot(current: SoloCountdownState, x: Float, y: Float): SoloShotResult {
        val points = TargetScoring.calculatePoints(x, y)
        return applyPoints(current, points)
    }
}
