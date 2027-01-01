package com.cosninja.darts.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cosninja.darts.R
import com.cosninja.darts.game.SoloCountdownState
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.model.AiDifficulty
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.GameMode
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.model.PlayerState
import com.cosninja.darts.ui.components.AdaptiveText
import com.cosninja.darts.ui.components.DartCountPips
import com.cosninja.darts.ui.components.ShurikenIcon
import com.cosninja.darts.ui.components.TvAutoButton
import com.cosninja.darts.ui.components.TvAutoOutlinedButton
import com.cosninja.darts.ui.theme.CrimsonBright
import com.cosninja.darts.ui.theme.DojoBorder
import com.cosninja.darts.ui.theme.DojoSurface
import com.cosninja.darts.ui.theme.DojoSurfaceHigh
import com.cosninja.darts.ui.theme.GoldAccent
import com.cosninja.darts.ui.theme.GoldSoft
import com.cosninja.darts.ui.theme.JadeReady
import com.cosninja.darts.ui.theme.ObsidianDeep
import com.cosninja.darts.ui.theme.P1Accent
import com.cosninja.darts.ui.theme.P2Accent
import com.cosninja.darts.ui.theme.TextPrimary
import com.cosninja.darts.ui.theme.TextSecondary

@Composable
internal fun CountdownPlayerSideCard(
    slot: PlayerSlot,
    title: String,
    subtitle: String,
    playerState: SoloCountdownState,
    isActiveTurn: Boolean,
    isAiControlled: Boolean,
    isBust: Boolean,
    showLocalFireButton: Boolean,
    onFireLocal: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = if (slot == PlayerSlot.P1) P1Accent else P2Accent
    val borderColor = when {
        isBust -> CrimsonBright
        isActiveTurn -> GoldAccent
        else -> accent.copy(alpha = 0.55f)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = if (isActiveTurn) DojoSurfaceHigh.copy(alpha = 0.96f) else DojoSurface.copy(alpha = 0.92f),
        border = BorderStroke(if (isActiveTurn || isBust) 2.5.dp else 1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isAiControlled) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = P2Accent,
                            modifier = Modifier.size(if (compact) 22.dp else 30.dp)
                        )
                    } else {
                        ShurikenIcon(player = slot, size = if (compact) 22.dp else 30.dp)
                    }
                    AdaptiveText(
                        text = title,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        color = accent
                    )
                }

                if (isActiveTurn) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isAiControlled) CrimsonBright.copy(alpha = 0.22f) else GoldAccent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, if (isAiControlled) CrimsonBright else GoldAccent)
                    ) {
                        AdaptiveText(
                            text = if (isAiControlled) {
                                stringResource(R.string.turn_ai_turn)
                            } else if (slot == PlayerSlot.P1) {
                                stringResource(R.string.turn_p1_turn)
                            } else {
                                stringResource(R.string.turn_p2_turn)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isAiControlled) Color(0xFFFFB4AB) else GoldSoft,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    AdaptiveText(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AdaptiveText(
                    text = stringResource(R.string.solo_remaining_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                AdaptiveText(
                    text = playerState.remainingScore.toString(),
                    style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                    color = when {
                        isBust -> CrimsonBright
                        isActiveTurn -> GoldAccent
                        else -> TextPrimary
                    },
                    minFontSize = 22.sp
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                DartCountPips(
                    player = slot,
                    shotsFired = if (isActiveTurn) playerState.dartInRound else 0,
                    totalDarts = playerState.dartsPerRound,
                    pipSize = if (compact) 14.dp else 20.dp
                )
                AdaptiveText(
                    text = stringResource(
                        R.string.solo_round_and_start_fmt,
                        playerState.roundNumber,
                        playerState.roundStartScore
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    minFontSize = 10.sp
                )
                AdaptiveText(
                    text = stringResource(
                        R.string.solo_darts_and_busts_fmt,
                        playerState.totalDartsThrown,
                        playerState.bustCount
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (playerState.bustCount > 0) CrimsonBright else TextSecondary,
                    minFontSize = 9.sp
                )

                val badge = when (playerState.lastOutcome) {
                    SoloShotOutcome.BUST -> stringResource(R.string.solo_bust_badge)
                    SoloShotOutcome.CHECKOUT -> stringResource(R.string.solo_checkout_title)
                    else -> playerState.lastPoints?.let {
                        if (it > 0) stringResource(R.string.solo_deduct_points_fmt, it) else stringResource(R.string.solo_miss_zero)
                    }
                }
                if (badge != null && !compact) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isBust) CrimsonBright.copy(alpha = 0.25f) else DojoSurface
                    ) {
                        AdaptiveText(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isBust) Color(0xFFFFB4AB) else GoldSoft,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                if (showLocalFireButton && !compact) {
                    Spacer(modifier = Modifier.height(2.dp))
                    TvAutoButton(
                        text = stringResource(R.string.solo_action_throw_dart),
                        onClick = onFireLocal,
                        icon = Icons.Default.GpsFixed,
                        height = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tv_solo_fire_button")
                    )
                }
            }
        }
    }
}

@Composable
internal fun TvLobbyOverlay(
    state: TvHostUiState,
    onSelectGameMode: (GameMode) -> Unit,
    onSelectCountdownMatchType: (CountdownMatchType) -> Unit,
    onSelectAiDifficulty: (AiDifficulty) -> Unit,
    onStartMatch: () -> Unit,
    onStartSoloStandalone: () -> Unit,
    onSwitchMode: () -> Unit
) {
    val startFocusRequester = remember { FocusRequester() }
    val modeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.canStartMatch, state.gameMode, state.countdownMatchType) {
        runCatching {
            if (state.canStartMatch) {
                startFocusRequester.requestFocus()
            } else {
                modeFocusRequester.requestFocus()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.82f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth(0.94f),
            shape = RoundedCornerShape(28.dp),
            color = DojoSurface,
            border = BorderStroke(1.5.dp, DojoBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AdaptiveText(
                    text = stringResource(R.string.tv_lobby_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )

                // Row 1: Game Mode Selector (2P 6-Dart / 301 Mode / 501 Mode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvAutoOutlinedButton(
                        text = stringResource(R.string.game_mode_versus_2p),
                        onClick = { onSelectGameMode(GameMode.VERSUS_2P) },
                        selected = state.gameMode == GameMode.VERSUS_2P,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(modeFocusRequester)
                            .testTag("tv_mode_versus_2p_button")
                    )
                    TvAutoOutlinedButton(
                        text = stringResource(R.string.game_mode_countdown_301),
                        onClick = { onSelectGameMode(GameMode.SOLO_301) },
                        selected = state.gameMode == GameMode.SOLO_301,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tv_mode_solo_301_button")
                    )
                    TvAutoOutlinedButton(
                        text = stringResource(R.string.game_mode_countdown_501),
                        onClick = { onSelectGameMode(GameMode.SOLO_501) },
                        selected = state.gameMode == GameMode.SOLO_501,
                        height = 48.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tv_mode_solo_501_button")
                    )
                }

                // Row 2: 301/501 Participant Mode (Solo / 1P vs AI / 2P Versus)
                if (state.gameMode.isSoloCountdown) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvAutoOutlinedButton(
                            text = stringResource(R.string.countdown_match_solo),
                            onClick = { onSelectCountdownMatchType(CountdownMatchType.SOLO) },
                            selected = state.countdownMatchType == CountdownMatchType.SOLO,
                            height = 48.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tv_countdown_solo_button")
                        )
                        TvAutoOutlinedButton(
                            text = stringResource(R.string.countdown_match_vs_ai),
                            onClick = { onSelectCountdownMatchType(CountdownMatchType.VS_AI) },
                            selected = state.countdownMatchType == CountdownMatchType.VS_AI,
                            height = 48.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tv_countdown_vs_ai_button")
                        )
                        TvAutoOutlinedButton(
                            text = stringResource(R.string.countdown_match_vs_human),
                            onClick = { onSelectCountdownMatchType(CountdownMatchType.VS_HUMAN) },
                            selected = state.countdownMatchType == CountdownMatchType.VS_HUMAN,
                            height = 48.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tv_countdown_vs_human_button")
                        )
                    }

                    // Row 3: AI Difficulty when 1P vs AI is selected
                    if (state.countdownMatchType == CountdownMatchType.VS_AI) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AdaptiveText(
                                text = stringResource(R.string.countdown_ai_difficulty_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                modifier = Modifier.widthIn(min = 78.dp, max = 120.dp)
                            )
                            TvAutoOutlinedButton(
                                text = stringResource(R.string.ai_difficulty_easy),
                                onClick = { onSelectAiDifficulty(AiDifficulty.EASY) },
                                selected = state.aiDifficulty == AiDifficulty.EASY,
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tv_ai_easy_button")
                            )
                            TvAutoOutlinedButton(
                                text = stringResource(R.string.ai_difficulty_normal),
                                onClick = { onSelectAiDifficulty(AiDifficulty.NORMAL) },
                                selected = state.aiDifficulty == AiDifficulty.NORMAL,
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tv_ai_normal_button")
                            )
                            TvAutoOutlinedButton(
                                text = stringResource(R.string.ai_difficulty_hard),
                                onClick = { onSelectAiDifficulty(AiDifficulty.HARD) },
                                selected = state.aiDifficulty == AiDifficulty.HARD,
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tv_ai_hard_button")
                            )
                        }
                    }

                    // Clear active selection summary badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DojoSurfaceHigh,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                    ) {
                        AdaptiveText(
                            text = tvCountdownSummaryLabel(
                                startingScore = state.gameMode.startingScore,
                                matchType = state.countdownMatchType,
                                aiDifficulty = state.aiDifficulty
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = GoldSoft,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }

                AdaptiveText(
                    text = if (state.gameMode.isSoloCountdown) {
                        stringResource(R.string.solo_rules_summary)
                    } else {
                        stringResource(R.string.rules_summary)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )

                // Host IP + NSD Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DojoSurfaceHigh,
                    border = BorderStroke(1.dp, JadeReady.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        AdaptiveText(
                            text = if (state.nsdServiceName != null) {
                                "${stringResource(R.string.tv_nsd_broadcasting)} · ${state.nsdServiceName}"
                            } else {
                                stringResource(R.string.tv_nsd_broadcasting)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = JadeReady
                        )
                        AdaptiveText(
                            text = stringResource(
                                R.string.tv_ip_port_fmt,
                                state.localIp,
                                state.port ?: GameRules.DEFAULT_PORT
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                }

                // Player Slots
                when {
                    state.gameMode.isSoloCountdown && state.countdownMatchType == CountdownMatchType.SOLO -> {
                        LobbySlotTile(
                            player = state.p1,
                            modifier = Modifier.fillMaxWidth()
                        )
                        AdaptiveText(
                            text = if (state.isAndroidTvHost) {
                                stringResource(R.string.tv_lobby_solo_phone_only)
                            } else {
                                stringResource(R.string.solo_phone_waiting_p1)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldSoft,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }

                    state.gameMode.isSoloCountdown && state.countdownMatchType == CountdownMatchType.VS_AI -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LobbySlotTile(player = state.p1, modifier = Modifier.weight(1f))
                            LobbyAiSlotTile(
                                difficulty = state.aiDifficulty,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        AdaptiveText(
                            text = if (state.isAndroidTvHost) {
                                stringResource(R.string.tv_lobby_vs_ai_phone_only)
                            } else {
                                stringResource(R.string.tv_lobby_vs_ai_waiting_p1)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldSoft,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LobbySlotTile(player = state.p1, modifier = Modifier.weight(1f))
                            LobbySlotTile(player = state.p2, modifier = Modifier.weight(1f))
                        }
                        if (state.gameMode.isSoloCountdown) {
                            AdaptiveText(
                                text = if (state.isAndroidTvHost) {
                                    stringResource(R.string.tv_lobby_vs_human_phone_only)
                                } else {
                                    stringResource(R.string.tv_lobby_vs_human_waiting)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldSoft,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val primaryText = when {
                        !state.requiresTwoHumanPhones && state.canStartMatch ->
                            stringResource(R.string.tv_action_start_solo)
                        !state.requiresTwoHumanPhones ->
                            stringResource(R.string.tv_action_start_waiting_p1)
                        state.canStartMatch ->
                            stringResource(R.string.tv_action_start_match)
                        else ->
                            stringResource(R.string.tv_action_start_waiting_hint)
                    }

                    TvAutoButton(
                        text = primaryText,
                        onClick = onStartMatch,
                        enabled = state.canStartMatch,
                        icon = Icons.Default.PlayArrow,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(startFocusRequester)
                            .testTag("tv_start_match_button")
                    )

                    if (state.gameMode.isSoloCountdown && !state.isAndroidTvHost) {
                        TvAutoButton(
                            text = stringResource(R.string.tv_action_play_local_host),
                            onClick = onStartSoloStandalone,
                            icon = Icons.Default.Tv,
                            containerColor = DojoSurfaceHigh,
                            focusedContainerColor = CrimsonBright,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tv_start_solo_standalone_button")
                        )
                    }

                    TvAutoOutlinedButton(
                        text = stringResource(R.string.action_switch_mode),
                        onClick = onSwitchMode,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("tv_lobby_switch_mode_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun LobbySlotTile(
    player: PlayerState,
    modifier: Modifier = Modifier
) {
    val accent = if (player.slot == PlayerSlot.P1) P1Accent else P2Accent
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DojoSurfaceHigh)
            .border(
                width = 1.5.dp,
                color = if (player.joined) accent else DojoBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShurikenIcon(player = player.slot, size = 30.dp)
            Column(modifier = Modifier.weight(1f)) {
                AdaptiveText(
                    text = if (player.slot == PlayerSlot.P1) {
                        stringResource(R.string.player_p1_label)
                    } else {
                        stringResource(R.string.player_p2_label)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = accent
                )
                AdaptiveText(
                    text = if (player.joined) {
                        "${player.name} · ${stringResource(R.string.tv_player_ready)}"
                    } else {
                        stringResource(R.string.tv_waiting_slot)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (player.joined) JadeReady else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun LobbyAiSlotTile(
    difficulty: AiDifficulty,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DojoSurfaceHigh)
            .border(
                width = 1.5.dp,
                color = P2Accent,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = P2Accent,
                modifier = Modifier.size(30.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                AdaptiveText(
                    text = stringResource(R.string.player_ai_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = P2Accent
                )
                AdaptiveText(
                    text = stringResource(R.string.tv_player_ai_ready_fmt, tvAiDifficultyLabel(difficulty)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = JadeReady
                )
            }
        }
    }
}

@Composable
internal fun TvSettlementOverlay(
    state: TvHostUiState,
    winner: MatchWinner,
    onRestart: () -> Unit,
    onReturnToLobby: () -> Unit,
    onExit: () -> Unit
) {
    val restartFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { restartFocusRequester.requestFocus() }
    }

    val isCountdown = state.gameMode.isSoloCountdown
    val match = state.countdownMatch
    val isSinglePlayerSolo = isCountdown && !match.hasSecondPlayer
    val titleText = when {
        isSinglePlayerSolo -> stringResource(R.string.solo_checkout_title)
        isCountdown && winner == MatchWinner.P1 -> stringResource(R.string.countdown_result_p1_wins)
        isCountdown && winner == MatchWinner.P2 && match.matchType == CountdownMatchType.VS_AI ->
            stringResource(R.string.countdown_result_ai_wins)
        isCountdown && winner == MatchWinner.P2 -> stringResource(R.string.countdown_result_p2_wins)
        winner == MatchWinner.P1 -> stringResource(R.string.tv_result_p1_wins)
        winner == MatchWinner.P2 -> stringResource(R.string.tv_result_p2_wins)
        else -> stringResource(R.string.tv_result_draw)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(28.dp),
            color = DojoSurface,
            border = BorderStroke(2.dp, GoldAccent)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(GoldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }

                AdaptiveText(
                    text = titleText,
                    style = MaterialTheme.typography.displayMedium,
                    color = if (winner == MatchWinner.DRAW && !isCountdown) GoldSoft else GoldAccent,
                    textAlign = TextAlign.Center
                )

                if (isCountdown) {
                    AdaptiveText(
                        text = tvCountdownSummaryLabel(
                            startingScore = match.startingScore,
                            matchType = match.matchType,
                            aiDifficulty = match.aiDifficulty
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = JadeReady
                    )
                }

                if (isSinglePlayerSolo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettlementScorePill(
                            label = stringResource(R.string.solo_starting_score_label),
                            valueText = "${match.p1State.startingScore}",
                            highlight = true,
                            accent = GoldSoft,
                            modifier = Modifier.weight(1f)
                        )
                        SettlementScorePill(
                            label = stringResource(R.string.solo_total_rounds_label),
                            valueText = "${match.p1State.roundNumber}",
                            highlight = false,
                            accent = P1Accent,
                            modifier = Modifier.weight(1f)
                        )
                        SettlementScorePill(
                            label = stringResource(R.string.solo_total_darts_label),
                            valueText = "${match.p1State.totalDartsThrown}",
                            highlight = false,
                            accent = JadeReady,
                            modifier = Modifier.weight(1f)
                        )
                        SettlementScorePill(
                            label = stringResource(R.string.solo_bust_count_label),
                            valueText = "${match.p1State.bustCount}",
                            highlight = false,
                            accent = CrimsonBright,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (isCountdown) {
                    val p2Label = if (match.matchType == CountdownMatchType.VS_AI) {
                        stringResource(R.string.player_ai_label_fmt, tvAiDifficultyLabel(match.aiDifficulty))
                    } else {
                        stringResource(R.string.player_p2_label)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettlementScorePill(
                            label = stringResource(R.string.player_p1_label),
                            valueText = stringResource(R.string.countdown_remaining_short_fmt, match.p1State.remainingScore),
                            subtext = stringResource(
                                R.string.solo_darts_and_busts_fmt,
                                match.p1State.totalDartsThrown,
                                match.p1State.bustCount
                            ),
                            highlight = winner == MatchWinner.P1,
                            accent = P1Accent,
                            modifier = Modifier.weight(1f)
                        )
                        SettlementScorePill(
                            label = p2Label,
                            valueText = stringResource(R.string.countdown_remaining_short_fmt, match.p2State.remainingScore),
                            subtext = stringResource(
                                R.string.solo_darts_and_busts_fmt,
                                match.p2State.totalDartsThrown,
                                match.p2State.bustCount
                            ),
                            highlight = winner == MatchWinner.P2,
                            accent = P2Accent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SettlementScorePill(
                            label = stringResource(R.string.player_p1_label),
                            valueText = stringResource(R.string.tv_score_value_fmt, state.p1.score),
                            highlight = winner == MatchWinner.P1,
                            accent = P1Accent,
                            modifier = Modifier.weight(1f)
                        )
                        SettlementScorePill(
                            label = stringResource(R.string.player_p2_label),
                            valueText = stringResource(R.string.tv_score_value_fmt, state.p2.score),
                            highlight = winner == MatchWinner.P2,
                            accent = P2Accent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvAutoButton(
                        text = stringResource(R.string.tv_action_restart),
                        onClick = onRestart,
                        icon = Icons.Default.Refresh,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(restartFocusRequester)
                            .testTag("tv_restart_button")
                    )

                    TvAutoOutlinedButton(
                        text = stringResource(R.string.countdown_action_setup),
                        onClick = onReturnToLobby,
                        icon = Icons.Default.Tune,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("tv_settlement_setup_button")
                    )

                    TvAutoOutlinedButton(
                        text = stringResource(R.string.tv_action_exit),
                        onClick = onExit,
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("tv_exit_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SettlementScorePill(
    label: String,
    valueText: String,
    highlight: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    subtext: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DojoSurfaceHigh,
        border = BorderStroke(if (highlight) 2.dp else 1.dp, if (highlight) GoldAccent else DojoBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AdaptiveText(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
            AdaptiveText(
                text = valueText,
                style = MaterialTheme.typography.headlineMedium,
                color = if (highlight) GoldAccent else TextPrimary,
                minFontSize = 16.sp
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
internal fun tvAiDifficultyLabel(difficulty: AiDifficulty): String = when (difficulty) {
    AiDifficulty.EASY -> stringResource(R.string.ai_difficulty_easy)
    AiDifficulty.NORMAL -> stringResource(R.string.ai_difficulty_normal)
    AiDifficulty.HARD -> stringResource(R.string.ai_difficulty_hard)
}

@Composable
internal fun tvCountdownSummaryLabel(
    startingScore: Int,
    matchType: CountdownMatchType,
    aiDifficulty: AiDifficulty
): String = when (matchType) {
    CountdownMatchType.SOLO -> stringResource(R.string.countdown_summary_solo_fmt, startingScore)
    CountdownMatchType.VS_AI -> stringResource(
        R.string.countdown_summary_vs_ai_fmt,
        startingScore,
        tvAiDifficultyLabel(aiDifficulty)
    )
    CountdownMatchType.VS_HUMAN -> stringResource(R.string.countdown_summary_vs_human_fmt, startingScore)
}
