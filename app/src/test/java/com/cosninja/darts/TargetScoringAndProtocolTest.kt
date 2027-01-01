package com.cosninja.darts

import com.cosninja.darts.game.TargetScoring
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.network.CosNinjaHostServer
import com.cosninja.darts.protocol.GameMessage
import com.cosninja.darts.protocol.GameMessageCodec
import com.cosninja.darts.sensor.AimSensorTracker
import com.cosninja.darts.ui.phone.PhoneControllerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Socket

class TargetScoringAndProtocolTest {

    @Test
    fun geometricScoringRings_returnExactPoints() {
        // Bullseye (10)
        assertEquals(10, TargetScoring.calculatePoints(0.50f, 0.50f))
        assertEquals(10, TargetScoring.calculatePoints(0.55f, 0.50f))
        // Ring 8
        assertEquals(8, TargetScoring.calculatePoints(0.60f, 0.50f))
        // Ring 5
        assertEquals(5, TargetScoring.calculatePoints(0.70f, 0.50f))
        // Ring 2
        assertEquals(2, TargetScoring.calculatePoints(0.80f, 0.50f))
        // Ring 1
        assertEquals(1, TargetScoring.calculatePoints(0.90f, 0.50f))
        // Outside board -> Miss (0)
        assertEquals(0, TargetScoring.calculatePoints(0.98f, 0.50f))
        assertEquals(0, TargetScoring.calculatePoints(0.0f, 0.0f))
    }

    @Test
    fun winnerResolution_handlesP1P2AndDraw() {
        assertEquals(MatchWinner.P1, TargetScoring.determineWinner(42, 35))
        assertEquals(MatchWinner.P2, TargetScoring.determineWinner(28, 40))
        assertEquals(MatchWinner.DRAW, TargetScoring.determineWinner(33, 33))
    }

    @Test
    fun flightDuration_inverselyScalesWithSpeed() {
        val slow = TargetScoring.flightDurationMs(0f)
        val mid = TargetScoring.flightDurationMs(0.5f)
        val fast = TargetScoring.flightDurationMs(1f)
        assertTrue(slow > mid && mid > fast)
        assertEquals(720, slow)
        assertEquals(220, fast)
    }

    @Test
    fun flingNormalization_mapsSwipeAndAccelerometerToUnitRange() {
        // Downward or tiny swipe rejected
        assertNull(
            PhoneControllerViewModel.computeNormalizedShot(
                deltaX = 0f,
                deltaY = 20f,
                upwardVelocityPxPerSec = 500f,
                padWidthPx = 800f,
                padHeightPx = 1000f,
                sensorAvailable = true,
                accelerometerAimY = 0.5f
            )
        )

        val shot = PhoneControllerViewModel.computeNormalizedShot(
            deltaX = 170f,
            deltaY = -300f,
            upwardVelocityPxPerSec = 1680f,
            padWidthPx = 800f,
            padHeightPx = 1000f,
            sensorAvailable = true,
            accelerometerAimY = 0.35f
        )
        assertNotNull(shot)
        assertEquals(0.75f, shot!!.x, 0.01f)
        assertEquals(0.35f, shot.y, 0.001f)
        assertEquals(0.5f, shot.speed, 0.01f)

        // Accelerometer mapping: high pitch -> near 0 (top), flat -> near 1 (bottom)
        assertEquals(0f, AimSensorTracker.mapAccelYToNormalizedY(9.8f), 0.01f)
        assertEquals(0.5f, AimSensorTracker.mapAccelYToNormalizedY(4.9f), 0.01f)
        assertEquals(1f, AimSensorTracker.mapAccelYToNormalizedY(0f), 0.01f)
    }

