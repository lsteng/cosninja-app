package com.cosninja.darts.game

import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot

data class CountdownMatchState(
    val gameMode: GameMode = GameMode.SOLO_301,
    val matchType: CountdownMatchType = CountdownMatchType.SOLO,
    val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL,
    val p1State: SoloCountdownState = SoloCountdownEngine.createInitial(GameMode.SOLO_301),
    val p2State: SoloCountdownState = SoloCountdownEngine.createInitial(GameMode.SOLO_301),
    val activeTurn: PlayerSlot = PlayerSlot.P1,
    val winner: MatchWinner? = null,
    val lastShotPlayer: PlayerSlot? = null,
    val lastShotPoints: Int? = null,
    val lastShotOutcome: SoloShotOutcome? = null
) {
    val startingScore: Int get() = gameMode.startingScore
    val isFinished: Boolean get() = winner != null
    val hasSecondPlayer: Boolean get() = matchType.hasSecondPlayer
    val isAiTurn: Boolean
        get() = !isFinished && matchType == CountdownMatchType.VS_AI && activeTurn == PlayerSlot.P2
    val activePlayerState: SoloCountdownState
        get() = stateFor(activeTurn)

    fun stateFor(slot: PlayerSlot): SoloCountdownState =
        if (slot == PlayerSlot.P1) p1State else p2State
}

data class CountdownMatchShotResult(
    val state: CountdownMatchState,
    val player: PlayerSlot,
    val points: Int,
    val outcome: SoloShotOutcome?,
    val turnSwitched: Boolean,
    val accepted: Boolean
)

/**
 * Pure 301 / 501 countdown match engine supporting:
 * - Solo Challenge (1P only)
 * - 1P vs Computer AI (P1 human, P2 AI)
 * - 2P Versus (P1 human, P2 human)
 *
 * Delegates per-player scoring, 3-dart rounds, bust rollback (< 0 or == 1),
 * and exact-zero checkout to [SoloCountdownEngine] so rules remain strictly consistent.
 */
object CountdownMatchEngine {

    fun createInitial(
        gameMode: GameMode = GameMode.SOLO_301,
        matchType: CountdownMatchType = CountdownMatchType.SOLO,
        aiDifficulty: AiDifficulty = AiDifficulty.NORMAL
    ): CountdownMatchState {
        val resolvedMode = if (gameMode.isSoloCountdown) gameMode else GameMode.SOLO_301
        val initial = SoloCountdownEngine.createInitial(resolvedMode)
        return CountdownMatchState(
            gameMode = resolvedMode,
            matchType = matchType,
            aiDifficulty = aiDifficulty,
            p1State = initial,
            p2State = initial,
            activeTurn = PlayerSlot.P1,
            winner = null,
            lastShotPlayer = null,
            lastShotPoints = null,
            lastShotOutcome = null
        )
    }

    fun applyPoints(
        current: CountdownMatchState,
        player: PlayerSlot,
        rawPoints: Int
    ): CountdownMatchShotResult {
        if (current.isFinished || player != current.activeTurn) {
            return CountdownMatchShotResult(
                state = current,
                player = player,
                points = 0,
                outcome = null,
                turnSwitched = false,
                accepted = false
            )
        }

        val activeBefore = current.stateFor(player)
        val shotResult = SoloCountdownEngine.applyPoints(activeBefore, rawPoints)

        val nextP1 = if (player == PlayerSlot.P1) shotResult.state else current.p1State
        val nextP2 = if (player == PlayerSlot.P2) shotResult.state else current.p2State

        val winner = if (shotResult.outcome == SoloShotOutcome.CHECKOUT) {
            if (player == PlayerSlot.P1) MatchWinner.P1 else MatchWinner.P2
        } else {
            null
        }

        val turnEnded = shotResult.outcome == SoloShotOutcome.ROUND_COMPLETE ||
            shotResult.outcome == SoloShotOutcome.BUST
        val turnSwitched = winner == null && turnEnded && current.hasSecondPlayer
        val nextTurn = if (turnSwitched) player.opposite() else current.activeTurn

        val nextState = current.copy(
            p1State = nextP1,
            p2State = nextP2,
            activeTurn = nextTurn,
            winner = winner,
            lastShotPlayer = player,
            lastShotPoints = shotResult.points,
            lastShotOutcome = shotResult.outcome
        )
        return CountdownMatchShotResult(
            state = nextState,
            player = player,
            points = shotResult.points,
            outcome = shotResult.outcome,
            turnSwitched = turnSwitched,
            accepted = true
        )
    }

    fun applyShot(
        current: CountdownMatchState,
        player: PlayerSlot,
        x: Float,
        y: Float
    ): CountdownMatchShotResult {
        val points = TargetScoring.calculatePoints(x, y)
        return applyPoints(current, player, points)
    }
}
