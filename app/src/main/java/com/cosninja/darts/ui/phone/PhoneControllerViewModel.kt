package com.cosninja.darts.ui.phone

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cosninja.darts.R
import com.cosninja.darts.audio.DartSoundEngine
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.DiscoveredHost
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.network.CosNinjaClient
import com.cosninja.darts.network.NsdHelper
import com.cosninja.darts.protocol.GameMessage
import com.cosninja.darts.sensor.AimSensorTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PhoneControllerUiState(
    val discoveredHosts: List<DiscoveredHost> = emptyList(),
    val isDiscovering: Boolean = false,
    val manualIp: String = "",
    val manualPort: String = GameRules.DEFAULT_PORT.toString(),
    val connectionState: CosNinjaClient.ConnectionState = CosNinjaClient.ConnectionState.Disconnected,
    val hostName: String = "CosNinja TV",
    val gameMode: GameMode = GameMode.VERSUS_2P,
    val startingScore: Int = 0,
    val remainingScore: Int = 0,
    val roundStartScore: Int = 0,
    val roundNumber: Int = 1,
    val dartInRound: Int = 0,
    val dartsPerRound: Int = GameRules.SOLO_DARTS_PER_ROUND,
    val totalDartsThrown: Int = 0,
    val bustCount: Int = 0,
    val lastBust: Boolean = false,
    val phase: MatchPhase = MatchPhase.LOBBY,
    val selectedSlot: PlayerSlot? = null,
    val p1Joined: Boolean = false,
    val p2Joined: Boolean = false,
    val p1Name: String = "",
    val p2Name: String = "",
    val p1Score: Int = 0,
    val p2Score: Int = 0,
    val p1Shots: Int = 0,
    val p2Shots: Int = 0,
    val dartsPerPlayer: Int = GameRules.DARTS_PER_PLAYER,
    val winner: MatchWinner? = null,
    val lastFeedback: UiText? = null,
    val errorBanner: UiText? = null,
    val sensorAvailable: Boolean = true,
    val rawAccelY: Float = 4.9f,
    val normalizedAimY: Float = 0.5f,
    val lastShotTriggerId: Long = 0L
) {
    val myShotsFired: Int
        get() = when (selectedSlot) {
            PlayerSlot.P1 -> p1Shots
            PlayerSlot.P2 -> p2Shots
            null -> 0
        }

    val myScore: Int
        get() = when (selectedSlot) {
            PlayerSlot.P1 -> p1Score
            PlayerSlot.P2 -> p2Score
            null -> 0
        }

    val opponentScore: Int
        get() = when (selectedSlot) {
            PlayerSlot.P1 -> p2Score
            PlayerSlot.P2 -> p1Score
            null -> 0
        }

    val canThrow: Boolean
        get() {
            if (connectionState !is CosNinjaClient.ConnectionState.Connected) return false
            if (phase != MatchPhase.PLAYING || selectedSlot == null) return false
            return if (gameMode.isSoloCountdown) {
                selectedSlot == PlayerSlot.P1 && remainingScore > 0
            } else {
                myShotsFired < dartsPerPlayer
            }
        }
}

class PhoneControllerViewModel(application: Application) : AndroidViewModel(application) {

    private val nsdHelper = NsdHelper(application)
    private val client = CosNinjaClient()
    private val aimSensor = AimSensorTracker(application)
    private val soundEngine = DartSoundEngine()

    private val deviceLabel = Build.MODEL.take(12).ifBlank { "Ninja" }
    private var lastThrowTimestampMs = 0L

