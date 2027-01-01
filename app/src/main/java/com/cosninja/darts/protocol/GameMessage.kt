package com.cosninja.darts.protocol

import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot

/**
 * JSON protocol message types exchanged between TV Host and Phone Controllers:
 * launched / started / player_joined / shot{x,y,speed} / score_sync / game_over{winner} / restart / exit
 *
 * Additive fields extend 301/501 Countdown with Solo / 1P vs AI / 2P Versus match types and AI difficulty
 * while preserving full backward compatibility with classic 2-player 6-dart matches.
 */
sealed interface GameMessage {
    val type: String

    data class Launched(
        val hostName: String,
        val maxPlayers: Int = GameRules.MAX_PLAYERS,
        val dartsPerPlayer: Int = GameRules.DARTS_PER_PLAYER,
        val gameMode: GameMode = GameMode.VERSUS_2P,
        val startingScore: Int = gameMode.startingScore,
        val dartsPerRound: Int = GameRules.SOLO_DARTS_PER_ROUND,
        val matchType: CountdownMatchType = CountdownMatchType.SOLO,
        val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL
    ) : GameMessage {
        override val type: String = TYPE_LAUNCHED
    }

    data class Started(
        val dartsPerPlayer: Int = GameRules.DARTS_PER_PLAYER,
        val p1Name: String = "",
        val p2Name: String = "",
        val gameMode: GameMode = GameMode.VERSUS_2P,
        val startingScore: Int = gameMode.startingScore,
        val dartsPerRound: Int = GameRules.SOLO_DARTS_PER_ROUND,
        val matchType: CountdownMatchType = CountdownMatchType.SOLO,
        val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL
    ) : GameMessage {
        override val type: String = TYPE_STARTED
    }

    data class PlayerJoined(
        val slot: PlayerSlot,
        val playerName: String,
        val p1Joined: Boolean = false,
        val p2Joined: Boolean = false,
        val p1Name: String = "",
        val p2Name: String = "",
        val accepted: Boolean = true,
        val reason: String? = null
    ) : GameMessage {
        override val type: String = TYPE_PLAYER_JOINED
    }

    data class Shot(
        val player: PlayerSlot,
        val x: Float,
        val y: Float,
        val speed: Float
    ) : GameMessage {
        override val type: String = TYPE_SHOT
    }

    data class ScoreSync(
        val p1Score: Int,
        val p2Score: Int,
        val p1Shots: Int,
        val p2Shots: Int,
        val dartsPerPlayer: Int = GameRules.DARTS_PER_PLAYER,
        val phase: MatchPhase = MatchPhase.PLAYING,
        val p1Joined: Boolean = false,
        val p2Joined: Boolean = false,
        val p1Name: String = "",
        val p2Name: String = "",
        val lastPlayer: PlayerSlot? = null,
        val lastPoints: Int? = null,
        val lastX: Float? = null,
        val lastY: Float? = null,
        val gameMode: GameMode = GameMode.VERSUS_2P,
        val startingScore: Int = gameMode.startingScore,
        val remainingScore: Int = 0,
        val roundStartScore: Int = 0,
        val roundNumber: Int = 1,
        val dartInRound: Int = 0,
        val dartsPerRound: Int = GameRules.SOLO_DARTS_PER_ROUND,
        val totalDartsThrown: Int = 0,
        val bustCount: Int = 0,
        val lastBust: Boolean = false,
        val lastCheckout: Boolean = false,
        val matchType: CountdownMatchType = CountdownMatchType.SOLO,
        val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL,
        val activeTurn: PlayerSlot = PlayerSlot.P1,
        val p2RemainingScore: Int = 0,
        val p2RoundStartScore: Int = 0,
        val p2RoundNumber: Int = 1,
        val p2DartInRound: Int = 0,
        val p2TotalDartsThrown: Int = 0,
        val p2BustCount: Int = 0
    ) : GameMessage {
        override val type: String = TYPE_SCORE_SYNC
    }

    data class GameOver(
        val winner: MatchWinner,
        val p1Score: Int,
        val p2Score: Int,
        val p1Shots: Int,
        val p2Shots: Int,
        val gameMode: GameMode = GameMode.VERSUS_2P,
        val startingScore: Int = gameMode.startingScore,
        val totalRounds: Int = 0,
        val totalDartsThrown: Int = 0,
        val bustCount: Int = 0,
        val matchType: CountdownMatchType = CountdownMatchType.SOLO,
        val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL
    ) : GameMessage {
        override val type: String = TYPE_GAME_OVER
    }

    data class Restart(
        val requestedBy: String = "HOST",
        val gameMode: GameMode? = null,
        val matchType: CountdownMatchType? = null,
        val aiDifficulty: AiDifficulty? = null
    ) : GameMessage {
        override val type: String = TYPE_RESTART
    }

    data class Exit(
        val requestedBy: String = "HOST",
        val reason: String? = null
    ) : GameMessage {
        override val type: String = TYPE_EXIT
    }

    companion object {
        const val TYPE_LAUNCHED = "launched"
        const val TYPE_STARTED = "started"
        const val TYPE_PLAYER_JOINED = "player_joined"
        const val TYPE_SHOT = "shot"
        const val TYPE_SCORE_SYNC = "score_sync"
        const val TYPE_GAME_OVER = "game_over"
        const val TYPE_RESTART = "restart"
        const val TYPE_EXIT = "exit"
    }
}
