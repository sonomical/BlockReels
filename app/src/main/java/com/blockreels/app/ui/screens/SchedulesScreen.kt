// SPDX-License-Identifier: MIT
package com.blockreels.app.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blockreels.app.data.ScheduleItem
import com.blockreels.app.data.TargetAppConfig
import com.blockreels.app.state.BlockingScope
import com.blockreels.app.state.InterventionMode
import com.blockreels.app.ui.components.ExpressiveCard
import com.blockreels.app.ui.components.ExpressiveShapes
import com.blockreels.app.ui.components.ExpressiveSwitch
import com.blockreels.app.ui.components.ModeBadge
import com.blockreels.app.ui.components.PlatformAvatar
import com.blockreels.app.ui.components.ScopeBadge
import com.blockreels.app.ui.components.SectionHeader
import com.blockreels.app.ui.theme.MonoFontFamily
import com.blockreels.app.viewmodel.BlockReelsUiState
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private val ISO_DAY_LABELS = listOf(
    1 to "M",
    2 to "T",
    3 to "W",
    4 to "T",
    5 to "F",
    6 to "S",
    7 to "S"
)

private val ISO_DAY_FULL_NAMES = mapOf(
    1 to "Monday",
    2 to "Tuesday",
    3 to "Wednesday",
    4 to "Thursday",
    5 to "Friday",
    6 to "Saturday",
    7 to "Sunday"
)

private data class TimelineWindowSegment(
    val startMinute: Int,
    val endMinute: Int,
    val isLive: Boolean
)

private fun isoDayOfWeekFromCalendar(calendarDayOfWeek: Int): Int {
    return when (calendarDayOfWeek) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }
}

private fun isScheduleLiveAt(schedule: ScheduleItem, nowMillis: Long): Boolean {
    if (!schedule.isActive) return false
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val todayIso = isoDayOfWeekFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
    val yesterdayIso = if (todayIso == 1) 7 else todayIso - 1
    val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val startMin = schedule.startHour * 60 + schedule.startMinute
    val endMin = schedule.endHour * 60 + schedule.endMinute
    if (startMin == endMin) return false
    return if (endMin > startMin) {
        schedule.daysOfWeek.contains(todayIso) && nowMin in startMin until endMin
    } else {
        (schedule.daysOfWeek.contains(todayIso) && nowMin >= startMin) ||
            (schedule.daysOfWeek.contains(yesterdayIso) && nowMin < endMin)
    }
}

private fun computeTodaySegments(
    schedules: List<ScheduleItem>,
    nowMillis: Long
): List<TimelineWindowSegment> {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val todayIso = isoDayOfWeekFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
    val yesterdayIso = if (todayIso == 1) 7 else todayIso - 1
    val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val result = mutableListOf<TimelineWindowSegment>()

    schedules.filter { it.isActive }.forEach { schedule ->
        val startMin = (schedule.startHour * 60 + schedule.startMinute).coerceIn(0, 1440)
        val endMin = (schedule.endHour * 60 + schedule.endMinute).coerceIn(0, 1440)
        if (startMin == endMin) return@forEach
        if (endMin > startMin) {
            if (schedule.daysOfWeek.contains(todayIso)) {
                result.add(
                    TimelineWindowSegment(
                        startMinute = startMin,
                        endMinute = endMin,
                        isLive = nowMin in startMin until endMin
                    )
                )
            }
        } else {
            if (schedule.daysOfWeek.contains(yesterdayIso) && endMin > 0) {
                result.add(
                    TimelineWindowSegment(
                        startMinute = 0,
                        endMinute = endMin,
                        isLive = nowMin < endMin
                    )
                )
            }
            if (schedule.daysOfWeek.contains(todayIso) && startMin < 1440) {
                result.add(
                    TimelineWindowSegment(
                        startMinute = startMin,
                        endMinute = 1440,
                        isLive = nowMin >= startMin
                    )
                )
            }
        }
    }
    return result
}

