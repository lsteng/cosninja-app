package com.cosninja.darts.ui.tv

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Border
import androidx.tv.material3.Button as TvButton
import androidx.tv.material3.ButtonDefaults as TvButtonDefaults
import androidx.tv.material3.OutlinedButton as TvOutlinedButton
import com.cosninja.darts.R
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.model.PlayerState
import com.cosninja.darts.ui.components.DartCountPips
import com.cosninja.darts.ui.components.DartTargetCanvas
import com.cosninja.darts.ui.components.ShurikenIcon
import com.cosninja.darts.ui.theme.CosNinjaTvTheme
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
fun TvHostScreen(
    onSwitchMode: () -> Unit,
    viewModel: TvHostViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    // Keep screen permanently awake while TV Host mode is active
    DisposableEffect(view, context) {
        view.keepScreenOn = true
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            view.keepScreenOn = false
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.startHostIfNeeded()
    }

    BackHandler {
        viewModel.exitHostSession()
        onSwitchMode()
    }

    CosNinjaTvTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF151C2B), ObsidianBg, ObsidianDeep)
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TvHostTopBar(
                    state = state,
                    onToggleMute = viewModel::toggleMute,
                    onRestart = { viewModel.restartMatch("HOST") },
                    onSwitchMode = {
                        viewModel.exitHostSession()
                        onSwitchMode()
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 720.dp
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerScoreCard(
                                player = state.p1,
                                isWinner = state.winner == MatchWinner.P1,
                                modifier = Modifier
                                    .width(230.dp)
                                    .fillMaxHeight(0.86f)
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                DartTargetCanvas(
                                    landedHits = state.landedHits,
                                    activeFlight = state.activeFlight,
                                    onFlightImpact = viewModel::onFlightImpact,
                                    modifier = Modifier.fillMaxHeight(0.96f)
                                )
                            }

                            PlayerScoreCard(
                                player = state.p2,
                                isWinner = state.winner == MatchWinner.P2,
                                modifier = Modifier
                                    .width(230.dp)
                                    .fillMaxHeight(0.86f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlayerScoreCard(
                                    player = state.p1,
                                    isWinner = state.winner == MatchWinner.P1,
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                                PlayerScoreCard(
                                    player = state.p2,
                                    isWinner = state.winner == MatchWinner.P2,
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                DartTargetCanvas(
                                    landedHits = state.landedHits,
                                    activeFlight = state.activeFlight,
                                    onFlightImpact = viewModel::onFlightImpact,
                                    modifier = Modifier.fillMaxHeight(0.95f)
                                )
                            }
                        }
                    }
                }
            }

            // Waiting Lobby Overlay
            AnimatedVisibility(
                visible = state.phase == MatchPhase.LOBBY,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TvLobbyOverlay(
                    state = state,
                    onStartMatch = viewModel::startMatch,
                    onSwitchMode = {
                        viewModel.exitHostSession()
                        onSwitchMode()
                    }
                )
            }

            // Match Settlement Overlay
            AnimatedVisibility(
                visible = state.phase == MatchPhase.GAME_OVER && state.winner != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut()
            ) {
                val winner = state.winner
                if (winner != null) {
                    TvSettlementOverlay(
                        winner = winner,
                        p1 = state.p1,
                        p2 = state.p2,
                        onRestart = { viewModel.restartMatch("HOST") },
                        onExit = {
                            viewModel.exitHostSession()
                            onSwitchMode()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvHostTopBar(
    state: TvHostUiState,
    onToggleMute: () -> Unit,
    onRestart: () -> Unit,
    onSwitchMode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            // Connection & NSD pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DojoSurfaceHigh,
                border = BorderStroke(1.dp, if (state.serverRunning) JadeReady.copy(alpha = 0.6f) else DojoBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Router,
                        contentDescription = null,
                        tint = if (state.serverRunning) JadeReady else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (state.port != null) {
                            "${state.localIp}:${state.port} · ${GameRules.NSD_SERVICE_TYPE_DISPLAY}"
                        } else {
                            stringResource(R.string.tv_server_starting)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }
            // Keep screen on badge
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DojoSurfaceHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.tv_keep_screen_on_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldSoft
                    )
                }
            }
        }

        // Live event status text & TV focusable controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.lastBannerText?.let { banner ->
                if (state.phase == MatchPhase.PLAYING) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldSoft,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
            }

            TvOutlinedButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("tv_mute_button")
            ) {
                Icon(
                    imageVector = if (state.isMuted) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = stringResource(R.string.tv_action_mute),
                    modifier = Modifier.size(18.dp)
                )
            }

            if (state.phase == MatchPhase.PLAYING) {
                TvOutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.testTag("tv_toolbar_restart_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.tv_action_restart))
                }
            }

            TvOutlinedButton(
                onClick = onSwitchMode,
                modifier = Modifier.testTag("tv_switch_mode_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_switch_mode))
            }
        }
    }
}