    @Test
    fun codecRoundTrip_supportsAllEightProtocolMessages() {
        val messages: List<GameMessage> = listOf(
            GameMessage.Launched(hostName = "CosNinja-TV", maxPlayers = 2, dartsPerPlayer = 6),
            GameMessage.Started(dartsPerPlayer = 6, p1Name = "黑影", p2Name = "赤刃"),
            GameMessage.PlayerJoined(
                slot = PlayerSlot.P1,
                playerName = "黑影",
                p1Joined = true,
                p2Joined = false,
                p1Name = "黑影",
                p2Name = "",
                accepted = true
            ),
            GameMessage.Shot(player = PlayerSlot.P2, x = 0.52f, y = 0.47f, speed = 0.88f),
            GameMessage.ScoreSync(
                p1Score = 24,
                p2Score = 18,
                p1Shots = 3,
                p2Shots = 2,
                dartsPerPlayer = 6,
                phase = MatchPhase.PLAYING,
                p1Joined = true,
                p2Joined = true,
                p1Name = "黑影",
                p2Name = "赤刃",
                lastPlayer = PlayerSlot.P2,
                lastPoints = 10,
                lastX = 0.52f,
                lastY = 0.47f
            ),
            GameMessage.GameOver(
                winner = MatchWinner.DRAW,
                p1Score = 40,
                p2Score = 40,
                p1Shots = 6,
                p2Shots = 6
            ),
            GameMessage.Restart(requestedBy = "P1"),
            GameMessage.Exit(requestedBy = "HOST", reason = "session_ended"),
            GameMessage.Started(
                dartsPerPlayer = 6,
                p1Name = "黑影",
                p2Name = "",
                gameMode = com.cosninja.darts.model.GameMode.SOLO_301,
                startingScore = 301,
                dartsPerRound = 3
            ),
            GameMessage.ScoreSync(
                p1Score = 273,
                p2Score = 0,
                p1Shots = 3,
                p2Shots = 0,
                dartsPerPlayer = 6,
                phase = MatchPhase.PLAYING,
                p1Joined = true,
                p2Joined = false,
                p1Name = "黑影",
                p2Name = "",
                lastPlayer = PlayerSlot.P1,
                lastPoints = 10,
                lastX = 0.5f,
                lastY = 0.5f,
                gameMode = com.cosninja.darts.model.GameMode.SOLO_301,
                startingScore = 301,
                remainingScore = 273,
                roundStartScore = 273,
                roundNumber = 2,
                dartInRound = 0,
                dartsPerRound = 3,
                totalDartsThrown = 3,
                bustCount = 1,
                lastBust = true,
                lastCheckout = false
            ),
            GameMessage.GameOver(
                winner = MatchWinner.P1,
                p1Score = 0,
                p2Score = 0,
                p1Shots = 35,
                p2Shots = 0,
                gameMode = com.cosninja.darts.model.GameMode.SOLO_501,
                startingScore = 501,
                totalRounds = 12,
                totalDartsThrown = 35,
                bustCount = 2
            ),
            GameMessage.Restart(
                requestedBy = "HOST",
                gameMode = com.cosninja.darts.model.GameMode.SOLO_501
            )
        )

        messages.forEach { original ->
            val encoded = GameMessageCodec.encode(original)
            val decoded = GameMessageCodec.decode(encoded)
            assertEquals("Round-trip mismatch for ${original.type}: $encoded", original, decoded)
        }
    }

