package com.cosninja.darts

import com.cosninja.darts.game.CountdownMatchEngine
import com.cosninja.darts.game.DartAiOpponent
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.game.TargetScoring
import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class AiAndCountdownMatchTest {

    @Test
    fun aiGaussianShot_isReproducibleWithSameSeed() {
        for (difficulty in AiDifficulty.entries) {
            val rngA = Random(20250410L + difficulty.ordinal)
            val rngB = Random(20250410L + difficulty.ordinal)
            repeat(50) {
                val shotA = DartAiOpponent.generateShot(remainingScore = 301, difficulty = difficulty, random = rngA)
                val shotB = DartAiOpponent.generateShot(remainingScore = 301, difficulty = difficulty, random = rngB)
                assertEquals(shotA, shotB)
            }
        }
    }

    @Test
    fun aiGaussianShot_staysWithinBoardBoundsAndScoresGeometrically() {
        val validPoints = setOf(0, 1, 2, 5, 8, 10)
        val rng = Random(42L)
        for (difficulty in AiDifficulty.entries) {
            repeat(500) { idx ->
                val rem = if (idx % 2 == 0) 301 else (idx % 12) + 2
                val shot = DartAiOpponent.generateShot(rem, difficulty, rng)
                assertTrue("x out of bounds: ${shot.x}", shot.x in DartAiOpponent.MIN_COORD..DartAiOpponent.MAX_COORD)
                assertTrue("y out of bounds: ${shot.y}", shot.y in DartAiOpponent.MIN_COORD..DartAiOpponent.MAX_COORD)
                assertTrue("speed out of bounds: ${shot.speed}", shot.speed in 0.45f..0.92f)
                val pts = TargetScoring.calculatePoints(shot.x, shot.y)
                assertTrue("Invalid geometric ring points: $pts", pts in validPoints)
            }
        }
    }

    @Test
    fun aiDifficultyDispersion_ordersEasyWiderThanNormalWiderThanHard() {
        val sampleCount = 1200

        fun sampleStats(difficulty: AiDifficulty): Pair<Double, Double> {
            val rng = Random(987654321L)
            var totalDist = 0.0
            var totalPts = 0.0
            repeat(sampleCount) {
                val shot = DartAiOpponent.generateShot(remainingScore = 301, difficulty = difficulty, random = rng)
                totalDist += hypot(
                    (shot.x - shot.target.x).toDouble(),
                    (shot.y - shot.target.y).toDouble()
                )
                totalPts += TargetScoring.calculatePoints(shot.x, shot.y)
            }
            return (totalDist / sampleCount) to (totalPts / sampleCount)
        }

        val (easyDist, easyAvgPts) = sampleStats(AiDifficulty.EASY)
        val (normalDist, normalAvgPts) = sampleStats(AiDifficulty.NORMAL)
        val (hardDist, hardAvgPts) = sampleStats(AiDifficulty.HARD)

        assertTrue(
            "Expected Easy spread ($easyDist) > Normal spread ($normalDist) > Hard spread ($hardDist)",
            easyDist > normalDist && normalDist > hardDist
        )
        assertTrue(
            "Expected Hard mean points ($hardAvgPts) > Normal ($normalAvgPts) > Easy ($easyAvgPts)",
            hardAvgPts > normalAvgPts && normalAvgPts > easyAvgPts
        )
    }

    @Test
    fun aiTargetSelection_aimsHighCheckoutOrSafeSetupWithoutLeavingOne() {
        // High score -> Bullseye 10
        assertEquals(10, DartAiOpponent.chooseTargetPoints(301))
        assertEquals(10, DartAiOpponent.chooseTargetPoints(501))
        assertEquals(10, DartAiOpponent.chooseTargetPoints(12))

        // Direct 1-dart checkouts -> exact ring
        assertEquals(10, DartAiOpponent.chooseTargetPoints(10))
        assertEquals(8, DartAiOpponent.chooseTargetPoints(8))
        assertEquals(5, DartAiOpponent.chooseTargetPoints(5))
        assertEquals(2, DartAiOpponent.chooseTargetPoints(2))

        // Low non-checkout scores -> safe setup (never < 0 and never leaves 1)
        for (remaining in listOf(11, 9, 7, 6, 4, 3)) {
            val targetPts = DartAiOpponent.chooseTargetPoints(remaining)
            val after = remaining - targetPts
            assertTrue("Target $targetPts for remaining $remaining should not bust (left $after)", after >= 2)
        }

        // Chosen geometric target coordinates land in the intended scoring ring
        val rng = Random(1234L)
        for (remaining in listOf(301, 10, 8, 5, 2, 11, 9, 7, 6, 4, 3)) {
            val target = DartAiOpponent.chooseTargetPoint(remaining, rng)
            assertEquals(
                "Target coords (${target.x}, ${target.y}) for remaining $remaining must match ring ${target.targetPoints}",
                target.targetPoints,
                TargetScoring.calculatePoints(target.x, target.y)
            )
        }
    }

    @Test
    fun countdownMatch_vsAiRotatesTurnsAndRejectsOutOfTurnShots() {
        var state = CountdownMatchEngine.createInitial(
            gameMode = GameMode.SOLO_301,
            matchType = CountdownMatchType.VS_AI,
            aiDifficulty = AiDifficulty.NORMAL
        )
        assertEquals(PlayerSlot.P1, state.activeTurn)
        assertFalse(state.isAiTurn)

        // P2 cannot throw during P1 turn
        val rejectedP2 = CountdownMatchEngine.applyPoints(state, PlayerSlot.P2, 10)
        assertFalse(rejectedP2.accepted)
        assertEquals(301, rejectedP2.state.p2State.remainingScore)

        // P1 throws 3 darts: 10, 8, 5 -> 278 remaining, turn switches to P2 AI
        state = CountdownMatchEngine.applyPoints(state, PlayerSlot.P1, 10).state
        assertEquals(PlayerSlot.P1, state.activeTurn)
        state = CountdownMatchEngine.applyPoints(state, PlayerSlot.P1, 8).state
        assertEquals(PlayerSlot.P1, state.activeTurn)
        val p1Third = CountdownMatchEngine.applyPoints(state, PlayerSlot.P1, 5)
        state = p1Third.state

        assertTrue(p1Third.accepted)
        assertTrue(p1Third.turnSwitched)
        assertEquals(278, state.p1State.remainingScore)
        assertEquals(301, state.p2State.remainingScore)
        assertEquals(PlayerSlot.P2, state.activeTurn)
        assertTrue(state.isAiTurn)

        // P1 cannot throw during Computer AI turn
        val rejectedP1 = CountdownMatchEngine.applyPoints(state, PlayerSlot.P1, 10)
        assertFalse(rejectedP1.accepted)

        // P2 AI throws 3 geometric darts -> turn returns to P1
        val rng = Random(77L)
        repeat(3) {
            val aiShot = DartAiOpponent.generateShot(state.p2State.remainingScore, state.aiDifficulty, rng)
            val res = CountdownMatchEngine.applyShot(state, PlayerSlot.P2, aiShot.x, aiShot.y)
            assertTrue(res.accepted)
            state = res.state
        }
        assertEquals(PlayerSlot.P1, state.activeTurn)
        assertFalse(state.isAiTurn)
        assertEquals(278, state.p1State.remainingScore)
        assertEquals(3, state.p2State.totalDartsThrown)
    }

    @Test
    fun countdownMatch_bustRevertsRoundScoreAndSwitchesTurnImmediately() {
        var state = CountdownMatchEngine.createInitial(
            gameMode = GameMode.SOLO_301,
            matchType = CountdownMatchType.VS_AI,
            aiDifficulty = AiDifficulty.HARD
        )
        // Drive P1 to 9 remaining (roundStart = 9), P2 stays at 301
        state = state.copy(
            p1State = state.p1State.copy(remainingScore = 9, roundStartScore = 9, dartInRound = 0, roundNumber = 10)
        )

        // P1 throws 8 -> leaves 1 (BUST!), reverts to 9 and switches immediately to P2 AI
        val bustLeaveOne = CountdownMatchEngine.applyPoints(state, PlayerSlot.P1, 8)
        assertTrue(bustLeaveOne.accepted)
        assertEquals(SoloShotOutcome.BUST, bustLeaveOne.outcome)
        assertTrue(bustLeaveOne.turnSwitched)
        assertEquals(9, bustLeaveOne.state.p1State.remainingScore)
        assertEquals(1, bustLeaveOne.state.p1State.bustCount)
        assertEquals(PlayerSlot.P2, bustLeaveOne.state.activeTurn)
        assertTrue(bustLeaveOne.state.isAiTurn)

        // Drive P2 to 5 remaining and throw 10 -> -5 (BUST!), reverts to 5 and switches back to P1
        val p2Low = bustLeaveOne.state.copy(
            p2State = bustLeaveOne.state.p2State.copy(remainingScore = 5, roundStartScore = 5, dartInRound = 0)
        )
        val bustBelowZero = CountdownMatchEngine.applyPoints(p2Low, PlayerSlot.P2, 10)
        assertEquals(SoloShotOutcome.BUST, bustBelowZero.outcome)
        assertTrue(bustBelowZero.turnSwitched)
        assertEquals(5, bustBelowZero.state.p2State.remainingScore)
        assertEquals(1, bustBelowZero.state.p2State.bustCount)
        assertEquals(PlayerSlot.P1, bustBelowZero.state.activeTurn)
        assertNull(bustBelowZero.state.winner)
    }

    @Test
    fun countdownMatch_exactZeroCheckoutDeclaresWinnerForP1OrAiAndStopsMatch() {
        // Case 1: P1 checks out on exact 0
        val p1NearWin = CountdownMatchEngine.createInitial(
            gameMode = GameMode.SOLO_501,
            matchType = CountdownMatchType.VS_HUMAN
        ).let {
            it.copy(p1State = it.p1State.copy(remainingScore = 10, roundStartScore = 10, dartInRound = 0))
        }
        val p1Win = CountdownMatchEngine.applyShot(p1NearWin, PlayerSlot.P1, 0.50f, 0.50f)
        assertTrue(p1Win.accepted)
        assertEquals(SoloShotOutcome.CHECKOUT, p1Win.outcome)
        assertEquals(MatchWinner.P1, p1Win.state.winner)
        assertTrue(p1Win.state.isFinished)
        assertFalse(CountdownMatchEngine.applyPoints(p1Win.state, PlayerSlot.P2, 10).accepted)

        // Case 2: P2 AI checks out on exact 0
        val aiNearWin = CountdownMatchEngine.createInitial(
            gameMode = GameMode.SOLO_301,
            matchType = CountdownMatchType.VS_AI,
            aiDifficulty = AiDifficulty.HARD
        ).let {
            it.copy(
                activeTurn = PlayerSlot.P2,
                p2State = it.p2State.copy(remainingScore = 8, roundStartScore = 8, dartInRound = 1)
            )
        }
        // Geometric ring 8 coordinate (radius 0.10 from center)
        val aiWin = CountdownMatchEngine.applyShot(aiNearWin, PlayerSlot.P2, 0.60f, 0.50f)
        assertTrue(aiWin.accepted)
        assertEquals(8, aiWin.points)
        assertEquals(SoloShotOutcome.CHECKOUT, aiWin.outcome)
        assertEquals(MatchWinner.P2, aiWin.state.winner)
        assertTrue(aiWin.state.isFinished)
        assertFalse(aiWin.state.isAiTurn)
    }
}
