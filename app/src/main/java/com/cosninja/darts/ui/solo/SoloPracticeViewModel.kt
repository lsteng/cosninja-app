package com.cosninja.darts.ui.solo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cosninja.darts.R
import com.cosninja.darts.audio.DartSoundEngine
import com.cosninja.darts.game.CountdownMatchEngine
import com.cosninja.darts.game.CountdownMatchState
import com.cosninja.darts.game.DartAiOpponent
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.DartHit
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.sensor.AimSensorTracker
import com.cosninja.darts.ui.phone.PhoneControllerViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class SoloPracticeUiState(
    val match: CountdownMatchState = CountdownMatchEngine.createInitial(
        gameMode = GameMode.SOLO_301,
        matchType = CountdownMatchType.SOLO,
        aiDifficulty = AiDifficulty.NORMAL
    ),
    val draftGameMode: GameMode = GameMode.SOLO_301,
    val draftMatchType: CountdownMatchType = CountdownMatchType.SOLO,
    val draftAiDifficulty: AiDifficulty = AiDifficulty.NORMAL,
    val isSetupVisible: Boolean = true,
    val roundHits: List<DartHit> = emptyList(),
    val activeFlight: DartHit? = null,
    val feedbackText: UiText? = UiText.Resource(R.string.solo_practice_initial_hint),
    val isBustBanner: Boolean = false,
    val isMuted: Boolean = false,
    val sensorAvailable: Boolean = true,
    val normalizedAimY: Float = 0.5f,
    val lastShotTriggerId: Long = 0L
) {
    val canHumanThrow: Boolean
        get() = !isSetupVisible && !match.isFinished && !match.isAiTurn
}

/**
 * Standalone single-device 301/501 arena supporting:
 * - Solo Challenge (1P)
 * - 1P vs Computer AI (Easy / Normal / Hard with geometric Gaussian spread)
 * - 2P Local Versus (P1 / P2 pass-and-play)
 */
class SoloPracticeViewModel(application: Application) : AndroidViewModel(application) {

    private val aimSensor = AimSensorTracker(application)
    private val soundEngine = DartSoundEngine()
    private val hitIdGen = AtomicLong(1L)
    private val matchGeneration = AtomicLong(1L)
    private var aiTurnJob: Job? = null
    private var lastHumanThrowTimestampMs = 0L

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

    fun selectDraftGameMode(mode: GameMode) {
        val resolved = if (mode.isSoloCountdown) mode else GameMode.SOLO_301
        _uiState.update { it.copy(draftGameMode = resolved) }
    }

    fun selectDraftMatchType(matchType: CountdownMatchType) {
        _uiState.update { it.copy(draftMatchType = matchType) }
    }

    fun selectDraftAiDifficulty(difficulty: AiDifficulty) {
        _uiState.update { it.copy(draftAiDifficulty = difficulty) }
    }

    fun openSetup() {
        cancelAiTurn()
        val current = _uiState.value.match
        _uiState.update {
            it.copy(
                draftGameMode = current.gameMode,
                draftMatchType = current.matchType,
                draftAiDifficulty = current.aiDifficulty,
                isSetupVisible = true,
                activeFlight = null
            )
        }
    }

    fun startConfiguredMatch() {
        val state = _uiState.value
        startNewMatch(
            gameMode = state.draftGameMode,
            matchType = state.draftMatchType,
            aiDifficulty = state.draftAiDifficulty
        )
    }

    fun restart() {
        val current = _uiState.value.match
        startNewMatch(
            gameMode = current.gameMode,
            matchType = current.matchType,
            aiDifficulty = current.aiDifficulty
        )
    }

    fun cancelAiTurn() {
        matchGeneration.incrementAndGet()
        aiTurnJob?.cancel()
        aiTurnJob = null
    }

    private fun startNewMatch(
        gameMode: GameMode,
        matchType: CountdownMatchType,
        aiDifficulty: AiDifficulty
    ) {
        cancelAiTurn()
        val resolved = if (gameMode.isSoloCountdown) gameMode else GameMode.SOLO_301
        lastHumanThrowTimestampMs = 0L

        val initialMatch = CountdownMatchEngine.createInitial(
            gameMode = resolved,
            matchType = matchType,
            aiDifficulty = aiDifficulty
        )

        _uiState.update {
            it.copy(
                match = initialMatch,
                draftGameMode = resolved,
                draftMatchType = matchType,
                draftAiDifficulty = aiDifficulty,
                isSetupVisible = false,
                roundHits = emptyList(),
                activeFlight = null,
                feedbackText = UiText.Resource(R.string.solo_practice_started_fmt, resolved.startingScore),
                isBustBanner = false
            )
        }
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
        if (!state.canHumanThrow) return false

        val normalized = PhoneControllerViewModel.computeNormalizedShot(
            deltaX = deltaX,
            deltaY = deltaY,
            upwardVelocityPxPerSec = upwardVelocityPxPerSec,
            padWidthPx = padWidthPx,
            padHeightPx = padHeightPx,
            sensorAvailable = state.sensorAvailable,
            accelerometerAimY = state.normalizedAimY
        ) ?: return false

        return fireHumanShot(normalized.x, normalized.y, normalized.speed)
    }

