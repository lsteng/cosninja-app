package com.cosninja.darts.protocol

import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import okio.Buffer

/**
 * Reflection-free JSON codec powered by Moshi JsonReader / JsonWriter.
 * Produces compact single-line JSON compatible with both WebSocket text frames and TCP NDJSON.
 */
object GameMessageCodec {

    fun encode(message: GameMessage): String {
        val buffer = Buffer()
        JsonWriter.of(buffer).use { w ->
            w.beginObject()
            w.name("type").value(message.type)
            when (message) {
                is GameMessage.Launched -> {
                    w.name("hostName").value(message.hostName)
                    w.name("maxPlayers").value(message.maxPlayers)
                    w.name("dartsPerPlayer").value(message.dartsPerPlayer)
                    w.name("gameMode").value(message.gameMode.code)
                    w.name("startingScore").value(message.startingScore)
                    w.name("dartsPerRound").value(message.dartsPerRound)
                    w.name("matchType").value(message.matchType.code)
                    w.name("aiDifficulty").value(message.aiDifficulty.code)
                }

                is GameMessage.Started -> {
                    w.name("dartsPerPlayer").value(message.dartsPerPlayer)
                    w.name("p1Name").value(message.p1Name)
                    w.name("p2Name").value(message.p2Name)
                    w.name("gameMode").value(message.gameMode.code)
                    w.name("startingScore").value(message.startingScore)
                    w.name("dartsPerRound").value(message.dartsPerRound)
                    w.name("matchType").value(message.matchType.code)
                    w.name("aiDifficulty").value(message.aiDifficulty.code)
                }

                is GameMessage.PlayerJoined -> {
                    w.name("slot").value(message.slot.code)
                    w.name("playerName").value(message.playerName)
                    w.name("p1Joined").value(message.p1Joined)
                    w.name("p2Joined").value(message.p2Joined)
                    w.name("p1Name").value(message.p1Name)
                    w.name("p2Name").value(message.p2Name)
                    w.name("accepted").value(message.accepted)
                    if (message.reason != null) {
                        w.name("reason").value(message.reason)
                    }
                }

                is GameMessage.Shot -> {
                    w.name("player").value(message.player.code)
                    w.name("x").value(message.x.coerceIn(0f, 1f).toDouble())
                    w.name("y").value(message.y.coerceIn(0f, 1f).toDouble())
                    w.name("speed").value(message.speed.coerceIn(0f, 1f).toDouble())
                }

                is GameMessage.ScoreSync -> {
                    w.name("p1Score").value(message.p1Score)
                    w.name("p2Score").value(message.p2Score)
                    w.name("p1Shots").value(message.p1Shots)
                    w.name("p2Shots").value(message.p2Shots)
                    w.name("dartsPerPlayer").value(message.dartsPerPlayer)
                    w.name("phase").value(message.phase.code)
                    w.name("p1Joined").value(message.p1Joined)
                    w.name("p2Joined").value(message.p2Joined)
                    w.name("p1Name").value(message.p1Name)
                    w.name("p2Name").value(message.p2Name)
                    if (message.lastPlayer != null) {
                        w.name("lastPlayer").value(message.lastPlayer.code)
                    }
                    if (message.lastPoints != null) {
                        w.name("lastPoints").value(message.lastPoints)
                    }
                    if (message.lastX != null) {
                        w.name("lastX").value(message.lastX.toDouble())
                    }
                    if (message.lastY != null) {
                        w.name("lastY").value(message.lastY.toDouble())
                    }
                    w.name("gameMode").value(message.gameMode.code)
                    w.name("startingScore").value(message.startingScore)
                    w.name("remainingScore").value(message.remainingScore)
                    w.name("roundStartScore").value(message.roundStartScore)
                    w.name("roundNumber").value(message.roundNumber)
                    w.name("dartInRound").value(message.dartInRound)
                    w.name("dartsPerRound").value(message.dartsPerRound)
                    w.name("totalDartsThrown").value(message.totalDartsThrown)
                    w.name("bustCount").value(message.bustCount)
                    w.name("lastBust").value(message.lastBust)
                    w.name("lastCheckout").value(message.lastCheckout)
                    w.name("matchType").value(message.matchType.code)
                    w.name("aiDifficulty").value(message.aiDifficulty.code)
                    w.name("activeTurn").value(message.activeTurn.code)
                    w.name("p2RemainingScore").value(message.p2RemainingScore)
                    w.name("p2RoundStartScore").value(message.p2RoundStartScore)
                    w.name("p2RoundNumber").value(message.p2RoundNumber)
                    w.name("p2DartInRound").value(message.p2DartInRound)
                    w.name("p2TotalDartsThrown").value(message.p2TotalDartsThrown)
                    w.name("p2BustCount").value(message.p2BustCount)
                }

                is GameMessage.GameOver -> {
                    w.name("winner").value(message.winner.code)
                    w.name("p1Score").value(message.p1Score)
                    w.name("p2Score").value(message.p2Score)
                    w.name("p1Shots").value(message.p1Shots)
                    w.name("p2Shots").value(message.p2Shots)
                    w.name("gameMode").value(message.gameMode.code)
                    w.name("startingScore").value(message.startingScore)
                    w.name("totalRounds").value(message.totalRounds)
                    w.name("totalDartsThrown").value(message.totalDartsThrown)
                    w.name("bustCount").value(message.bustCount)
                    w.name("matchType").value(message.matchType.code)
                    w.name("aiDifficulty").value(message.aiDifficulty.code)
                }

                is GameMessage.Restart -> {
                    w.name("requestedBy").value(message.requestedBy)
                    if (message.gameMode != null) {
                        w.name("gameMode").value(message.gameMode.code)
                    }
                    if (message.matchType != null) {
                        w.name("matchType").value(message.matchType.code)
                    }
                    if (message.aiDifficulty != null) {
                        w.name("aiDifficulty").value(message.aiDifficulty.code)
                    }
                }

                is GameMessage.Exit -> {
                    w.name("requestedBy").value(message.requestedBy)
                    if (message.reason != null) {
                        w.name("reason").value(message.reason)
                    }
                }
            }
            w.endObject()
        }
        return buffer.readUtf8()
    }

