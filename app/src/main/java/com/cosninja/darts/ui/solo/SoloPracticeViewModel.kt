package com.cosninja.darts.ui.solo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cosninja.darts.R
import com.cosninja.darts.audio.DartSoundEngine
import com.cosninja.darts.game.SoloCountdownEngine
import com.cosninja.darts.game.SoloCountdownState
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.DartHit
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.sensor.AimSensorTracker
import com.cosninja.darts.ui.phone.PhoneControllerViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class SoloPracticeUiState(
    val countdown: SoloCountdownState = SoloCountdownEngine.createInitial(GameMode.SOLO_301),
    val roundHits: List<DartHit> = emptyList(),
    val activeFlight: DartHit? = null,
    val feedbackText: UiText? = UiText.Resource(R.string.solo_practice_initial_hint),
    val isBustBanner: Boolean = false,
    val isMuted: Boolean = false,
    val sensorAvailable: Boolean = true,
    val normalizedAimY: Float = 0.5f,
    val lastShotTriggerId: Long = 0L
)

/**
 * Standalone single-device 301/501 solo practice controller & local scoring loop.
 */
class SoloPracticeViewModel(application: Application) : AndroidViewModel(application) {

    private val aimSensor = AimSensorTracker(application)
    private val soundEngine = DartSoundEngine()
    private val hitIdGen = AtomicLong(1L)
    private var lastThrowTimestampMs = 0L

    private val _uiState = MutableStateFlow(
        SoloPracticeUiState(sensorAvailable = aimSensor.isAvailable)
    )
    val uiState: StateFlow<SoloPracticeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            aimSensor.normalizedAimY.collect { normY ->
                _uiState.update { it.copy(normalizedAimY = normY) }
            }
        }
    }

    fun startSensors() {
        aimSensor.start()
    }

    fun stopSensors() {
        aimSensor.stop()
    }

    fun selectGameMode(mode: GameMode) {
        val resolved = if (mode.isSoloCountdown) mode else GameMode.SOLO_301
        lastThrowTimestampMs = 0L
        _uiState.update {
            it.copy(
                countdown = SoloCountdownEngine.createInitial(resolved),
                roundHits = emptyList(),
                activeFlight = null,
                feedbackText = UiText.Resource(R.string.solo_practice_started_fmt, resolved.startingScore),
                isBustBanner = false
            )
        }
    }

    fun restart() {
        selectGameMode(_uiState.value.countdown.gameMode)
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        soundEngine.isMuted = next
        _uiState.update { it.copy(isMuted = next) }
    }

    fun submitFlingShot(
        deltaX: Float,
        deltaY: Float,
        upwardVelocityPxPerSec: Float,
        padWidthPx: Float,
        padHeightPx: Float
    ): Boolean {
        val state = _uiState.value
        if (state.countdown.isFinished) return false

        val normalized = PhoneControllerViewModel.computeNormalizedShot(
            deltaX = deltaX,
            deltaY = deltaY,
            upwardVelocityPxPerSec = upwardVelocityPxPerSec,
            padWidthPx = padWidthPx,
            padHeightPx = padHeightPx,
            sensorAvailable = state.sensorAvailable,
            accelerometerAimY = state.normalizedAimY
        ) ?: return false

        return fireShot(normalized.x, normalized.y, normalized.speed)
    }

    fun submitDirectTargetTap(normX: Float, normY: Float): Boolean {
        return fireShot(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), 0.72f)
    }

    private fun fireShot(x: Float, y: Float, speed: Float): Boolean {
        val state = _uiState.value
        if (state.countdown.isFinished) return false

        val now = System.currentTimeMillis()
        if (now - lastThrowTimestampMs < 240L) return false
        lastThrowTimestampMs = now

        val result = SoloCountdownEngine.applyShot(state.countdown, x, y)
        val hit = DartHit(
            id = hitIdGen.getAndIncrement(),
            player = PlayerSlot.P1,
            x = x,
            y = y,
            speed = speed,
            points = result.points,
            shotIndex = result.state.totalDartsThrown,
            timestampMs = now
        )

        // Keep only darts from the current round; clear board when starting a fresh round
        val keepHits = if (state.countdown.dartInRound == 0) listOf(hit) else state.roundHits + hit

        val feedback: UiText = when (result.outcome) {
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
                countdown = result.state,
                roundHits = keepHits,
                activeFlight = hit,
                feedbackText = feedback,
                isBustBanner = result.outcome == SoloShotOutcome.BUST,
                lastShotTriggerId = now
            )
        }

        if (result.outcome == SoloShotOutcome.CHECKOUT) {
            soundEngine.playGameOver(isDraw = false)
        }
        return true
    }

    fun onFlightImpact(hit: DartHit) {
        soundEngine.playHit(hit.points)
    }

    override fun onCleared() {
        stopSensors()
        soundEngine.release()
        super.onCleared()
    }
}
