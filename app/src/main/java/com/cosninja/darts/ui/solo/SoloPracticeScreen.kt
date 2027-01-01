package com.cosninja.darts.ui.solo

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import android.view.KeyEvent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cosninja.darts.R
import com.cosninja.darts.game.CountdownMatchState
import com.cosninja.darts.game.SoloCountdownState
import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.ui.components.AdaptiveText
import com.cosninja.darts.ui.components.AutoButton
import com.cosninja.darts.ui.components.AutoOutlinedButton
import com.cosninja.darts.ui.components.DartCountPips
import com.cosninja.darts.ui.components.DartTargetCanvas
import com.cosninja.darts.ui.components.ShurikenIcon
import com.cosninja.darts.ui.components.drawNinjaShuriken
import com.cosninja.darts.ui.theme.CrimsonBright
import com.cosninja.darts.ui.theme.CrimsonPrimary
import com.cosninja.darts.ui.theme.DojoBorder
import com.cosninja.darts.ui.theme.DojoSurface
import com.cosninja.darts.ui.theme.DojoSurfaceHigh
import com.cosninja.darts.ui.theme.GoldAccent
import com.cosninja.darts.ui.theme.GoldSoft
import com.cosninja.darts.ui.theme.JadeReady
import com.cosninja.darts.ui.theme.ObsidianBg
import com.cosninja.darts.ui.theme.ObsidianDeep
import com.cosninja.darts.ui.theme.P1Accent
import com.cosninja.darts.ui.theme.P2Accent
import com.cosninja.darts.ui.theme.TextPrimary
import com.cosninja.darts.ui.theme.TextSecondary

