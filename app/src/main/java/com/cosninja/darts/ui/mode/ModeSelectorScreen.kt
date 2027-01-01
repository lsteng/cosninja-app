package com.cosninja.darts.ui.mode

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cosninja.darts.R
import com.cosninja.darts.model.AppMode
import com.cosninja.darts.model.PlayerSlot
import com.cosninja.darts.ui.components.ShurikenIcon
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
fun ModeSelectorScreen(
    detectedDefaultMode: AppMode,
    onSelectMode: (AppMode) -> Unit
) {
    val tvFocusRequester = remember { FocusRequester() }
    val phoneFocusRequester = remember { FocusRequester() }

    LaunchedEffect(detectedDefaultMode) {
        runCatching {
            if (detectedDefaultMode == AppMode.TV_HOST) {
                tvFocusRequester.requestFocus()
            } else {
                phoneFocusRequester.requestFocus()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF171F30), ObsidianBg, ObsidianDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Ninja Dojo Emblem Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ShurikenIcon(player = PlayerSlot.P1, size = 34.dp, rotationDegrees = -12f)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.mode_selector_subtitle),
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldSoft,
                        textAlign = TextAlign.Center
                    )
                }
                ShurikenIcon(player = PlayerSlot.P2, size = 34.dp, rotationDegrees = 12f)
            }

            // Auto-detection status pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DojoSurfaceHigh,
                border = BorderStroke(1.dp, JadeReady.copy(alpha = 0.55f))
            ) {
                Text(
                    text = if (detectedDefaultMode == AppMode.TV_HOST) {
                        stringResource(R.string.mode_auto_hint_tv)
                    } else {
                        stringResource(R.string.mode_auto_hint_phone)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = JadeReady,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            }

            // Adaptive Dual-Mode Cards (side-by-side on TV/tablets, stacked on phones)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wideLayout = maxWidth >= 620.dp
                if (wideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        ModeOptionCard(
                            title = stringResource(R.string.mode_tv_host_title),
                            description = stringResource(R.string.mode_tv_host_desc),
                            icon = Icons.Default.Tv,
                            accent = CrimsonBright,
                            isDefault = detectedDefaultMode == AppMode.TV_HOST,
                            focusRequester = tvFocusRequester,
                            onClick = { onSelectMode(AppMode.TV_HOST) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_tv_host_card")
                        )

                        ModeOptionCard(
                            title = stringResource(R.string.mode_phone_controller_title),
                            description = stringResource(R.string.mode_phone_controller_desc),
                            icon = Icons.Default.Smartphone,
                            accent = P1Accent,
                            isDefault = detectedDefaultMode == AppMode.PHONE_CONTROLLER,
                            focusRequester = phoneFocusRequester,
                            onClick = { onSelectMode(AppMode.PHONE_CONTROLLER) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_phone_controller_card")
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ModeOptionCard(
                            title = stringResource(R.string.mode_phone_controller_title),
                            description = stringResource(R.string.mode_phone_controller_desc),
                            icon = Icons.Default.Smartphone,
                            accent = P1Accent,
                            isDefault = detectedDefaultMode == AppMode.PHONE_CONTROLLER,
                            focusRequester = phoneFocusRequester,
                            onClick = { onSelectMode(AppMode.PHONE_CONTROLLER) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mode_phone_controller_card")
                        )

                        ModeOptionCard(
                            title = stringResource(R.string.mode_tv_host_title),
                            description = stringResource(R.string.mode_tv_host_desc),
                            icon = Icons.Default.Tv,
                            accent = CrimsonBright,
                            isDefault = detectedDefaultMode == AppMode.TV_HOST,
                            focusRequester = tvFocusRequester,
                            onClick = { onSelectMode(AppMode.TV_HOST) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mode_tv_host_card")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.rules_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    isDefault: Boolean,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        isFocused -> GoldAccent
        isDefault -> accent.copy(alpha = 0.85f)
        else -> DojoBorder
    }

    Surface(
        modifier = modifier
            .heightIn(min = 196.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = if (isFocused) DojoSurfaceHigh else DojoSurface,
        border = BorderStroke(if (isFocused) 3.dp else 1.5.dp, borderColor),
        tonalElevation = if (isFocused) 8.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(30.dp)
                    )
                }

                if (isDefault) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CrimsonPrimary.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, GoldAccent)
                    ) {
                        Text(
                            text = stringResource(R.string.mode_default_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldSoft,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