    fun submitDirectTargetTap(normX: Float, normY: Float): Boolean {
        return fireHumanShot(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), 0.72f)
    }

    private fun fireHumanShot(x: Float, y: Float, speed: Float): Boolean {
        val state = _uiState.value
        if (!state.canHumanThrow) return false

        val now = System.currentTimeMillis()
        if (now - lastHumanThrowTimestampMs < 240L) return false
        lastHumanThrowTimestampMs = now

        return applyDartShot(
            player = state.match.activeTurn,
            x = x,
            y = y,
            speed = speed,
            fromAi = false
        )
    }

    private fun applyDartShot(
        player: PlayerSlot,
        x: Float,
        y: Float,
        speed: Float,
        fromAi: Boolean
    ): Boolean {
        val state = _uiState.value
        if (state.isSetupVisible || state.match.isFinished) return false
        if (player != state.match.activeTurn) return false
        if (fromAi && !state.match.isAiTurn) return false
        if (!fromAi && state.match.isAiTurn) return false

        val now = System.currentTimeMillis()
        val beforePlayerState = state.match.stateFor(player)
        val result = CountdownMatchEngine.applyShot(state.match, player, x, y)
        if (!result.accepted) return false

        val afterPlayerState = result.state.stateFor(player)
        val hit = DartHit(
            id = hitIdGen.getAndIncrement(),
            player = player,
            x = x,
            y = y,
            speed = speed,
            points = result.points,
            shotIndex = afterPlayerState.totalDartsThrown,
            timestampMs = now
        )

        // Clear landed board markers at the start of each player's fresh 3-dart turn
        val keepHits = if (beforePlayerState.dartInRound == 0) listOf(hit) else state.roundHits + hit

        val actorLabel = actorLabelFor(player, state.match.matchType)
        val feedback: UiText = when (result.outcome) {
            SoloShotOutcome.CHECKOUT -> if (state.match.hasSecondPlayer) {
                UiText.Resource(R.string.countdown_banner_checkout_fmt, actorLabel, afterPlayerState.totalDartsThrown)
            } else {
                UiText.Resource(R.string.solo_banner_checkout_fmt, afterPlayerState.totalDartsThrown)
            }

            SoloShotOutcome.BUST -> if (state.match.hasSecondPlayer) {
                UiText.Resource(R.string.countdown_banner_bust_fmt, actorLabel, result.points, afterPlayerState.remainingScore)
            } else {
                UiText.Resource(R.string.solo_banner_bust_fmt, result.points, afterPlayerState.remainingScore)
            }

            SoloShotOutcome.ROUND_COMPLETE -> if (state.match.hasSecondPlayer) {
                UiText.Resource(R.string.countdown_banner_round_complete_fmt, actorLabel, result.points)
            } else {
                UiText.Resource(R.string.solo_banner_round_complete_fmt, result.points, afterPlayerState.roundNumber)
            }

            SoloShotOutcome.SCORED, null -> if (state.match.hasSecondPlayer) {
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
                match = result.state,
                roundHits = keepHits,
                activeFlight = hit,
                feedbackText = feedback,
                isBustBanner = result.outcome == SoloShotOutcome.BUST,
                lastShotTriggerId = now
            )
        }

        if (result.state.isFinished) {
            cancelAiTurn()
            soundEngine.playGameOver(isDraw = result.state.winner == MatchWinner.DRAW)
        } else if (result.state.isAiTurn && !fromAi) {
            scheduleAiTurn(matchGeneration.get())
        }
        return true
    }

    private fun scheduleAiTurn(generation: Long) {
        aiTurnJob?.cancel()
        aiTurnJob = viewModelScope.launch {
            delay(AI_TURN_START_DELAY_MS)
            while (isActive && matchGeneration.get() == generation) {
                val current = _uiState.value
                if (current.isSetupVisible || !current.match.isAiTurn) break

                val aiRemaining = current.match.p2State.remainingScore
                val generated = DartAiOpponent.generateShot(
                    remainingScore = aiRemaining,
                    difficulty = current.match.aiDifficulty
                )
                val applied = applyDartShot(
                    player = PlayerSlot.P2,
                    x = generated.x,
                    y = generated.y,
                    speed = generated.speed,
                    fromAi = true
                )
                if (!applied) break

                val after = _uiState.value
                if (after.isSetupVisible || !after.match.isAiTurn || after.match.isFinished) break
                delay(AI_INTER_DART_DELAY_MS)
            }
        }
    }

    private fun actorLabelFor(slot: PlayerSlot, matchType: CountdownMatchType): UiText = when {
        slot == PlayerSlot.P1 -> UiText.Resource(R.string.player_p1_label)
        matchType == CountdownMatchType.VS_AI -> UiText.Resource(R.string.player_ai_label)
        else -> UiText.Resource(R.string.player_p2_label)
    }

    fun onFlightImpact(hit: DartHit) {
        soundEngine.playHit(hit.points)
    }

    override fun onCleared() {
        cancelAiTurn()
        stopSensors()
        soundEngine.release()
        super.onCleared()
    }

    companion object {
        private const val AI_TURN_START_DELAY_MS = 650L
        private const val AI_INTER_DART_DELAY_MS = 850L
    }
}
