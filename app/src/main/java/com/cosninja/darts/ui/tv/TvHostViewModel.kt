package com.cosninja.darts.ui.tv

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cosninja.darts.R
import com.cosninja.darts.audio.DartSoundEngine
import com.cosninja.darts.game.SoloCountdownEngine
import com.cosninja.darts.game.SoloCountdownState
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.game.TargetScoring
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.DartHit
import com.cosninja.darts.model.GameMode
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
    val gameMode: GameMode = GameMode.VERSUS_2P,
    val phase: MatchPhase = MatchPhase.LOBBY,
    val p1: PlayerState = PlayerState(slot = PlayerSlot.P1),
    val p2: PlayerState = PlayerState(slot = PlayerSlot.P2),
    val soloState: SoloCountdownState = SoloCountdownEngine.createInitial(GameMode.SOLO_301),
    val isLocalSoloActive: Boolean = false,
    val tvAimX: Float = 0.5f,
    val tvAimY: Float = 0.5f,
    val landedHits: List<DartHit> = emptyList(),
    val activeFlight: DartHit? = null,
    val winner: MatchWinner? = null,
    val lastBannerText: UiText? = null,
    val isBustBanner: Boolean = false,
    val isMuted: Boolean = false,
    val connectedClientCount: Int = 0
) {
    val canStartMatch: Boolean
        get() = if (gameMode.isSoloCountdown) p1.joined else (p1.joined && p2.joined)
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

    fun selectGameMode(mode: GameMode) {
        val nextSolo = if (mode.isSoloCountdown) {
            SoloCountdownEngine.createInitial(mode)
        } else {
            _uiState.value.soloState
        }
        _uiState.update {
            it.copy(
                gameMode = mode,
                soloState = nextSolo,
                isLocalSoloActive = false,
                isBustBanner = false
            )
        }
        val state = _uiState.value
        server.broadcast(buildLaunchedMessage(state))
        broadcastScoreSync(lastHit = null)
    }

    fun startMatch() {
        val state = _uiState.value
        if (!state.canStartMatch) return

        val p1Reset = state.p1.copy(score = 0, shotsFired = 0, lastPoints = null)
        val p2Reset = state.p2.copy(score = 0, shotsFired = 0, lastPoints = null)
        val soloReset = if (state.gameMode.isSoloCountdown) {
            SoloCountdownEngine.createInitial(state.gameMode)
        } else {
            state.soloState
        }
        lastShotTimeBySlot.clear()

        val banner = if (state.gameMode.isSoloCountdown) {
            UiText.Resource(R.string.solo_banner_started_fmt, state.gameMode.startingScore)
        } else {
            UiText.Resource(R.string.tv_banner_versus_started_fmt, GameRules.DARTS_PER_PLAYER)
        }

        _uiState.update {
            it.copy(
                phase = MatchPhase.PLAYING,
                p1 = p1Reset,
                p2 = p2Reset,
                soloState = soloReset,
                isLocalSoloActive = false,
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = banner,
                isBustBanner = false
            )
        }

        server.broadcast(
            GameMessage.Started(
                dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
                p1Name = p1Reset.name.ifBlank { "P1" },
                p2Name = p2Reset.name.ifBlank { "P2" },
                gameMode = state.gameMode,
                startingScore = state.gameMode.startingScore,
                dartsPerRound = GameRules.SOLO_DARTS_PER_ROUND
            )
        )
        broadcastScoreSync(lastHit = null)
    }

    /**
     * Launches a 301/501 solo countdown match directly on the TV without requiring a connected phone.
     */
    fun startSoloStandalone(mode: GameMode = _uiState.value.gameMode) {
        val resolvedMode = if (mode.isSoloCountdown) mode else GameMode.SOLO_301
        val soloReset = SoloCountdownEngine.createInitial(resolvedMode)
        lastShotTimeBySlot.clear()

        _uiState.update {
            it.copy(
                gameMode = resolvedMode,
                phase = MatchPhase.PLAYING,
                soloState = soloReset,
                isLocalSoloActive = true,
                tvAimX = 0.5f,
                tvAimY = 0.5f,
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = UiText.Resource(R.string.solo_banner_tv_standalone_fmt, resolvedMode.startingScore),
                isBustBanner = false
            )
        }
    }

    fun moveTvAim(dx: Float, dy: Float) {
        _uiState.update {
            it.copy(
                tvAimX = (it.tvAimX + dx).coerceIn(0.06f, 0.94f),
                tvAimY = (it.tvAimY + dy).coerceIn(0.06f, 0.94f)
            )
        }
    }

    fun fireTvStandaloneShot() {
        val state = _uiState.value
        if (!state.isLocalSoloActive || state.phase != MatchPhase.PLAYING) return
        processSoloShot(state.tvAimX, state.tvAimY, speed = 0.72f)
    }

    fun fireTvTapShot(normX: Float, normY: Float) {
        val state = _uiState.value
        if (!state.isLocalSoloActive || state.phase != MatchPhase.PLAYING) return
        _uiState.update {
            it.copy(
                tvAimX = normX.coerceIn(0.06f, 0.94f),
                tvAimY = normY.coerceIn(0.06f, 0.94f)
            )
        }
        processSoloShot(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), speed = 0.75f)
    }

    fun restartMatch(requestedBy: String = "HOST", requestedMode: GameMode? = null) {
        val state = _uiState.value
        val targetMode = requestedMode ?: state.gameMode
        lastShotTimeBySlot.clear()

        if (state.isLocalSoloActive && targetMode.isSoloCountdown) {
            startSoloStandalone(targetMode)
            return
        }

        val canPlayNow = if (targetMode.isSoloCountdown) state.p1.joined else (state.p1.joined && state.p2.joined)
        val nextPhase = if (canPlayNow) MatchPhase.PLAYING else MatchPhase.LOBBY
        val p1Reset = state.p1.copy(score = 0, shotsFired = 0, lastPoints = null)
        val p2Reset = state.p2.copy(score = 0, shotsFired = 0, lastPoints = null)
        val soloReset = if (targetMode.isSoloCountdown) {
            SoloCountdownEngine.createInitial(targetMode)
        } else {
            state.soloState
        }

        _uiState.update {
            it.copy(
                gameMode = targetMode,
                phase = nextPhase,
                p1 = p1Reset,
                p2 = p2Reset,
                soloState = soloReset,
                isLocalSoloActive = false,
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = if (nextPhase == MatchPhase.PLAYING) {
                    UiText.Resource(R.string.tv_banner_new_match)
                } else {
                    UiText.Resource(R.string.tv_banner_waiting_players)
                },
                isBustBanner = false
            )
        }

        server.broadcast(GameMessage.Restart(requestedBy = requestedBy, gameMode = targetMode))
        if (nextPhase == MatchPhase.PLAYING) {
            server.broadcast(
                GameMessage.Started(
                    dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
                    p1Name = p1Reset.name.ifBlank { "P1" },
                    p2Name = p2Reset.name.ifBlank { "P2" },
                    gameMode = targetMode,
                    startingScore = targetMode.startingScore,
                    dartsPerRound = GameRules.SOLO_DARTS_PER_ROUND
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
                server.sendTo(event.clientId, buildLaunchedMessage(state))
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
            is GameMessage.Restart -> restartMatch(
                requestedBy = message.requestedBy,
                requestedMode = message.gameMode
            )
            is GameMessage.Exit -> handleClientExit(clientId)
            else -> Unit
        }
    }

    private fun handlePlayerJoin(clientId: String, req: GameMessage.PlayerJoined) {
        val state = _uiState.value
        val targetSlot = req.slot
        val existingTarget = if (targetSlot == PlayerSlot.P1) state.p1 else state.p2

        if (state.gameMode.isSoloCountdown && targetSlot == PlayerSlot.P2) {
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
                    reason = "solo_p1_only"
                )
            )
            return
        }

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
                    reason = "slot_taken"
                )
            )
            return
        }

        val cleanName = req.playerName.trim().ifBlank { targetSlot.code }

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
                lastBannerText = UiText.Resource(R.string.tv_banner_player_joined_fmt, cleanName, targetSlot.code)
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

        if (state.gameMode.isSoloCountdown) {
            if (shot.player != PlayerSlot.P1) return
            if (!state.p1.joined) return
            if (state.p1.clientId != null && state.p1.clientId != clientId) return
            processSoloShot(shot.x, shot.y, shot.speed)
            return
        }

        // Classic 2-Player Versus (6 darts each)
        val slot = shot.player
        val player = if (slot == PlayerSlot.P1) state.p1 else state.p2
        if (!player.joined) return
        if (player.clientId != null && player.clientId != clientId) return
        if (player.shotsFired >= GameRules.DARTS_PER_PLAYER) return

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
            points >= 10 -> UiText.Resource(R.string.tv_banner_bullseye_fmt, slot.code)
            points > 0 -> UiText.Resource(R.string.tv_banner_hit_fmt, slot.code, points)
            else -> UiText.Resource(R.string.tv_banner_miss_fmt, slot.code)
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
                lastBannerText = hitText,
                isBustBanner = false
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
                    p2Shots = nextP2.shotsFired,
                    gameMode = GameMode.VERSUS_2P,
                    startingScore = 0
                )
            )
        }
    }

    private fun processSoloShot(x: Float, y: Float, speed: Float) {
        val state = _uiState.value
        if (state.phase != MatchPhase.PLAYING || state.soloState.isFinished) return

        val now = System.currentTimeMillis()
        val lastAt = lastShotTimeBySlot[PlayerSlot.P1] ?: 0L
        if (now - lastAt < 250L) return
        lastShotTimeBySlot[PlayerSlot.P1] = now

        val normX = x.coerceIn(0f, 1f)
        val normY = y.coerceIn(0f, 1f)
        val normSpeed = speed.coerceIn(0f, 1f)
        val result = SoloCountdownEngine.applyShot(state.soloState, normX, normY)

        val hit = DartHit(
            id = hitIdGen.getAndIncrement(),
            player = PlayerSlot.P1,
            x = normX,
            y = normY,
            speed = normSpeed,
            points = result.points,
            shotIndex = result.state.totalDartsThrown,
            timestampMs = now
        )

        // Reset visible board darts when starting a new 3-dart round
        val nextHits = if (state.soloState.dartInRound == 0) listOf(hit) else state.landedHits + hit
        val isCheckout = result.outcome == SoloShotOutcome.CHECKOUT
        val isBust = result.outcome == SoloShotOutcome.BUST

        val bannerText: UiText = when (result.outcome) {
            SoloShotOutcome.CHECKOUT ->
                UiText.Resource(R.string.solo_banner_checkout_fmt, result.state.totalDartsThrown)
            SoloShotOutcome.BUST ->
                UiText.Resource(R.string.solo_banner_bust_fmt, result.points, result.state.remainingScore)
            SoloShotOutcome.ROUND_COMPLETE ->
                UiText.Resource(R.string.solo_banner_round_complete_fmt, result.points, result.state.roundNumber)
            SoloShotOutcome.SCORED -> if (result.points > 0) {
                UiText.Resource(R.string.solo_banner_hit_fmt, result.points)
            } else {
                UiText.Resource(R.string.solo_miss_zero)
            }
        }

        soundEngine.playThrowWhoosh()

        _uiState.update {
            it.copy(
                phase = if (isCheckout) MatchPhase.GAME_OVER else MatchPhase.PLAYING,
                soloState = result.state,
                p1 = it.p1.copy(
                    score = result.state.remainingScore,
                    shotsFired = result.state.totalDartsThrown,
                    lastPoints = result.points
                ),
                landedHits = nextHits,
                activeFlight = hit,
                winner = if (isCheckout) MatchWinner.P1 else null,
                lastBannerText = bannerText,
                isBustBanner = isBust
            )
        }

        broadcastScoreSync(lastHit = hit)

        if (isCheckout) {
            soundEngine.playGameOver(isDraw = false)
            server.broadcast(
                GameMessage.GameOver(
                    winner = MatchWinner.P1,
                    p1Score = 0,
                    p2Score = 0,
                    p1Shots = result.state.totalDartsThrown,
                    p2Shots = 0,
                    gameMode = state.gameMode,
                    startingScore = result.state.startingScore,
                    totalRounds = result.state.roundNumber,
                    totalDartsThrown = result.state.totalDartsThrown,
                    bustCount = result.state.bustCount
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
        val activePlayerLeft = if (state.gameMode.isSoloCountdown) {
            !state.isLocalSoloActive && p1Left
        } else {
            p1Left || p2Left
        }
        val nextPhase = if (activePlayerLeft && state.phase == MatchPhase.PLAYING) {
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
                    p1Left -> UiText.Resource(R.string.tv_banner_player_left_fmt, PlayerSlot.P1.code)
                    p2Left -> UiText.Resource(R.string.tv_banner_player_left_fmt, PlayerSlot.P2.code)
                    else -> it.lastBannerText
                }
            )
        }

        if (p1Left || p2Left) {
            broadcastScoreSync(lastHit = null)
        }
    }

    private fun buildLaunchedMessage(state: TvHostUiState): GameMessage.Launched {
        return GameMessage.Launched(
            hostName = state.hostName,
            maxPlayers = if (state.gameMode.isSoloCountdown) 1 else GameRules.MAX_PLAYERS,
            dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
            gameMode = state.gameMode,
            startingScore = state.gameMode.startingScore,
            dartsPerRound = GameRules.SOLO_DARTS_PER_ROUND
        )
    }

    private fun broadcastScoreSync(lastHit: DartHit?) {
        server.broadcast(buildScoreSyncMessage(_uiState.value, lastHit))
    }

    private fun buildScoreSyncMessage(state: TvHostUiState, lastHit: DartHit?): GameMessage.ScoreSync {
        val solo = state.soloState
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
            lastY = lastHit?.y,
            gameMode = state.gameMode,
            startingScore = state.gameMode.startingScore,
            remainingScore = if (state.gameMode.isSoloCountdown) solo.remainingScore else 0,
            roundStartScore = if (state.gameMode.isSoloCountdown) solo.roundStartScore else 0,
            roundNumber = solo.roundNumber,
            dartInRound = solo.dartInRound,
            dartsPerRound = solo.dartsPerRound,
            totalDartsThrown = solo.totalDartsThrown,
            bustCount = solo.bustCount,
            lastBust = solo.lastOutcome == SoloShotOutcome.BUST,
            lastCheckout = solo.lastOutcome == SoloShotOutcome.CHECKOUT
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
                soloState = SoloCountdownEngine.createInitial(GameMode.SOLO_301),
                isLocalSoloActive = false,
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = null,
                isBustBanner = false,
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