    fun decode(json: String): GameMessage? {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return null

        return runCatching {
            val fields = mutableMapOf<String, Any?>()
            val buffer = Buffer().writeUtf8(trimmed)
            JsonReader.of(buffer).use { r ->
                r.beginObject()
                while (r.hasNext()) {
                    val key = r.nextName()
                    when (r.peek()) {
                        JsonReader.Token.STRING -> fields[key] = r.nextString()
                        JsonReader.Token.NUMBER -> fields[key] = r.nextDouble()
                        JsonReader.Token.BOOLEAN -> fields[key] = r.nextBoolean()
                        JsonReader.Token.NULL -> {
                            r.nextNull<Unit>()
                            fields[key] = null
                        }
                        else -> r.skipValue()
                    }
                }
                r.endObject()
            }

            fun str(key: String, default: String = ""): String =
                (fields[key] as? String) ?: default

            fun strOrNull(key: String): String? = fields[key] as? String

            fun intVal(key: String, default: Int = 0): Int =
                (fields[key] as? Number)?.toInt() ?: default

            fun intOrNull(key: String): Int? = (fields[key] as? Number)?.toInt()

            fun floatVal(key: String, default: Float = 0.5f): Float =
                (fields[key] as? Number)?.toFloat() ?: default

            fun floatOrNull(key: String): Float? = (fields[key] as? Number)?.toFloat()

            fun boolVal(key: String, default: Boolean = false): Boolean =
                (fields[key] as? Boolean) ?: default

            when (str("type")) {
                GameMessage.TYPE_LAUNCHED -> {
                    val mode = GameMode.fromCode(strOrNull("gameMode"))
                    GameMessage.Launched(
                        hostName = str("hostName", "CosNinja TV"),
                        maxPlayers = intVal("maxPlayers", GameRules.MAX_PLAYERS),
                        dartsPerPlayer = intVal("dartsPerPlayer", GameRules.DARTS_PER_PLAYER),
                        gameMode = mode,
                        startingScore = intVal("startingScore", mode.startingScore),
                        dartsPerRound = intVal("dartsPerRound", GameRules.SOLO_DARTS_PER_ROUND),
                        matchType = CountdownMatchType.fromCode(strOrNull("matchType")),
                        aiDifficulty = AiDifficulty.fromCode(strOrNull("aiDifficulty"))
                    )
                }

                GameMessage.TYPE_STARTED -> {
                    val mode = GameMode.fromCode(strOrNull("gameMode"))
                    GameMessage.Started(
                        dartsPerPlayer = intVal("dartsPerPlayer", GameRules.DARTS_PER_PLAYER),
                        p1Name = str("p1Name"),
                        p2Name = str("p2Name"),
                        gameMode = mode,
                        startingScore = intVal("startingScore", mode.startingScore),
                        dartsPerRound = intVal("dartsPerRound", GameRules.SOLO_DARTS_PER_ROUND),
                        matchType = CountdownMatchType.fromCode(strOrNull("matchType")),
                        aiDifficulty = AiDifficulty.fromCode(strOrNull("aiDifficulty"))
                    )
                }

                GameMessage.TYPE_PLAYER_JOINED -> {
                    val slot = PlayerSlot.fromCode(str("slot")) ?: return null
                    GameMessage.PlayerJoined(
                        slot = slot,
                        playerName = str("playerName", slot.code),
                        p1Joined = boolVal("p1Joined"),
                        p2Joined = boolVal("p2Joined"),
                        p1Name = str("p1Name"),
                        p2Name = str("p2Name"),
                        accepted = boolVal("accepted", true),
                        reason = strOrNull("reason")
                    )
                }

                GameMessage.TYPE_SHOT -> {
                    val player = PlayerSlot.fromCode(str("player")) ?: return null
                    GameMessage.Shot(
                        player = player,
                        x = floatVal("x", 0.5f).coerceIn(0f, 1f),
                        y = floatVal("y", 0.5f).coerceIn(0f, 1f),
                        speed = floatVal("speed", 0.5f).coerceIn(0f, 1f)
                    )
                }

                GameMessage.TYPE_SCORE_SYNC -> {
                    val mode = GameMode.fromCode(strOrNull("gameMode"))
                    GameMessage.ScoreSync(
                        p1Score = intVal("p1Score"),
                        p2Score = intVal("p2Score"),
                        p1Shots = intVal("p1Shots"),
                        p2Shots = intVal("p2Shots"),
                        dartsPerPlayer = intVal("dartsPerPlayer", GameRules.DARTS_PER_PLAYER),
                        phase = MatchPhase.fromCode(str("phase")),
                        p1Joined = boolVal("p1Joined"),
                        p2Joined = boolVal("p2Joined"),
                        p1Name = str("p1Name"),
                        p2Name = str("p2Name"),
                        lastPlayer = PlayerSlot.fromCode(strOrNull("lastPlayer")),
                        lastPoints = intOrNull("lastPoints"),
                        lastX = floatOrNull("lastX"),
                        lastY = floatOrNull("lastY"),
                        gameMode = mode,
                        startingScore = intVal("startingScore", mode.startingScore),
                        remainingScore = intVal("remainingScore"),
                        roundStartScore = intVal("roundStartScore"),
                        roundNumber = intVal("roundNumber", 1),
                        dartInRound = intVal("dartInRound"),
                        dartsPerRound = intVal("dartsPerRound", GameRules.SOLO_DARTS_PER_ROUND),
                        totalDartsThrown = intVal("totalDartsThrown"),
                        bustCount = intVal("bustCount"),
                        lastBust = boolVal("lastBust"),
                        lastCheckout = boolVal("lastCheckout"),
                        matchType = CountdownMatchType.fromCode(strOrNull("matchType")),
                        aiDifficulty = AiDifficulty.fromCode(strOrNull("aiDifficulty")),
                        activeTurn = PlayerSlot.fromCode(strOrNull("activeTurn")) ?: PlayerSlot.P1,
                        p2RemainingScore = intVal("p2RemainingScore"),
                        p2RoundStartScore = intVal("p2RoundStartScore"),
                        p2RoundNumber = intVal("p2RoundNumber", 1),
                        p2DartInRound = intVal("p2DartInRound"),
                        p2TotalDartsThrown = intVal("p2TotalDartsThrown"),
                        p2BustCount = intVal("p2BustCount")
                    )
                }

                GameMessage.TYPE_GAME_OVER -> {
                    val winner = MatchWinner.fromCode(str("winner")) ?: MatchWinner.DRAW
                    val mode = GameMode.fromCode(strOrNull("gameMode"))
                    GameMessage.GameOver(
                        winner = winner,
                        p1Score = intVal("p1Score"),
                        p2Score = intVal("p2Score"),
                        p1Shots = intVal("p1Shots"),
                        p2Shots = intVal("p2Shots"),
                        gameMode = mode,
                        startingScore = intVal("startingScore", mode.startingScore),
                        totalRounds = intVal("totalRounds"),
                        totalDartsThrown = intVal("totalDartsThrown"),
                        bustCount = intVal("bustCount"),
                        matchType = CountdownMatchType.fromCode(strOrNull("matchType")),
                        aiDifficulty = AiDifficulty.fromCode(strOrNull("aiDifficulty"))
                    )
                }

                GameMessage.TYPE_RESTART -> {
                    val modeStr = strOrNull("gameMode")
                    val matchTypeStr = strOrNull("matchType")
                    val aiDiffStr = strOrNull("aiDifficulty")
                    GameMessage.Restart(
                        requestedBy = str("requestedBy", "HOST"),
                        gameMode = if (modeStr != null) GameMode.fromCode(modeStr) else null,
                        matchType = if (matchTypeStr != null) CountdownMatchType.fromCode(matchTypeStr) else null,
                        aiDifficulty = if (aiDiffStr != null) AiDifficulty.fromCode(aiDiffStr) else null
                    )
                }

                GameMessage.TYPE_EXIT -> GameMessage.Exit(
                    requestedBy = str("requestedBy", "HOST"),
                    reason = strOrNull("reason")
                )

                else -> null
            }
        }.getOrNull()
    }
}
