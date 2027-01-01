package com.cosninja.darts.ui.phone

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cosninja.darts.audio.DartSoundEngine
import com.cosninja.darts.model.DiscoveredHost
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
    val lastFeedback: String? = null,
    val errorBanner: String? = null,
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
        get() = connectionState is CosNinjaClient.ConnectionState.Connected &&
            phase == MatchPhase.PLAYING &&
            selectedSlot != null &&
            myShotsFired < dartsPerPlayer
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
            _uiState.update { it.copy(errorBanner = "請輸入主機 IP 位址") }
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

    /**
     * Converts an upward fling gesture + live accelerometer Y into a normalized `shot{x,y,speed}` message.
     *
     * @param deltaX Horizontal drag displacement in pixels (right = positive).
     * @param deltaY Vertical drag displacement in pixels (up = negative).
     * @param upwardVelocityPxPerSec Positive upward speed in pixels/sec.
     * @param padWidthPx Launch pad width in pixels.
     * @param padHeightPx Launch pad height in pixels.
     * @return true if a valid shot was sent.
     */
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
                    lastFeedback = "飛鏢已射出！"
                )
            }
        }
        return sent
    }

    fun requestRestart() {
        val by = _uiState.value.selectedSlot?.code ?: "CLIENT"
        client.send(GameMessage.Restart(requestedBy = by))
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
                lastFeedback = null
            )
        }
    }

    private fun handleIncomingMessage(message: GameMessage) {
        when (message) {
            is GameMessage.Launched -> {
                _uiState.update {
                    it.copy(
                        hostName = message.hostName,
                        dartsPerPlayer = message.dartsPerPlayer
                    )
                }
            }

            is GameMessage.Started -> {
                _uiState.update {
                    it.copy(
                        phase = MatchPhase.PLAYING,
                        dartsPerPlayer = message.dartsPerPlayer,
                        p1Score = 0,
                        p2Score = 0,
                        p1Shots = 0,
                        p2Shots = 0,
                        winner = null,
                        lastFeedback = "對戰開始！向上滑射出飛鏢",
                        errorBanner = null
                    )
                }
            }

            is GameMessage.PlayerJoined -> {
                _uiState.update { state ->
                    val rejectedMine = !message.accepted && state.selectedSlot == message.slot
                    state.copy(
                        selectedSlot = if (rejectedMine) null else state.selectedSlot,
                        p1Joined = message.p1Joined,
                        p2Joined = message.p2Joined,
                        p1Name = message.p1Name,
                        p2Name = message.p2Name,
                        errorBanner = if (rejectedMine) {
                            message.reason ?: "該席位已被佔用"
                        } else {
                            null
                        }
                    )
                }
            }

            is GameMessage.ScoreSync -> {
                _uiState.update { state ->
                    val feedback = if (message.lastPlayer == state.selectedSlot && message.lastPoints != null) {
                        when {
                            message.lastPoints >= 10 -> "正中紅心 +10 分！"
                            message.lastPoints > 0 -> "命中 +${message.lastPoints} 分"
                            else -> "脫靶 0 分"
                        }
                    } else {
                        state.lastFeedback
                    }
                    state.copy(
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
                        p1Score = message.p1Score,
                        p2Score = message.p2Score,
                        p1Shots = message.p1Shots,
                        p2Shots = message.p2Shots
                    )
                }
            }

            is GameMessage.Restart -> {
                _uiState.update {
                    it.copy(
                        p1Score = 0,
                        p2Score = 0,
                        p1Shots = 0,
                        p2Shots = 0,
                        winner = null,
                        lastFeedback = "重新開始新局"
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
                        errorBanner = "主機已結束對戰"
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

        /**
         * Pure coordinate normalization helper:
         * - x in [0, 1] determined by horizontal swipe displacement deltaX
         * - y in [0, 1] determined by accelerometer Y-axis (with vertical touch fallback if sensor absent)
         * - speed in [0.15, 1] determined by upward fling velocity
         */
        fun computeNormalizedShot(
            deltaX: Float,
            deltaY: Float,
            upwardVelocityPxPerSec: Float,
            padWidthPx: Float,
            padHeightPx: Float,
            sensorAvailable: Boolean,
            accelerometerAimY: Float
        ): NormalizedShotParams? {
            // Require upward motion (deltaY negative)
            if (-deltaY < MIN_SWIPE_UP_PX) return null
            if (upwardVelocityPxPerSec < MIN_UPWARD_VELOCITY_PX) return null

            val safeWidth = padWidthPx.coerceAtLeast(1f)
            val safeHeight = padHeightPx.coerceAtLeast(1f)

            val normX = (0.5f + (deltaX / (safeWidth * 0.85f))).coerceIn(0f, 1f)
            val normY = if (sensorAvailable) {
                accelerometerAimY.coerceIn(0f, 1f)
            } else {
                // Fallback when device lacks accelerometer: longer swipe aims higher
                (0.85f + (deltaY / safeHeight) * 0.9f).coerceIn(0f, 1f)
            }
            val normSpeed = ((upwardVelocityPxPerSec - MIN_UPWARD_VELOCITY_PX) / 3000f)
                .coerceIn(0.15f, 1.0f)

            return NormalizedShotParams(x = normX, y = normY, speed = normSpeed)
        }
    }
}