    @Test
    fun codecRoundTrip_preservesAdditiveCountdownMatchAndLegacyPayloads() {
        val additiveMessages: List<GameMessage> = listOf(
            GameMessage.Launched(
                hostName = "CosNinja-TV",
                maxPlayers = 1,
                dartsPerPlayer = 6,
                gameMode = com.cosninja.darts.model.GameMode.SOLO_301,
                startingScore = 301,
                dartsPerRound = 3,
                matchType = com.cosninja.darts.model.CountdownMatchType.VS_AI,
                aiDifficulty = com.cosninja.darts.model.AiDifficulty.HARD
            ),
            GameMessage.Started(
                dartsPerPlayer = 6,
                p1Name = "P1",
                p2Name = "AI (hard)",
                gameMode = com.cosninja.darts.model.GameMode.SOLO_501,
                startingScore = 501,
                dartsPerRound = 3,
                matchType = com.cosninja.darts.model.CountdownMatchType.VS_AI,
                aiDifficulty = com.cosninja.darts.model.AiDifficulty.EASY
            ),
            GameMessage.ScoreSync(
                p1Score = 271,
                p2Score = 285,
                p1Shots = 3,
                p2Shots = 2,
                dartsPerPlayer = 6,
                phase = MatchPhase.PLAYING,
                p1Joined = true,
                p2Joined = false,
                p1Name = "Ninja",
                p2Name = "",
                lastPlayer = PlayerSlot.P2,
                lastPoints = 8,
                lastX = 0.60f,
                lastY = 0.50f,
                gameMode = com.cosninja.darts.model.GameMode.SOLO_301,
                startingScore = 301,
                remainingScore = 271,
                roundStartScore = 271,
                roundNumber = 2,
                dartInRound = 0,
                dartsPerRound = 3,
                totalDartsThrown = 3,
                bustCount = 0,
                lastBust = false,
                lastCheckout = false,
                matchType = com.cosninja.darts.model.CountdownMatchType.VS_AI,
                aiDifficulty = com.cosninja.darts.model.AiDifficulty.HARD,
                activeTurn = PlayerSlot.P2,
                p2RemainingScore = 285,
                p2RoundStartScore = 301,
                p2RoundNumber = 1,
                p2DartInRound = 2,
                p2TotalDartsThrown = 2,
                p2BustCount = 0
            ),
            GameMessage.GameOver(
                winner = MatchWinner.P2,
                p1Score = 44,
                p2Score = 0,
                p1Shots = 30,
                p2Shots = 31,
                gameMode = com.cosninja.darts.model.GameMode.SOLO_301,
                startingScore = 301,
                totalRounds = 11,
                totalDartsThrown = 31,
                bustCount = 1,
                matchType = com.cosninja.darts.model.CountdownMatchType.VS_AI,
                aiDifficulty = com.cosninja.darts.model.AiDifficulty.NORMAL
            ),
            GameMessage.Restart(
                requestedBy = "HOST",
                gameMode = com.cosninja.darts.model.GameMode.SOLO_301,
                matchType = com.cosninja.darts.model.CountdownMatchType.VS_HUMAN,
                aiDifficulty = com.cosninja.darts.model.AiDifficulty.HARD
            )
        )

        additiveMessages.forEach { original ->
            val encoded = GameMessageCodec.encode(original)
            val decoded = GameMessageCodec.decode(encoded)
            assertEquals("Additive round-trip mismatch: $encoded", original, decoded)
        }

        // Legacy score_sync JSON without new additive fields must decode safely with defaults
        val legacyJson = """
            {"type":"score_sync","p1Score":20,"p2Score":15,"p1Shots":2,"p2Shots":2,"dartsPerPlayer":6,"phase":"PLAYING","p1Joined":true,"p2Joined":true,"p1Name":"P1","p2Name":"P2"}
        """.trimIndent()
        val decodedLegacy = GameMessageCodec.decode(legacyJson) as GameMessage.ScoreSync
        assertEquals(com.cosninja.darts.model.GameMode.VERSUS_2P, decodedLegacy.gameMode)
        assertEquals(com.cosninja.darts.model.CountdownMatchType.SOLO, decodedLegacy.matchType)
        assertEquals(com.cosninja.darts.model.AiDifficulty.NORMAL, decodedLegacy.aiDifficulty)
        assertEquals(PlayerSlot.P1, decodedLegacy.activeTurn)
        assertEquals(20, decodedLegacy.p1Score)
        assertEquals(15, decodedLegacy.p2Score)
    }

    @Test
    fun hostServer_acceptsRawTcpNdjsonAndBroadcasts() {
        val server = CosNinjaHostServer()
        val port = server.start(0)
        assertNotNull(port)
        try {
            runBlocking {
                val connectedDeferred = async(
                    context = Dispatchers.IO,
                    start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED
                ) {
                    withTimeout(5000) {
                        server.events.first { it is CosNinjaHostServer.ServerEvent.ClientConnected }
                    }
                }
                Socket("127.0.0.1", port!!).use { socket ->
                    socket.soTimeout = 5000
                    val out = socket.getOutputStream()
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                    val joinJson = GameMessageCodec.encode(
                        GameMessage.PlayerJoined(slot = PlayerSlot.P1, playerName = "Tester")
                    )
                    out.write((joinJson + "\n").toByteArray(Charsets.UTF_8))
                    out.flush()

                    connectedDeferred.await()
                    server.broadcast(GameMessage.Launched(hostName = "LoopbackHost"))

                    val line = reader.readLine()
                    assertNotNull(line)
                    val decoded = GameMessageCodec.decode(line!!)
                    assertTrue(decoded is GameMessage.Launched)
                    assertEquals("LoopbackHost", (decoded as GameMessage.Launched).hostName)
                }
            }
        } finally {
            server.stop()
        }
    }
}
