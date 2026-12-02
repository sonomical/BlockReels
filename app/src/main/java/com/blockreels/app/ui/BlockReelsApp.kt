// SPDX-License-Identifier: MIT
package com.blockreels.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blockreels.app.data.ProtectionStatus
import com.blockreels.app.ui.components.FloatingBottomNavBar
import com.blockreels.app.ui.components.FloatingNavDestination
import com.blockreels.app.ui.screens.AppBlockerScreen
import com.blockreels.app.ui.screens.DashboardScreen
import com.blockreels.app.ui.screens.MindfulnessPreviewScreen
import com.blockreels.app.ui.screens.OnboardingScreen
import com.blockreels.app.ui.screens.PinSetupScreen
import com.blockreels.app.ui.screens.PinVerifyDialog
import com.blockreels.app.ui.screens.SchedulesScreen
import com.blockreels.app.ui.screens.SettingsScreen
import com.blockreels.app.ui.screens.StatisticsScreen
import com.blockreels.app.ui.theme.BlockReelsTheme
import com.blockreels.app.viewmodel.BlockReelsViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class MainTab(
    val title: String,
    val navLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    SHIELD("BlockReels", "Home", Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_dashboard"),
    ENGINE("Blocker", "Blocker", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_apps"),
    SCHEDULES("Schedules", "Schedules", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_schedules"),
    ACTIVITY("Insights", "Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats")
}

private enum class SubScreen {
    NONE,
    SETTINGS,
    MINDFUL_PREVIEW,
    PIN_SETUP
}

private data class PendingPinAction(
    val title: String,
    val subtitle: String,
    val onAuthorized: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlockReelsApp(viewModel: BlockReelsViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    // Real tab navigation history back stack (Home is always the root)
    val tabBackStack = remember { mutableStateListOf(MainTab.SHIELD) }
    val selectedTab = tabBackStack.lastOrNull() ?: MainTab.SHIELD
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }
    var pendingPinAction by remember { mutableStateOf<PendingPinAction?>(null) }

    // Hoisted per-tab LazyListStates: preserves scroll position across tab switches & enables re-tap scroll-to-top
    val shieldListState = rememberLazyListState()
    val engineListState = rememberLazyListState()
    val schedulesListState = rememberLazyListState()
    val statsListState = rememberLazyListState()

    val activeListState: LazyListState = when (selectedTab) {
        MainTab.SHIELD -> shieldListState
        MainTab.ENGINE -> engineListState
        MainTab.SCHEDULES -> schedulesListState
        MainTab.ACTIVITY -> statsListState
    }

    // Smooth scroll-aware FloatingBottomNavBar reveal/hide
    var navBarVisible by remember { mutableStateOf(true) }
    LaunchedEffect(activeListState) {
        navBarVisible = true
        var previousIndex = activeListState.firstVisibleItemIndex
        var previousOffset = activeListState.firstVisibleItemScrollOffset
        snapshotFlow { activeListState.firstVisibleItemIndex to activeListState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                if (index == 0 && offset < 40) {
                    navBarVisible = true
                } else {
                    val scrollingDown = index > previousIndex ||
                        (index == previousIndex && offset > previousOffset + 24)
                    val scrollingUp = index < previousIndex ||
                        (index == previousIndex && offset < previousOffset - 24)
                    if (scrollingDown) {
                        navBarVisible = false
                    } else if (scrollingUp) {
                        navBarVisible = true
                    }
                }
                previousIndex = index
                previousOffset = offset
            }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemHealth()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateToTab: (MainTab) -> Unit = remember(tabBackStack, coroutineScope, haptics) {
        { target ->
            val current = tabBackStack.lastOrNull() ?: MainTab.SHIELD
            if (current == target && subScreen == SubScreen.NONE) {
                // Re-tapping active tab smoothly scrolls to top
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val targetState = when (target) {
                    MainTab.SHIELD -> shieldListState
                    MainTab.ENGINE -> engineListState
                    MainTab.SCHEDULES -> schedulesListState
                    MainTab.ACTIVITY -> statsListState
                }
                coroutineScope.launch { targetState.animateScrollToItem(0) }
                navBarVisible = true
            } else {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                subScreen = SubScreen.NONE
                tabBackStack.removeAll { it == target }
                if (target == MainTab.SHIELD) {
                    tabBackStack.clear()
                }
                tabBackStack.add(target)
                navBarVisible = true
            }
        }
    }

    // Walk back cleanly through real tab history before exiting
    BackHandler(enabled = subScreen == SubScreen.NONE && tabBackStack.size > 1) {
        tabBackStack.removeAt(tabBackStack.lastIndex)
        navBarVisible = true
    }

    val guardWithPinIfNeeded: (String, String, () -> Unit) -> Unit = remember(viewModel) {
        { title, subtitle, action ->
            if (viewModel.uiState.value.settings.pinProtected) {
                pendingPinAction = PendingPinAction(title, subtitle, action)
            } else {
                action()
            }
        }
    }

    val onToggleMaster: (Boolean) -> Unit = remember(viewModel) {
        { enable ->
            if (!enable) {
                guardWithPinIfNeeded(
                    "Pause Shield?",
                    "Enter PIN to pause protection."
                ) { viewModel.toggleMasterProtection(false) }
            } else {
                viewModel.toggleMasterProtection(true)
            }
        }
    }

    val onToggleTargetGuarded: (String, Boolean) -> Unit = remember(viewModel) {
        { pkg, enable ->
            if (!enable) {
                guardWithPinIfNeeded(
                    "Disable Rule?",
                    "Enter PIN to relax blocking for this app."
                ) { viewModel.toggleTargetApp(pkg, false) }
            } else {
                viewModel.toggleTargetApp(pkg, true)
            }
        }
    }

    val onCancelQuickBoostGuarded: () -> Unit = remember(viewModel) {
        {
            guardWithPinIfNeeded(
                "Cancel Focus Lock?",
                "Enter PIN to end Focus Lock early."
            ) { viewModel.cancelQuickBoost() }
        }
    }

    val onApplyPolicyAndGoalsToAll = remember(viewModel) {
        { policy: com.blockreels.app.state.ContentBlockPolicy, hide: Boolean, reelsGoal: Int, feedGoal: Int ->
            viewModel.applyBlockingPolicyAndGoalsToAllApps(
                policy = policy,
                requestHide = hide,
                reelsGoalMinutes = reelsGoal,
                feedGoalMinutes = feedGoal
            )
        }
    }

    val onApplyOnboardingPolicy: () -> Unit = remember(viewModel) {
        {
            val s = viewModel.uiState.value.settings
            viewModel.applyBlockingPolicyAndGoalsToAllApps(
                policy = s.defaultContentPolicy,
                requestHide = s.defaultRequestHideSurfaces,
                reelsGoalMinutes = s.defaultReelsGoalMinutes,
                feedGoalMinutes = s.defaultFeedGoalMinutes,
                enableAllApps = false
            )
        }
    }

    val onToggleScheduleGuarded: (String, Boolean) -> Unit = remember(viewModel) {
        { id, active ->
            if (!active) {
                guardWithPinIfNeeded(
                    "Pause Schedule?",
                    "Enter PIN to pause this schedule."
                ) { viewModel.toggleSchedule(id, false) }
            } else {
                viewModel.toggleSchedule(id, true)
            }
        }
    }

    val onDeleteScheduleGuarded: (String) -> Unit = remember(viewModel) {
        { id ->
            guardWithPinIfNeeded(
                "Delete Schedule?",
                "Enter PIN to delete this schedule."
            ) { viewModel.deleteSchedule(id) }
        }
    }

    val onToggleStrictModeGuarded: (Boolean) -> Unit = remember(viewModel) {
        { enable ->
            if (!enable) {
                guardWithPinIfNeeded(
                    "Disable Strict Lock?",
                    "Enter PIN to re-enable hold-to-pass."
                ) { viewModel.setStrictMode(false) }
            } else {
                viewModel.setStrictMode(true)
            }
        }
    }

    val onRequestDisablePinGuarded: () -> Unit = remember(viewModel) {
        {
            guardWithPinIfNeeded(
                "Remove PIN Lock?",
                "Enter your current 4-digit PIN."
            ) { viewModel.disablePinLock() }
        }
    }

    val onNavigateToEngine: () -> Unit = remember(navigateToTab) { { navigateToTab(MainTab.ENGINE) } }
    val onNavigateToSchedules: () -> Unit = remember(navigateToTab) { { navigateToTab(MainTab.SCHEDULES) } }
    val onNavigateToStats: () -> Unit = remember(navigateToTab) { { navigateToTab(MainTab.ACTIVITY) } }
    val onNavigateToSettings: () -> Unit = remember(haptics) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            subScreen = SubScreen.SETTINGS
        }
    }
    val onOpenBlockMessageScreen: () -> Unit = remember(haptics) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            subScreen = SubScreen.MINDFUL_PREVIEW
        }
    }
    val onRequestPinSetup: () -> Unit = remember(haptics) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            subScreen = SubScreen.PIN_SETUP
        }
    }
    val onCloseSubScreen: () -> Unit = remember {
        {
            subScreen = if (subScreen == SubScreen.PIN_SETUP) SubScreen.SETTINGS else SubScreen.NONE
        }
    }
    val onShowMessage: (String) -> Unit = remember(coroutineScope, snackbarHostState) {
        { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } }
    }
    val onSelectBottomDestination: (FloatingNavDestination) -> Unit = remember(navigateToTab) {
        { dest -> navigateToTab(MainTab.valueOf(dest.id)) }
    }

    val accessibilityMissing = !uiState.systemHealth.accessibilityEnabled
    val focusOrScheduleActive = uiState.activeQuickBoost != null || uiState.activeRegularSchedulesCount > 0

    val navDestinations = remember(accessibilityMissing, focusOrScheduleActive) {
        MainTab.entries.map { tab ->
            FloatingNavDestination(
                id = tab.name,
                label = tab.navLabel,
                selectedIcon = tab.selectedIcon,
                unselectedIcon = tab.unselectedIcon,
                testTag = tab.tag,
                badgeDot = when (tab) {
                    MainTab.SHIELD -> accessibilityMissing
                    MainTab.SCHEDULES -> focusOrScheduleActive
                    else -> false
                },
                badgeIsWarning = tab == MainTab.SHIELD && accessibilityMissing
            )
        }
    }

    BlockReelsTheme(
        themeMode = uiState.settings.themeMode,
        dynamicColorEnabled = uiState.settings.dynamicColorEnabled,
        colorSeed = uiState.settings.colorSeed,
        customPalette = uiState.settings.customPalette,
        contrastLevel = uiState.settings.contrastLevel,
        cornerStyle = uiState.settings.cornerStyle,
        fontScale = uiState.settings.fontScale,
        iconStyle = uiState.settings.iconStyle
    ) {
        when {
            uiState.isLoading -> {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ContainedLoadingIndicator()
                    }
                }
            }
            !uiState.settings.onboardingCompleted -> {
                OnboardingScreen(
                    uiState = uiState,
                    onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                    onOpenBatterySettings = viewModel::openBatterySettings,
                    onToggleTarget = viewModel::toggleTargetApp,
                    onSelectPolicy = viewModel::updateDefaultContentPolicy,
                    onToggleRequestHide = viewModel::updateDefaultRequestHideSurfaces,
                    onChangeReelsGoal = viewModel::updateDefaultReelsGoalMinutes,
                    onChangeFeedGoal = viewModel::updateDefaultFeedGoalMinutes,
                    onApplyPolicyAndGoals = onApplyOnboardingPolicy,
                    onFinishOnboarding = viewModel::completeOnboarding
                )
            }
            else -> {
                val motionScheme = MaterialTheme.motionScheme

                // Smooth Material 3 Expressive Shared-Axis transitions between main shell & dedicated sub-screens
                AnimatedContent(
                    targetState = subScreen,
                    transitionSpec = {
                        val enteringSub = targetState != SubScreen.NONE &&
                            (initialState == SubScreen.NONE || targetState == SubScreen.PIN_SETUP)
                        val slideIn = slideInHorizontally(motionScheme.defaultSpatialSpec()) { w ->
                            if (enteringSub) w / 4 else -w / 6
                        }
                        val slideOut = slideOutHorizontally(motionScheme.defaultSpatialSpec()) { w ->
                            if (enteringSub) -w / 6 else w / 4
                        }
                        (fadeIn(motionScheme.fastEffectsSpec()) + slideIn) togetherWith
                            (fadeOut(motionScheme.fastEffectsSpec()) + slideOut)
                    },
                    label = "root_subscreen_transition"
                ) { activeSubScreen ->
                    when (activeSubScreen) {
                        SubScreen.MINDFUL_PREVIEW -> {
                            MindfulnessPreviewScreen(
                                holdSeconds = uiState.settings.holdDurationSeconds,
                                allowanceMinutes = uiState.settings.allowanceMinutes,
                                dailyPassLimit = uiState.settings.dailyPassLimit,
                                customHeadline = uiState.settings.customMessageHeadline,
                                customMessage = uiState.settings.customMessage,
                                contentPolicy = uiState.settings.defaultContentPolicy,
                                requestHideSurfaces = uiState.settings.defaultRequestHideSurfaces,
                                reelsGoalMinutes = uiState.settings.defaultReelsGoalMinutes,
                                feedGoalMinutes = uiState.settings.defaultFeedGoalMinutes,
                                audioAction = uiState.settings.audioAction,
                                strictMode = uiState.settings.strictMode,
                                hapticsEnabled = uiState.settings.hapticsEnabled,
                                onUpdateMessageCopy = viewModel::updateBlockMessageCopy,
                                onCompletedPreview = viewModel::recordPreviewInterception,
                                onBack = onCloseSubScreen
                            )
                        }
                        SubScreen.PIN_SETUP -> {
                            PinSetupScreen(
                                onPinConfirmed = { pin ->
                                    viewModel.enablePinLock(pin)
                                    subScreen = SubScreen.SETTINGS
                                },
                                onCancel = onCloseSubScreen
                            )
                        }
                        SubScreen.SETTINGS -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                SettingsScreen(
                                    uiState = uiState,
                                    bottomContentPadding = 28.dp,
                                    onBack = onCloseSubScreen,
                                    onToggleStrictMode = onToggleStrictModeGuarded,
                                    onSelectTheme = viewModel::setThemeMode,
                                    onToggleDynamicColor = viewModel::setDynamicColorEnabled,
                                    onSelectColorSeed = viewModel::setColorSeed,
                                    onSaveCustomPalette = viewModel::setCustomPalette,
                                    onSelectContrast = viewModel::setContrastLevel,
                                    onSelectCornerStyle = viewModel::setCornerStyle,
                                    onSelectFontScale = viewModel::setFontScale,
                                    onSelectIconStyle = viewModel::setIconStyle,
                                    onRequestPinSetup = onRequestPinSetup,
                                    onRequestDisablePin = onRequestDisablePinGuarded,
                                    onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                    onOpenBatterySettings = viewModel::openBatterySettings,
                                    onOpenNotificationSettings = viewModel::openNotificationSettings,
                                    onExportBackup = viewModel::exportBackupJson,
                                    onImportBackup = viewModel::importBackupJson,
                                    onClearHistory = viewModel::clearHistory,
                                    onReplayOnboarding = {
                                        subScreen = SubScreen.NONE
                                        viewModel.resetOnboarding()
                                    },
                                    onShowMessage = onShowMessage
                                )
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(bottom = 12.dp)
                                )
                            }
                        }
                        SubScreen.NONE -> {
                            val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val useNavRail = maxWidth >= 600.dp
                                val screenBottomPadding = if (useNavRail) 24.dp else 112.dp

                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (useNavRail) {
                                        NavigationRail(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            header = {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier
                                                        .statusBarsPadding()
                                                        .padding(top = 8.dp, bottom = 12.dp)
                                                        .size(44.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Shield,
                                                            contentDescription = "BlockReels",
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        ) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            MainTab.entries.forEach { tab ->
                                                val selected = selectedTab == tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { navigateToTab(tab) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = tab.navLabel
                                                        )
                                                    },
                                                    label = { Text(tab.navLabel, maxLines = 1, softWrap = false) },
                                                    modifier = Modifier.testTag(tab.tag)
                                                )
                                            }
                                            Spacer(modifier = Modifier.weight(1f))
                                            NavigationRailItem(
                                                selected = false,
                                                onClick = onNavigateToSettings,
                                                icon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Settings,
                                                        contentDescription = "Settings"
                                                    )
                                                },
                                                label = { Text("Settings", maxLines = 1, softWrap = false) },
                                                modifier = Modifier
                                                    .navigationBarsPadding()
                                                    .padding(bottom = 12.dp)
                                                    .testTag("nav_settings")
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                    ) {
                                        Scaffold(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .nestedScroll(scrollBehavior.nestedScrollConnection),
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                            snackbarHost = {
                                                SnackbarHost(
                                                    hostState = snackbarHostState,
                                                    modifier = Modifier
                                                        .navigationBarsPadding()
                                                        .padding(
                                                            bottom = if (useNavRail || !navBarVisible) 12.dp else 94.dp
                                                        )
                                                )
                                            },
                                            topBar = {
                                                TopAppBar(
                                                    title = {
                                                        AnimatedContent(
                                                            targetState = selectedTab.title,
                                                            transitionSpec = {
                                                                fadeIn(motionScheme.fastEffectsSpec()) togetherWith
                                                                    fadeOut(motionScheme.fastEffectsSpec())
                                                            },
                                                            label = "topbar_title"
                                                        ) { title ->
                                                            Text(
                                                                text = title,
                                                                style = MaterialTheme.typography.headlineSmallEmphasized,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    },
                                                    actions = {
                                                        // Contextual live status pill on Home; Block Message shortcut on Blocker
                                                        when (selectedTab) {
                                                            MainTab.SHIELD -> {
                                                                TopBarShieldStatusChip(
                                                                    status = uiState.protectionStatus,
                                                                    strictMode = uiState.settings.strictMode,
                                                                    onClick = {
                                                                        when (uiState.protectionStatus) {
                                                                            ProtectionStatus.PERMISSION_NEEDED -> viewModel.openAccessibilitySettings()
                                                                            ProtectionStatus.PROTECTED -> onToggleMaster(false)
                                                                            ProtectionStatus.PAUSED -> onToggleMaster(true)
                                                                        }
                                                                    }
                                                                )
                                                            }
                                                            MainTab.ENGINE -> {
                                                                IconButton(
                                                                    onClick = onOpenBlockMessageScreen,
                                                                    modifier = Modifier.testTag("topbar_block_message_btn")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.EditNote,
                                                                        contentDescription = "Edit Block Message"
                                                                    )
                                                                }
                                                            }
                                                            else -> Unit
                                                        }

                                                        if (!useNavRail) {
                                                            IconButton(
                                                                onClick = onNavigateToSettings,
                                                                modifier = Modifier.testTag("nav_settings")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Settings,
                                                                    contentDescription = "Settings"
                                                                )
                                                            }
                                                        }
                                                    },
                                                    colors = TopAppBarDefaults.topAppBarColors(
                                                        containerColor = MaterialTheme.colorScheme.surface,
                                                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                        titleContentColor = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    scrollBehavior = scrollBehavior
                                                )
                                            }
                                        ) { innerPadding ->
                                            AnimatedContent(
                                                targetState = selectedTab,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(innerPadding),
                                                transitionSpec = {
                                                    val forward = targetState.ordinal >= initialState.ordinal
                                                    val slideIn = slideInHorizontally(motionScheme.fastSpatialSpec()) { width ->
                                                        if (forward) width / 16 else -width / 16
                                                    }
                                                    val slideOut = slideOutHorizontally(motionScheme.fastSpatialSpec()) { width ->
                                                        if (forward) -width / 16 else width / 16
                                                    }
                                                    (fadeIn(motionScheme.fastEffectsSpec()) + slideIn) togetherWith
                                                        (fadeOut(motionScheme.fastEffectsSpec()) + slideOut)
                                                },
                                                label = "main_tab_transition"
                                            ) { tab ->
                                                when (tab) {
                                                    MainTab.SHIELD -> DashboardScreen(
                                                        uiState = uiState,
                                                        bottomContentPadding = screenBottomPadding,
                                                        listState = shieldListState,
                                                        onToggleMaster = onToggleMaster,
                                                        onToggleTargetApp = onToggleTargetGuarded,
                                                        onStartQuickBoost = viewModel::startQuickBoost,
                                                        onCancelQuickBoost = onCancelQuickBoostGuarded,
                                                        onRevokeAllowance = viewModel::revokeTemporaryAllowance,
                                                        onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                                        onNavigateToEngine = onNavigateToEngine,
                                                        onNavigateToSchedules = onNavigateToSchedules,
                                                        onNavigateToStats = onNavigateToStats,
                                                        onNavigateToSettings = onNavigateToSettings
                                                    )
                                                    MainTab.ENGINE -> AppBlockerScreen(
                                                        uiState = uiState,
                                                        bottomContentPadding = screenBottomPadding,
                                                        listState = engineListState,
                                                        onToggleTarget = onToggleTargetGuarded,
                                                        onUpdateTargetRule = viewModel::updateTargetRule,
                                                        onUpdateDefaultContentPolicy = viewModel::updateDefaultContentPolicy,
                                                        onUpdateDefaultRequestHide = viewModel::updateDefaultRequestHideSurfaces,
                                                        onUpdateDefaultReelsGoal = viewModel::updateDefaultReelsGoalMinutes,
                                                        onUpdateDefaultFeedGoal = viewModel::updateDefaultFeedGoalMinutes,
                                                        onApplyPolicyAndGoalsToAll = onApplyPolicyAndGoalsToAll,
                                                        onUpdateGlobalMode = viewModel::updateGlobalMode,
                                                        onUpdateHoldDuration = viewModel::updateHoldDuration,
                                                        onUpdateAllowanceMinutes = viewModel::updateAllowanceMinutes,
                                                        onUpdateDailyPassLimit = viewModel::updateDailyPassLimit,
                                                        onUpdateEntryDelaySeconds = viewModel::updateEntryDelaySeconds,
                                                        onUpdateSensitivity = viewModel::updateSensitivity,
                                                        onUpdateAudioAction = viewModel::updateAudioAction,
                                                        onToggleHaptics = viewModel::setHapticsEnabled,
                                                        onOpenBlockMessageScreen = onOpenBlockMessageScreen
                                                    )
                                                    MainTab.SCHEDULES -> SchedulesScreen(
                                                        uiState = uiState,
                                                        bottomContentPadding = screenBottomPadding,
                                                        listState = schedulesListState,
                                                        navBarVisible = navBarVisible,
                                                        onUpsertSchedule = viewModel::upsertSchedule,
                                                        onToggleSchedule = onToggleScheduleGuarded,
                                                        onDeleteSchedule = onDeleteScheduleGuarded,
                                                        onCancelQuickBoost = onCancelQuickBoostGuarded
                                                    )
                                                    MainTab.ACTIVITY -> StatisticsScreen(
                                                        uiState = uiState,
                                                        bottomContentPadding = screenBottomPadding,
                                                        listState = statsListState,
                                                        onSelectRange = viewModel::selectStatsRange,
                                                        onClearHistory = viewModel::clearHistory
                                                    )
                                                }
                                            }
                                        }

                                        if (!useNavRail) {
                                            FloatingBottomNavBar(
                                                destinations = navDestinations,
                                                selectedId = selectedTab.name,
                                                onSelect = onSelectBottomDestination,
                                                visible = navBarVisible,
                                                modifier = Modifier.align(Alignment.BottomCenter)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        pendingPinAction?.let { pending ->
            PinVerifyDialog(
                title = pending.title,
                subtitle = pending.subtitle,
                onVerify = viewModel::verifyPin,
                onSuccess = {
                    pendingPinAction = null
                    pending.onAuthorized()
                },
                onDismiss = { pendingPinAction = null }
            )
        }
    }
}

@Composable
private fun TopBarShieldStatusChip(
    status: ProtectionStatus,
    strictMode: Boolean,
    onClick: () -> Unit
) {
    val container = when (status) {
        ProtectionStatus.PROTECTED -> MaterialTheme.colorScheme.primaryContainer
        ProtectionStatus.PAUSED -> MaterialTheme.colorScheme.surfaceContainerHigh
        ProtectionStatus.PERMISSION_NEEDED -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = when (status) {
        ProtectionStatus.PROTECTED -> MaterialTheme.colorScheme.onPrimaryContainer
        ProtectionStatus.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
        ProtectionStatus.PERMISSION_NEEDED -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    val icon = when (status) {
        ProtectionStatus.PROTECTED -> Icons.Rounded.CheckCircle
        ProtectionStatus.PAUSED -> Icons.Rounded.PauseCircle
        ProtectionStatus.PERMISSION_NEEDED -> Icons.Rounded.WarningAmber
    }
    val label = when (status) {
        ProtectionStatus.PROTECTED -> if (strictMode) "Strict" else "Active"
        ProtectionStatus.PAUSED -> "Paused"
        ProtectionStatus.PERMISSION_NEEDED -> "Setup"
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = Modifier
            .padding(end = 4.dp)
            .testTag("topbar_shield_status_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
