package com.cosninja.darts.protocol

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
                }

                is GameMessage.Started -> {
                    w.name("dartsPerPlayer").value(message.dartsPerPlayer)
                    w.name("p1Name").value(message.p1Name)
                    w.name("p2Name").value(message.p2Name)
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
                }

                is GameMessage.GameOver -> {
                    w.name("winner").value(message.winner.code)
                    w.name("p1Score").value(message.p1Score)
                    w.name("p2Score").value(message.p2Score)
                    w.name("p1Shots").value(message.p1Shots)
                    w.name("p2Shots").value(message.p2Shots)
                }

                is GameMessage.Restart -> {
                    w.name("requestedBy").value(message.requestedBy)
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
                GameMessage.TYPE_LAUNCHED -> GameMessage.Launched(
                    hostName = str("hostName", "CosNinja TV"),
                    maxPlayers = intVal("maxPlayers", GameRules.MAX_PLAYERS),
                    dartsPerPlayer = intVal("dartsPerPlayer", GameRules.DARTS_PER_PLAYER)
                )

                GameMessage.TYPE_STARTED -> GameMessage.Started(
                    dartsPerPlayer = intVal("dartsPerPlayer", GameRules.DARTS_PER_PLAYER),
                    p1Name = str("p1Name"),
                    p2Name = str("p2Name")
                )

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

                GameMessage.TYPE_SCORE_SYNC -> GameMessage.ScoreSync(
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
                    lastY = floatOrNull("lastY")
                )

                GameMessage.TYPE_GAME_OVER -> {
                    val winner = MatchWinner.fromCode(str("winner")) ?: MatchWinner.DRAW
                    GameMessage.GameOver(
                        winner = winner,
                        p1Score = intVal("p1Score"),
                        p2Score = intVal("p2Score"),
                        p1Shots = intVal("p1Shots"),
                        p2Shots = intVal("p2Shots")
                    )
                }

                GameMessage.TYPE_RESTART -> GameMessage.Restart(
                    requestedBy = str("requestedBy", "HOST")
                )

                GameMessage.TYPE_EXIT -> GameMessage.Exit(
                    requestedBy = str("requestedBy", "HOST"),
                    reason = strOrNull("reason")
                )

                else -> null
            }
        }.getOrNull()
    }
}
