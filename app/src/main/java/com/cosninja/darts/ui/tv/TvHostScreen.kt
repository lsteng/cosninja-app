package com.cosninja.darts.ui.tv

import android.app.Activity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import com.cosninja.darts.game.SoloCountdownState
import com.cosninja.darts.game.SoloShotOutcome
import com.cosninja.darts.i18n.UiText
import com.cosninja.darts.model.CountdownMatchType
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.model.PlayerState
import com.cosninja.darts.ui.components.AdaptiveText
import com.cosninja.darts.ui.components.DartCountPips
import com.cosninja.darts.ui.components.DartTargetCanvas
import com.cosninja.darts.ui.components.ShurikenIcon
import com.cosninja.darts.ui.components.TvAutoButton
import com.cosninja.darts.ui.components.TvAutoOutlinedButton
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
    isAndroidTvHost: Boolean = false,
    restrictionNotice: UiText? = null,
    onDismissRestrictionNotice: () -> Unit = {},
    viewModel: TvHostViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(view, context) {
        view.keepScreenOn = true
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            view.keepScreenOn = false
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(isAndroidTvHost) {
        viewModel.setAndroidTvHost(isAndroidTvHost)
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
                .onPreviewKeyEvent { keyEvent ->
                    if (state.canFireLocalTvDart && keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                viewModel.moveTvAim(-0.04f, 0f); true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                viewModel.moveTvAim(0.04f, 0f); true
                            }
                            KeyEvent.KEYCODE_DPAD_UP -> {
                                viewModel.moveTvAim(0f, -0.04f); true
                            }
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                viewModel.moveTvAim(0f, 0.04f); true
                            }
                            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                                viewModel.fireTvStandaloneShot(); true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TvHostTopBar(
                    state = state,
                    onToggleMute = viewModel::toggleMute,
                    onReturnToLobby = viewModel::returnToLobby,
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
                    val isCountdown = state.gameMode.isSoloCountdown
                    val isDualCountdown = isCountdown && state.countdownMatch.hasSecondPlayer

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                isDualCountdown -> {
                                    CountdownPlayerSideCard(
                                        slot = PlayerSlot.P1,
                                        title = stringResource(R.string.player_p1_label),
                                        subtitle = state.p1.name.ifBlank { stringResource(R.string.tv_player_ready) },
                                        playerState = state.countdownMatch.p1State,
                                        isActiveTurn = state.phase == MatchPhase.PLAYING &&
                                            state.countdownMatch.activeTurn == PlayerSlot.P1,
                                        isAiControlled = false,
                                        isBust = state.isBustBanner && state.countdownMatch.lastShotPlayer == PlayerSlot.P1,
                                        showLocalFireButton = state.canFireLocalTvDart &&
                                            state.countdownMatch.activeTurn == PlayerSlot.P1,
                                        onFireLocal = viewModel::fireTvStandaloneShot,
                                        modifier = Modifier
                                            .width(248.dp)
                                            .fillMaxHeight(0.88f)
                                    )
                                }

                                isCountdown -> {
                                    SoloScoreLeftCard(
                                        solo = state.soloState,
                                        isBust = state.isBustBanner,
                                        modifier = Modifier
                                            .width(240.dp)
                                            .fillMaxHeight(0.86f)
                                    )
                                }

                                else -> {
                                    PlayerScoreCard(
                                        player = state.p1,
                                        isWinner = state.winner == MatchWinner.P1,
                                        modifier = Modifier
                                            .width(240.dp)
                                            .fillMaxHeight(0.86f)
                                    )
                                }
                            }

                            TvTargetCenterPane(
                                state = state,
                                onFlightImpact = viewModel::onFlightImpact,
                                onTapShot = viewModel::fireTvTapShot,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            when {
                                isDualCountdown -> {
                                    val isAiP2 = state.countdownMatch.matchType == CountdownMatchType.VS_AI
                                    val p2Title = if (isAiP2) {
                                        stringResource(R.string.player_ai_label_fmt, tvAiDifficultyLabel(state.aiDifficulty))
                                    } else {
                                        stringResource(R.string.player_p2_label)
                                    }
                                    val p2Subtitle = if (isAiP2) {
                                        stringResource(R.string.tv_player_ai_ready_fmt, tvAiDifficultyLabel(state.aiDifficulty))
                                    } else {
                                        state.p2.name.ifBlank { stringResource(R.string.tv_player_ready) }
                                    }
                                    CountdownPlayerSideCard(
                                        slot = PlayerSlot.P2,
                                        title = p2Title,
                                        subtitle = p2Subtitle,
                                        playerState = state.countdownMatch.p2State,
                                        isActiveTurn = state.phase == MatchPhase.PLAYING &&
                                            state.countdownMatch.activeTurn == PlayerSlot.P2,
                                        isAiControlled = isAiP2,
                                        isBust = state.isBustBanner && state.countdownMatch.lastShotPlayer == PlayerSlot.P2,
                                        showLocalFireButton = state.canFireLocalTvDart &&
                                            state.countdownMatch.activeTurn == PlayerSlot.P2,
                                        onFireLocal = viewModel::fireTvStandaloneShot,
                                        modifier = Modifier
                                            .width(248.dp)
                                            .fillMaxHeight(0.88f)
                                    )
                                }

                                isCountdown -> {
                                    SoloRoundRightCard(
                                        solo = state.soloState,
                                        isLocalStandalone = state.isLocalSoloActive,
                                        bannerText = state.lastBannerText,
                                        isBust = state.isBustBanner,
                                        onFireLocal = viewModel::fireTvStandaloneShot,
                                        modifier = Modifier
                                            .width(240.dp)
                                            .fillMaxHeight(0.86f)
                                    )
                                }

                                else -> {
                                    PlayerScoreCard(
                                        player = state.p2,
                                        isWinner = state.winner == MatchWinner.P2,
                                        modifier = Modifier
                                            .width(240.dp)
                                            .fillMaxHeight(0.86f)
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when {
                                isDualCountdown -> {
                                    val isAiP2 = state.countdownMatch.matchType == CountdownMatchType.VS_AI
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CountdownPlayerSideCard(
                                            slot = PlayerSlot.P1,
                                            title = stringResource(R.string.player_p1_label),
                                            subtitle = state.p1.name.ifBlank { stringResource(R.string.tv_player_ready) },
                                            playerState = state.countdownMatch.p1State,
                                            isActiveTurn = state.phase == MatchPhase.PLAYING &&
                                                state.countdownMatch.activeTurn == PlayerSlot.P1,
                                            isAiControlled = false,
                                            isBust = state.isBustBanner && state.countdownMatch.lastShotPlayer == PlayerSlot.P1,
                                            showLocalFireButton = false,
                                            onFireLocal = viewModel::fireTvStandaloneShot,
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        CountdownPlayerSideCard(
                                            slot = PlayerSlot.P2,
                                            title = if (isAiP2) {
                                                stringResource(R.string.player_ai_label_fmt, tvAiDifficultyLabel(state.aiDifficulty))
                                            } else {
                                                stringResource(R.string.player_p2_label)
                                            },
                                            subtitle = if (isAiP2) {
                                                stringResource(R.string.tv_player_ai_ready_fmt, tvAiDifficultyLabel(state.aiDifficulty))
                                            } else {
                                                state.p2.name.ifBlank { stringResource(R.string.tv_player_ready) }
                                            },
                                            playerState = state.countdownMatch.p2State,
                                            isActiveTurn = state.phase == MatchPhase.PLAYING &&
                                                state.countdownMatch.activeTurn == PlayerSlot.P2,
                                            isAiControlled = isAiP2,
                                            isBust = state.isBustBanner && state.countdownMatch.lastShotPlayer == PlayerSlot.P2,
                                            showLocalFireButton = false,
                                            onFireLocal = viewModel::fireTvStandaloneShot,
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                isCountdown -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SoloScoreLeftCard(
                                            solo = state.soloState,
                                            isBust = state.isBustBanner,
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SoloRoundRightCard(
                                            solo = state.soloState,
                                            isLocalStandalone = state.isLocalSoloActive,
                                            bannerText = state.lastBannerText,
                                            isBust = state.isBustBanner,
                                            onFireLocal = viewModel::fireTvStandaloneShot,
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                else -> {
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
                                }
                            }
                            TvTargetCenterPane(
                                state = state,
                                onFlightImpact = viewModel::onFlightImpact,
                                onTapShot = viewModel::fireTvTapShot,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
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
                    onSelectGameMode = viewModel::selectGameMode,
                    onSelectCountdownMatchType = viewModel::selectCountdownMatchType,
                    onSelectAiDifficulty = viewModel::selectAiDifficulty,
                    onStartMatch = viewModel::startMatch,
                    onStartSoloStandalone = { viewModel.startSoloStandalone(state.gameMode) },
                    onSwitchMode = {
                        viewModel.exitHostSession()
                        onSwitchMode()
                    }
                )
            }

            // Settlement Overlay
            AnimatedVisibility(
                visible = state.phase == MatchPhase.GAME_OVER && state.winner != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut()
            ) {
                val winner = state.winner
                if (winner != null) {
                    TvSettlementOverlay(
                        state = state,
                        winner = winner,
                        onRestart = { viewModel.restartMatch("HOST") },
                        onReturnToLobby = viewModel::returnToLobby,
                        onExit = {
                            viewModel.exitHostSession()
                            onSwitchMode()
                        }
                    )
                }
            }

            // Prominent redirect notice floating above overlays when Android TV blocks non-host access
            if (restrictionNotice != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xEE2B1218),
                    border = BorderStroke(2.dp, GoldAccent),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(0.94f)
                        .padding(top = 6.dp)
                        .testTag("tv_restriction_notice_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AdaptiveText(
                            text = restrictionNotice.asString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = GoldSoft,
                            maxLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                        TvAutoOutlinedButton(
                            text = stringResource(R.string.action_dismiss),
                            onClick = onDismissRestrictionNotice,
                            height = 48.dp,
                            modifier = Modifier.testTag("tv_restriction_notice_dismiss")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvTargetCenterPane(
    state: TvHostUiState,
    onFlightImpact: (com.cosninja.darts.model.DartHit) -> Unit,
    onTapShot: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var boardBoxSize by remember { mutableStateOf(IntSize(1, 1)) }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight(0.95f)
                .onSizeChanged { boardBoxSize = it }
                .pointerInput(state.canFireLocalTvDart) {
                    if (!state.canFireLocalTvDart) return@pointerInput
                    detectTapGestures { offset ->
                        val side = boardBoxSize.width.coerceAtMost(boardBoxSize.height).coerceAtLeast(1)
                        val ox = (boardBoxSize.width - side) / 2f
                        val oy = (boardBoxSize.height - side) / 2f
                        val nx = ((offset.x - ox) / side).coerceIn(0f, 1f)
                        val ny = ((offset.y - oy) / side).coerceIn(0f, 1f)
                        onTapShot(nx, ny)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            DartTargetCanvas(
                landedHits = state.landedHits,
                activeFlight = state.activeFlight,
                onFlightImpact = onFlightImpact,
                modifier = Modifier.fillMaxHeight()
            )

            // Crosshair overlay when playing locally on TV (hidden while Computer AI is throwing)
            if (state.canFireLocalTvDart) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val side = size.minDimension
                    val ox = (size.width - side) / 2f
                    val oy = (size.height - side) / 2f
                    val cx = ox + state.tvAimX * side
                    val cy = oy + state.tvAimY * side
                    drawCircle(
                        color = GoldAccent,
                        radius = side * 0.035f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.5f)
                    )
                    drawLine(
                        color = GoldAccent,
                        start = Offset(cx - side * 0.05f, cy),
                        end = Offset(cx + side * 0.05f, cy),
                        strokeWidth = 2.5f
                    )
                    drawLine(
                        color = GoldAccent,
                        start = Offset(cx, cy - side * 0.05f),
                        end = Offset(cx, cy + side * 0.05f),
                        strokeWidth = 2.5f
                    )
                }
            }
        }

        // Top floating status pill during play (prominent Computer's Turn lock indicator or latest banner)
        if (state.phase == MatchPhase.PLAYING) {
            val isAiTurn = state.gameMode.isSoloCountdown && state.countdownMatch.isAiTurn
            val pillText = if (isAiTurn) {
                stringResource(R.string.turn_ai_throwing_hint)
            } else {
                state.lastBannerText?.asString()
            }
            if (pillText != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        isAiTurn -> CrimsonPrimary.copy(alpha = 0.88f)
                        state.isBustBanner -> CrimsonPrimary.copy(alpha = 0.82f)
                        else -> DojoSurfaceHigh.copy(alpha = 0.88f)
                    },
                    border = BorderStroke(
                        1.5.dp,
                        if (isAiTurn || state.isBustBanner) CrimsonBright else GoldAccent.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .testTag("tv_board_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAiTurn) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        AdaptiveText(
                            text = pillText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isAiTurn || state.isBustBanner) TextPrimary else GoldSoft
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvHostTopBar(
    state: TvHostUiState,
    onToggleMute: () -> Unit,
    onReturnToLobby: () -> Unit,
    onRestart: () -> Unit,
    onSwitchMode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdaptiveText(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                minFontSize = 14.sp,
                modifier = Modifier.widthIn(max = 240.dp)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DojoSurfaceHigh,
                border = BorderStroke(
                    1.dp,
                    if (state.serverRunning) JadeReady.copy(alpha = 0.6f) else DojoBorder
                ),
                modifier = Modifier.weight(1f, fill = false)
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
                    AdaptiveText(
                        text = if (state.port != null) {
                            "${state.localIp}:${state.port} · ${GameRules.NSD_SERVICE_TYPE_DISPLAY}"
                        } else {
                            stringResource(R.string.tv_server_starting)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        minFontSize = 10.sp
                    )
                }
            }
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
                    AdaptiveText(
                        text = stringResource(R.string.tv_keep_screen_on_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldSoft,
                        minFontSize = 10.sp
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvAutoOutlinedButton(
                text = if (state.isMuted) {
                    stringResource(R.string.tv_audio_muted)
                } else {
                    stringResource(R.string.tv_audio_on)
                },
                onClick = onToggleMute,
                icon = if (state.isMuted) {
                    Icons.AutoMirrored.Filled.VolumeOff
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                height = 48.dp,
                modifier = Modifier.testTag("tv_mute_button")
            )

            if (state.phase == MatchPhase.PLAYING) {
                TvAutoOutlinedButton(
                    text = stringResource(R.string.countdown_action_setup),
                    onClick = onReturnToLobby,
                    icon = Icons.Default.Tune,
                    height = 48.dp,
                    modifier = Modifier.testTag("tv_toolbar_setup_button")
                )
                TvAutoOutlinedButton(
                    text = stringResource(R.string.tv_action_restart),
                    onClick = onRestart,
                    icon = Icons.Default.Refresh,
                    height = 48.dp,
                    modifier = Modifier.testTag("tv_toolbar_restart_button")
                )
            }

            TvAutoOutlinedButton(
                text = stringResource(R.string.action_switch_mode),
                onClick = onSwitchMode,
                icon = Icons.Default.SwapHoriz,
                height = 48.dp,
                modifier = Modifier.testTag("tv_switch_mode_button")
            )
        }
    }
}

@Composable
private fun SoloScoreLeftCard(
    solo: SoloCountdownState,
    isBust: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = DojoSurface.copy(alpha = 0.92f),
        border = BorderStroke(if (isBust) 2.5.dp else 1.5.dp, if (isBust) CrimsonBright else GoldAccent)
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShurikenIcon(player = PlayerSlot.P1, size = if (compact) 24.dp else 34.dp)
                AdaptiveText(
                    text = stringResource(R.string.solo_challenge_header_fmt, solo.startingScore),
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    color = GoldSoft
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AdaptiveText(
                    text = stringResource(R.string.solo_remaining_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                AdaptiveText(
                    text = solo.remainingScore.toString(),
                    style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                    color = if (isBust) CrimsonBright else GoldAccent,
                    minFontSize = 24.sp
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AdaptiveText(
                    text = stringResource(R.string.solo_round_start_value_fmt, solo.roundStartScore),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                AdaptiveText(
                    text = stringResource(R.string.solo_bust_count_value_fmt, solo.bustCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (solo.bustCount > 0) CrimsonBright else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SoloRoundRightCard(
    solo: SoloCountdownState,
    isLocalStandalone: Boolean,
    bannerText: UiText?,
    isBust: Boolean,
    onFireLocal: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = DojoSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, P1Accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AdaptiveText(
                    text = stringResource(R.string.solo_round_number_fmt, solo.roundNumber),
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                    color = P1Accent
                )
                Spacer(modifier = Modifier.height(6.dp))
                DartCountPips(
                    player = PlayerSlot.P1,
                    shotsFired = solo.dartInRound,
                    totalDarts = solo.dartsPerRound,
                    pipSize = if (compact) 16.dp else 24.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                AdaptiveText(
                    text = stringResource(R.string.solo_round_darts_fmt, solo.dartInRound, solo.dartsPerRound),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdaptiveText(
                    text = stringResource(R.string.solo_total_darts_value_fmt, solo.totalDartsThrown),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                val badge = when (solo.lastOutcome) {
                    SoloShotOutcome.BUST -> stringResource(R.string.solo_bust_badge)
                    SoloShotOutcome.CHECKOUT -> stringResource(R.string.solo_checkout_title)
                    else -> solo.lastPoints?.let {
                        if (it > 0) stringResource(R.string.solo_deduct_points_fmt, it) else stringResource(R.string.solo_miss_zero)
                    }
                }
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isBust) CrimsonBright.copy(alpha = 0.25f) else DojoSurfaceHigh
                    ) {
                        AdaptiveText(
                            text = badge,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isBust) Color(0xFFFFB4AB) else GoldSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (isLocalStandalone) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TvAutoButton(
                        text = stringResource(R.string.solo_action_throw_dart),
                        onClick = onFireLocal,
                        icon = Icons.Default.GpsFixed,
                        height = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tv_solo_fire_button")
                    )
                    if (!compact) {
                        AdaptiveText(
                            text = stringResource(R.string.solo_tv_aim_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (!compact && bannerText != null) {
                AdaptiveText(
                    text = bannerText.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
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
                    size = if (compact) 26.dp else 36.dp
                )
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    AdaptiveText(
                        text = if (player.slot == PlayerSlot.P1) {
                            stringResource(R.string.player_p1_label)
                        } else {
                            stringResource(R.string.player_p2_label)
                        },
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = accent
                    )
                    AdaptiveText(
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

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AdaptiveText(
                    text = player.score.toString(),
                    style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                    color = if (isWinner) GoldAccent else TextPrimary,
                    minFontSize = 24.sp
                )
                AdaptiveText(
                    text = stringResource(R.string.tv_score_unit),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DartCountPips(
                    player = player.slot,
                    shotsFired = player.shotsFired,
                    pipSize = if (compact) 16.dp else 22.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                AdaptiveText(
                    text = stringResource(
                        R.string.tv_shots_progress_fmt,
                        player.shotsFired,
                        GameRules.DARTS_PER_PLAYER
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                player.lastPoints?.let { pts ->
                    Spacer(modifier = Modifier.height(6.dp))
                    val badgeText = when {
                        pts >= 10 -> "+10 ${stringResource(R.string.tv_bullseye_label)}"
                        pts > 0 -> stringResource(R.string.tv_plus_points_fmt, pts)
                        else -> stringResource(R.string.tv_miss_label)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (pts >= 10) GoldAccent.copy(alpha = 0.2f) else DojoSurfaceHigh
                    ) {
                        AdaptiveText(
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
