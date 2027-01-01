package com.cosninja.darts.ui.tv

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cosninja.darts.audio.DartSoundEngine
import com.cosninja.darts.game.TargetScoring
import com.cosninja.darts.model.DartHit
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.model.PlayerState
import com.cosninja.darts.network.CosNinjaHostServer
import com.cosninja.darts.network.NetworkUtils
import com.cosninja.darts.network.NsdHelper
import com.cosninja.darts.protocol.GameMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class TvHostUiState(
    val hostName: String = "CosNinja TV",
    val localIp: String = "127.0.0.1",
    val port: Int? = null,
    val nsdServiceName: String? = null,
    val serverRunning: Boolean = false,
    val phase: MatchPhase = MatchPhase.LOBBY,
    val p1: PlayerState = PlayerState(slot = PlayerSlot.P1),
    val p2: PlayerState = PlayerState(slot = PlayerSlot.P2),
    val landedHits: List<DartHit> = emptyList(),
    val activeFlight: DartHit? = null,
    val winner: MatchWinner? = null,
    val lastBannerText: String? = null,
    val isMuted: Boolean = false,
    val connectedClientCount: Int = 0
) {
    val canStartMatch: Boolean
        get() = p1.joined && p2.joined
}

class TvHostViewModel(application: Application) : AndroidViewModel(application) {

    private val server = CosNinjaHostServer()
    private val nsdHelper = NsdHelper(application)
    private val soundEngine = DartSoundEngine()
    private val hitIdGen = AtomicLong(1L)

    private val connectedClients = linkedSetOf<String>()
    private val lastShotTimeBySlot = mutableMapOf<PlayerSlot, Long>()

    private val _uiState = MutableStateFlow(
        TvHostUiState(
            hostName = "${GameRules.NSD_SERVICE_NAME_PREFIX}-${Build.MODEL.take(12).ifBlank { "TV" }}",
            localIp = NetworkUtils.getLocalIpv4Address()
        )
    )
    val uiState: StateFlow<TvHostUiState> = _uiState.asStateFlow()

    private var started = false

    init {
        viewModelScope.launch {
            nsdHelper.registeredServiceName.collect { name ->
                _uiState.update { it.copy(nsdServiceName = name) }
            }
        }
        viewModelScope.launch {
            server.events.collect { event ->
                handleServerEvent(event)
            }
        }
    }

    fun startHostIfNeeded() {
        if (started) return
        started = true
        val localIp = NetworkUtils.getLocalIpv4Address()
        val boundPort = server.start(GameRules.DEFAULT_PORT)
        if (boundPort != null) {
            val hostName = _uiState.value.hostName
            nsdHelper.registerHost(hostName, boundPort)
            _uiState.update {
                it.copy(
                    localIp = localIp,
                    port = boundPort,
                    serverRunning = true
                )
            }
        } else {
            _uiState.update { it.copy(serverRunning = false, localIp = localIp) }
        }
    }

    fun startMatch() {
        val state = _uiState.value
        if (!state.canStartMatch) return

        val p1Reset = state.p1.copy(score = 0, shotsFired = 0, lastPoints = null)
        val p2Reset = state.p2.copy(score = 0, shotsFired = 0, lastPoints = null)
        lastShotTimeBySlot.clear()

        _uiState.update {
            it.copy(
                phase = MatchPhase.PLAYING,
                p1 = p1Reset,
                p2 = p2Reset,
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = "對戰開始！每人 ${GameRules.DARTS_PER_PLAYER} 鏢"
            )
        }

        server.broadcast(
            GameMessage.Started(
                dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
                p1Name = p1Reset.name.ifBlank { "P1" },
                p2Name = p2Reset.name.ifBlank { "P2" }
            )
        )
        broadcastScoreSync(lastHit = null)
    }

    fun restartMatch(requestedBy: String = "HOST") {
        val state = _uiState.value
        val nextPhase = if (state.p1.joined && state.p2.joined) MatchPhase.PLAYING else MatchPhase.LOBBY
        val p1Reset = state.p1.copy(score = 0, shotsFired = 0, lastPoints = null)
        val p2Reset = state.p2.copy(score = 0, shotsFired = 0, lastPoints = null)
        lastShotTimeBySlot.clear()

        _uiState.update {
            it.copy(
                phase = nextPhase,
                p1 = p1Reset,
                p2 = p2Reset,
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = if (nextPhase == MatchPhase.PLAYING) "新局開始！" else "等待玩家加入"
            )
        }

        server.broadcast(GameMessage.Restart(requestedBy = requestedBy))
        if (nextPhase == MatchPhase.PLAYING) {
            server.broadcast(
                GameMessage.Started(
                    dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
                    p1Name = p1Reset.name.ifBlank { "P1" },
                    p2Name = p2Reset.name.ifBlank { "P2" }
                )
            )
        }
        broadcastScoreSync(lastHit = null)
    }

