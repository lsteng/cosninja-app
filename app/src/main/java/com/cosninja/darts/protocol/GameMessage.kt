package com.cosninja.darts.protocol

import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot

/**
 * JSON protocol message types exchanged between TV Host and Phone Controllers:
 * launched / started / player_joined / shot{x,y,speed} / score_sync / game_over{winner} / restart / exit
 *
 * Supports both 2-player Versus (6 darts each) and Solo 301/501 Countdown Challenge modes.
 */
sealed interface GameMessage {
    val type: String

    data class Launched(
        val hostName: String,
        val maxPlayers: Int = GameRules.MAX_PLAYERS,
        val dartsPerPlayer: Int = GameRules.DARTS_PER_PLAYER,
        val gameMode: GameMode = GameMode.VERSUS_2P,
        val startingScore: Int = gameMode.startingScore,
        val dartsPerRound: Int = GameRules.SOLO_DARTS_PER_ROUND
    ) : GameMessage {
        override val type: String = TYPE_LAUNCHED
    }

    data class Started(
        val dartsPerPlayer: Int = GameRules.DARTS_PER_PLAYER,
        val p1Name: String = "",
        val p2Name: String = "",
        val gameMode: GameMode = GameMode.VERSUS_2P,
        val startingScore: Int = gameMode.startingScore,
        val dartsPerRound: Int = GameRules.SOLO_DARTS_PER_ROUND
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
        val lastCheckout: Boolean = false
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
        val bustCount: Int = 0
    ) : GameMessage {
        override val type: String = TYPE_GAME_OVER
    }

    data class Restart(
        val requestedBy: String = "HOST",
        val gameMode: GameMode? = null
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
