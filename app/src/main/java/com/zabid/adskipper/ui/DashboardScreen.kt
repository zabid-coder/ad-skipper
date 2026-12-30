package com.zabid.adskipper.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabid.adskipper.hyperos.HyperOsHelper
import com.zabid.adskipper.ui.components.LiquidBackdrop
import com.zabid.adskipper.ui.components.LiquidGlassCard
import com.zabid.adskipper.ui.components.LiquidGlassSwitch
import com.zabid.adskipper.ui.components.LiquidPillButton
import com.zabid.adskipper.ui.components.LiquidStatusOrb
import com.zabid.adskipper.ui.theme.LiquidColors
import kotlin.math.roundToLong

private const val DEV_NAME = "Zabid Al Muttaki"
private const val DEV_EMAIL = "zabid.coder@gmail.com"

@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showDiagnostics by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var checklistExpanded by remember(state.system.isSetupComplete) {
        mutableStateOf(!state.system.isSetupComplete)
    }

    var sliderValue by remember { mutableFloatStateOf(state.settings.skipDelayMs.toFloat()) }
    LaunchedEffect(state.settings.skipDelayMs) {
        sliderValue = state.settings.skipDelayMs.toFloat()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeaderSection(
                isHyperOs = state.system.isHyperOsDevice,
                onOpenDiagnostics = { showDiagnostics = true }
            )

            HeroStatusCard(
                state = state,
                onMasterToggle = { viewModel.setMasterEnabled(it) }
            )

            StatsGridSection(
                adsSkipped = state.settings.adsSkippedCount,
                adsMuted = state.settings.adsMutedCount,
                shortsBlocked = state.settings.shortsBlockedCount,
                estimatedSecondsSaved = state.settings.estimatedSecondsSaved,
                onRequestReset = { showResetDialog = true }
            )

            ControlsCard(
                state = state,
                sliderValue = sliderValue,
                onSliderChange = { sliderValue = it },
                onSliderCommit = {
                    val snapped = ((sliderValue / 100f).roundToLong() * 100L).coerceIn(0L, 2000L)
                    sliderValue = snapped.toFloat()
                    viewModel.setSkipDelayMs(snapped)
                },
                onMuteToggle = { viewModel.setMuteAdsEnabled(it) },
                onSkipToggle = { viewModel.setAutoSkipEnabled(it) },
                onNoShortsToggle = { viewModel.setNoShortsEnabled(it) },
                onShortsSwipeToggle = { viewModel.setShortsAutoSwipeEnabled(it) }
            )

            HyperOsChecklistCard(
                system = state.system,
                expanded = checklistExpanded,
                onToggleExpanded = { checklistExpanded = !checklistExpanded },
                onOpenAppInfo = { HyperOsHelper.openAppInfo(context) },
                onOpenAccessibility = { HyperOsHelper.openAccessibilitySettings(context) },
                onOpenAutostart = { HyperOsHelper.openHyperOsAutostart(context) },
                onOpenBattery = { HyperOsHelper.openBatteryOptimizationSettings(context) }
            )

            DeveloperCreditFooter(
                onEmailClick = { openDeveloperEmail(context) }
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showDiagnostics) {
        DiagnosticsSheet(
            runtime = state.runtime,
            onClear = { viewModel.clearDiagnostics() },
            onDismiss = { showDiagnostics = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Color(0xF20D162D),
            titleContentColor = LiquidColors.TextPrimary,
            textContentColor = LiquidColors.TextSecondary,
            title = { Text("Reset Statistics?") },
            text = { Text("This clears your Ads Skipped, Ads Muted, Shorts Blocked, and Time Saved counters.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetStats()
                        showResetDialog = false
                    }
                ) {
                    Text("Reset", color = LiquidColors.CyanGlow, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = LiquidColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun HeaderSection(
    isHyperOs: Boolean,
    onOpenDiagnostics: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Ad Skipper",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = LiquidColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(LiquidColors.CyanGlow)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isHyperOs) "HyperOS China ROM Tuned" else "YouTube Ad & Shorts Guard",
                    fontSize = 12.sp,
                    color = LiquidColors.TextSecondary
                )
            }
        }

        LiquidPillButton(
            text = "Logs",
            icon = Icons.Rounded.History,
            accentColor = LiquidColors.CyanGlow,
            onClick = onOpenDiagnostics
        )
    }
}

@Composable
private fun HeroStatusCard(
    state: DashboardUiState,
    onMasterToggle: (Boolean) -> Unit
) {
    val isServiceReady = state.system.isAccessibilityEnabled
    val isActive = isServiceReady && state.settings.masterEnabled

    val (orbColor, orbIcon, title, subtitle) = when {
        !isServiceReady -> Quad(
            LiquidColors.AmberWarn,
            Icons.Rounded.WarningAmber,
            "Setup Required",
            "Enable Accessibility below to guard YouTube"
        )
        !state.settings.masterEnabled -> Quad(
            LiquidColors.SlatePaused,
            Icons.Rounded.PauseCircle,
            "Protection Paused",
            "Toggle on to resume muting & skipping ads"
        )
        state.runtime.isMutedByUs -> Quad(
            LiquidColors.CyanGlow,
            Icons.AutoMirrored.Rounded.VolumeOff,
            "Ad Muted",
            "Silencing ad audio and watching for Skip"
        )
        else -> Quad(
            LiquidColors.EmeraldActive,
            Icons.Rounded.VerifiedUser,
            "Active & Watching",
            if (state.settings.noShortsEnabled) {
                "Auto-mute, Auto-skip & No Shorts active"
            } else {
                "Listening quietly for YouTube ads"
            }
        )
    }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = orbColor,
        contentPadding = 20.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidStatusOrb(
                accentColor = orbColor,
                icon = orbIcon,
                isPulsing = isActive
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = LiquidColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = LiquidColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            LiquidGlassSwitch(
                checked = state.settings.masterEnabled,
                onCheckedChange = onMasterToggle,
                activeColor = orbColor
            )
        }
    }
}

@Composable
private fun StatsGridSection(
    adsSkipped: Int,
    adsMuted: Int,
    shortsBlocked: Int,
    estimatedSecondsSaved: Long,
    onRequestReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PROTECTION STATS",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = LiquidColors.TextMuted
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onRequestReset)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset stats",
                    tint = LiquidColors.TextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Reset",
                    fontSize = 11.sp,
                    color = LiquidColors.TextMuted
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatGlassTile(
                label = "Ads Skipped",
                value = adsSkipped.toString(),
                accent = LiquidColors.CyanGlow,
                modifier = Modifier.weight(1f)
            )
            StatGlassTile(
                label = "Ads Muted",
                value = adsMuted.toString(),
                accent = LiquidColors.VioletGlow,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatGlassTile(
                label = "Shorts Blocked",
                value = shortsBlocked.toString(),
                accent = LiquidColors.RoseAccent,
                modifier = Modifier.weight(1f)
            )
            StatGlassTile(
                label = "Est. Saved",
                value = formatDuration(estimatedSecondsSaved),
                accent = LiquidColors.EmeraldActive,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatGlassTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        accentColor = accent,
        contentPadding = 16.dp
    ) {
        Column {
            Text(
                text = value,
                style = TextStyle(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    color = LiquidColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = LiquidColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ControlsCard(
    state: DashboardUiState,
    sliderValue: Float,
    onSliderChange: (Float) -> Unit,
    onSliderCommit: () -> Unit,
    onMuteToggle: (Boolean) -> Unit,
    onSkipToggle: (Boolean) -> Unit,
    onNoShortsToggle: (Boolean) -> Unit,
    onShortsSwipeToggle: (Boolean) -> Unit
) {
    val controlsEnabled = state.settings.masterEnabled
    val shortsSwipeEnabled = controlsEnabled && !state.settings.noShortsEnabled
    val delayDisplayMs = ((sliderValue / 100f).roundToLong() * 100L).coerceIn(0L, 2000L)

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = LiquidColors.CyanGlow,
        contentPadding = 18.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "AD & SHORTS CONTROLS",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = LiquidColors.TextMuted
            )

            ControlToggleRow(
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                accent = LiquidColors.VioletGlow,
                title = "Mute Ads Automatically",
                subtitle = "Silences media volume during ads & restores sound after",
                checked = state.settings.muteAdsEnabled,
                enabled = controlsEnabled,
                onCheckedChange = onMuteToggle
            )

            GlassDivider()

            ControlToggleRow(
                icon = Icons.Rounded.FastForward,
                accent = LiquidColors.CyanGlow,
                title = "Auto-Skip Video Ads",
                subtitle = "Clicks Skip automatically with gesture-tap fallback",
                checked = state.settings.autoSkipEnabled,
                enabled = controlsEnabled,
                onCheckedChange = onSkipToggle
            )

            GlassDivider()

            ControlToggleRow(
                icon = Icons.Rounded.Block,
                accent = LiquidColors.RoseAccent,
                title = "No Shorts",
                subtitle = "Immediately blocks & closes YouTube Shorts when opened",
                checked = state.settings.noShortsEnabled,
                enabled = controlsEnabled,
                onCheckedChange = onNoShortsToggle
            )

            GlassDivider()

            ControlToggleRow(
                icon = Icons.Rounded.SwipeUp,
                accent = LiquidColors.CobaltGlow,
                title = "Auto-Swipe Shorts Ads",
                subtitle = if (state.settings.noShortsEnabled) {
                    "Paused while No Shorts is active"
                } else {
                    "Automatically swipes past sponsored Shorts ads"
                },
                checked = state.settings.shortsAutoSwipeEnabled && !state.settings.noShortsEnabled,
                enabled = shortsSwipeEnabled,
                onCheckedChange = onShortsSwipeToggle
            )

            GlassDivider()

            Column(modifier = Modifier.alpha(if (controlsEnabled) 1f else 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = LiquidColors.AquaSpecular,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Skip Delay",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LiquidColors.TextPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(LiquidColors.CyanGlow.copy(alpha = 0.16f))
                            .border(1.dp, LiquidColors.CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (delayDisplayMs == 0L) "Instant (0 ms)" else "$delayDisplayMs ms",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LiquidColors.AquaSpecular
                        )
                    }
                }

                Slider(
                    value = sliderValue,
                    onValueChange = onSliderChange,
                    onValueChangeFinished = onSliderCommit,
                    valueRange = 0f..2000f,
                    steps = 19,
                    enabled = controlsEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = LiquidColors.CyanGlow,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
private fun ControlToggleRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = LiquidColors.TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = LiquidColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            activeColor = accent
        )
    }
}

@Composable
private fun HyperOsChecklistCard(
    system: SystemStatus,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBattery: () -> Unit
) {
    val accent = if (system.isSetupComplete) LiquidColors.EmeraldActive else LiquidColors.AmberWarn

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = accent,
        contentPadding = 18.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (system.isSetupComplete) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (system.isSetupComplete) {
                                "HyperOS Setup Complete ✓"
                            } else {
                                "Redmi / HyperOS China ROM Setup"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = LiquidColors.TextPrimary
                        )
                        Text(
                            text = if (system.isSetupComplete) {
                                "Tap to review Autostart & Recents lock tips"
                            } else {
                                "Complete these steps so HyperOS keeps Ad Skipper running"
                            },
                            fontSize = 11.sp,
                            color = LiquidColors.TextSecondary
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle checklist",
                    tint = LiquidColors.TextSecondary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassDivider()

                    ChecklistStepRow(
                        icon = Icons.Rounded.Security,
                        title = "1. Allow Restricted Settings",
                        subtitle = "For sideloaded APK: open App Info → tap ⋮ (top-right) → Allow restricted settings.",
                        actionLabel = "App Info",
                        done = system.isAccessibilityEnabled,
                        onAction = onOpenAppInfo
                    )

                    ChecklistStepRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "2. Enable Accessibility Service",
                        subtitle = "Downloaded Apps → Ad Skipper → Turn ON.",
                        actionLabel = if (system.isAccessibilityEnabled) "Done" else "Enable",
                        done = system.isAccessibilityEnabled,
                        onAction = onOpenAccessibility
                    )

                    ChecklistStepRow(
                        icon = Icons.Rounded.PowerSettingsNew,
                        title = "3. HyperOS Autostart (自启动)",
                        subtitle = "Allow background Autostart so the service survives reboots.",
                        actionLabel = "Autostart",
                        done = false,
                        onAction = onOpenAutostart
                    )

                    ChecklistStepRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "4. Battery — No Restrictions (无限制)",
                        subtitle = "Prevents HyperOS from sleeping Ad Skipper during long videos.",
                        actionLabel = if (system.isIgnoringBatteryOptimizations) "Done" else "Battery",
                        done = system.isIgnoringBatteryOptimizations,
                        onAction = onOpenBattery
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = LiquidColors.AquaSpecular,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "5. Lock in Recents: Open Recents → long-press Ad Skipper → tap Lock so China ROM never kills it.",
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = LiquidColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistStepRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    done: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else icon,
            contentDescription = null,
            tint = if (done) LiquidColors.EmeraldActive else LiquidColors.CyanGlow,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = LiquidColors.TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = LiquidColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        LiquidPillButton(
            text = actionLabel,
            accentColor = if (done) LiquidColors.EmeraldActive else LiquidColors.CyanGlow,
            onClick = onAction
        )
    }
}

@Composable
private fun DeveloperCreditFooter(onEmailClick: () -> Unit) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentColor = LiquidColors.VioletGlow,
        contentPadding = 16.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "100% OFFLINE · ZERO NETWORK PERMISSIONS",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp,
                color = LiquidColors.TextMuted
            )
            Text(
                text = "Developed by $DEV_NAME",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = LiquidColors.TextPrimary
            )
            LiquidPillButton(
                text = DEV_EMAIL,
                icon = Icons.Rounded.Email,
                accentColor = LiquidColors.VioletGlow,
                onClick = onEmailClick
            )
        }
    }
}

@Composable
private fun GlassDivider() {
    HorizontalDivider(
        thickness = 0.8.dp,
        color = Color.White.copy(alpha = 0.09f)
    )
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

private fun formatDuration(totalSeconds: Long): String {
    if (totalSeconds < 60L) return "${totalSeconds}s"
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return if (mins < 60L) {
        "${mins}m ${secs}s"
    } else {
        val hours = mins / 60L
        val remMins = mins % 60L
        "${hours}h ${remMins}m"
    }
}

private fun openDeveloperEmail(context: Context) {
    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$DEV_EMAIL")
        putExtra(Intent.EXTRA_SUBJECT, "Ad Skipper Feedback")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(mailIntent)
    } catch (_: Exception) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Developer Email", DEV_EMAIL))
        Toast.makeText(context, "Email copied: $DEV_EMAIL", Toast.LENGTH_SHORT).show()
    }
}