    private val _uiState = MutableStateFlow(
        PhoneControllerUiState(sensorAvailable = aimSensor.isAvailable)
    )
    val uiState: StateFlow<PhoneControllerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            nsdHelper.discoveredHosts.collect { hosts ->
                _uiState.update { it.copy(discoveredHosts = hosts) }
            }
        }
        viewModelScope.launch {
            nsdHelper.isDiscovering.collect { scanning ->
                _uiState.update { it.copy(isDiscovering = scanning) }
            }
        }
        viewModelScope.launch {
            client.connectionState.collect { conn ->
                _uiState.update { state ->
                    if (conn is CosNinjaClient.ConnectionState.Disconnected) {
                        state.copy(
                            connectionState = conn,
                            selectedSlot = null,
                            phase = MatchPhase.LOBBY,
                            winner = null
                        )
                    } else if (conn is CosNinjaClient.ConnectionState.Error) {
                        state.copy(
                            connectionState = conn,
                            errorBanner = conn.message
                        )
                    } else {
                        state.copy(connectionState = conn, errorBanner = null)
                    }
                }
            }
        }
        viewModelScope.launch {
            client.incomingMessages.collect { msg ->
                handleIncomingMessage(msg)
            }
        }
        viewModelScope.launch {
            aimSensor.rawAccelY.collect { rawY ->
                _uiState.update { it.copy(rawAccelY = rawY) }
            }
        }
        viewModelScope.launch {
            aimSensor.normalizedAimY.collect { normY ->
                _uiState.update { it.copy(normalizedAimY = normY) }
            }
        }
    }

    fun startDiscoveryAndSensors() {
        nsdHelper.startDiscovery()
        aimSensor.start()
    }

    fun stopDiscoveryAndSensors() {
        nsdHelper.stopDiscovery()
        aimSensor.stop()
    }

    fun rescanHosts() {
        nsdHelper.startDiscovery()
    }

    fun onManualIpChanged(value: String) {
        _uiState.update { it.copy(manualIp = value, errorBanner = null) }
    }

    fun onManualPortChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(5)
        _uiState.update { it.copy(manualPort = digitsOnly, errorBanner = null) }
    }

    fun connectToHost(host: DiscoveredHost) {
        _uiState.update {
            it.copy(
                manualIp = host.hostAddress,
                manualPort = host.port.toString(),
                hostName = host.serviceName,
                errorBanner = null
            )
        }
        client.connect(host.hostAddress, host.port)
    }

    fun connectManual() {
        val state = _uiState.value
        val ip = state.manualIp.trim()
        val port = state.manualPort.toIntOrNull() ?: GameRules.DEFAULT_PORT
        if (ip.isEmpty()) {
            _uiState.update { it.copy(errorBanner = UiText.Resource(R.string.error_empty_ip)) }
            return
        }
        client.connect(ip, port)
    }

    fun joinSlot(slot: PlayerSlot) {
        val playerName = "$deviceLabel (${slot.code})"
        _uiState.update { it.copy(selectedSlot = slot, errorBanner = null) }
        client.send(
            GameMessage.PlayerJoined(
                slot = slot,
                playerName = playerName
            )
        )
    }

    fun submitFlingShot(
        deltaX: Float,
        deltaY: Float,
        upwardVelocityPxPerSec: Float,
        padWidthPx: Float,
        padHeightPx: Float
    ): Boolean {
        val state = _uiState.value
        val slot = state.selectedSlot ?: return false
        if (!state.canThrow) return false

        val now = System.currentTimeMillis()
        if (now - lastThrowTimestampMs < 300L) return false

        val shotParams = computeNormalizedShot(
            deltaX = deltaX,
            deltaY = deltaY,
            upwardVelocityPxPerSec = upwardVelocityPxPerSec,
            padWidthPx = padWidthPx,
            padHeightPx = padHeightPx,
            sensorAvailable = state.sensorAvailable,
            accelerometerAimY = state.normalizedAimY
        ) ?: return false

        lastThrowTimestampMs = now
        val sent = client.send(
            GameMessage.Shot(
                player = slot,
                x = shotParams.x,
                y = shotParams.y,
                speed = shotParams.speed
            )
        )

        if (sent) {
            soundEngine.playThrowWhoosh()
            _uiState.update {
                it.copy(
                    lastShotTriggerId = now,
                    lastFeedback = UiText.Resource(R.string.phone_feedback_dart_thrown)
                )
            }
        }
        return sent
    }

    fun requestRestart(mode: GameMode? = null) {
        val by = _uiState.value.selectedSlot?.code ?: "CLIENT"
        client.send(GameMessage.Restart(requestedBy = by, gameMode = mode))
    }

    fun requestExitAndDisconnect() {
        val by = _uiState.value.selectedSlot?.code ?: "CLIENT"
        client.send(GameMessage.Exit(requestedBy = by, reason = "player_exit"))
        client.disconnect()
        _uiState.update {
            it.copy(
                selectedSlot = null,
                phase = MatchPhase.LOBBY,
                winner = null,
                lastFeedback = null,
                lastBust = false
            )
        }
    }

    private fun handleIncomingMessage(message: GameMessage) {
        when (message) {
            is GameMessage.Launched -> {
                _uiState.update {
                    it.copy(
                        hostName = message.hostName,
                        dartsPerPlayer = message.dartsPerPlayer,
                        gameMode = message.gameMode,
                        startingScore = message.startingScore,
                        remainingScore = message.startingScore,
                        roundStartScore = message.startingScore,
                        dartsPerRound = message.dartsPerRound
                    )
                }
            }

            is GameMessage.Started -> {
                _uiState.update {
                    it.copy(
                        phase = MatchPhase.PLAYING,
                        gameMode = message.gameMode,
                        startingScore = message.startingScore,
                        remainingScore = message.startingScore,
                        roundStartScore = message.startingScore,
                        roundNumber = 1,
                        dartInRound = 0,
                        dartsPerRound = message.dartsPerRound,
                        totalDartsThrown = 0,
                        bustCount = 0,
                        lastBust = false,
                        dartsPerPlayer = message.dartsPerPlayer,
                        p1Score = if (message.gameMode.isSoloCountdown) message.startingScore else 0,
                        p2Score = 0,
                        p1Shots = 0,
                        p2Shots = 0,
                        winner = null,
                        lastFeedback = if (message.gameMode.isSoloCountdown) {
                            UiText.Resource(R.string.solo_banner_started_fmt, message.startingScore)
                        } else {
                            UiText.Resource(R.string.phone_feedback_match_started)
                        },
                        errorBanner = null
                    )
                }
            }

            is GameMessage.PlayerJoined -> {
                _uiState.update { state ->
                    val rejectedMine = !message.accepted && state.selectedSlot == message.slot
                    val rejectError: UiText? = if (rejectedMine) {
                        when (message.reason) {
                            "slot_taken" -> UiText.Resource(R.string.error_slot_taken_fmt, message.slot.code)
                            "solo_p1_only" -> UiText.Resource(R.string.error_solo_p1_only)
                            null, "" -> UiText.Resource(R.string.error_slot_taken)
                            else -> UiText.Dynamic(message.reason)
                        }
                    } else {
                        null
                    }
                    state.copy(
                        selectedSlot = if (rejectedMine) null else state.selectedSlot,
                        p1Joined = message.p1Joined,
                        p2Joined = message.p2Joined,
                        p1Name = message.p1Name,
                        p2Name = message.p2Name,
                        errorBanner = rejectError
                    )
                }
            }

            is GameMessage.ScoreSync -> {
                _uiState.update { state ->
                    val feedback: UiText? = when {
                        message.gameMode.isSoloCountdown && message.lastCheckout ->
                            UiText.Resource(R.string.solo_checkout_title)
                        message.gameMode.isSoloCountdown && message.lastBust ->
                            UiText.Resource(R.string.solo_banner_bust_simple_fmt, message.remainingScore)
                        message.gameMode.isSoloCountdown && message.lastPoints != null ->
                            if (message.lastPoints > 0) {
                                UiText.Resource(R.string.solo_banner_hit_fmt, message.lastPoints)
                            } else {
                                UiText.Resource(R.string.solo_miss_zero)
                            }
                        message.lastPlayer == state.selectedSlot && message.lastPoints != null -> {
                            when {
                                message.lastPoints >= 10 -> UiText.Resource(R.string.phone_feedback_bullseye)
                                message.lastPoints > 0 -> UiText.Resource(R.string.phone_feedback_hit_fmt, message.lastPoints)
                                else -> UiText.Resource(R.string.solo_miss_zero)
                            }
                        }
                        else -> state.lastFeedback
                    }
                    state.copy(
                        gameMode = message.gameMode,
                        startingScore = message.startingScore,
                        remainingScore = message.remainingScore,
                        roundStartScore = message.roundStartScore,
                        roundNumber = message.roundNumber,
                        dartInRound = message.dartInRound,
                        dartsPerRound = message.dartsPerRound,
                        totalDartsThrown = message.totalDartsThrown,
                        bustCount = message.bustCount,
                        lastBust = message.lastBust,
                        p1Score = message.p1Score,
                        p2Score = message.p2Score,
                        p1Shots = message.p1Shots,
                        p2Shots = message.p2Shots,
                        dartsPerPlayer = message.dartsPerPlayer,
                        phase = message.phase,
                        p1Joined = message.p1Joined,
                        p2Joined = message.p2Joined,
                        p1Name = message.p1Name,
                        p2Name = message.p2Name,
                        lastFeedback = feedback
                    )
                }
            }

            is GameMessage.GameOver -> {
                _uiState.update {
                    it.copy(
                        phase = MatchPhase.GAME_OVER,
                        winner = message.winner,
                        gameMode = message.gameMode,
                        startingScore = message.startingScore,
                        remainingScore = if (message.gameMode.isSoloCountdown) 0 else it.remainingScore,
                        roundNumber = if (message.totalRounds > 0) message.totalRounds else it.roundNumber,
                        totalDartsThrown = if (message.totalDartsThrown > 0) message.totalDartsThrown else it.totalDartsThrown,
                        bustCount = message.bustCount,
                        p1Score = message.p1Score,
                        p2Score = message.p2Score,
                        p1Shots = message.p1Shots,
                        p2Shots = message.p2Shots
                    )
                }
            }

            is GameMessage.Restart -> {
                _uiState.update { state ->
                    val nextMode = message.gameMode ?: state.gameMode
                    state.copy(
                        gameMode = nextMode,
                        startingScore = nextMode.startingScore,
                        remainingScore = nextMode.startingScore,
                        roundStartScore = nextMode.startingScore,
                        roundNumber = 1,
                        dartInRound = 0,
                        totalDartsThrown = 0,
                        bustCount = 0,
                        lastBust = false,
                        p1Score = 0,
                        p2Score = 0,
                        p1Shots = 0,
                        p2Shots = 0,
                        winner = null,
                        lastFeedback = UiText.Resource(R.string.phone_feedback_restarted)
                    )
                }
            }

            is GameMessage.Exit -> {
                client.disconnect()
                _uiState.update {
                    it.copy(
                        selectedSlot = null,
                        phase = MatchPhase.LOBBY,
                        winner = null,
                        errorBanner = UiText.Resource(R.string.error_host_ended)
                    )
                }
            }

            is GameMessage.Shot -> Unit
        }
    }

    override fun onCleared() {
        stopDiscoveryAndSensors()
        client.disconnect()
        soundEngine.release()
        super.onCleared()
    }

    data class NormalizedShotParams(
        val x: Float,
        val y: Float,
        val speed: Float
    )

    companion object {
        private const val MIN_SWIPE_UP_PX = 64f
        private const val MIN_UPWARD_VELOCITY_PX = 180f

        fun computeNormalizedShot(
            deltaX: Float,
            deltaY: Float,
            upwardVelocityPxPerSec: Float,
            padWidthPx: Float,
            padHeightPx: Float,
            sensorAvailable: Boolean,
            accelerometerAimY: Float
        ): NormalizedShotParams? {
            if (-deltaY < MIN_SWIPE_UP_PX) return null
            if (upwardVelocityPxPerSec < MIN_UPWARD_VELOCITY_PX) return null

            val safeWidth = padWidthPx.coerceAtLeast(1f)
            val safeHeight = padHeightPx.coerceAtLeast(1f)

            val normX = (0.5f + (deltaX / (safeWidth * 0.85f))).coerceIn(0f, 1f)
            val normY = if (sensorAvailable) {
                accelerometerAimY.coerceIn(0f, 1f)
            } else {
                (0.85f + (deltaY / safeHeight) * 0.9f).coerceIn(0f, 1f)
            }
            val normSpeed = ((upwardVelocityPxPerSec - MIN_UPWARD_VELOCITY_PX) / 3000f)
                .coerceIn(0.15f, 1.0f)

            return NormalizedShotParams(x = normX, y = normY, speed = normSpeed)
        }
    }
}
