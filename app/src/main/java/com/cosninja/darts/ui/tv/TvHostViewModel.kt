package com.cosninja.darts.ui.tv

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cosninja.darts.R
import com.cosninja.darts.audio.DartSoundEngine
import com.cosninja.darts.device.DeviceTypeClassifier
import com.cosninja.darts.game.CountdownMatchEngine
import com.cosninja.darts.game.CountdownMatchState
import com.cosninja.darts.game.DartAiOpponent
import com.cosninja.darts.game.SoloCountdownState
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.game.TargetScoring
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class TvHostUiState(
    val hostName: String = "CosNinja TV",
    val localIp: String = "127.0.0.1",
    val port: Int? = null,
    val nsdServiceName: String? = null,
    val serverRunning: Boolean = false,
    val gameMode: GameMode = GameMode.VERSUS_2P,
    val countdownMatchType: CountdownMatchType = CountdownMatchType.SOLO,
    val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL,
    val phase: MatchPhase = MatchPhase.LOBBY,
    val p1: PlayerState = PlayerState(slot = PlayerSlot.P1),
    val p2: PlayerState = PlayerState(slot = PlayerSlot.P2),
    val countdownMatch: CountdownMatchState = CountdownMatchEngine.createInitial(
        gameMode = GameMode.SOLO_301,
        matchType = CountdownMatchType.SOLO,
        aiDifficulty = AiDifficulty.NORMAL
    ),
    val isAndroidTvHost: Boolean = false,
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
    val soloState: SoloCountdownState
        get() = countdownMatch.p1State

    val requiresTwoHumanPhones: Boolean
        get() = !gameMode.isSoloCountdown || countdownMatchType == CountdownMatchType.VS_HUMAN

    val canStartMatch: Boolean
        get() = if (requiresTwoHumanPhones) (p1.joined && p2.joined) else p1.joined

    val canFireLocalTvDart: Boolean
        get() = !isAndroidTvHost &&
            isLocalSoloActive &&
            phase == MatchPhase.PLAYING &&
            !countdownMatch.isFinished &&
            !countdownMatch.isAiTurn
}

class TvHostViewModel(application: Application) : AndroidViewModel(application) {

    private val server = CosNinjaHostServer()
    private val nsdHelper = NsdHelper(application)
    private val soundEngine = DartSoundEngine()
    private val hitIdGen = AtomicLong(1L)
    private val matchGeneration = AtomicLong(1L)
    private var aiTurnJob: Job? = null

    private val connectedClients = linkedSetOf<String>()
    private val lastShotTimeBySlot = mutableMapOf<PlayerSlot, Long>()

    private val _uiState = MutableStateFlow(
        TvHostUiState(
            hostName = "${GameRules.NSD_SERVICE_NAME_PREFIX}-${Build.MODEL.take(12).ifBlank { "TV" }}",
            localIp = NetworkUtils.getLocalIpv4Address(),
            isAndroidTvHost = DeviceTypeClassifier.isAndroidTv(application)
        )
    )
    val uiState: StateFlow<TvHostUiState> = _uiState.asStateFlow()

