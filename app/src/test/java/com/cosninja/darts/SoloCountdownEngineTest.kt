package com.cosninja.darts

import com.cosninja.darts.game.SoloCountdownEngine
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.model.GameMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoloCountdownEngineTest {

    @Test
    fun initialStates_support301And501() {
        val s301 = SoloCountdownEngine.createInitial(GameMode.SOLO_301)
        assertEquals(301, s301.startingScore)
        assertEquals(301, s301.remainingScore)
        assertEquals(301, s301.roundStartScore)
        assertEquals(1, s301.roundNumber)
        assertEquals(0, s301.dartInRound)
        assertFalse(s301.isFinished)

        val s501 = SoloCountdownEngine.createInitial(GameMode.SOLO_501)
        assertEquals(501, s501.startingScore)
        assertEquals(501, s501.remainingScore)
        assertEquals(501, s501.roundStartScore)
    }

    @Test
    fun deductionAndRoundRollover_deductsPerDartAndAdvancesAfterThreeDarts() {
        var state = SoloCountdownEngine.createInitial(GameMode.SOLO_301)

        // Dart 1: 10 pts -> 291
        val r1 = SoloCountdownEngine.applyPoints(state, 10)
        assertEquals(SoloShotOutcome.SCORED, r1.outcome)
        assertEquals(291, r1.state.remainingScore)
        assertEquals(301, r1.state.roundStartScore)
        assertEquals(1, r1.state.roundNumber)
        assertEquals(1, r1.state.dartInRound)

        // Dart 2: 8 pts -> 283
        val r2 = SoloCountdownEngine.applyPoints(r1.state, 8)
        assertEquals(SoloShotOutcome.SCORED, r2.outcome)
        assertEquals(283, r2.state.remainingScore)
        assertEquals(301, r2.state.roundStartScore)
        assertEquals(2, r2.state.dartInRound)

        // Dart 3: 5 pts -> 278, round completes and advances to Round 2
        val r3 = SoloCountdownEngine.applyPoints(r2.state, 5)
        assertEquals(SoloShotOutcome.ROUND_COMPLETE, r3.outcome)
        assertEquals(278, r3.state.remainingScore)
        assertEquals(278, r3.state.roundStartScore)
        assertEquals(2, r3.state.roundNumber)
        assertEquals(0, r3.state.dartInRound)
        assertEquals(3, r3.state.totalDartsThrown)
        state = r3.state
        assertFalse(state.isFinished)
    }

    @Test
    fun bustBelowZero_revertsEntireRoundToRoundStartScore() {
        val base = SoloCountdownEngine.createInitial(GameMode.SOLO_301).copy(
            remainingScore = 12,
            roundStartScore = 12,
            roundNumber = 10,
            dartInRound = 0,
            totalDartsThrown = 27
        )

        // Dart 1: 8 pts -> remaining = 4 (still inside Round 10)
        val afterDart1 = SoloCountdownEngine.applyPoints(base, 8)
        assertEquals(SoloShotOutcome.SCORED, afterDart1.outcome)
        assertEquals(4, afterDart1.state.remainingScore)
        assertEquals(12, afterDart1.state.roundStartScore)

        // Dart 2: 10 pts -> candidate = -6 (< 0) -> BUST! Must revert to 12 and move to Round 11
        val bustResult = SoloCountdownEngine.applyPoints(afterDart1.state, 10)
        assertEquals(SoloShotOutcome.BUST, bustResult.outcome)
        assertEquals(12, bustResult.state.remainingScore)
        assertEquals(12, bustResult.state.roundStartScore)
        assertEquals(11, bustResult.state.roundNumber)
        assertEquals(0, bustResult.state.dartInRound)
        assertEquals(1, bustResult.state.bustCount)
        assertEquals(29, bustResult.state.totalDartsThrown)
        assertFalse(bustResult.state.isFinished)
    }

    @Test
    fun bustOnExactlyOneRemaining_revertsEntireRoundToRoundStartScore() {
        val base = SoloCountdownEngine.createInitial(GameMode.SOLO_501).copy(
            remainingScore = 11,
            roundStartScore = 11,
            roundNumber = 18,
            dartInRound = 0,
            totalDartsThrown = 51
        )

        // Dart 1: 5 pts -> remaining = 6
        val afterDart1 = SoloCountdownEngine.applyPoints(base, 5)
        assertEquals(6, afterDart1.state.remainingScore)

        // Dart 2: 5 pts -> candidate = 1 (== 1) -> BUST! Must revert to 11 and advance to Round 19
        val bustResult = SoloCountdownEngine.applyPoints(afterDart1.state, 5)
        assertEquals(SoloShotOutcome.BUST, bustResult.outcome)
        assertEquals(11, bustResult.state.remainingScore)
        assertEquals(11, bustResult.state.roundStartScore)
        assertEquals(19, bustResult.state.roundNumber)
        assertEquals(0, bustResult.state.dartInRound)
        assertEquals(1, bustResult.state.bustCount)
        assertFalse(bustResult.state.isFinished)
    }

    @Test
    fun exactZeroCheckout_winsImmediately() {
        val base = SoloCountdownEngine.createInitial(GameMode.SOLO_301).copy(
            remainingScore = 18,
            roundStartScore = 18,
            roundNumber = 12,
            dartInRound = 0,
            totalDartsThrown = 33
        )

        // Dart 1: 8 pts -> 10 remaining
        val afterDart1 = SoloCountdownEngine.applyPoints(base, 8)
        assertEquals(10, afterDart1.state.remainingScore)

        // Dart 2: Bullseye (x=0.5, y=0.5 -> 10 pts) -> 0 remaining -> CHECKOUT!
        val checkout = SoloCountdownEngine.applyShot(afterDart1.state, 0.5f, 0.5f)
        assertEquals(SoloShotOutcome.CHECKOUT, checkout.outcome)
        assertEquals(10, checkout.points)
        assertEquals(0, checkout.state.remainingScore)
        assertTrue(checkout.state.isFinished)
        assertEquals(12, checkout.state.roundNumber)
        assertEquals(2, checkout.state.dartInRound)
        assertEquals(35, checkout.state.totalDartsThrown)
    }
}