    fun exitHostSession() {
        server.broadcast(GameMessage.Exit(requestedBy = "HOST", reason = "host_exited"))
        stopHost()
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        soundEngine.isMuted = next
        _uiState.update { it.copy(isMuted = next) }
    }

    fun onFlightImpact(hit: DartHit) {
        soundEngine.playHit(hit.points)
    }

    private fun handleServerEvent(event: CosNinjaHostServer.ServerEvent) {
        when (event) {
            is CosNinjaHostServer.ServerEvent.ClientConnected -> {
                connectedClients.add(event.clientId)
                _uiState.update { it.copy(connectedClientCount = connectedClients.size) }
                val state = _uiState.value
                // Announce host launched + current roster/score snapshot immediately on connect
                server.sendTo(
                    event.clientId,
                    GameMessage.Launched(
                        hostName = state.hostName,
                        maxPlayers = GameRules.MAX_PLAYERS,
                        dartsPerPlayer = GameRules.DARTS_PER_PLAYER
                    )
                )
                server.sendTo(event.clientId, buildScoreSyncMessage(state, null))
            }

            is CosNinjaHostServer.ServerEvent.ClientDisconnected -> {
                connectedClients.remove(event.clientId)
                handleClientDisconnected(event.clientId)
            }

            is CosNinjaHostServer.ServerEvent.MessageReceived -> {
                handleIncomingMessage(event.clientId, event.message)
            }
        }
    }

    private fun handleIncomingMessage(clientId: String, message: GameMessage) {
        when (message) {
            is GameMessage.PlayerJoined -> handlePlayerJoin(clientId, message)
            is GameMessage.Shot -> handleShot(clientId, message)
            is GameMessage.Restart -> restartMatch(requestedBy = message.requestedBy)
            is GameMessage.Exit -> handleClientExit(clientId)
            else -> Unit
        }
    }

    private fun handlePlayerJoin(clientId: String, req: GameMessage.PlayerJoined) {
        val state = _uiState.value
        val targetSlot = req.slot
        val existingTarget = if (targetSlot == PlayerSlot.P1) state.p1 else state.p2

        if (existingTarget.joined && existingTarget.clientId != clientId) {
            server.sendTo(
                clientId,
                GameMessage.PlayerJoined(
                    slot = targetSlot,
                    playerName = req.playerName,
                    p1Joined = state.p1.joined,
                    p2Joined = state.p2.joined,
                    p1Name = state.p1.name,
                    p2Name = state.p2.name,
                    accepted = false,
                    reason = "席位 ${targetSlot.code} 已被其他玩家佔用"
                )
            )
            return
        }

        val cleanName = req.playerName.trim().ifBlank {
            if (targetSlot == PlayerSlot.P1) "P1 黑鏢" else "P2 紅鏢"
        }

        // Release old slot if this client switched slots
        var nextP1 = if (state.p1.clientId == clientId && targetSlot != PlayerSlot.P1) {
            PlayerState(slot = PlayerSlot.P1)
        } else {
            state.p1
        }
        var nextP2 = if (state.p2.clientId == clientId && targetSlot != PlayerSlot.P2) {
            PlayerState(slot = PlayerSlot.P2)
        } else {
            state.p2
        }

        if (targetSlot == PlayerSlot.P1) {
            nextP1 = nextP1.copy(joined = true, name = cleanName, clientId = clientId)
        } else {
            nextP2 = nextP2.copy(joined = true, name = cleanName, clientId = clientId)
        }

        _uiState.update {
            it.copy(
                p1 = nextP1,
                p2 = nextP2,
                lastBannerText = "$cleanName 加入 ${targetSlot.code}"
            )
        }

        server.broadcast(
            GameMessage.PlayerJoined(
                slot = targetSlot,
                playerName = cleanName,
                p1Joined = nextP1.joined,
                p2Joined = nextP2.joined,
                p1Name = nextP1.name,
                p2Name = nextP2.name,
                accepted = true
            )
        )
        broadcastScoreSync(lastHit = null)
    }