    fun setAndroidTvHost(isTv: Boolean) {
        _uiState.update { current ->
            if (current.isAndroidTvHost == isTv) {
                current
            } else {
                current.copy(
                    isAndroidTvHost = isTv,
                    isLocalSoloActive = if (isTv) false else current.isLocalSoloActive
                )
            }
        }
    }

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
        cancelAiTurn()
        val current = _uiState.value
        val nextMatch = if (mode.isSoloCountdown) {
            CountdownMatchEngine.createInitial(
                gameMode = mode,
                matchType = current.countdownMatchType,
                aiDifficulty = current.aiDifficulty
            )
        } else {
            current.countdownMatch
        }
        _uiState.update {
            it.copy(
                gameMode = mode,
                countdownMatch = nextMatch,
                isLocalSoloActive = false,
                isBustBanner = false
            )
        }
        val state = _uiState.value
        server.broadcast(buildLaunchedMessage(state))
        broadcastScoreSync(lastHit = null)
    }

    fun selectCountdownMatchType(matchType: CountdownMatchType) {
        cancelAiTurn()
        val current = _uiState.value
        val targetMode = if (current.gameMode.isSoloCountdown) current.gameMode else GameMode.SOLO_301
        val nextMatch = CountdownMatchEngine.createInitial(
            gameMode = targetMode,
            matchType = matchType,
            aiDifficulty = current.aiDifficulty
        )
        _uiState.update {
            it.copy(
                gameMode = targetMode,
                countdownMatchType = matchType,
                countdownMatch = nextMatch,
                isLocalSoloActive = false,
                isBustBanner = false
            )
        }
        val state = _uiState.value
        server.broadcast(buildLaunchedMessage(state))
        broadcastScoreSync(lastHit = null)
    }

    fun selectAiDifficulty(difficulty: AiDifficulty) {
        cancelAiTurn()
        val current = _uiState.value
        val nextMatch = CountdownMatchEngine.createInitial(
            gameMode = if (current.gameMode.isSoloCountdown) current.gameMode else GameMode.SOLO_301,
            matchType = current.countdownMatchType,
            aiDifficulty = difficulty
        )
        _uiState.update {
            it.copy(
                aiDifficulty = difficulty,
                countdownMatch = nextMatch
            )
        }
        val state = _uiState.value
        server.broadcast(buildLaunchedMessage(state))
        broadcastScoreSync(lastHit = null)
    }

    fun returnToLobby() {
        cancelAiTurn()
        lastShotTimeBySlot.clear()
        val current = _uiState.value
        val resetCountdown = CountdownMatchEngine.createInitial(
            gameMode = if (current.gameMode.isSoloCountdown) current.gameMode else GameMode.SOLO_301,
            matchType = current.countdownMatchType,
            aiDifficulty = current.aiDifficulty
        )
        _uiState.update {
            it.copy(
                phase = MatchPhase.LOBBY,
                countdownMatch = resetCountdown,
                isLocalSoloActive = false,
                landedHits = emptyList(),
                activeFlight = null,
                winner = null,
                lastBannerText = UiText.Resource(R.string.tv_banner_waiting_players),
                isBustBanner = false
            )
        }
        server.broadcast(buildLaunchedMessage(_uiState.value))
        broadcastScoreSync(lastHit = null)
    }

    fun startMatch() {
        val state = _uiState.value
        if (!state.canStartMatch) return

        cancelAiTurn()
        lastShotTimeBySlot.clear()

        val startScore = state.gameMode.startingScore
        val p1Reset = state.p1.copy(
            score = if (state.gameMode.isSoloCountdown) startScore else 0,
            shotsFired = 0,
            lastPoints = null
        )
        val p2Reset = state.p2.copy(
            score = if (state.gameMode.isSoloCountdown && state.countdownMatchType.hasSecondPlayer) startScore else 0,
            shotsFired = 0,
            lastPoints = null
        )
        val countdownReset = if (state.gameMode.isSoloCountdown) {
            CountdownMatchEngine.createInitial(
                gameMode = state.gameMode,
                matchType = state.countdownMatchType,
                aiDifficulty = state.aiDifficulty
            )
        } else {
            state.countdownMatch
        }

        val banner = if (state.gameMode.isSoloCountdown) {
            UiText.Resource(R.string.solo_banner_started_fmt, startScore)
        } else {
            UiText.Resource(R.string.tv_banner_versus_started_fmt, GameRules.DARTS_PER_PLAYER)
        }

        _uiState.update {
            it.copy(
                phase = MatchPhase.PLAYING,
                p1 = p1Reset,
                p2 = p2Reset,
                countdownMatch = countdownReset,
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
                p2Name = if (state.gameMode.isSoloCountdown && state.countdownMatchType == CountdownMatchType.VS_AI) {
                    "AI (${state.aiDifficulty.code})"
                } else {
                    p2Reset.name.ifBlank { "P2" }
                },
                gameMode = state.gameMode,
                startingScore = startScore,
                dartsPerRound = GameRules.SOLO_DARTS_PER_ROUND,
                matchType = state.countdownMatchType,
                aiDifficulty = state.aiDifficulty
            )
        )
        broadcastScoreSync(lastHit = null)
    }

    /**
     * Launches a 301/501 countdown match (Solo, 1P vs AI, or 2P local pass-and-play) directly on
     * non-TV hosts (Phone / Tablet / Desktop) without requiring connected phones.
     * Hard-blocked on Android TV where human throws must always come from Phone Controllers.
     */
    fun startSoloStandalone(mode: GameMode = _uiState.value.gameMode) {
        val current = _uiState.value
        if (current.isAndroidTvHost) return
        cancelAiTurn()
        val resolvedMode = if (mode.isSoloCountdown) mode else GameMode.SOLO_301
        val countdownReset = CountdownMatchEngine.createInitial(
            gameMode = resolvedMode,
            matchType = current.countdownMatchType,
            aiDifficulty = current.aiDifficulty
        )
        lastShotTimeBySlot.clear()

        _uiState.update {
            it.copy(
                gameMode = resolvedMode,
                phase = MatchPhase.PLAYING,
                countdownMatch = countdownReset,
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
        if (!_uiState.value.canFireLocalTvDart) return
        _uiState.update {
            it.copy(
                tvAimX = (it.tvAimX + dx).coerceIn(0.06f, 0.94f),
                tvAimY = (it.tvAimY + dy).coerceIn(0.06f, 0.94f)
            )
        }
    }

    fun fireTvStandaloneShot() {
        val state = _uiState.value
        if (!state.canFireLocalTvDart) return
        processCountdownShot(
            player = state.countdownMatch.activeTurn,
            x = state.tvAimX,
            y = state.tvAimY,
            speed = 0.72f,
            fromAi = false
        )
    }

    fun fireTvTapShot(normX: Float, normY: Float) {
        val state = _uiState.value
        if (!state.canFireLocalTvDart) return
        _uiState.update {
            it.copy(
                tvAimX = normX.coerceIn(0.06f, 0.94f),
                tvAimY = normY.coerceIn(0.06f, 0.94f)
            )
        }
        processCountdownShot(
            player = state.countdownMatch.activeTurn,
            x = normX.coerceIn(0f, 1f),
            y = normY.coerceIn(0f, 1f),
            speed = 0.75f,
            fromAi = false
        )
    }

    fun restartMatch(
        requestedBy: String = "HOST",
        requestedMode: GameMode? = null,
        requestedMatchType: CountdownMatchType? = null,
        requestedAiDifficulty: AiDifficulty? = null
    ) {
        cancelAiTurn()
        val state = _uiState.value
        val targetMode = requestedMode ?: state.gameMode
        val targetMatchType = requestedMatchType ?: state.countdownMatchType
        val targetAiDifficulty = requestedAiDifficulty ?: state.aiDifficulty
        lastShotTimeBySlot.clear()

        if (!state.isAndroidTvHost && state.isLocalSoloActive && targetMode.isSoloCountdown) {
            _uiState.update {
                it.copy(
                    countdownMatchType = targetMatchType,
                    aiDifficulty = targetAiDifficulty
                )
            }
            startSoloStandalone(targetMode)
            return
        }

        val needsTwoPhones = !targetMode.isSoloCountdown || targetMatchType == CountdownMatchType.VS_HUMAN
        val canPlayNow = if (needsTwoPhones) (state.p1.joined && state.p2.joined) else state.p1.joined
        val nextPhase = if (canPlayNow) MatchPhase.PLAYING else MatchPhase.LOBBY
        val startScore = targetMode.startingScore

        val p1Reset = state.p1.copy(
            score = if (targetMode.isSoloCountdown) startScore else 0,
            shotsFired = 0,
            lastPoints = null
        )
        val p2Reset = state.p2.copy(
            score = if (targetMode.isSoloCountdown && targetMatchType.hasSecondPlayer) startScore else 0,
            shotsFired = 0,
            lastPoints = null
        )
        val countdownReset = if (targetMode.isSoloCountdown) {
            CountdownMatchEngine.createInitial(
                gameMode = targetMode,
                matchType = targetMatchType,
                aiDifficulty = targetAiDifficulty
            )
        } else {
            state.countdownMatch
        }

        _uiState.update {
            it.copy(
                gameMode = targetMode,
                countdownMatchType = targetMatchType,
                aiDifficulty = targetAiDifficulty,
                phase = nextPhase,
                p1 = p1Reset,
                p2 = p2Reset,
                countdownMatch = countdownReset,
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

        server.broadcast(
            GameMessage.Restart(
                requestedBy = requestedBy,
                gameMode = targetMode,
                matchType = targetMatchType,
                aiDifficulty = targetAiDifficulty
            )
        )
        if (nextPhase == MatchPhase.PLAYING) {
            server.broadcast(
                GameMessage.Started(
                    dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
                    p1Name = p1Reset.name.ifBlank { "P1" },
                    p2Name = if (targetMode.isSoloCountdown && targetMatchType == CountdownMatchType.VS_AI) {
                        "AI (${targetAiDifficulty.code})"
                    } else {
                        p2Reset.name.ifBlank { "P2" }
                    },
                    gameMode = targetMode,
                    startingScore = startScore,
                    dartsPerRound = GameRules.SOLO_DARTS_PER_ROUND,
                    matchType = targetMatchType,
                    aiDifficulty = targetAiDifficulty
                )
            )
        }
        broadcastScoreSync(lastHit = null)
    }

    fun exitHostSession() {
        cancelAiTurn()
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

    private fun cancelAiTurn() {
        matchGeneration.incrementAndGet()
        aiTurnJob?.cancel()
        aiTurnJob = null
    }

    private fun scheduleAiTurn(generation: Long) {
        aiTurnJob?.cancel()
        aiTurnJob = viewModelScope.launch {
            delay(AI_TURN_START_DELAY_MS)
            while (isActive && matchGeneration.get() == generation) {
                val current = _uiState.value
                if (current.phase != MatchPhase.PLAYING || !current.countdownMatch.isAiTurn) break

                val aiRemaining = current.countdownMatch.p2State.remainingScore
                val shot = DartAiOpponent.generateShot(
                    remainingScore = aiRemaining,
                    difficulty = current.countdownMatch.aiDifficulty
                )
                val applied = processCountdownShot(
                    player = PlayerSlot.P2,
                    x = shot.x,
                    y = shot.y,
                    speed = shot.speed,
                    fromAi = true
                )
                if (!applied) break

                val after = _uiState.value
                if (after.phase != MatchPhase.PLAYING || !after.countdownMatch.isAiTurn || after.countdownMatch.isFinished) {
                    break
                }
                delay(AI_INTER_DART_DELAY_MS)
            }
        }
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
                requestedMode = message.gameMode,
                requestedMatchType = message.matchType,
                requestedAiDifficulty = message.aiDifficulty
            )
            is GameMessage.Exit -> handleClientExit(clientId)
            else -> Unit
        }
    }

    private fun handlePlayerJoin(clientId: String, req: GameMessage.PlayerJoined) {
        val state = _uiState.value
        val targetSlot = req.slot
        val existingTarget = if (targetSlot == PlayerSlot.P1) state.p1 else state.p2

        if (state.gameMode.isSoloCountdown && targetSlot == PlayerSlot.P2 &&
            state.countdownMatchType != CountdownMatchType.VS_HUMAN
        ) {
            val rejectReason = if (state.countdownMatchType == CountdownMatchType.VS_AI) {
                "ai_p2_reserved"
            } else {
                "solo_p1_only"
            }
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
                    reason = rejectReason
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
            if (state.isLocalSoloActive) return
            if (state.countdownMatch.isAiTurn) return
            if (shot.player != state.countdownMatch.activeTurn) return

            val player = if (shot.player == PlayerSlot.P1) state.p1 else state.p2
            if (!player.joined) return
            if (player.clientId != null && player.clientId != clientId) return

            processCountdownShot(
                player = shot.player,
                x = shot.x,
                y = shot.y,
                speed = shot.speed,
                fromAi = false
            )
            return
        }

        // Classic 2-Player Versus (6 darts each) — preserved unchanged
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

    private fun processCountdownShot(
        player: PlayerSlot,
        x: Float,
        y: Float,
        speed: Float,
        fromAi: Boolean
    ): Boolean {
        val state = _uiState.value
        if (state.phase != MatchPhase.PLAYING || state.countdownMatch.isFinished) return false
        if (player != state.countdownMatch.activeTurn) return false
        if (fromAi && !state.countdownMatch.isAiTurn) return false
        if (!fromAi && state.countdownMatch.isAiTurn) return false

        val now = System.currentTimeMillis()
        if (!fromAi) {
            val lastAt = lastShotTimeBySlot[player] ?: 0L
            if (now - lastAt < 250L) return false
            lastShotTimeBySlot[player] = now
        }

        val normX = x.coerceIn(0f, 1f)
        val normY = y.coerceIn(0f, 1f)
        val normSpeed = speed.coerceIn(0f, 1f)
        val beforePlayerState = state.countdownMatch.stateFor(player)
        val result = CountdownMatchEngine.applyShot(state.countdownMatch, player, normX, normY)
        if (!result.accepted) return false

        val afterPlayerState = result.state.stateFor(player)
        val hit = DartHit(
            id = hitIdGen.getAndIncrement(),
            player = player,
            x = normX,
            y = normY,
            speed = normSpeed,
            points = result.points,
            shotIndex = afterPlayerState.totalDartsThrown,
            timestampMs = now
        )

        // Reset visible board darts when starting a new 3-dart turn
        val nextHits = if (beforePlayerState.dartInRound == 0) listOf(hit) else state.landedHits + hit
        val isCheckout = result.outcome == SoloShotOutcome.CHECKOUT
        val isBust = result.outcome == SoloShotOutcome.BUST

        val actorLabel = actorLabelFor(player, state.countdownMatch.matchType)
        val bannerText: UiText = when (result.outcome) {
            SoloShotOutcome.CHECKOUT -> if (state.countdownMatch.hasSecondPlayer) {
                UiText.Resource(R.string.countdown_banner_checkout_fmt, actorLabel, afterPlayerState.totalDartsThrown)
            } else {
                UiText.Resource(R.string.solo_banner_checkout_fmt, afterPlayerState.totalDartsThrown)
            }

            SoloShotOutcome.BUST -> if (state.countdownMatch.hasSecondPlayer) {
                UiText.Resource(R.string.countdown_banner_bust_fmt, actorLabel, result.points, afterPlayerState.remainingScore)
            } else {
                UiText.Resource(R.string.solo_banner_bust_fmt, result.points, afterPlayerState.remainingScore)
            }

            SoloShotOutcome.ROUND_COMPLETE -> if (state.countdownMatch.hasSecondPlayer) {
                UiText.Resource(R.string.countdown_banner_round_complete_fmt, actorLabel, result.points)
            } else {
                UiText.Resource(R.string.solo_banner_round_complete_fmt, result.points, afterPlayerState.roundNumber)
            }

            SoloShotOutcome.SCORED, null -> if (state.countdownMatch.hasSecondPlayer) {
                if (result.points > 0) {
                    UiText.Resource(R.string.countdown_banner_hit_fmt, actorLabel, result.points)
                } else {
                    UiText.Resource(R.string.countdown_banner_miss_fmt, actorLabel)
                }
            } else {
                if (result.points > 0) {
                    UiText.Resource(R.string.solo_banner_hit_fmt, result.points)
                } else {
                    UiText.Resource(R.string.solo_miss_zero)
                }
            }
        }

        soundEngine.playThrowWhoosh()

        _uiState.update {
            it.copy(
                phase = if (isCheckout) MatchPhase.GAME_OVER else MatchPhase.PLAYING,
                countdownMatch = result.state,
                p1 = it.p1.copy(
                    score = result.state.p1State.remainingScore,
                    shotsFired = result.state.p1State.totalDartsThrown,
                    lastPoints = if (player == PlayerSlot.P1) result.points else it.p1.lastPoints
                ),
                p2 = it.p2.copy(
                    score = if (result.state.hasSecondPlayer) result.state.p2State.remainingScore else it.p2.score,
                    shotsFired = if (result.state.hasSecondPlayer) result.state.p2State.totalDartsThrown else it.p2.shotsFired,
                    lastPoints = if (player == PlayerSlot.P2) result.points else it.p2.lastPoints
                ),
                landedHits = nextHits,
                activeFlight = hit,
                winner = result.state.winner,
                lastBannerText = bannerText,
                isBustBanner = isBust
            )
        }

        broadcastScoreSync(lastHit = hit)

        if (isCheckout && result.state.winner != null) {
            cancelAiTurn()
            soundEngine.playGameOver(isDraw = false)
            val winnerState = result.state.stateFor(player)
            server.broadcast(
                GameMessage.GameOver(
                    winner = result.state.winner,
                    p1Score = result.state.p1State.remainingScore,
                    p2Score = if (result.state.hasSecondPlayer) result.state.p2State.remainingScore else 0,
                    p1Shots = result.state.p1State.totalDartsThrown,
                    p2Shots = if (result.state.hasSecondPlayer) result.state.p2State.totalDartsThrown else 0,
                    gameMode = state.gameMode,
                    startingScore = result.state.startingScore,
                    totalRounds = winnerState.roundNumber,
                    totalDartsThrown = winnerState.totalDartsThrown,
                    bustCount = winnerState.bustCount,
                    matchType = result.state.matchType,
                    aiDifficulty = result.state.aiDifficulty
                )
            )
        } else if (result.state.isAiTurn && !fromAi) {
            scheduleAiTurn(matchGeneration.get())
        }
        return true
    }

    private fun actorLabelFor(slot: PlayerSlot, matchType: CountdownMatchType): UiText = when {
        slot == PlayerSlot.P1 -> UiText.Resource(R.string.player_p1_label)
        matchType == CountdownMatchType.VS_AI -> UiText.Resource(R.string.player_ai_label)
        else -> UiText.Resource(R.string.player_p2_label)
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
            if (state.isLocalSoloActive) {
                false
            } else if (state.countdownMatchType == CountdownMatchType.VS_HUMAN) {
                p1Left || p2Left
            } else {
                p1Left
            }
        } else {
            p1Left || p2Left
        }
        val nextPhase = if (activePlayerLeft && state.phase == MatchPhase.PLAYING) {
            cancelAiTurn()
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
        val maxPlayers = if (state.requiresTwoHumanPhones) GameRules.MAX_PLAYERS else 1
        return GameMessage.Launched(
            hostName = state.hostName,
            maxPlayers = maxPlayers,
            dartsPerPlayer = GameRules.DARTS_PER_PLAYER,
            gameMode = state.gameMode,
            startingScore = state.gameMode.startingScore,
            dartsPerRound = GameRules.SOLO_DARTS_PER_ROUND,
            matchType = state.countdownMatchType,
            aiDifficulty = state.aiDifficulty
        )
    }

    private fun broadcastScoreSync(lastHit: DartHit?) {
        server.broadcast(buildScoreSyncMessage(_uiState.value, lastHit))
    }

    private fun buildScoreSyncMessage(state: TvHostUiState, lastHit: DartHit?): GameMessage.ScoreSync {
        val match = state.countdownMatch
        val p1Solo = match.p1State
        val p2Solo = match.p2State
        val isCountdown = state.gameMode.isSoloCountdown
        val hasP2 = isCountdown && match.hasSecondPlayer
        return GameMessage.ScoreSync(
            p1Score = if (isCountdown) p1Solo.remainingScore else state.p1.score,
            p2Score = if (hasP2) p2Solo.remainingScore else state.p2.score,
            p1Shots = if (isCountdown) p1Solo.totalDartsThrown else state.p1.shotsFired,
            p2Shots = if (hasP2) p2Solo.totalDartsThrown else state.p2.shotsFired,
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
            remainingScore = if (isCountdown) p1Solo.remainingScore else 0,
            roundStartScore = if (isCountdown) p1Solo.roundStartScore else 0,
            roundNumber = p1Solo.roundNumber,
            dartInRound = p1Solo.dartInRound,
            dartsPerRound = p1Solo.dartsPerRound,
            totalDartsThrown = p1Solo.totalDartsThrown,
            bustCount = p1Solo.bustCount,
            lastBust = match.lastShotOutcome == SoloShotOutcome.BUST,
            lastCheckout = match.lastShotOutcome == SoloShotOutcome.CHECKOUT,
            matchType = state.countdownMatchType,
            aiDifficulty = state.aiDifficulty,
            activeTurn = match.activeTurn,
            p2RemainingScore = if (hasP2) p2Solo.remainingScore else 0,
            p2RoundStartScore = if (hasP2) p2Solo.roundStartScore else 0,
            p2RoundNumber = p2Solo.roundNumber,
            p2DartInRound = p2Solo.dartInRound,
            p2TotalDartsThrown = p2Solo.totalDartsThrown,
            p2BustCount = p2Solo.bustCount
        )
    }

    private fun stopHost() {
        cancelAiTurn()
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
                countdownMatch = CountdownMatchEngine.createInitial(
                    gameMode = GameMode.SOLO_301,
                    matchType = it.countdownMatchType,
                    aiDifficulty = it.aiDifficulty
                ),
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
        cancelAiTurn()
        stopHost()
        soundEngine.release()
        super.onCleared()
    }

    companion object {
        private const val AI_TURN_START_DELAY_MS = 650L
        private const val AI_INTER_DART_DELAY_MS = 850L
    }
}