@Composable
private fun PlayerScoreCard(
    player: PlayerState,
    isWinner: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = if (player.slot == PlayerSlot.P1) P1Accent else P2Accent
    val borderColor = when {
        isWinner -> GoldAccent
        player.joined -> accent.copy(alpha = 0.7f)
        else -> DojoBorder
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = DojoSurface.copy(alpha = 0.92f),
        border = BorderStroke(if (isWinner) 2.5.dp else 1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShurikenIcon(
                    player = player.slot,
                    size = if (compact) 26.dp else 38.dp
                )
                Column {
                    Text(
                        text = if (player.slot == PlayerSlot.P1) {
                            stringResource(R.string.player_p1_label)
                        } else {
                            stringResource(R.string.player_p2_label)
                        },
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = accent
                    )
                    Text(
                        text = if (player.joined) {
                            player.name.ifBlank { stringResource(R.string.tv_player_ready) }
                        } else {
                            stringResource(R.string.tv_waiting_slot)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (player.joined) JadeReady else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 16.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = player.score.toString(),
                    style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                    color = if (isWinner) GoldAccent else TextPrimary
                )
                Text(
                    text = stringResource(R.string.tv_score_unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 16.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DartCountPips(
                    player = player.slot,
                    shotsFired = player.shotsFired,
                    pipSize = if (compact) 16.dp else 22.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "已射 ${player.shotsFired} / ${GameRules.DARTS_PER_PLAYER} 鏢",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                player.lastPoints?.let { pts ->
                    Spacer(modifier = Modifier.height(6.dp))
                    val badgeText = when {
                        pts >= 10 -> "+10 ${stringResource(R.string.tv_bullseye_label)}"
                        pts > 0 -> "+$pts 分"
                        else -> stringResource(R.string.tv_miss_label)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (pts >= 10) GoldAccent.copy(alpha = 0.2f) else DojoSurfaceHigh
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pts >= 10) GoldAccent else TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvLobbyOverlay(
    state: TvHostUiState,
    onStartMatch: () -> Unit,
    onSwitchMode: () -> Unit
) {
    val startFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.canStartMatch) {
        runCatching { startFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(28.dp),
            color = DojoSurface,
            border = BorderStroke(1.5.dp, DojoBorder)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text(
                    text = stringResource(R.string.tv_lobby_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )

                Text(
                    text = stringResource(R.string.rules_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                // Host IP + NSD Info Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DojoSurfaceHigh,
                    border = BorderStroke(1.dp, JadeReady.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (state.nsdServiceName != null) {
                                "${stringResource(R.string.tv_nsd_broadcasting)} · ${state.nsdServiceName}"
                            } else {
                                stringResource(R.string.tv_nsd_broadcasting)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = JadeReady
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "IP：${state.localIp}    Port：${state.port ?: GameRules.DEFAULT_PORT}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                }

                // 2-Player Slots Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LobbySlotTile(
                        player = state.p1,
                        modifier = Modifier.weight(1f)
                    )
                    LobbySlotTile(
                        player = state.p2,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Remote-focusable Start & Switch Buttons (Compose for TV)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvButton(
                        onClick = onStartMatch,
                        enabled = state.canStartMatch,
                        colors = TvButtonDefaults.colors(
                            containerColor = CrimsonPrimary,
                            contentColor = TextPrimary,
                            focusedContainerColor = CrimsonBright,
                            focusedContentColor = TextPrimary
                        ),
                        border = TvButtonDefaults.border(
                            focusedBorder = Border(
                                border = BorderStroke(2.5.dp, GoldAccent),
                                shape = RoundedCornerShape(999.dp)
                            )
                        ),
                        modifier = Modifier
                            .focusRequester(startFocusRequester)
                            .testTag("tv_start_match_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.canStartMatch) {
                                stringResource(R.string.tv_action_start_match)
                            } else {
                                stringResource(R.string.tv_action_start_waiting_hint)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TvOutlinedButton(
                        onClick = onSwitchMode,
                        modifier = Modifier.testTag("tv_lobby_switch_mode_button")
                    ) {
                        Text(text = stringResource(R.string.action_switch_mode))
                    }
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
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShurikenIcon(player = player.slot, size = 34.dp)
            Column {
                Text(
                    text = if (player.slot == PlayerSlot.P1) {
                        stringResource(R.string.player_p1_label)
                    } else {
                        stringResource(R.string.player_p2_label)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = accent
                )
                Text(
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
private fun TvSettlementOverlay(
    winner: MatchWinner,
    p1: PlayerState,
    p2: PlayerState,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    val restartFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { restartFocusRequester.requestFocus() }
    }

    val titleText = when (winner) {
        MatchWinner.P1 -> stringResource(R.string.tv_result_p1_wins)
        MatchWinner.P2 -> stringResource(R.string.tv_result_p2_wins)
        MatchWinner.DRAW -> stringResource(R.string.tv_result_draw)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.9f),
            shape = RoundedCornerShape(28.dp),
            color = DojoSurface,
            border = BorderStroke(2.dp, GoldAccent)
        ) {
            Column(
                modifier = Modifier.padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(GoldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.displayMedium,
                    color = if (winner == MatchWinner.DRAW) GoldSoft else GoldAccent,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SettlementScorePill(
                        label = stringResource(R.string.player_p1_label),
                        score = p1.score,
                        highlight = winner == MatchWinner.P1,
                        accent = P1Accent,
                        modifier = Modifier.weight(1f)
                    )
                    SettlementScorePill(
                        label = stringResource(R.string.player_p2_label),
                        score = p2.score,
                        highlight = winner == MatchWinner.P2,
                        accent = P2Accent,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvButton(
                        onClick = onRestart,
                        colors = TvButtonDefaults.colors(
                            containerColor = CrimsonPrimary,
                            contentColor = TextPrimary,
                            focusedContainerColor = CrimsonBright,
                            focusedContentColor = TextPrimary
                        ),
                        border = TvButtonDefaults.border(
                            focusedBorder = Border(
                                border = BorderStroke(2.5.dp, GoldAccent),
                                shape = RoundedCornerShape(999.dp)
                            )
                        ),
                        modifier = Modifier
                            .focusRequester(restartFocusRequester)
                            .testTag("tv_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.tv_action_restart),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TvOutlinedButton(
                        onClick = onExit,
                        modifier = Modifier.testTag("tv_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.tv_action_exit))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettlementScorePill(
    label: String,
    score: Int,
    highlight: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DojoSurfaceHigh,
        border = BorderStroke(if (highlight) 2.dp else 1.dp, if (highlight) GoldAccent else DojoBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.titleMedium, color = accent)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$score 分",
                style = MaterialTheme.typography.headlineLarge,
                color = if (highlight) GoldAccent else TextPrimary
            )
        }
    }
}