@Composable
fun SoloPracticeScreen(
    onSwitchMode: () -> Unit,
    isDesktopDevice: Boolean = false,
    viewModel: SoloPracticeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    DisposableEffect(Unit) {
        viewModel.startSensors()
        onDispose {
            viewModel.cancelAiTurn()
            viewModel.stopSensors()
        }
    }

    BackHandler {
        viewModel.cancelAiTurn()
        onSwitchMode()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF141B29), ObsidianBg, ObsidianDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .onPreviewKeyEvent { keyEvent ->
                if (!state.isSetupVisible && state.canHumanThrow && keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> {
                            viewModel.submitDirectTargetTap(0.5f, state.normalizedAimY)
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val isLandscapeWide = maxWidth >= 660.dp && maxWidth > maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscapeWide) 1040.dp else 620.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Bar
                SoloArenaTopBar(
                    state = state,
                    onOpenSetup = viewModel::openSetup,
                    onToggleMute = viewModel::toggleMute,
                    onRestart = viewModel::restart,
                    onSwitchMode = {
                        viewModel.cancelAiTurn()
                        onSwitchMode()
                    }
                )

                // Active Mode Summary & Turn Status Strip
                ActiveMatchSummaryRow(
                    match = state.match,
                    onOpenSetup = viewModel::openSetup
                )

                if (isLandscapeWide) {
                    // Landscape / Tablet Split Layout: Target left, HUD & Launch Pad right
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TargetInteractivePane(
                            state = state,
                            onFlightImpact = viewModel::onFlightImpact,
                            onDirectTap = { nx, ny ->
                                if (viewModel.submitDirectTargetTap(nx, ny)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CountdownArenaHud(
                                match = state.match,
                                isBust = state.isBustBanner
                            )
                            FeedbackBanner(state = state)
                            FlingLaunchPadBox(
                                state = state,
                                isDesktopDevice = isDesktopDevice,
                                onFling = { dx, dy, vel, w, h ->
                                    val fired = viewModel.submitFlingShot(dx, dy, vel, w, h)
                                    if (fired) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    fired
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                } else {
                    // Portrait Layout
                    CountdownArenaHud(
                        match = state.match,
                        isBust = state.isBustBanner
                    )

                    FeedbackBanner(state = state)

                    TargetInteractivePane(
                        state = state,
                        onFlightImpact = viewModel::onFlightImpact,
                        onDirectTap = { nx, ny ->
                            if (viewModel.submitDirectTargetTap(nx, ny)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxWidth()
                    )

                    FlingLaunchPadBox(
                        state = state,
                        isDesktopDevice = isDesktopDevice,
                        onFling = { dx, dy, vel, w, h ->
                            val fired = viewModel.submitFlingShot(dx, dy, vel, w, h)
                            if (fired) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            fired
                        },
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        // Pre-Match Setup Overlay (301/501, Solo / 1P vs AI / 2P Versus, AI Difficulty)
        AnimatedVisibility(
            visible = state.isSetupVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CountdownSetupOverlay(
                selectedGameMode = state.draftGameMode,
                selectedMatchType = state.draftMatchType,
                selectedAiDifficulty = state.draftAiDifficulty,
                onSelectGameMode = viewModel::selectDraftGameMode,
                onSelectMatchType = viewModel::selectDraftMatchType,
                onSelectAiDifficulty = viewModel::selectDraftAiDifficulty,
                onStartMatch = viewModel::startConfiguredMatch,
                onSwitchMode = {
                    viewModel.cancelAiTurn()
                    onSwitchMode()
                }
            )
        }

        // Checkout Settlement Overlay
        AnimatedVisibility(
            visible = !state.isSetupVisible && state.match.isFinished,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            CountdownSettlementOverlay(
                match = state.match,
                onRestart = viewModel::restart,
                onOpenSetup = viewModel::openSetup,
                onSwitchMode = {
                    viewModel.cancelAiTurn()
                    onSwitchMode()
                }
            )
        }
    }
}

@Composable
private fun SoloArenaTopBar(
    state: SoloPracticeUiState,
    onOpenSetup: () -> Unit,
    onToggleMute: () -> Unit,
    onRestart: () -> Unit,
    onSwitchMode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AdaptiveText(
            text = stringResource(R.string.solo_phone_practice_title),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenSetup,
                modifier = Modifier.testTag("solo_open_setup_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = stringResource(R.string.countdown_action_setup),
                    tint = GoldAccent
                )
            }
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("solo_mute_button")
            ) {
                Icon(
                    imageVector = if (state.isMuted) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = stringResource(R.string.tv_action_mute),
                    tint = TextPrimary
                )
            }
            IconButton(
                onClick = onRestart,
                modifier = Modifier.testTag("solo_restart_icon_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.tv_action_restart),
                    tint = GoldSoft
                )
            }
            IconButton(
                onClick = onSwitchMode,
                modifier = Modifier.testTag("solo_switch_mode_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = stringResource(R.string.action_switch_mode),
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ActiveMatchSummaryRow(
    match: CountdownMatchState,
    onOpenSetup: () -> Unit
) {
    val summaryText = countdownSummaryLabel(
        startingScore = match.startingScore,
        matchType = match.matchType,
        aiDifficulty = match.aiDifficulty
    )

    val turnLabel = when {
        match.isAiTurn -> stringResource(R.string.turn_ai_turn)
        match.matchType == CountdownMatchType.VS_AI -> stringResource(R.string.turn_your_turn)
        match.matchType == CountdownMatchType.VS_HUMAN -> if (match.activeTurn == PlayerSlot.P1) {
            stringResource(R.string.turn_p1_turn)
        } else {
            stringResource(R.string.turn_p2_turn)
        }
        else -> stringResource(R.string.solo_round_number_fmt, match.p1State.roundNumber)
    }

    val turnColor = when {
        match.isAiTurn -> CrimsonBright
        match.activeTurn == PlayerSlot.P2 -> P2Accent
        else -> JadeReady
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onOpenSetup,
            shape = RoundedCornerShape(999.dp),
            color = DojoSurfaceHigh,
            border = BorderStroke(1.dp, DojoBorder),
            modifier = Modifier
                .weight(1.2f)
                .testTag("solo_active_mode_chip")
        ) {
            AdaptiveText(
                text = summaryText,
                style = MaterialTheme.typography.labelLarge,
                color = GoldSoft,
                minFontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = turnColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, turnColor),
            modifier = Modifier
                .weight(0.9f)
                .testTag("solo_turn_status_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (match.isAiTurn) {
                    Icon(
                        imageVector = Icons.Default.SmartToy,
                        contentDescription = null,
                        tint = turnColor,
                        modifier = Modifier
                            .padding(end = 5.dp)
                            .size(15.dp)
                    )
                }
                AdaptiveText(
                    text = turnLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = turnColor,
                    minFontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CountdownArenaHud(
    match: CountdownMatchState,
    isBust: Boolean
) {
    if (!match.hasSecondPlayer) {
        SoloSingleHudCard(
            countdown = match.p1State,
            isBust = isBust
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DualCountdownPlayerCard(
                slot = PlayerSlot.P1,
                label = stringResource(R.string.player_p1_label),
                state = match.p1State,
                isActiveTurn = !match.isFinished && match.activeTurn == PlayerSlot.P1,
                isBust = isBust && match.lastShotPlayer == PlayerSlot.P1,
                modifier = Modifier
                    .weight(1f)
                    .testTag("solo_p1_hud_card")
            )
            val p2Title = if (match.matchType == CountdownMatchType.VS_AI) {
                stringResource(R.string.player_ai_label_fmt, aiDifficultyLabel(match.aiDifficulty))
            } else {
                stringResource(R.string.player_p2_label)
            }
            DualCountdownPlayerCard(
                slot = PlayerSlot.P2,
                label = p2Title,
                state = match.p2State,
                isActiveTurn = !match.isFinished && match.activeTurn == PlayerSlot.P2,
                isBust = isBust && match.lastShotPlayer == PlayerSlot.P2,
                modifier = Modifier
                    .weight(1f)
                    .testTag("solo_p2_hud_card")
            )
        }
    }
}

@Composable
private fun SoloSingleHudCard(
    countdown: SoloCountdownState,
    isBust: Boolean
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DojoSurface,
        border = BorderStroke(
            1.5.dp,
            if (isBust) CrimsonBright else GoldAccent.copy(alpha = 0.6f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AdaptiveText(
                    text = stringResource(R.string.solo_remaining_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                AdaptiveText(
                    text = countdown.remainingScore.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = GoldAccent,
                    minFontSize = 22.sp
                )
            }

            Column(
                modifier = Modifier.weight(1.2f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AdaptiveText(
                    text = stringResource(
                        R.string.solo_round_and_start_fmt,
                        countdown.roundNumber,
                        countdown.roundStartScore
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                DartCountPips(
                    player = PlayerSlot.P1,
                    shotsFired = countdown.dartInRound,
                    totalDarts = countdown.dartsPerRound,
                    pipSize = 16.dp
                )
                AdaptiveText(
                    text = stringResource(
                        R.string.solo_darts_and_busts_fmt,
                        countdown.totalDartsThrown,
                        countdown.bustCount
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (countdown.bustCount > 0) CrimsonBright else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun DualCountdownPlayerCard(
    slot: PlayerSlot,
    label: String,
    state: SoloCountdownState,
    isActiveTurn: Boolean,
    isBust: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (slot == PlayerSlot.P1) P1Accent else P2Accent
    val borderColor = when {
        isBust -> CrimsonBright
        isActiveTurn -> GoldAccent
        else -> DojoBorder
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActiveTurn) DojoSurfaceHigh else DojoSurface,
        border = BorderStroke(if (isActiveTurn || isBust) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShurikenIcon(player = slot, size = 18.dp)
                AdaptiveText(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isActiveTurn) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActiveTurn) GoldSoft else accent,
                    minFontSize = 10.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AdaptiveText(
                    text = state.remainingScore.toString(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (isActiveTurn) GoldAccent else TextPrimary,
                    minFontSize = 20.sp
                )
                DartCountPips(
                    player = slot,
                    shotsFired = if (isActiveTurn) state.dartInRound else 0,
                    totalDarts = state.dartsPerRound,
                    pipSize = 13.dp
                )
            }

            AdaptiveText(
                text = stringResource(
                    R.string.solo_round_and_start_fmt,
                    state.roundNumber,
                    state.roundStartScore
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (isBust) CrimsonBright else TextSecondary,
                minFontSize = 9.sp
            )
        }
    }
}

@Composable
private fun FeedbackBanner(state: SoloPracticeUiState) {
    val message = if (state.match.isAiTurn) {
        stringResource(R.string.turn_ai_throwing_hint)
    } else {
        state.feedbackText?.asString()
    } ?: return

    val isAlert = state.isBustBanner || state.match.isAiTurn
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isAlert) {
            CrimsonPrimary.copy(alpha = 0.24f)
        } else {
            DojoSurfaceHigh
        },
        border = BorderStroke(
            1.dp,
            if (isAlert) CrimsonBright else DojoBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        AdaptiveText(
            text = message,
            style = MaterialTheme.typography.labelLarge,
            color = if (isAlert) Color(0xFFFFB4AB) else GoldSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun TargetInteractivePane(
    state: SoloPracticeUiState,
    onFlightImpact: (com.cosninja.darts.model.DartHit) -> Unit,
    onDirectTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var targetSize by remember { mutableStateOf(IntSize(1, 1)) }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        DartTargetCanvas(
            landedHits = state.roundHits,
            activeFlight = state.activeFlight,
            onFlightImpact = onFlightImpact,
            modifier = Modifier
                .onSizeChanged { targetSize = it }
                .pointerInput(state.canHumanThrow) {
                    if (!state.canHumanThrow) return@pointerInput
                    detectTapGestures { offset ->
                        val side = targetSize.width.coerceAtMost(targetSize.height).coerceAtLeast(1)
                        val originX = (targetSize.width - side) / 2f
                        val originY = (targetSize.height - side) / 2f
                        val nx = ((offset.x - originX) / side).coerceIn(0f, 1f)
                        val ny = ((offset.y - originY) / side).coerceIn(0f, 1f)
                        onDirectTap(nx, ny)
                    }
                }
                .testTag("solo_target_canvas")
        )
    }
}

@Composable
private fun FlingLaunchPadBox(
    state: SoloPracticeUiState,
    isDesktopDevice: Boolean,
    onFling: (deltaX: Float, deltaY: Float, upwardVel: Float, width: Float, height: Float) -> Boolean,
    modifier: Modifier = Modifier
) {
    var padSize by remember { mutableStateOf(IntSize(1, 1)) }
    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    val activeSlot = state.match.activeTurn
    val activeAccent = if (activeSlot == PlayerSlot.P1) P1Accent else P2Accent
    val canThrow = state.canHumanThrow

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF172033), DojoSurface, Color(0xFF0E131D))
                )
            )
            .border(
                width = 1.5.dp,
                color = when {
                    state.match.isAiTurn -> CrimsonBright.copy(alpha = 0.65f)
                    canThrow -> activeAccent.copy(alpha = 0.65f)
                    else -> DojoBorder
                },
                shape = RoundedCornerShape(22.dp)
            )
            .onSizeChanged { padSize = it }
            .pointerInput(canThrow, activeSlot) {
                if (!canThrow) return@pointerInput
                val tracker = VelocityTracker()
                var totalDx = 0f
                var totalDy = 0f
                detectDragGestures(
                    onDragStart = {
                        tracker.resetTracking()
                        totalDx = 0f
                        totalDy = 0f
                        dragDx = 0f
                        dragDy = 0f
                    },
                    onDragCancel = {
                        dragDx = 0f
                        dragDy = 0f
                    },
                    onDragEnd = {
                        val vel = tracker.calculateVelocity()
                        onFling(
                            totalDx,
                            totalDy,
                            -vel.y,
                            padSize.width.toFloat(),
                            padSize.height.toFloat()
                        )
                        dragDx = 0f
                        dragDy = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        totalDx += amount.x
                        totalDy += amount.y
                        dragDx = totalDx
                        dragDy = totalDy
                    }
                )
            }
            .testTag("solo_fling_pad"),
        contentAlignment = Alignment.Center
    ) {
        if (state.match.isAiTurn) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = CrimsonBright,
                    modifier = Modifier.size(34.dp)
                )
                AdaptiveText(
                    text = stringResource(R.string.turn_ai_turn),
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldSoft,
                    textAlign = TextAlign.Center
                )
                AdaptiveText(
                    text = stringResource(R.string.turn_ai_throwing_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val aimX = (0.5f + (dragDx / (w.coerceAtLeast(1f) * 0.85f))).coerceIn(0.08f, 0.92f)
                val aimY = state.normalizedAimY.coerceIn(0.08f, 0.92f)
                val retCenter = Offset(w * aimX, h * (0.22f + aimY * 0.36f))
                drawCircle(
                    color = activeAccent.copy(alpha = 0.3f),
                    radius = 26f,
                    center = retCenter,
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                )
                drawCircle(color = GoldAccent, radius = 5f, center = retCenter)

                val shCenter = Offset(
                    x = (w * 0.5f + dragDx * 0.4f).coerceIn(w * 0.15f, w * 0.85f),
                    y = (h * 0.68f + dragDy * 0.3f).coerceIn(h * 0.25f, h * 0.86f)
                )
                drawNinjaShuriken(
                    center = shCenter,
                    radius = (w.coerceAtMost(h) * 0.16f).coerceIn(28f, 52f),
                    player = activeSlot,
                    rotationDegrees = 14f + dragDx * 0.3f
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = null,
                    tint = CrimsonBright,
                    modifier = Modifier.size(16.dp)
                )
                AdaptiveText(
                    text = stringResource(R.string.phone_fling_instruction),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }

            AdaptiveText(
                text = if (isDesktopDevice) {
                    stringResource(R.string.solo_desktop_controls_hint)
                } else {
                    stringResource(
                        R.string.solo_tap_or_fling_hint_fmt,
                        "%.2f".format(state.normalizedAimY)
                    )
                },
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun CountdownSetupOverlay(
    selectedGameMode: GameMode,
    selectedMatchType: CountdownMatchType,
    selectedAiDifficulty: AiDifficulty,
    onSelectGameMode: (GameMode) -> Unit,
    onSelectMatchType: (CountdownMatchType) -> Unit,
    onSelectAiDifficulty: (AiDifficulty) -> Unit,
    onStartMatch: () -> Unit,
    onSwitchMode: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DojoSurface,
            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.94f)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AdaptiveText(
                    text = stringResource(R.string.countdown_setup_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                // Current selection summary pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DojoSurfaceHigh,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    AdaptiveText(
                        text = countdownSummaryLabel(
                            startingScore = selectedGameMode.startingScore,
                            matchType = selectedMatchType,
                            aiDifficulty = selectedAiDifficulty
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = GoldSoft,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                // 1. Participants selection: Solo / 1P vs AI / 2P Versus
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdaptiveText(
                        text = stringResource(R.string.countdown_participants_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectableOptionButton(
                            text = stringResource(R.string.countdown_match_solo),
                            selected = selectedMatchType == CountdownMatchType.SOLO,
                            onClick = { onSelectMatchType(CountdownMatchType.SOLO) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_match_solo_button")
                        )
                        SelectableOptionButton(
                            text = stringResource(R.string.countdown_match_vs_ai),
                            selected = selectedMatchType == CountdownMatchType.VS_AI,
                            onClick = { onSelectMatchType(CountdownMatchType.VS_AI) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_match_vs_ai_button")
                        )
                        SelectableOptionButton(
                            text = stringResource(R.string.countdown_match_vs_human),
                            selected = selectedMatchType == CountdownMatchType.VS_HUMAN,
                            onClick = { onSelectMatchType(CountdownMatchType.VS_HUMAN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setup_match_vs_human_button")
                        )
                    }
                }

                // 2. Starting Score: 301 / 501
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdaptiveText(
                        text = stringResource(R.string.countdown_score_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SelectableOptionButton(
                            text = stringResource(R.string.countdown_score_301),
                            selected = selectedGameMode == GameMode.SOLO_301,
                            onClick = { onSelectGameMode(GameMode.SOLO_301) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_select_301_button")
                        )
                        SelectableOptionButton(
                            text = stringResource(R.string.countdown_score_501),
                            selected = selectedGameMode == GameMode.SOLO_501,
                            onClick = { onSelectGameMode(GameMode.SOLO_501) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("solo_select_501_button")
                        )
                    }
                }

                // 3. AI Difficulty (shown when 1P vs AI is selected)
                if (selectedMatchType == CountdownMatchType.VS_AI) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdaptiveText(
                            text = stringResource(R.string.countdown_ai_difficulty_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectableOptionButton(
                                text = stringResource(R.string.ai_difficulty_easy),
                                selected = selectedAiDifficulty == AiDifficulty.EASY,
                                onClick = { onSelectAiDifficulty(AiDifficulty.EASY) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setup_ai_easy_button")
                            )
                            SelectableOptionButton(
                                text = stringResource(R.string.ai_difficulty_normal),
                                selected = selectedAiDifficulty == AiDifficulty.NORMAL,
                                onClick = { onSelectAiDifficulty(AiDifficulty.NORMAL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setup_ai_normal_button")
                            )
                            SelectableOptionButton(
                                text = stringResource(R.string.ai_difficulty_hard),
                                selected = selectedAiDifficulty == AiDifficulty.HARD,
                                onClick = { onSelectAiDifficulty(AiDifficulty.HARD) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setup_ai_hard_button")
                            )
                        }
                    }
                }

                AdaptiveText(
                    text = stringResource(R.string.solo_rules_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AutoButton(
                        text = stringResource(R.string.countdown_action_start),
                        onClick = onStartMatch,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("setup_start_match_button")
                    )
                    AutoOutlinedButton(
                        text = stringResource(R.string.action_switch_mode),
                        onClick = onSwitchMode,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("setup_switch_mode_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableOptionButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        AutoButton(
            text = text,
            onClick = onClick,
            height = 48.dp,
            modifier = modifier
        )
    } else {
        AutoOutlinedButton(
            text = text,
            onClick = onClick,
            height = 48.dp,
            modifier = modifier
        )
    }
}

@Composable
private fun CountdownSettlementOverlay(
    match: CountdownMatchState,
    onRestart: () -> Unit,
    onOpenSetup: () -> Unit,
    onSwitchMode: () -> Unit
) {
    val winner = match.winner
    val titleText = when {
        !match.hasSecondPlayer -> stringResource(R.string.solo_checkout_title)
        winner == MatchWinner.P1 -> stringResource(R.string.countdown_result_p1_wins)
        winner == MatchWinner.P2 && match.matchType == CountdownMatchType.VS_AI ->
            stringResource(R.string.countdown_result_ai_wins)
        winner == MatchWinner.P2 -> stringResource(R.string.countdown_result_p2_wins)
        else -> stringResource(R.string.solo_checkout_title)
    }
    val accentColor = if (winner == MatchWinner.P2 && match.matchType == CountdownMatchType.VS_AI) {
        CrimsonBright
    } else {
        GoldAccent
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.86f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DojoSurface,
            border = BorderStroke(2.dp, accentColor),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(32.dp)
                    )
                }

                AdaptiveText(
                    text = titleText,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )

                AdaptiveText(
                    text = countdownSummaryLabel(
                        startingScore = match.startingScore,
                        matchType = match.matchType,
                        aiDifficulty = match.aiDifficulty
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = JadeReady
                )

                if (!match.hasSecondPlayer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SoloStatBox(
                            label = stringResource(R.string.solo_total_rounds_label),
                            value = "${match.p1State.roundNumber}",
                            modifier = Modifier.weight(1f)
                        )
                        SoloStatBox(
                            label = stringResource(R.string.solo_total_darts_label),
                            value = "${match.p1State.totalDartsThrown}",
                            modifier = Modifier.weight(1f)
                        )
                        SoloStatBox(
                            label = stringResource(R.string.solo_bust_count_label),
                            value = "${match.p1State.bustCount}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    val p2Label = if (match.matchType == CountdownMatchType.VS_AI) {
                        stringResource(R.string.player_ai_label)
                    } else {
                        stringResource(R.string.player_p2_label)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SoloStatBox(
                            label = stringResource(R.string.player_p1_label),
                            value = stringResource(R.string.countdown_remaining_short_fmt, match.p1State.remainingScore),
                            subtext = stringResource(
                                R.string.solo_darts_and_busts_fmt,
                                match.p1State.totalDartsThrown,
                                match.p1State.bustCount
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        SoloStatBox(
                            label = p2Label,
                            value = stringResource(R.string.countdown_remaining_short_fmt, match.p2State.remainingScore),
                            subtext = stringResource(
                                R.string.solo_darts_and_busts_fmt,
                                match.p2State.totalDartsThrown,
                                match.p2State.bustCount
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AutoButton(
                        text = stringResource(R.string.phone_action_play_again),
                        onClick = onRestart,
                        icon = Icons.Default.Refresh,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_checkout_restart_button")
                    )
                    AutoOutlinedButton(
                        text = stringResource(R.string.countdown_action_setup),
                        onClick = onOpenSetup,
                        icon = Icons.Default.Tune,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_checkout_setup_button")
                    )
                }

                AutoOutlinedButton(
                    text = stringResource(R.string.action_switch_mode),
                    onClick = onSwitchMode,
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("solo_checkout_exit_button")
                )
            }
        }
    }
}

@Composable
private fun SoloStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtext: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = DojoSurfaceHigh,
        border = BorderStroke(1.dp, DojoBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            AdaptiveText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                minFontSize = 10.sp
            )
            AdaptiveText(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                minFontSize = 14.sp
            )
            if (subtext != null) {
                AdaptiveText(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    minFontSize = 9.sp
                )
            }
        }
    }
}

@Composable
private fun aiDifficultyLabel(difficulty: AiDifficulty): String = when (difficulty) {
    AiDifficulty.EASY -> stringResource(R.string.ai_difficulty_easy)
    AiDifficulty.NORMAL -> stringResource(R.string.ai_difficulty_normal)
    AiDifficulty.HARD -> stringResource(R.string.ai_difficulty_hard)
}

@Composable
private fun countdownSummaryLabel(
    startingScore: Int,
    matchType: CountdownMatchType,
    aiDifficulty: AiDifficulty
): String = when (matchType) {
    CountdownMatchType.SOLO -> stringResource(R.string.countdown_summary_solo_fmt, startingScore)
    CountdownMatchType.VS_AI -> stringResource(
        R.string.countdown_summary_vs_ai_fmt,
        startingScore,
        aiDifficultyLabel(aiDifficulty)
    )
    CountdownMatchType.VS_HUMAN -> stringResource(R.string.countdown_summary_vs_human_fmt, startingScore)
}