private fun computeCoveredMinutes(segments: List<TimelineWindowSegment>): Int {
    if (segments.isEmpty()) return 0
    val sorted = segments.sortedBy { it.startMinute }
    var total = 0
    var currentStart = sorted.first().startMinute
    var currentEnd = sorted.first().endMinute
    for (seg in sorted.drop(1)) {
        if (seg.startMinute <= currentEnd) {
            currentEnd = maxOf(currentEnd, seg.endMinute)
        } else {
            total += (currentEnd - currentStart).coerceAtLeast(0)
            currentStart = seg.startMinute
            currentEnd = seg.endMinute
        }
    }
    total += (currentEnd - currentStart).coerceAtLeast(0)
    return total.coerceIn(0, 1440)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SchedulesScreen(
    uiState: BlockReelsUiState,
    bottomContentPadding: Dp = 24.dp,
    listState: LazyListState = rememberLazyListState(),
    navBarVisible: Boolean = true,
    onUpsertSchedule: (ScheduleItem) -> Unit,
    onToggleSchedule: (String, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onCancelQuickBoost: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingSchedule by remember { mutableStateOf<ScheduleItem?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var confirmDeleteSchedule by remember { mutableStateOf<ScheduleItem?>(null) }

    val allPackages = remember(uiState.targets) { uiState.targets.map { it.packageName }.toSet() }
    val fabExpanded by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 80
        }
    }
    val fabBottomPadding by animateDpAsState(
        targetValue = if (bottomContentPadding > 32.dp && navBarVisible) 88.dp else 8.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "schedules_fab_clearance"
    )

    val minuteBucket = uiState.nowMillis / 60_000L
    val todaySegments = remember(uiState.regularSchedules, minuteBucket) {
        computeTodaySegments(uiState.regularSchedules, uiState.nowMillis)
    }
    val anyRoutineLive = remember(todaySegments) { todaySegments.any { it.isLive } }
    val coveredMinutesToday = remember(todaySegments) { computeCoveredMinutes(todaySegments) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingSchedule = null
                    showEditorSheet = true
                },
                expanded = fabExpanded,
                icon = { Icon(Icons.Rounded.Add, contentDescription = "New Routine") },
                text = { Text("New Routine") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = fabBottomPadding)
                    .testTag("schedules_add_fab")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding + 84.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "day_timeline_hero") {
                    DayCoverageTimelineCard(
                        segments = todaySegments,
                        coveredMinutesToday = coveredMinutesToday,
                        activeCount = uiState.activeRegularSchedulesCount,
                        anyRoutineLive = anyRoutineLive,
                        focusLockActive = uiState.activeQuickBoost != null,
                        nowMillis = uiState.nowMillis,
                        onAddWorkday = {
                            onUpsertSchedule(
                                ScheduleItem(
                                    id = UUID.randomUUID().toString(),
                                    title = "Workday",
                                    isActive = true,
                                    daysOfWeek = setOf(1, 2, 3, 4, 5),
                                    startHour = 9,
                                    startMinute = 0,
                                    endHour = 17,
                                    endMinute = 0,
                                    enabledPackages = allPackages,
                                    modeOverride = InterventionMode.STRICT_BLOCK
                                )
                            )
                        },
                        onAddNight = {
                            onUpsertSchedule(
                                ScheduleItem(
                                    id = UUID.randomUUID().toString(),
                                    title = "Night",
                                    isActive = true,
                                    daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7),
                                    startHour = 22,
                                    startMinute = 30,
                                    endHour = 7,
                                    endMinute = 0,
                                    enabledPackages = allPackages,
                                    modeOverride = InterventionMode.REDIRECT_HOME
                                )
                            )
                        },
                        onAddMorning = {
                            onUpsertSchedule(
                                ScheduleItem(
                                    id = UUID.randomUUID().toString(),
                                    title = "Deep Morning",
                                    isActive = true,
                                    daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7),
                                    startHour = 6,
                                    startMinute = 0,
                                    endHour = 9,
                                    endMinute = 0,
                                    enabledPackages = allPackages,
                                    modeOverride = InterventionMode.MINDFUL_PAUSE
                                )
                            )
                        }
                    )
                }

                uiState.activeQuickBoost?.let { boost ->
                    item(key = "active_boost") {
                        val remainingMin = (((boost.expiresAtMillis ?: uiState.nowMillis) - uiState.nowMillis) / 60_000L)
                            .coerceAtLeast(1L)
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = ExpressiveShapes.Cookie4Sided,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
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
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${boost.title} · ${remainingMin}m left",
                                        style = MaterialTheme.typography.titleMediumEmphasized,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        boost.modeOverride?.let { ModeBadge(mode = it, compact = true) }
                                        boost.scopeOverride?.let { ScopeBadge(scope = it) }
                                    }
                                }
                                FilledTonalIconButton(
                                    onClick = onCancelQuickBoost,
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.testTag("schedules_cancel_boost_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Cancel Focus Session"
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.regularSchedules.isEmpty()) {
                    item(key = "empty_schedules") {
                        ExpressiveCard(shape = MaterialTheme.shapes.extraLarge) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = ExpressiveShapes.Cookie7Sided,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "No daily routines yet",
                                        style = MaterialTheme.typography.titleLargeEmphasized,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Add a quick routine above or tap New Routine to automatically tighten your shield at key hours.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "schedules_header") {
                        SectionHeader(
                            title = "Routines (${uiState.activeRegularSchedulesCount}/${uiState.regularSchedules.size} on)"
                        )
                    }
                    items(
                        items = uiState.regularSchedules,
                        key = { it.id },
                        contentType = { "schedule_card" }
                    ) { schedule ->
                        val isLiveNow = remember(schedule, minuteBucket) {
                            isScheduleLiveAt(schedule, uiState.nowMillis)
                        }
                        ScheduleRuleCard(
                            schedule = schedule,
                            isLiveNow = isLiveNow,
                            allTargets = uiState.targets,
                            onToggle = { active -> onToggleSchedule(schedule.id, active) },
                            onEdit = {
                                editingSchedule = schedule
                                showEditorSheet = true
                            },
                            onDelete = { confirmDeleteSchedule = schedule }
                        )
                    }
                }
            }
        }
    }

    confirmDeleteSchedule?.let { targetSchedule ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSchedule = null },
            title = { Text("Delete routine?") },
            text = {
                Text("\"${targetSchedule.title}\" (${targetSchedule.formattedTimeRange()}) will be permanently removed.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSchedule(targetSchedule.id)
                        confirmDeleteSchedule = null
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("schedule_confirm_delete_btn")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSchedule = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEditorSheet) {
        ScheduleEditorBottomSheet(
            initial = editingSchedule,
            allTargets = uiState.targets,
            onDismiss = { showEditorSheet = false },
            onSave = { saved ->
                onUpsertSchedule(saved)
                showEditorSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DayCoverageTimelineCard(
    segments: List<TimelineWindowSegment>,
    coveredMinutesToday: Int,
    activeCount: Int,
    anyRoutineLive: Boolean,
    focusLockActive: Boolean,
    nowMillis: Long,
    onAddWorkday: () -> Unit,
    onAddNight: () -> Unit,
    onAddMorning: () -> Unit
) {
    val cal = remember(nowMillis / 60_000L) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val nowTimeLabel = String.format(
        Locale.US,
        "%02d:%02d",
        cal.get(Calendar.HOUR_OF_DAY),
        cal.get(Calendar.MINUTE)
    )
    val isShieldedNow = focusLockActive || anyRoutineLive

    val coverageLabel = remember(coveredMinutesToday, activeCount) {
        if (coveredMinutesToday == 0) {
            if (activeCount > 0) "No windows scheduled today" else "No routines scheduled yet"
        } else {
            val h = coveredMinutesToday / 60
            val m = coveredMinutesToday % 60
            val dur = when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
            "$dur scheduled today · $activeCount active"
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val tickColor = MaterialTheme.colorScheme.outlineVariant
    val liveSegmentColor = MaterialTheme.colorScheme.primary
    val scheduledSegmentColor = MaterialTheme.colorScheme.secondary
    val needleColor = MaterialTheme.colorScheme.tertiary

    ExpressiveCard(
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isShieldedNow) "Shielded right now" else "Today's 24h Rhythm",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = coverageLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = if (isShieldedNow) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (isShieldedNow) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isShieldedNow) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.tertiary
                                )
                        )
                        Text(
                            text = if (focusLockActive) "LOCK · $nowTimeLabel" else nowTimeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Signature Bespoke 24-Hour Day Coverage Timeline Canvas
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .semantics {
                            contentDescription = "24 hour routine coverage timeline, current time $nowTimeLabel, $coverageLabel"
                        }
                        .testTag("routines_24h_timeline")
                ) {
                    val trackTop = 8.dp.toPx()
                    val trackHeight = 18.dp.toPx()
                    val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                    // Base 24h opaque track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, trackTop),
                        size = Size(size.width, trackHeight),
                        cornerRadius = corner
                    )

                    // Subtle quarter-day guide lines (06, 12, 18)
                    val tickWidth = 1.5.dp.toPx()
                    listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                        val x = size.width * frac
                        drawLine(
                            color = tickColor,
                            start = Offset(x, trackTop + 3.dp.toPx()),
                            end = Offset(x, trackTop + trackHeight - 3.dp.toPx()),
                            strokeWidth = tickWidth
                        )
                    }

                    // Active routine coverage windows
                    segments.forEach { seg ->
                        val left = (seg.startMinute / 1440f).coerceIn(0f, 1f) * size.width
                        val right = (seg.endMinute / 1440f).coerceIn(0f, 1f) * size.width
                        val segWidth = (right - left).coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            color = if (seg.isLive) liveSegmentColor else scheduledSegmentColor,
                            topLeft = Offset(left, trackTop),
                            size = Size(segWidth, trackHeight),
                            cornerRadius = corner
                        )
                    }

                    // Live "NOW" current-time needle
                    val nowX = (nowMinutes / 1440f).coerceIn(0f, 1f) * size.width
                    val needleWidth = 3.dp.toPx()
                    drawRoundRect(
                        color = needleColor,
                        topLeft = Offset((nowX - needleWidth / 2f).coerceIn(0f, size.width - needleWidth), 2.dp.toPx()),
                        size = Size(needleWidth, size.height - 4.dp.toPx()),
                        cornerRadius = CornerRadius(needleWidth / 2f, needleWidth / 2f)
                    )
                    drawCircle(
                        color = needleColor,
                        radius = 4.dp.toPx(),
                        center = Offset(nowX.coerceIn(4.dp.toPx(), size.width - 4.dp.toPx()), 4.dp.toPx())
                    )
                }

                // Crisp Mono 24h axis ticks
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("00", "06", "12", "18", "24").forEach { hourMark ->
                        Text(
                            text = hourMark,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Sleek 1-tap Routine Templates
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick templates",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTemplateButton(
                        label = "Workday 09–17",
                        icon = Icons.Rounded.WorkOutline,
                        onClick = onAddWorkday,
                        tag = "schedules_add_preset_btn"
                    )
                    QuickTemplateButton(
                        label = "Night 22:30–07",
                        icon = Icons.Rounded.Bedtime,
                        onClick = onAddNight,
                        tag = "schedules_add_night_preset_btn"
                    )
                    QuickTemplateButton(
                        label = "Morning 06–09",
                        icon = Icons.Rounded.WbSunny,
                        onClick = onAddMorning,
                        tag = "schedules_add_morning_preset_btn"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickTemplateButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScheduleRuleCard(
    schedule: ScheduleItem,
    isLiveNow: Boolean,
    allTargets: List<TargetAppConfig>,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val coveredTargets = remember(schedule.enabledPackages, allTargets) {
        if (schedule.enabledPackages.isEmpty()) {
            allTargets
        } else {
            allTargets.filter { schedule.enabledPackages.contains(it.packageName) }
        }
    }

    ExpressiveCard(
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.testTag("schedule_card_${schedule.id}"),
        containerColor = when {
            isLiveNow -> MaterialTheme.colorScheme.secondaryContainer
            schedule.isActive -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        }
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = schedule.title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = if (isLiveNow) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isLiveNow -> MaterialTheme.colorScheme.primary
                                schedule.isActive -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = when {
                                isLiveNow -> MaterialTheme.colorScheme.onPrimary
                                schedule.isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ) {
                            Text(
                                text = when {
                                    isLiveNow -> "LIVE NOW"
                                    schedule.isActive -> "Armed"
                                    else -> "Paused"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (isLiveNow) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = schedule.formattedTimeRange(),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                            color = if (isLiveNow) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                ExpressiveSwitch(
                    checked = schedule.isActive,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("schedule_switch_${schedule.id}")
                )
            }

            if (schedule.modeOverride != null || schedule.scopeOverride != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    schedule.modeOverride?.let { ModeBadge(mode = it, compact = true) }
                    schedule.scopeOverride?.let { ScopeBadge(scope = it) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ISO_DAY_LABELS.forEach { (dayNum, label) ->
                    val selected = schedule.daysOfWeek.contains(dayNum)
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    coveredTargets.take(4).forEach { target ->
                        PlatformAvatar(
                            platformKey = target.platformKey,
                            packageName = target.packageName,
                            sizeDp = 28,
                            active = schedule.isActive
                        )
                    }
                    if (coveredTargets.size > 4) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+${coveredTargets.size - 4}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (coveredTargets.size >= allTargets.size && allTargets.isNotEmpty()) {
                        Text(
                            text = "All apps",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalIconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("schedule_edit_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit schedule"
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("schedule_delete_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete schedule",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScheduleEditorBottomSheet(
    initial: ScheduleItem?,
    allTargets: List<TargetAppConfig>,
    onDismiss: () -> Unit,
    onSave: (ScheduleItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title ?: "Workday") }
    var startHour by remember { mutableIntStateOf(initial?.startHour ?: 9) }
    var startMinute by remember { mutableIntStateOf(initial?.startMinute ?: 0) }
    var endHour by remember { mutableIntStateOf(initial?.endHour ?: 17) }
    var endMinute by remember { mutableIntStateOf(initial?.endMinute ?: 0) }
    var selectedDays by remember { mutableStateOf(initial?.daysOfWeek ?: setOf(1, 2, 3, 4, 5)) }
    var selectedPackages by remember {
        mutableStateOf(initial?.enabledPackages ?: allTargets.map { it.packageName }.toSet())
    }
    var modeOverride by remember { mutableStateOf(initial?.modeOverride) }
    var scopeOverride by remember { mutableStateOf(initial?.scopeOverride) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    val startTotalMin = startHour * 60 + startMinute
    val endTotalMin = endHour * 60 + endMinute
    val isZeroLength = startTotalMin == endTotalMin
    val isOvernight = endTotalMin < startTotalMin
    val durationMinutes = if (isZeroLength) 0 else if (isOvernight) {
        (1440 - startTotalMin) + endTotalMin
    } else {
        endTotalMin - startTotalMin
    }
    val durationLabel = buildString {
        val h = durationMinutes / 60
        val m = durationMinutes % 60
        if (h > 0) append("${h}h")
        if (m > 0) {
            if (h > 0) append(" ")
            append("${m}m")
        }
        append(if (isOvernight) " · Overnight" else " · Daytime")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (initial == null) "New Schedule" else "Edit Schedule",
                style = MaterialTheme.typography.headlineSmallEmphasized
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_title_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeSlotCard(
                        label = "Start",
                        timeText = String.format("%02d:%02d", startHour, startMinute),
                        onClick = { pickingStart = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("schedule_start_time_btn")
                    )
                    TimeSlotCard(
                        label = "End",
                        timeText = String.format("%02d:%02d", endHour, endMinute),
                        onClick = { pickingEnd = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("schedule_end_time_btn")
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isZeroLength) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (isZeroLength) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isZeroLength) Icons.Rounded.WarningAmber else Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isZeroLength) {
                                "Start and end times cannot be identical"
                            } else {
                                "Window: $durationLabel"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = if (isZeroLength) MaterialTheme.typography.labelMedium.fontFamily else MonoFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Days",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayPresetPill("Weekdays", selectedDays == setOf(1, 2, 3, 4, 5)) {
                        selectedDays = setOf(1, 2, 3, 4, 5)
                    }
                    DayPresetPill("Daily", selectedDays.size == 7) {
                        selectedDays = setOf(1, 2, 3, 4, 5, 6, 7)
                    }
                    DayPresetPill("Weekends", selectedDays == setOf(6, 7)) {
                        selectedDays = setOf(6, 7)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ISO_DAY_LABELS.forEach { (dayNum, label) ->
                        val isSelected = selectedDays.contains(dayNum)
                        val fullDayName = ISO_DAY_FULL_NAMES[dayNum] ?: label
                        Surface(
                            onClick = {
                                selectedDays = if (isSelected && selectedDays.size > 1) {
                                    selectedDays - dayNum
                                } else {
                                    selectedDays + dayNum
                                }
                            },
                            shape = CircleShape,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .minimumInteractiveComponentSize()
                                .semantics {
                                    role = Role.Checkbox
                                    selected = isSelected
                                    contentDescription = "$fullDayName ${if (isSelected) "selected" else "not selected"}"
                                }
                                .testTag("schedule_day_$dayNum")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Action Override",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = modeOverride == null,
                        onClick = { modeOverride = null },
                        label = { Text("Default") },
                        modifier = Modifier.testTag("schedule_mode_default")
                    )
                    InterventionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = modeOverride == mode,
                            onClick = { modeOverride = mode },
                            label = { Text(mode.shortLabel) },
                            modifier = Modifier.testTag("schedule_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Scope Override",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = scopeOverride == null,
                        onClick = { scopeOverride = null },
                        label = { Text("Default") },
                        modifier = Modifier.testTag("schedule_scope_default")
                    )
                    BlockingScope.entries.forEach { scope ->
                        FilterChip(
                            selected = scopeOverride == scope,
                            onClick = { scopeOverride = scope },
                            label = { Text(scope.displayName) },
                            modifier = Modifier.testTag("schedule_scope_${scope.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Targets (${selectedPackages.size}/${allTargets.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allTargets.forEach { target ->
                        val checked = selectedPackages.contains(target.packageName)
                        FilterChip(
                            selected = checked,
                            onClick = {
                                selectedPackages = if (checked) {
                                    selectedPackages - target.packageName
                                } else {
                                    selectedPackages + target.packageName
                                }
                            },
                            leadingIcon = {
                                PlatformAvatar(
                                    platformKey = target.platformKey,
                                    packageName = target.packageName,
                                    sizeDp = 20,
                                    active = checked
                                )
                            },
                            label = { Text(target.displayName) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSave(
                            ScheduleItem(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                title = title.trim().ifEmpty { "Schedule" },
                                isActive = initial?.isActive ?: true,
                                daysOfWeek = selectedDays,
                                startHour = startHour,
                                startMinute = startMinute,
                                endHour = endHour,
                                endMinute = endMinute,
                                enabledPackages = selectedPackages,
                                modeOverride = modeOverride,
                                scopeOverride = scopeOverride
                            )
                        )
                    },
                    enabled = !isZeroLength && selectedDays.isNotEmpty(),
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.testTag("schedule_save_btn")
                ) {
                    Text("Save")
                }
            }
        }
    }

    if (pickingStart) {
        val state = rememberTimePickerState(initialHour = startHour, initialMinute = startMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingStart = false },
            title = { Text("Start Time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(
                    onClick = {
                        startHour = state.hour
                        startMinute = state.minute
                        pickingStart = false
                    },
                    shapes = ButtonDefaults.shapes()
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = false }) { Text("Cancel") }
            }
        )
    }

    if (pickingEnd) {
        val state = rememberTimePickerState(initialHour = endHour, initialMinute = endMinute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingEnd = false },
            title = { Text("End Time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(
                    onClick = {
                        endHour = state.hour
                        endMinute = state.minute
                        pickingEnd = false
                    },
                    shapes = ButtonDefaults.shapes()
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { pickingEnd = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TimeSlotCard(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun DayPresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .heightIn(min = 36.dp)
            .minimumInteractiveComponentSize()
            .semantics { this.selected = selected }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
