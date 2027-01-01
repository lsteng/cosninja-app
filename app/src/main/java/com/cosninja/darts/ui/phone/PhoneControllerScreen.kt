package com.cosninja.darts.ui.phone

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cosninja.darts.R
import com.cosninja.darts.model.DiscoveredHost
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.model.MatchPhase
import com.cosninja.darts.model.MatchWinner
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.network.CosNinjaClient
import com.cosninja.darts.ui.components.DartCountPips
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
fun PhoneControllerScreen(
    onSwitchMode: () -> Unit,
    viewModel: PhoneControllerViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        viewModel.startDiscoveryAndSensors()
        onDispose {
            viewModel.stopDiscoveryAndSensors()
        }
    }

    BackHandler {
        viewModel.requestExitAndDisconnect()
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            PhoneTopBar(
                state = state,
                onDisconnect = viewModel::requestExitAndDisconnect,
                onSwitchMode = {
                    viewModel.requestExitAndDisconnect()
                    onSwitchMode()
                }
            )

            state.errorBanner?.let { errorMsg ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonPrimary.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, CrimsonBright),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFFFB4AB),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.connectionState !is CosNinjaClient.ConnectionState.Connected -> {
                    HostDiscoveryContent(
                        state = state,
                        onRescan = viewModel::rescanHosts,
                        onSelectHost = viewModel::connectToHost,
                        onIpChange = viewModel::onManualIpChanged,
                        onPortChange = viewModel::onManualPortChanged,
                        onManualConnect = viewModel::connectManual,
                        modifier = Modifier.weight(1f)
                    )
                }

                state.phase == MatchPhase.GAME_OVER && state.winner != null -> {
                    PhoneResultContent(
                        state = state,
                        onRestart = viewModel::requestRestart,
                        onExit = viewModel::requestExitAndDisconnect,
                        modifier = Modifier.weight(1f)
                    )
                }

                state.phase == MatchPhase.PLAYING && state.selectedSlot != null -> {
                    FlingLaunchPadContent(
                        state = state,
                        onFlingShot = viewModel::submitFlingShot,
                        modifier = Modifier.weight(1f)
                    )
                }

                else -> {
                    SlotSelectionLobbyContent(
                        state = state,
                        onJoinSlot = viewModel::joinSlot,
                        onDisconnect = viewModel::requestExitAndDisconnect,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneTopBar(
    state: PhoneControllerUiState,
    onDisconnect: () -> Unit,
    onSwitchMode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = stringResource(R.string.phone_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            val statusLabel = when (val conn = state.connectionState) {
                is CosNinjaClient.ConnectionState.Connected -> "已連線：${state.hostName} (${conn.host})"
                is CosNinjaClient.ConnectionState.Connecting -> "連線中 ${conn.host}:${conn.port}…"
                is CosNinjaClient.ConnectionState.Error -> stringResource(R.string.phone_connection_error)
                CosNinjaClient.ConnectionState.Disconnected -> "尚未連線至電視主機"
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (state.connectionState is CosNinjaClient.ConnectionState.Connected) {
                    JadeReady
                } else {
                    TextSecondary
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.connectionState is CosNinjaClient.ConnectionState.Connected) {
                IconButton(
                    onClick = onDisconnect,
                    modifier = Modifier.testTag("phone_disconnect_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = stringResource(R.string.phone_action_disconnect),
                        tint = CrimsonBright
                    )
                }
            }
            IconButton(
                onClick = onSwitchMode,
                modifier = Modifier.testTag("phone_switch_mode_button")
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
private fun HostDiscoveryContent(
    state: PhoneControllerUiState,
    onRescan: () -> Unit,
    onSelectHost: (DiscoveredHost) -> Unit,
    onIpChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onManualConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isConnecting = state.connectionState is CosNinjaClient.ConnectionState.Connecting

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // NSD Auto-Discovery Section
        Card(
            colors = CardDefaults.cardColors(containerColor = DojoSurface),
            border = BorderStroke(1.dp, DojoBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            tint = JadeReady,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.phone_discovered_hosts),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = onRescan,
                        modifier = Modifier.testTag("phone_rescan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.phone_action_rescan))
                    }
                }

                if (state.discoveredHosts.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DojoSurfaceHigh)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.isDiscovering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = JadeReady
                            )
                        }
                        Text(
                            text = if (state.isDiscovering) {
                                stringResource(R.string.phone_nsd_scanning)
                            } else {
                                stringResource(R.string.phone_nsd_empty)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.discoveredHosts.forEach { host ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = DojoSurfaceHigh,
                                border = BorderStroke(1.dp, JadeReady.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable(enabled = !isConnecting) { onSelectHost(host) }
                                    .testTag("discovered_host_${host.hostAddress}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tv,
                                            contentDescription = null,
                                            tint = GoldAccent
                                        )
                                        Column {
                                            Text(
                                                text = host.serviceName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${host.hostAddress}:${host.port}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = JadeReady
                                            )
                                        }
                                    }
                                    Text(
                                        text = "連線",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manual IP Fallback Section
        Card(
            colors = CardDefaults.cardColors(containerColor = DojoSurface),
            border = BorderStroke(1.dp, DojoBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.phone_manual_connect_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.manualIp,
                        onValueChange = onIpChange,
                        label = { Text(stringResource(R.string.phone_host_ip_label)) },
                        placeholder = { Text("192.168.1.100") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonPrimary,
                            unfocusedBorderColor = DojoBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(2f)
                            .testTag("manual_ip_input")
                    )

                    OutlinedTextField(
                        value = state.manualPort,
                        onValueChange = onPortChange,
                        label = { Text(stringResource(R.string.phone_host_port_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonPrimary,
                            unfocusedBorderColor = DojoBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_port_input")
                    )
                }

                Button(
                    onClick = onManualConnect,
                    enabled = !isConnecting,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("manual_connect_button")
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(R.string.phone_action_connect),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SlotSelectionLobbyContent(
    state: PhoneControllerUiState,
    onJoinSlot: (PlayerSlot) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.phone_choose_slot_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )

        Text(
            text = stringResource(R.string.rules_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SlotJoinCard(
                slot = PlayerSlot.P1,
                label = stringResource(R.string.player_p1_label),
                isSelected = state.selectedSlot == PlayerSlot.P1,
                isTakenByOther = state.p1Joined && state.selectedSlot != PlayerSlot.P1,
                occupantName = state.p1Name,
                onClick = { onJoinSlot(PlayerSlot.P1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("join_p1_button")
            )

            SlotJoinCard(
                slot = PlayerSlot.P2,
                label = stringResource(R.string.player_p2_label),
                isSelected = state.selectedSlot == PlayerSlot.P2,
                isTakenByOther = state.p2Joined && state.selectedSlot != PlayerSlot.P2,
                occupantName = state.p2Name,
                onClick = { onJoinSlot(PlayerSlot.P2) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("join_p2_button")
            )
        }

        if (state.selectedSlot != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DojoSurfaceHigh,
                border = BorderStroke(1.dp, JadeReady.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = JadeReady
                    )
                    Text(
                        text = stringResource(R.string.phone_waiting_host_start),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = onDisconnect,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("lobby_disconnect_button")
        ) {
            Text(text = stringResource(R.string.phone_action_disconnect))
        }
    }
}

@Composable
private fun SlotJoinCard(
    slot: PlayerSlot,
    label: String,
    isSelected: Boolean,
    isTakenByOther: Boolean,
    occupantName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (slot == PlayerSlot.P1) P1Accent else P2Accent
    val borderColor = when {
        isSelected -> GoldAccent
        isTakenByOther -> DojoBorder
        else -> accent.copy(alpha = 0.7f)
    }

    Surface(
        modifier = modifier
            .heightIn(min = 160.dp)
            .clickable(enabled = !isTakenByOther, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) DojoSurfaceHigh else DojoSurface,
        border = BorderStroke(if (isSelected) 2.5.dp else 1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShurikenIcon(player = slot, size = 48.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = accent
            )
            Text(
                text = when {
                    isSelected -> "已選擇 (${slot.code})"
                    isTakenByOther -> "${stringResource(R.string.phone_slot_taken)} · $occupantName"
                    else -> stringResource(R.string.phone_slot_available)
                },
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    isSelected -> GoldAccent
                    isTakenByOther -> TextSecondary
                    else -> JadeReady
                },
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FlingLaunchPadContent(
    state: PhoneControllerUiState,
    onFlingShot: (deltaX: Float, deltaY: Float, upwardVel: Float, width: Float, height: Float) -> Boolean,
    modifier: Modifier = Modifier
) {
    val slot = state.selectedSlot ?: PlayerSlot.P1
    val accent = if (slot == PlayerSlot.P1) P1Accent else P2Accent
    val haptic = LocalHapticFeedback.current

    var padSize by remember { mutableStateOf(IntSize(1, 1)) }
    var dragDeltaX by remember { mutableFloatStateOf(0f) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val flyOffsetAnim = remember { Animatable(0f) }
    LaunchedEffect(state.lastShotTriggerId) {
        if (state.lastShotTriggerId > 0L) {
            flyOffsetAnim.snapTo(0f)
            flyOffsetAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutLinearInEasing)
            )
            flyOffsetAnim.snapTo(0f)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Score & Shot Counter Header
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DojoSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShurikenIcon(player = slot, size = 28.dp)
                        Text(
                            text = if (slot == PlayerSlot.P1) {
                                stringResource(R.string.player_p1_label)
                            } else {
                                stringResource(R.string.player_p2_label)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                    }

                    Text(
                        text = "你 ${state.myScore} 分  vs  對手 ${state.opponentScore} 分",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldSoft
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DartCountPips(
                        player = slot,
                        shotsFired = state.myShotsFired,
                        totalDarts = state.dartsPerPlayer,
                        pipSize = 20.dp
                    )
                    Text(
                        text = "已射 ${state.myShotsFired} / ${state.dartsPerPlayer} 鏢",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }

        // Accelerometer Y Aim Telemetry Bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DojoSurfaceHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = if (state.sensorAvailable) JadeReady else GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (state.sensorAvailable) {
                            stringResource(R.string.phone_sensor_active)
                        } else {
                            stringResource(R.string.phone_sensor_unavailable)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "Y=${"%.2f".format(state.normalizedAimY)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent
                )
            }
        }

        // Interactive Upward-Fling Launch Pad
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF172033), DojoSurface, Color(0xFF0E131D))
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = if (state.canThrow) accent.copy(alpha = 0.65f) else DojoBorder,
                    shape = RoundedCornerShape(24.dp)
                )
                .onSizeChanged { padSize = it }
                .pointerInput(state.canThrow, slot) {
                    if (!state.canThrow) return@pointerInput
                    val velocityTracker = VelocityTracker()
                    var totalDx = 0f
                    var totalDy = 0f
                    detectDragGestures(
                        onDragStart = {
                            velocityTracker.resetTracking()
                            totalDx = 0f
                            totalDy = 0f
                            dragDeltaX = 0f
                            dragDeltaY = 0f
                            isDragging = true
                        },
                        onDragCancel = {
                            isDragging = false
                            dragDeltaX = 0f
                            dragDeltaY = 0f
                        },
                        onDragEnd = {
                            val velocity = velocityTracker.calculateVelocity()
                            val upwardVel = -velocity.y
                            val fired = onFlingShot(
                                totalDx,
                                totalDy,
                                upwardVel,
                                padSize.width.toFloat(),
                                padSize.height.toFloat()
                            )
                            if (fired) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            isDragging = false
                            dragDeltaX = 0f
                            dragDeltaY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                            dragDeltaX = totalDx
                            dragDeltaY = totalDy
                        }
                    )
                }
                .testTag("phone_fling_pad"),
            contentAlignment = Alignment.Center
        ) {
            // Live aim preview reticle + accelerometer pitch indicator + draggable shuriken
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val aimX = (0.5f + (dragDeltaX / (w.coerceAtLeast(1f) * 0.85f))).coerceIn(0.05f, 0.95f)
                val aimY = state.normalizedAimY.coerceIn(0.05f, 0.95f)

                // Subtle vertical aim gauge on right edge
                val gaugeX = w - 26f
                drawLine(
                    color = DojoBorder,
                    start = Offset(gaugeX, h * 0.14f),
                    end = Offset(gaugeX, h * 0.86f),
                    strokeWidth = 6f
                )
                val gaugeDotY = h * (0.14f + aimY * 0.72f)
                drawCircle(
                    color = GoldAccent,
                    radius = 10f,
                    center = Offset(gaugeX, gaugeDotY)
                )

                // Mini target reticle showing predicted landing zone (x from swipe, y from accel Y)
                val reticleCenter = Offset(w * aimX, h * (0.16f + aimY * 0.42f))
                drawCircle(
                    color = accent.copy(alpha = 0.25f),
                    radius = 34f,
                    center = reticleCenter,
                    style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                )
                drawCircle(
                    color = GoldAccent.copy(alpha = 0.85f),
                    radius = 6f,
                    center = reticleCenter
                )

                // Shuriken ready on launch pad (follows finger drag or flies off top)
                if (state.myShotsFired < state.dartsPerPlayer || flyOffsetAnim.value > 0f) {
                    val baseCenter = Offset(w * 0.5f, h * 0.72f)
                    val launchCenter = if (flyOffsetAnim.value > 0f) {
                        Offset(
                            x = baseCenter.x,
                            y = baseCenter.y - flyOffsetAnim.value * h * 0.95f
                        )
                    } else {
                        Offset(
                            x = (baseCenter.x + dragDeltaX * 0.45f).coerceIn(w * 0.15f, w * 0.85f),
                            y = (baseCenter.y + dragDeltaY * 0.35f).coerceIn(h * 0.25f, h * 0.85f)
                        )
                    }
                    val shurikenR = (w.coerceAtMost(h) * 0.15f).coerceIn(38f, 72f)
                    drawNinjaShuriken(
                        center = launchCenter,
                        radius = shurikenR * (1f - flyOffsetAnim.value * 0.4f),
                        player = slot,
                        rotationDegrees = if (flyOffsetAnim.value > 0f) {
                            flyOffsetAnim.value * 540f
                        } else if (isDragging) {
                            dragDeltaX * 0.35f
                        } else {
                            12f
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                state.lastFeedback?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GoldAccent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldSoft,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (state.canThrow) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = CrimsonBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.phone_fling_instruction),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.phone_shots_done),
                        style = MaterialTheme.typography.titleMedium,
                        color = JadeReady,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Text(
                text = stringResource(R.string.phone_fling_subhint),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 20.dp, end = 20.dp)
            )
        }
    }
}

@Composable
private fun PhoneResultContent(
    state: PhoneControllerUiState,
    onRestart: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winner = state.winner ?: MatchWinner.DRAW
    val mySlot = state.selectedSlot
    val title = when {
        winner == MatchWinner.DRAW -> stringResource(R.string.phone_result_draw)
        mySlot != null && winner.code == mySlot.code -> stringResource(R.string.phone_result_win)
        else -> stringResource(R.string.phone_result_lose)
    }

    val accentColor = when {
        winner == MatchWinner.DRAW -> GoldSoft
        mySlot != null && winner.code == mySlot.code -> GoldAccent
        else -> CrimsonBright
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DojoSurface,
            border = BorderStroke(2.dp, accentColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DojoSurfaceHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.player_p1_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = P1Accent
                            )
                            Text(
                                text = "${state.p1Score} 分",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DojoSurfaceHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.player_p2_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = P2Accent
                            )
                            Text(
                                text = "${state.p2Score} 分",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("phone_restart_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.phone_action_play_again),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("phone_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.phone_action_exit))
                }
            }
        }
    }
}
