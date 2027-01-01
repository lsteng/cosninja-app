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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.ui.components.AdaptiveText
import com.cosninja.darts.ui.components.AutoButton
import com.cosninja.darts.ui.components.AutoOutlinedButton
import com.cosninja.darts.ui.components.DartCountPips
import com.cosninja.darts.ui.components.DartTargetCanvas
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
import com.cosninja.darts.ui.theme.TextPrimary
import com.cosninja.darts.ui.theme.TextSecondary

@Composable
fun SoloPracticeScreen(
    onSwitchMode: () -> Unit,
    viewModel: SoloPracticeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    DisposableEffect(Unit) {
        viewModel.startSensors()
        onDispose { viewModel.stopSensors() }
    }

    BackHandler { onSwitchMode() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF141B29), ObsidianBg, ObsidianDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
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
                        onClick = viewModel::toggleMute,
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
                        onClick = viewModel::restart,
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

            // 301 / 501 Toggle Row (uniform equal-height buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val is301 = state.countdown.gameMode == GameMode.SOLO_301
                if (is301) {
                    AutoButton(
                        text = stringResource(R.string.game_mode_solo_301),
                        onClick = { viewModel.selectGameMode(GameMode.SOLO_301) },
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_select_301_button")
                    )
                    AutoOutlinedButton(
                        text = stringResource(R.string.game_mode_solo_501),
                        onClick = { viewModel.selectGameMode(GameMode.SOLO_501) },
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_select_501_button")
                    )
                } else {
                    AutoOutlinedButton(
                        text = stringResource(R.string.game_mode_solo_301),
                        onClick = { viewModel.selectGameMode(GameMode.SOLO_301) },
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_select_301_button")
                    )
                    AutoButton(
                        text = stringResource(R.string.game_mode_solo_501),
                        onClick = { viewModel.selectGameMode(GameMode.SOLO_501) },
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solo_select_501_button")
                    )
                }
            }

            // Countdown HUD Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DojoSurface,
                border = BorderStroke(
                    1.5.dp,
                    if (state.isBustBanner) CrimsonBright else GoldAccent.copy(alpha = 0.6f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            text = state.countdown.remainingScore.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = GoldAccent,
                            minFontSize = 24.sp
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1.2f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdaptiveText(
                            text = stringResource(
                                R.string.solo_round_and_start_fmt,
                                state.countdown.roundNumber,
                                state.countdown.roundStartScore
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        DartCountPips(
                            player = PlayerSlot.P1,
                            shotsFired = state.countdown.dartInRound,
                            totalDarts = state.countdown.dartsPerRound,
                            pipSize = 18.dp
                        )
                        AdaptiveText(
                            text = stringResource(
                                R.string.solo_darts_and_busts_fmt,
                                state.countdown.totalDartsThrown,
                                state.countdown.bustCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.countdown.bustCount > 0) CrimsonBright else TextSecondary
                        )
                    }
                }
            }

            // Feedback Banner
            state.feedbackText?.let { fb ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.isBustBanner) {
                        CrimsonPrimary.copy(alpha = 0.25f)
                    } else {
                        DojoSurfaceHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (state.isBustBanner) CrimsonBright else DojoBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AdaptiveText(
                        text = fb.asString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.isBustBanner) Color(0xFFFFB4AB) else GoldSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Interactive Target Preview (supports direct tap to shoot too)
            var targetSize by remember { mutableStateOf(IntSize(1, 1)) }
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                DartTargetCanvas(
                    landedHits = state.roundHits,
                    activeFlight = state.activeFlight,
                    onFlightImpact = viewModel::onFlightImpact,
                    modifier = Modifier
                        .onSizeChanged { targetSize = it }
                        .pointerInput(state.countdown.isFinished) {
                            if (state.countdown.isFinished) return@pointerInput
                            detectTapGestures { offset ->
                                val side = targetSize.width.coerceAtMost(targetSize.height).coerceAtLeast(1)
                                val originX = (targetSize.width - side) / 2f
                                val originY = (targetSize.height - side) / 2f
                                val nx = ((offset.x - originX) / side).coerceIn(0f, 1f)
                                val ny = ((offset.y - originY) / side).coerceIn(0f, 1f)
                                if (viewModel.submitDirectTargetTap(nx, ny)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        }
                        .testTag("solo_target_canvas")
                )
            }

            // Upward Fling Launch Pad
            var padSize by remember { mutableStateOf(IntSize(1, 1)) }
            var dragDx by remember { mutableFloatStateOf(0f) }
            var dragDy by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF172033), DojoSurface, Color(0xFF0E131D))
                        )
                    )
                    .border(1.5.dp, P1Accent.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                    .onSizeChanged { padSize = it }
                    .pointerInput(state.countdown.isFinished) {
                        if (state.countdown.isFinished) return@pointerInput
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
                                val fired = viewModel.submitFlingShot(
                                    deltaX = totalDx,
                                    deltaY = totalDy,
                                    upwardVelocityPxPerSec = -vel.y,
                                    padWidthPx = padSize.width.toFloat(),
                                    padHeightPx = padSize.height.toFloat()
                                )
                                if (fired) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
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
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val aimX = (0.5f + (dragDx / (w.coerceAtLeast(1f) * 0.85f))).coerceIn(0.08f, 0.92f)
                    val aimY = state.normalizedAimY.coerceIn(0.08f, 0.92f)
                    val retCenter = Offset(w * aimX, h * (0.22f + aimY * 0.36f))
                    drawCircle(
                        color = P1Accent.copy(alpha = 0.3f),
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
                        player = PlayerSlot.P1,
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
                    text = stringResource(
                        R.string.solo_tap_or_fling_hint_fmt,
                        "%.2f".format(state.normalizedAimY)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                )
            }
        }

        // Checkout Settlement Overlay
        AnimatedVisibility(
            visible = state.countdown.isFinished,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianDeep.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = DojoSurface,
                    border = BorderStroke(2.dp, GoldAccent),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth(0.9f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(GoldAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        AdaptiveText(
                            text = stringResource(R.string.solo_checkout_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = GoldAccent,
                            textAlign = TextAlign.Center
                        )
                        AdaptiveText(
                            text = stringResource(
                                R.string.solo_mode_finished_fmt,
                                state.countdown.startingScore
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = JadeReady
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SoloStatBox(
                                label = stringResource(R.string.solo_total_rounds_label),
                                value = "${state.countdown.roundNumber}",
                                modifier = Modifier.weight(1f)
                            )
                            SoloStatBox(
                                label = stringResource(R.string.solo_total_darts_label),
                                value = "${state.countdown.totalDartsThrown}",
                                modifier = Modifier.weight(1f)
                            )
                            SoloStatBox(
                                label = stringResource(R.string.solo_bust_count_label),
                                value = "${state.countdown.bustCount}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AutoButton(
                                text = stringResource(R.string.phone_action_play_again),
                                onClick = viewModel::restart,
                                icon = Icons.Default.Refresh,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("solo_checkout_restart_button")
                            )
                            AutoOutlinedButton(
                                text = stringResource(R.string.action_switch_mode),
                                onClick = onSwitchMode,
                                icon = Icons.AutoMirrored.Filled.ExitToApp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("solo_checkout_exit_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoloStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = DojoSurfaceHigh,
        border = BorderStroke(1.dp, DojoBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AdaptiveText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                minFontSize = 10.sp
            )
            AdaptiveText(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                minFontSize = 18.sp
            )
        }
    }
}
