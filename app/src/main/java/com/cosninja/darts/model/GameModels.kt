package com.cosninja.darts.model

enum class AppMode {
    TV_HOST,
    PHONE_CONTROLLER,
    SOLO_PRACTICE
}

enum class GameMode(val code: String, val startingScore: Int) {
    VERSUS_2P("versus_2p", 0),
    SOLO_301("solo_301", 301),
    SOLO_501("solo_501", 501);

    val isSoloCountdown: Boolean
        get() = this == SOLO_301 || this == SOLO_501

    companion object {
        fun fromCode(code: String?): GameMode = entries.firstOrNull {
            it.code.equals(code, ignoreCase = true)
        } ?: VERSUS_2P
    }
}

enum class CountdownMatchType(val code: String) {
    SOLO("solo"),
    VS_AI("vs_ai"),
    VS_HUMAN("vs_human");

    val hasSecondPlayer: Boolean
        get() = this == VS_AI || this == VS_HUMAN

    val isVsAi: Boolean
        get() = this == VS_AI

    companion object {
        fun fromCode(code: String?): CountdownMatchType = entries.firstOrNull {
            it.code.equals(code, ignoreCase = true)
        } ?: SOLO
    }
}

enum class AiDifficulty(val code: String) {
    EASY("easy"),
    NORMAL("normal"),
    HARD("hard");

    companion object {
        fun fromCode(code: String?): AiDifficulty = entries.firstOrNull {
            it.code.equals(code, ignoreCase = true)
        } ?: NORMAL
    }
}

enum class PlayerSlot(val code: String) {
    P1("P1"),
    P2("P2");

    fun opposite(): PlayerSlot = if (this == P1) P2 else P1

    companion object {
        fun fromCode(code: String?): PlayerSlot? = entries.firstOrNull {
            it.code.equals(code, ignoreCase = true)
        }
    }
}

enum class MatchPhase(val code: String) {
    LOBBY("lobby"),
    PLAYING("playing"),
    GAME_OVER("game_over");

    companion object {
        fun fromCode(code: String?): MatchPhase = entries.firstOrNull {
            it.code.equals(code, ignoreCase = true)
        } ?: LOBBY
    }
}

enum class MatchWinner(val code: String) {
    P1("P1"),
    P2("P2"),
    DRAW("DRAW");

    companion object {
        fun fromCode(code: String?): MatchWinner? = entries.firstOrNull {
            it.code.equals(code, ignoreCase = true)
        }
    }
}

data class DartHit(
    val id: Long,
    val player: PlayerSlot,
    val x: Float,
    val y: Float,
    val speed: Float,
    val points: Int,
    val shotIndex: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PlayerState(
    val slot: PlayerSlot,
    val joined: Boolean = false,
    val name: String = "",
    val clientId: String? = null,
    val score: Int = 0,
    val shotsFired: Int = 0,
    val lastPoints: Int? = null
)

data class DiscoveredHost(
    val serviceName: String,
    val hostAddress: String,
    val port: Int
) {
    val key: String get() = "$hostAddress:$port"
}

object GameRules {
    const val MAX_PLAYERS = 2
    const val DARTS_PER_PLAYER = 6
    const val SOLO_DARTS_PER_ROUND = 3
    const val DEFAULT_PORT = 8989
    const val NSD_SERVICE_TYPE = "_cosninja._tcp."
    const val NSD_SERVICE_TYPE_DISPLAY = "_cosninja._tcp"
    const val NSD_SERVICE_NAME_PREFIX = "CosNinja"
}