    private fun handleShot(clientId: String, shot: GameMessage.Shot) {
        val state = _uiState.value
        if (state.phase != MatchPhase.PLAYING) return

        val slot = shot.player
        val player = if (slot == PlayerSlot.P1) state.p1 else state.p2
        if (!player.joined) return
        if (player.clientId != null && player.clientId != clientId) return
        if (player.shotsFired >= GameRules.DARTS_PER_PLAYER) return

        // Anti-double-fire guard (250ms per player)
        val now = System.currentTimeMillis()
        val lastAt = lastShotTimeBySlot[slot] ?: 0L
        if (now - lastAt < 250L) return
        lastShotTimeBySlot[slot] = now

        val normX = shot.x.coerceIn(0f, 1f)
        val normY = shot.y.coerceIn(0f, 1f)
        val normSpeed = shot.speed.coerceIn(0f, 1f)
        val points = TargetScoring.calculatePoints(normX, normY)
        val nextShotIndex = player.shotsFired + 1

        val hit = DartHit(
            id = hitIdGen.getAndIncrement(),
            player = slot,
            x = normX,
            y = normY,
            speed = normSpeed,
            points = points,
            shotIndex = nextShotIndex,
            timestampMs = now
        )

        val updatedPlayer = player.copy(
            score = player.score + points,
            shotsFired = nextShotIndex,
            lastPoints = points
        )
        val nextP1 = if (slot == PlayerSlot.P1) updatedPlayer else state.p1
        val nextP2 = if (slot == PlayerSlot.P2) updatedPlayer else state.p2

        val matchFinished = nextP1.shotsFired >= GameRules.DARTS_PER_PLAYER &&
            nextP2.shotsFired >= GameRules.DARTS_PER_PLAYER
        val nextPhase = if (matchFinished) MatchPhase.GAME_OVER else MatchPhase.PLAYING
        val winner = if (matchFinished) {
            TargetScoring.determineWinner(nextP1.score, nextP2.score)
        } else {
            null
        }

        val hitText = when {
            points >= 10 -> "${slot.code} 正中紅心 +10 分！"
            points > 0 -> "${slot.code} 命中 +$points 分"
            else -> "${slot.code} 脫靶 0 分"
        }

        soundEngine.playThrowWhoosh()

        _uiState.update {
            it.copy(
                phase = nextPhase,
                p1 = nextP1,
                p2 = nextP2,
                landedHits = it.landedHits + hit,
                activeFlight = hit,
                winner = winner,
                lastBannerText = hitText
            )
        }

        broadcastScoreSync(lastHit = hit)

        if (matchFinished && winner != null) {
            soundEngine.playGameOver(isDraw = winner == MatchWinner.DRAW)
            server.broadcast(
                GameMessage.GameOver(
                    winner = winner,
                    p1Score = nextP1.score,
                    p2Score = nextP2.score,
                    p1Shots = nextP1.shotsFired,
                    p2Shots = nextP2.shotsFired
                )
            )
        }
    }

    private fun handleClientExit(clientId: String) {
        handleClientDisconnected(clientId)
    }

    private fun handleClientDisconnected(clientId: String) {
        val state = _uiState.value
        val p1Left = state.p1.clientId == clientId
        val p2Left = state.p2.clientId == clientId

        val nextP1 = if (p1Left) PlayerState(slot = PlayerSlot.P1) else state.p1
        val nextP2 = if (p2Left) PlayerState(slot = PlayerSlot.P2) else state.p2
        val nextPhase = if ((p1Left || p2Left) && state.phase == MatchPhase.PLAYING) {
            MatchPhase.LOBBY
        } else {
            state.phase
        }

        _uiState.update {
            it.copy(
                connectedClientCount = connectedClients.size,
                p1 = nextP1,
                p2 = nextP2,
                phase = nextPhase,
                lastBannerText = when {
                    p1Left -> "P1 已離線，等待重新加入"
                    p2Left -> "P2 已離線，等待重新加入"
                    else -> it.lastBannerText
                }
            )
        }

        if (p1Left || p2Left) {
            broadcastScoreSync(lastHit = null)
        }
    }

    private fun broadcastScoreSync(lastHit: DartHit?) {
        server.broadcast(buildScoreSyncMessage(_uiState.value, lastHit))
    }

    private fun buildScoreSyncMessage(state: TvHostUiState, lastHit: DartHit?): GameMessage.ScoreSync {
        return GameMessage.ScoreSync(
            p1Score = state.p1.score,
            p2Score = state.p2.score,
            p1Shots = state.p1.shotsFired,
            p2Shots = state.p2.shotsFired,
            dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
            phase = state.phase,
            p1Joined = state.p1.joined,
            p2Joined = state.p2.joined,
            p1Name = state.p1.name,
            p2Name = state.p2.name,
            lastPlayer = lastHit?.player,
            lastPoints = lastHit?.points,
            lastX = lastHit?.x,
            lastY = lastHit?.y
        )
    }

    private fun stopHost() {
        started = false
        connectedClients.clear()
        lastShotTimeBySlot.clear()
        nsdHelper.unregisterHost()
        server.stop()
        _uiState.update {
            it.copy(
                port = null,
                nsdServiceName = null,
                serverRunning = false,
                phase = MatchPhase.LOBBY,
                p1 = PlayerState(slot = PlayerSlot.P1),
                p2 = PlayerState(slot = PlayerSlot.P2),
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = null,
                connectedClientCount = 0
            )
        }
    }

    override fun onCleared() {
        stopHost()
        soundEngine.release()
        super.onCleared()
    }
}
