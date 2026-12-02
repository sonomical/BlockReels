// SPDX-License-Identifier: MIT
package com.blockreels.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blockreels.app.data.ActiveAllowanceItem
import com.blockreels.app.data.DayCountPoint
import com.blockreels.app.data.HistoryRecord
import com.blockreels.app.data.ProtectionStatus
import com.blockreels.app.data.ScheduleItem
import com.blockreels.app.data.TargetAppConfig
import com.blockreels.app.state.BlockingScope
import com.blockreels.app.state.InterventionMode
import com.blockreels.app.ui.components.AccessibilityDisclosureDialog
import com.blockreels.app.ui.components.ExpressiveCard
import com.blockreels.app.ui.components.ExpressiveShapes
import com.blockreels.app.ui.components.ExpressiveSwitch
import com.blockreels.app.ui.components.ModeBadge
import com.blockreels.app.ui.components.NumberInputDialog
import com.blockreels.app.ui.components.PlatformAvatar
import com.blockreels.app.ui.components.SectionHeader
import com.blockreels.app.ui.components.formatDurationMinutes
import com.blockreels.app.ui.components.formatRelativeTime
import com.blockreels.app.ui.theme.MonoFontFamily
import com.blockreels.app.viewmodel.BlockReelsUiState

@Composable
fun DashboardScreen(
    uiState: BlockReelsUiState,
    bottomContentPadding: Dp = 24.dp,
    listState: LazyListState = rememberLazyListState(),
    onToggleMaster: (Boolean) -> Unit,
    onToggleTargetApp: (String, Boolean) -> Unit,
    onStartQuickBoost: (Int, InterventionMode) -> Unit,
    onCancelQuickBoost: () -> Unit,
    onRevokeAllowance: (String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onNavigateToEngine: () -> Unit,
    onNavigateToSchedules: () -> Unit = {},
    onNavigateToStats: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showDisclosure by remember { mutableStateOf(false) }

    if (showDisclosure) {
        AccessibilityDisclosureDialog(
            onDismiss = { showDisclosure = false },
            onContinueToSettings = {
                showDisclosure = false
                onOpenAccessibilitySettings()
            }
        )
    }

    val batteryRestricted = uiState.systemHealth.accessibilityEnabled &&
        !uiState.systemHealth.batteryOptimizationIgnored

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Monumental Shield Ritual Hero (Single unmistakable focal point: Status + Time Reclaimed Today)
            item(key = "shield_ritual_hero") {
                ShieldRitualHero(
                    uiState = uiState,
                    onToggleMaster = onToggleMaster,
                    onEnableAccessibilityClick = { showDisclosure = true },
                    onOpenImpact = onNavigateToStats,
                    onOpenRules = onNavigateToEngine,
                    onOpenRoutines = onNavigateToSchedules
                )
            }

            // 2. Conditional Battery Advisory (only shown if battery optimization can kill the service)
            if (batteryRestricted) {
                item(key = "battery_advisory") {
                    BatteryAdvisoryBanner(onOpenSettings = onNavigateToSettings)
                }
            }

            // 3. Active Temporary Passes (only when a pass is currently ticking)
            if (uiState.activeAllowances.isNotEmpty()) {
                item(key = "active_passes") {
                    ActivePassesStrip(
                        allowances = uiState.activeAllowances,
                        onRevoke = onRevokeAllowance
                    )
                }
            }

            // 4. Instant Focus Session Launcher / Live Countdown
            item(key = "focus_session") {
                FocusSessionStrip(
                    activeBoost = uiState.activeQuickBoost,
                    nowMillis = uiState.nowMillis,
                    onStartBoost = onStartQuickBoost,
                    onCancelBoost = onCancelQuickBoost
                )
            }

            // 5. Horizontal Quick-Shield App Dock (1-tap arm/disarm without vertical bloat)
            item(key = "quick_shield_dock") {
                QuickShieldAppDock(
                    targets = uiState.targets,
                    enabledCount = uiState.enabledTargetsCount,
                    onToggleTarget = onToggleTargetApp,
                    onOpenAllRules = onNavigateToEngine
                )
            }

            // 6. Calm Daily Digest & Last Interception Card (replaces 4 duplicated KPI/chart/log blocks)
            item(key = "daily_digest") {
                DailyDigestCard(
                    series = uiState.analytics.dailySeries,
                    blocksLast7Days = uiState.blocksLast7Days,
                    streakDays = uiState.analytics.streakDays,
                    latestRecord = uiState.history.firstOrNull(),
                    nowMillis = uiState.nowMillis,
                    onOpenImpact = onNavigateToStats
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShieldRitualHero(
    uiState: BlockReelsUiState,
    onToggleMaster: (Boolean) -> Unit,
    onEnableAccessibilityClick: () -> Unit,
    onOpenImpact: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenRoutines: () -> Unit
) {
    val status = uiState.protectionStatus
    val settings = uiState.settings
    val analytics = uiState.analytics
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()

    val containerColor by animateColorAsState(
        targetValue = when (status) {
            ProtectionStatus.PROTECTED -> MaterialTheme.colorScheme.primaryContainer
            ProtectionStatus.PAUSED -> MaterialTheme.colorScheme.surfaceContainerHigh
            ProtectionStatus.PERMISSION_NEEDED -> MaterialTheme.colorScheme.tertiaryContainer
        },
        animationSpec = effectsSpec,
        label = "ritual_hero_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when (status) {
            ProtectionStatus.PROTECTED -> MaterialTheme.colorScheme.onPrimaryContainer
            ProtectionStatus.PAUSED -> MaterialTheme.colorScheme.onSurface
            ProtectionStatus.PERMISSION_NEEDED -> MaterialTheme.colorScheme.onTertiaryContainer
        },
        animationSpec = effectsSpec,
        label = "ritual_hero_fg"
    )
    val emblemContainer by animateColorAsState(
        targetValue = when (status) {
            ProtectionStatus.PROTECTED -> MaterialTheme.colorScheme.primary
            ProtectionStatus.PAUSED -> MaterialTheme.colorScheme.surfaceContainerHighest
            ProtectionStatus.PERMISSION_NEEDED -> MaterialTheme.colorScheme.tertiary
        },
        animationSpec = effectsSpec,
        label = "ritual_emblem_bg"
    )
    val emblemContent by animateColorAsState(
        targetValue = when (status) {
            ProtectionStatus.PROTECTED -> MaterialTheme.colorScheme.onPrimary
            ProtectionStatus.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
            ProtectionStatus.PERMISSION_NEEDED -> MaterialTheme.colorScheme.onTertiary
        },
        animationSpec = effectsSpec,
        label = "ritual_emblem_fg"
    )

    val emblemShape = when (status) {
        ProtectionStatus.PROTECTED -> ExpressiveShapes.Cookie9Sided
        ProtectionStatus.PAUSED -> ExpressiveShapes.Pill
        ProtectionStatus.PERMISSION_NEEDED -> ExpressiveShapes.Slanted
    }

    val eyebrowText = when (status) {
        ProtectionStatus.PROTECTED -> if (settings.strictMode) "STRICT LOCK ACTIVE" else "SHIELD ACTIVE"
        ProtectionStatus.PAUSED -> "SHIELD PAUSED"
        ProtectionStatus.PERMISSION_NEEDED -> "SETUP REQUIRED"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_protection_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar inside Hero: Status Eyebrow + Master Shield Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(emblemContainer)
                    )
                    Text(
                        text = eyebrowText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ExpressiveSwitch(
                    checked = settings.masterEnabled,
                    onCheckedChange = onToggleMaster,
                    modifier = Modifier.testTag("dashboard_master_switch")
                )
            }

            // Editorial Focal Centerpiece: Monumental Reclaimed Time + Sculpted Shield Emblem
            Surface(
                onClick = onOpenImpact,
                shape = MaterialTheme.shapes.large,
                color = Color.Transparent,
                contentColor = contentColor
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (status == ProtectionStatus.PERMISSION_NEEDED) {
                            Text(
                                text = "Turn on live shield",
                                style = MaterialTheme.typography.headlineMediumEmphasized,
                                color = contentColor
                            )
                            Text(
                                text = "Grant Accessibility access so BlockReels can block short feeds locally.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor
                            )
                        } else {
                            Text(
                                text = formatDurationMinutes(analytics.minutesSavedToday),
                                style = MaterialTheme.typography.displayMediumEmphasized.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = if (analytics.blocksToday > 0) {
                                "reclaimed today · ${analytics.blocksToday} ${if (analytics.blocksToday == 1) "trap" else "traps"} stopped"
                            } else {
                                "reclaimed today · standing guard quietly"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = emblemShape,
                        color = emblemContainer,
                        contentColor = emblemContent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (status) {
                                    ProtectionStatus.PROTECTED -> Icons.Rounded.VerifiedUser
                                    ProtectionStatus.PAUSED -> Icons.Rounded.PauseCircle
                                    ProtectionStatus.PERMISSION_NEEDED -> Icons.Rounded.WarningAmber
                                },
                                contentDescription = eyebrowText,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Action Bar inside Hero
            if (status == ProtectionStatus.PERMISSION_NEEDED) {
                Button(
                    onClick = onEnableAccessibilityClick,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("dashboard_enable_accessibility_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enable Accessibility Service")
                }
            } else {
                val activeMode = if (settings.strictMode) InterventionMode.STRICT_BLOCK else settings.globalMode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenRules,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_hero_rules_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${activeMode.shortLabel} · ${settings.defaultContentPolicy.shortLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenRoutines,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_hero_routines_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${uiState.activeRegularSchedulesCount} on",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryAdvisoryBanner(onOpenSettings: () -> Unit) {
    Surface(
        onClick = onOpenSettings,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("dashboard_battery_advisory")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Allow unrestricted battery",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Keeps the shield running reliably in the background.",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open Settings",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActivePassesStrip(
    allowances: List<ActiveAllowanceItem>,
    onRevoke: (String) -> Unit
) {
    ExpressiveCard(
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Active Passes",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            allowances.forEach { pass ->
                val remMin = (pass.remainingMillis / 60_000L).coerceAtLeast(1L)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlatformAvatar(
                        platformKey = pass.platformKey,
                        packageName = pass.packageName,
                        sizeDp = 36
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pass.appLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${remMin}m remaining",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    FilledTonalButton(
                        onClick = { onRevoke(pass.packageName) },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TimerOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Revoke")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FocusSessionStrip(
    activeBoost: ScheduleItem?,
    nowMillis: Long,
    onStartBoost: (Int, InterventionMode) -> Unit,
    onCancelBoost: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val boostModes = remember {
        listOf(
            InterventionMode.STRICT_BLOCK,
            InterventionMode.REDIRECT_HOME,
            InterventionMode.MINDFUL_PAUSE
        )
    }
    var selectedBoostMode by remember { mutableStateOf(InterventionMode.STRICT_BLOCK) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }

    if (activeBoost != null) {
        val remainingMin = (((activeBoost.expiresAtMillis ?: nowMillis) - nowMillis) / 60_000L)
            .coerceAtLeast(1L)
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = ExpressiveShapes.Cookie4Sided,
                    color = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activeBoost.title,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${remainingMin}m left · ${(activeBoost.modeOverride ?: InterventionMode.STRICT_BLOCK).displayName}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalIconButton(
                    onClick = onCancelBoost,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("dashboard_cancel_boost_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "End Focus Session"
                    )
                }
            }
        }
    } else {
        ExpressiveCard(shape = MaterialTheme.shapes.extraLarge) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Focus Session",
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Compact 1-tap mode cycler pill (keeps card sleek & fast)
                    val modeLabel = when (selectedBoostMode) {
                        InterventionMode.STRICT_BLOCK -> "Strict"
                        InterventionMode.REDIRECT_HOME -> "Home Exit"
                        else -> "Mindful"
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextIdx = (boostModes.indexOf(selectedBoostMode) + 1) % boostModes.size
                            selectedBoostMode = boostModes[nextIdx]
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("quick_boost_mode_cycle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Mode: $modeLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Single-row instant duration launch strip + Custom
                val presets = remember { listOf(15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h") }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    presets.forEach { (minutes, label) ->
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStartBoost(minutes, selectedBoostMode)
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quick_boost_${minutes}_chip")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { showCustomDurationDialog = true },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_boost_custom_btn")
                    ) {
                        Text(
                            text = "More",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (showCustomDurationDialog) {
            NumberInputDialog(
                title = "Focus Session Duration",
                initialValue = 45,
                range = 5..480,
                unitPluralLabel = "minutes",
                quickPresets = listOf(10, 20, 45, 90, 180, 240),
                presetLabel = { mins ->
                    if (mins >= 60 && mins % 60 == 0) "${mins / 60}h" else "${mins}m"
                },
                confirmLabel = "Start Lock",
                onDismiss = { showCustomDurationDialog = false },
                onConfirm = { picked ->
                    showCustomDurationDialog = false
                    onStartBoost(picked, selectedBoostMode)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickShieldAppDock(
    targets: List<TargetAppConfig>,
    enabledCount: Int,
    onToggleTarget: (String, Boolean) -> Unit,
    onOpenAllRules: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Guarded Apps ($enabledCount/${targets.size})",
            trailing = {
                TextButton(
                    onClick = onOpenAllRules,
                    modifier = Modifier.testTag("dashboard_manage_apps_btn")
                ) {
                    Text("Rules")
                }
            }
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = targets,
                key = { it.packageName }
            ) { target ->
                val enabled = target.isEnabled
                val cardColor by animateColorAsState(
                    targetValue = if (enabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "dock_tile_bg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (enabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "dock_tile_fg"
                )

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleTarget(target.packageName, !enabled)
                    },
                    shape = MaterialTheme.shapes.extraLarge,
                    color = cardColor,
                    contentColor = fgColor,
                    modifier = Modifier
                        .width(104.dp)
                        .heightIn(min = 108.dp)
                        .semantics {
                            role = Role.Switch
                            selected = enabled
                            contentDescription = "${target.displayName}, ${if (enabled) "guarded" else "off"}"
                        }
                        .testTag("quick_toggle_${target.packageName}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            PlatformAvatar(
                                platformKey = target.platformKey,
                                packageName = target.packageName,
                                sizeDp = 42,
                                active = enabled,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (enabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = target.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (target.scope == BlockingScope.ENTIRE_APP) "Full" else target.feedName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (enabled) fgColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DailyDigestCard(
    series: List<DayCountPoint>,
    blocksLast7Days: Int,
    streakDays: Int,
    latestRecord: HistoryRecord?,
    nowMillis: Long,
    onOpenImpact: () -> Unit
) {
    Surface(
        onClick = onOpenImpact,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_daily_digest_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Row: 7-Day Momentum + Inline Sparkline + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Weekly Momentum",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${streakDays}d streak",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = "· $blocksLast7Days blocked",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact 7-day inline sparkline
                if (series.isNotEmpty()) {
                    val maxCount = remember(series) { (series.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1) }
                    val activeBarColor = MaterialTheme.colorScheme.primary
                    val normalBarColor = MaterialTheme.colorScheme.secondary
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

                    Canvas(
                        modifier = Modifier
                            .width(78.dp)
                            .height(30.dp)
                    ) {
                        val count = series.size.coerceAtLeast(1)
                        val slotWidth = size.width / count
                        val barWidth = (slotWidth * 0.52f).coerceAtMost(7.dp.toPx())
                        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                        series.forEachIndexed { index, point ->
                            val left = index * slotWidth + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(left, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = radius
                            )
                            val fraction = (point.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                            val barHeight = if (point.count > 0) {
                                (size.height * fraction).coerceAtLeast(6.dp.toPx())
                            } else 0f
                            if (barHeight > 0f) {
                                drawRoundRect(
                                    color = if (point.isToday) activeBarColor else normalBarColor,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Impact",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)

            // Bottom Row: Single Latest Event (no noisy full log duplicated on Home)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (latestRecord != null) {
                    PlatformAvatar(
                        platformKey = latestRecord.platformKey,
                        packageName = latestRecord.packageName,
                        sizeDp = 30
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Last blocked: ${latestRecord.appLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatRelativeTime(latestRecord.timestampMillis, nowMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ModeBadge(mode = latestRecord.interventionMode, compact = true)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "All clear — interceptions appear here as soon as a short feed is blocked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
