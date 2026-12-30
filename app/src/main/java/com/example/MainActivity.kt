package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.firebase.isFirebaseInitialized
import com.example.timer.FocusTimerService
import com.example.timer.FocusTimerStateHolder
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.TimerMode
import com.example.ui.auth.GoogleAuthHelper
import com.example.ui.components.FloatingBottomDock
import com.example.ui.components.FocusTreeLaunchSplash
import com.example.ui.screens.ActiveFocusScreen
import com.example.ui.screens.AiCoachSheet
import com.example.ui.screens.AiConnectionSettingsDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BlocksScreen
import com.example.ui.screens.BotIntroScreen
import com.example.ui.screens.CalendarStreakScreen
import com.example.ui.screens.CustomizationSheet
import com.example.ui.screens.DiaryScreen
import com.example.ui.screens.FocusGamesScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeFocusScreen
import com.example.ui.screens.OnboardingRadarScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SessionSaveDiaryDialog
import com.example.ui.screens.StartTimerSheet
import com.example.ui.screens.StreakCelebrationScreen
import com.example.ui.screens.UsageStatsScreen
import com.example.ui.components.formatDurationExact
import com.example.ui.theme.FocusTreeTheme
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class OnboardingStep {
    RADAR,
    BOT_INTRO
}

private enum class OverlayScreen {
    NONE,
    CALENDAR_STREAK,
    USAGE_STATS,
    DIARY,
    GAMES
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val prefsRepo = remember { com.example.data.PreferencesRepository(this) }
            val topPrefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = com.example.data.FocusPreferences())
            var showLaunchSplash by rememberSaveable { mutableStateOf(true) }
            FocusTreeTheme(accentTheme = topPrefs.accentTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FocusTreeRoot()
                    AnimatedVisibility(
                        visible = showLaunchSplash,
                        exit = fadeOut(animationSpec = tween(420)) + scaleOut(
                            targetScale = 1.07f,
                            animationSpec = tween(420)
                        )
                    ) {
                        FocusTreeLaunchSplash(
                            onFinished = { showLaunchSplash = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusTreeRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firebaseReady = remember { isFirebaseInitialized(context) }

    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(
            if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var authChecked by remember { mutableStateOf(!firebaseReady) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var skippedToLocal by remember { mutableStateOf(false) }
    var sawIntroThisSession by remember { mutableStateOf(false) }
    var showAuthPromptFromProfile by remember { mutableStateOf(false) }

    // Peek local PreferencesRepository to honor prior "Skip" choice immediately on restart
    val localPrefsRepo = remember { com.example.data.PreferencesRepository(context) }
    val localPrefs by localPrefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)

    if (firebaseReady) {
        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            runCatching { Firebase.auth.addAuthStateListener(listener) }
            onDispose { runCatching { Firebase.auth.removeAuthStateListener(listener) } }
        }

        LaunchedEffect(Unit) {
            if (currentUser == null) {
                GoogleAuthHelper.attemptAutoSignIn(context)?.let { currentUser = it }
            }
            authChecked = true
        }
    }

    if (!authChecked || localPrefs == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = LimeBright)
        }
        return
    }

    val effectiveSkipped = skippedToLocal || (localPrefs?.localModeSkipped == true)
    val user = currentUser

    if (user == null && (!effectiveSkipped || showAuthPromptFromProfile)) {
        if (!sawIntroThisSession && !showAuthPromptFromProfile && !(localPrefs?.onboardingCompleted == true)) {
            OnboardingRadarScreen(
                onGetStarted = { sawIntroThisSession = true }
            )
        } else {
            AuthScreen(
                isLoading = isSigningIn,
                errorMessage = authError,
                firebaseReady = firebaseReady,
                isFromSettings = showAuthPromptFromProfile,
                onGoogleSignInClick = {
                    if (isSigningIn || !firebaseReady) return@AuthScreen
                    isSigningIn = true
                    authError = null
                    scope.launch {
                        val result = GoogleAuthHelper.signInWithGoogle(context)
                        result.fold(
                            onSuccess = { signedInUser ->
                                currentUser = signedInUser
                                showAuthPromptFromProfile = false
                                authError = null
                            },
                            onFailure = { err ->
                                authError = if (err is GetCredentialCancellationException) {
                                    "Sign-in cancelled. You can try again or continue locally."
                                } else {
                                    err.localizedMessage ?: "Couldn't sign in with Google. Please try again."
                                }
                            }
                        )
                        isSigningIn = false
                    }
                },
                onSkipClick = {
                    authError = null
                    if (!showAuthPromptFromProfile) {
                        scope.launch {
                            localPrefsRepo.setLocalModeSkipped(true)
                        }
                        skippedToLocal = true
                    }
                    showAuthPromptFromProfile = false
                }
            )
        }
        return
    }

    // Signed-in OR local Skip mode
    key(user?.uid ?: "local_mode") {
        val viewModel: MainViewModel = viewModel(key = user?.uid ?: "local_mode")
        FocusTreeApp(
            user = user,
            firebaseReady = firebaseReady,
            viewModel = viewModel,
            onSignInRequest = if (user == null) {
                {
                    authError = null
                    showAuthPromptFromProfile = true
                }
            } else {
                null
            },
            onSignOut = {
                scope.launch {
                    viewModel.prepareSignOut()
                    if (firebaseReady) {
                        GoogleAuthHelper.signOutGoogle(context)
                    }
                    localPrefsRepo.setLocalModeSkipped(false)
                    skippedToLocal = false
                    sawIntroThisSession = true
                    currentUser = null
                }
            }
        )
    }
}

@Composable
private fun FocusTreeApp(
    user: FirebaseUser?,
    firebaseReady: Boolean,
    viewModel: MainViewModel,
    onSignInRequest: (() -> Unit)?,
    onSignOut: () -> Unit
) {
    val loaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val todayFocusSeconds by viewModel.todayFocusSeconds.collectAsStateWithLifecycle()
    val blockedApps by viewModel.blockedApps.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val groups by viewModel.focusGroups.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streakDays by viewModel.streakDays.collectAsStateWithLifecycle()
    val diaryEntries by viewModel.diaryEntries.collectAsStateWithLifecycle()
    val dailyHabits by viewModel.dailyHabits.collectAsStateWithLifecycle()
    val stickyNotes by viewModel.stickyNotes.collectAsStateWithLifecycle()
    val totalFocusSeconds by viewModel.totalFocusSeconds.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val usageSummary by viewModel.usageSummary.collectAsStateWithLifecycle()
    val showStreakAfterOnboarding by viewModel.showStreakAfterOnboarding.collectAsStateWithLifecycle()
    val isAiSheetOpen by viewModel.isAiSheetOpen.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    FocusTimerStateHolder.setAppInForeground(true)
                    FocusTimerService.sendAction(context, FocusTimerService.ACTION_SYNC_OVERLAY)
                }
                Lifecycle.Event.ON_RESUME -> {
                    FocusTimerStateHolder.setAppInForeground(true)
                    viewModel.onAppResumed()
                }
                Lifecycle.Event.ON_STOP -> {
                    FocusTimerStateHolder.setAppInForeground(false)
                    FocusTimerService.sendAction(context, FocusTimerService.ACTION_SYNC_OVERLAY)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(user?.uid, loaded) {
        if (loaded && user != null) {
            viewModel.onUserSignedIn(user)
        }
    }

    var onboardingStep by remember(preferences.localModeSkipped, user?.uid) {
        mutableStateOf(OnboardingStep.BOT_INTRO)
    }
    var selectedTab by remember { mutableStateOf(MainTab.FOCUS) }
    var overlayScreen by remember { mutableStateOf(OverlayScreen.NONE) }
    var showStartTimerSheet by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showAiKeySettingsDialog by remember { mutableStateOf(false) }
    var showStickyNotesDialog by remember { mutableStateOf(false) }
    var openDiaryComposerOnEntry by remember { mutableStateOf(false) }
    var autoLaunchDiaryCamera by remember { mutableStateOf(false) }
    var diaryInitialFocusMinutes by remember { mutableStateOf(0) }
    var diaryInitialFocusSeconds by remember { mutableStateOf(0) }
    var diaryInitialStreakDay by remember { mutableStateOf(0) }

    if (!loaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = LimeBright)
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        when {
            // 1. Onboarding Flow (PDF Pages 2 -> 5)
            !preferences.onboardingCompleted -> {
                AnimatedContent(targetState = onboardingStep, label = "onboarding_flow") { step ->
                    when (step) {
                        OnboardingStep.RADAR -> OnboardingRadarScreen(
                            onGetStarted = { onboardingStep = OnboardingStep.BOT_INTRO }
                        )
                        OnboardingStep.BOT_INTRO -> BotIntroScreen(
                            onBackToRadar = { onboardingStep = OnboardingStep.RADAR },
                            onAskSprout = { prompt -> viewModel.openAiSheet(prompt) },
                            onFinishOnboarding = { name, goal, mins, apps ->
                                val chosenName = name.ifBlank { user?.displayName ?: "J" }
                                viewModel.completeOnboarding(chosenName, goal, mins, apps)
                            }
                        )
                    }
                }
            }

            // 2. Streak Celebration Screen (after onboarding or completing >= 1 min session)
            showStreakAfterOnboarding || timerState.showSessionCompletedCelebration -> {
                val exactLabel = formatDurationExact(
                    if (timerState.lastCompletedSeconds > 0) timerState.lastCompletedSeconds
                    else timerState.lastCompletedMinutes * 60
                )
                val subtitle = if (timerState.showSessionCompletedCelebration) {
                    if (timerState.lastSessionCompletedNaturally) {
                        "Awesome work! $exactLabel completed & added to today's goal."
                    } else {
                        "Great focus! $exactLabel saved & added to today's goal."
                    }
                } else {
                    "Day 0 starts now — focus 1 min before midnight to ignite your streak!"
                }
                StreakCelebrationScreen(
                    streakDays = preferences.currentStreakDays,
                    previousStreakDays = timerState.lastStreakBeforeSession,
                    subtitle = subtitle,
                    showDiaryPrompt = timerState.showSessionCompletedCelebration && timerState.showSaveDiaryPrompt,
                    sessionSecondsLabel = exactLabel,
                    onSaveToDiary = if (timerState.showSessionCompletedCelebration) {
                        {
                            diaryInitialFocusMinutes = timerState.lastCompletedMinutes
                            diaryInitialFocusSeconds = timerState.lastCompletedSeconds
                            diaryInitialStreakDay = preferences.currentStreakDays
                            openDiaryComposerOnEntry = true
                            autoLaunchDiaryCamera = true
                            viewModel.dismissStreakCelebration()
                            overlayScreen = OverlayScreen.DIARY
                        }
                    } else null,
                    onContinue = { viewModel.dismissStreakCelebration() }
                )
            }

            // 3. Active Focus Timer Screen (PDF Pages 13, 3, 4)
            timerState.isActiveScreenOpen && overlayScreen != OverlayScreen.GAMES -> {
                ActiveFocusScreen(
                    timerState = timerState,
                    preferences = preferences,
                    blockedApps = blockedApps,
                    onTogglePauseResume = { viewModel.togglePauseResume() },
                    onToggleBreak = { viewModel.toggleBreakMode() },
                    onSelectTag = { viewModel.setTimerTag(it) },
                    onSelectTheme = { viewModel.setTheme(it) },
                    onSelectMusic = { viewModel.setMusic(it) },
                    onToggleSetting = { k, v -> viewModel.toggleSetting(k, v) },
                    onOpenAiCoach = { prompt -> viewModel.openAiSheet(prompt) },
                    onNavigateToBlocks = {
                        if (!(timerState.isStrictSessionActive && timerState.mode != TimerMode.STOPWATCH && timerState.remainingSeconds > 0)) {
                            viewModel.endFocusSessionEarly()
                            selectedTab = MainTab.BLOCKS
                        }
                    },
                    onOpenBreakGames = { overlayScreen = OverlayScreen.GAMES },
                    onEndSession = { viewModel.endFocusSessionEarly() }
                )
            }

            // 4. Secondary Overlay Screens (Calendar Streak PDF Page 9, Usage Stats PDF Page 12)
            overlayScreen == OverlayScreen.CALENDAR_STREAK -> {
                CalendarStreakScreen(
                    preferences = preferences,
                    streakDays = streakDays,
                    todayFocusSeconds = todayFocusSeconds,
                    onBack = { overlayScreen = OverlayScreen.NONE },
                    onOpenHelp = {
                        viewModel.openAiSheet("Explain how streaks, daily resets, and monthly focus tracking work in FocusTree.")
                    }
                )
            }

            overlayScreen == OverlayScreen.USAGE_STATS -> {
                UsageStatsScreen(
                    usageSummary = usageSummary,
                    onRefreshUsage = { dayOffset -> viewModel.refreshUsageStats(dayOffset = dayOffset) },
                    onBack = { overlayScreen = OverlayScreen.NONE },
                    onOpenHelp = {
                        viewModel.openAiSheet("Give me 3 tips to cut down my distracting screen time today based on healthy student habits.")
                    }
                )
            }

            overlayScreen == OverlayScreen.DIARY -> {
                DiaryScreen(
                    entries = diaryEntries,
                    hapticsEnabled = preferences.hapticsEnabled,
                    initialFocusMinutes = diaryInitialFocusMinutes,
                    initialFocusSeconds = diaryInitialFocusSeconds,
                    initialStreakDay = diaryInitialStreakDay,
                    openComposerImmediately = openDiaryComposerOnEntry,
                    autoLaunchCamera = autoLaunchDiaryCamera,
                    onSaveEntry = { title, note, photoUri, stamp, mood, mins, secs, streakDay, pinned ->
                        viewModel.saveDiaryEntry(title, note, photoUri, stamp, mood, mins, secs, streakDay, pinned)
                        openDiaryComposerOnEntry = false
                        autoLaunchDiaryCamera = false
                        diaryInitialFocusMinutes = 0
                        diaryInitialFocusSeconds = 0
                        diaryInitialStreakDay = 0
                    },
                    onTogglePin = { viewModel.toggleDiaryPin(it) },
                    onDeleteEntry = { viewModel.deleteDiaryEntry(it) },
                    onBack = {
                        openDiaryComposerOnEntry = false
                        autoLaunchDiaryCamera = false
                        diaryInitialFocusMinutes = 0
                        diaryInitialFocusSeconds = 0
                        diaryInitialStreakDay = 0
                        overlayScreen = OverlayScreen.NONE
                    }
                )
            }

            overlayScreen == OverlayScreen.GAMES -> {
                FocusGamesScreen(
                    hapticsEnabled = preferences.hapticsEnabled,
                    onBack = { overlayScreen = OverlayScreen.NONE }
                )
            }

            // 5. Main App Shell with Customizable Floating Dock
            else -> {
                if (selectedTab != MainTab.FOCUS) {
                    BackHandler { selectedTab = MainTab.FOCUS }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        MainTab.FOCUS -> HomeFocusScreen(
                            preferences = preferences,
                            todayFocusSeconds = todayFocusSeconds,
                            totalFocusSeconds = totalFocusSeconds,
                            usageSummary = usageSummary,
                            upcomingSchedule = schedules.firstOrNull { it.isEnabled } ?: schedules.firstOrNull(),
                            habits = dailyHabits,
                            stickyNotesCount = stickyNotes.size,
                            diaryCount = diaryEntries.size,
                            todayWaterConsumedMl = viewModel.todayWaterConsumedMl(preferences),
                            userEmail = user?.email,
                            cloudSyncState = cloudSyncState,
                            onOpenStartTimerSheet = { showStartTimerSheet = true },
                            onOpenStreakCalendar = { overlayScreen = OverlayScreen.CALENDAR_STREAK },
                            onOpenUsageStats = { overlayScreen = OverlayScreen.USAGE_STATS },
                            onOpenScheduleTab = { selectedTab = MainTab.SCHEDULE },
                            onOpenAiCoach = { prompt -> viewModel.openAiSheet(prompt) },
                            onOpenCustomize = { showCustomizeSheet = true },
                            onOpenDiary = {
                                openDiaryComposerOnEntry = false
                                diaryInitialFocusMinutes = 0
                                overlayScreen = OverlayScreen.DIARY
                            },
                            onOpenGames = { overlayScreen = OverlayScreen.GAMES },
                            onOpenStickyNotes = { showStickyNotesDialog = true },
                            onSetWaterConsumedMl = { viewModel.setWaterConsumedMl(it) },
                            onSetWaterUnitMode = { viewModel.setWaterUnitMode(it) },
                            onUpdateBodyMetrics = { w, h -> viewModel.updateWaterBodyMetrics(w, h) },
                            onToggleHabit = { viewModel.toggleHabit(it) },
                            onAddHabit = { viewModel.addHabit(it) },
                            onDeleteHabit = { viewModel.deleteHabit(it) },
                            onUpdateUserName = { viewModel.updateUserName(it) },
                            onUpdateDailyGoal = { viewModel.updateDailyGoal(it) },
                            onReplayOnboarding = {
                                onboardingStep = OnboardingStep.RADAR
                                viewModel.replayOnboarding()
                            },
                            onSignOut = onSignOut,
                            onSignInRequest = onSignInRequest
                        )
                        MainTab.SCHEDULE -> ScheduleScreen(
                            schedules = schedules,
                            onAddSchedule = { title, icon, sH, sM, eH, eM, mask ->
                                viewModel.addSchedule(title, icon, sH, sM, eH, eM, mask)
                            },
                            onToggleSchedule = { viewModel.toggleSchedule(it) },
                            onDeleteSchedule = { viewModel.deleteSchedule(it) },
                            onOpenHelp = {
                                viewModel.openAiSheet("How should I structure my morning and evening study schedules in FocusTree?")
                            }
                        )
                        MainTab.GROUPS -> GroupsScreen(
                            groups = groups,
                            onToggleJoin = { viewModel.toggleGroupJoin(it) },
                            onCreateGroup = { name, cat -> viewModel.createGroup(name, cat) },
                            onOpenHelp = {
                                viewModel.openAiSheet("How do Focus Groups help students stay consistent and accountable?")
                            }
                        )
                        MainTab.BLOCKS -> BlocksScreen(
                            preferences = preferences,
                            blockedApps = blockedApps,
                            isFocusSessionActive = timerState.isActiveScreenOpen && timerState.isRunning && !timerState.isBreakMode,
                            onToggleAppLimit = { viewModel.toggleAppLimit(it) },
                            onUpdateAppLimitMinutes = { app, mins -> viewModel.updateAppLimitMinutes(app, mins) },
                            onAddCustomApp = { name, mins, cat -> viewModel.addCustomBlockedApp(name, mins, cat) },
                            onToggleSetting = { k, v -> viewModel.toggleSetting(k, v) },
                            onUpdateBlockedKeywords = { csv -> viewModel.setBlockedKeywords(csv) },
                            onOpenHelp = {
                                viewModel.openAiSheet("Explain how App Limits, Block Shorts/Reels, and Website blocking work in FocusTree (all 100% free).")
                            }
                        )
                    }

                    FloatingBottomDock(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        dockStyle = preferences.dockStyle,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Short manual session (< 1 min) Yes/No Save-to-Diary prompt
        if (timerState.showSaveDiaryPrompt && !timerState.showSessionCompletedCelebration && !showStreakAfterOnboarding) {
            SessionSaveDiaryDialog(
                focusedSeconds = timerState.lastCompletedSeconds,
                currentStreakDays = preferences.currentStreakDays,
                onYesSnapToDiary = {
                    diaryInitialFocusMinutes = timerState.lastCompletedMinutes
                    diaryInitialFocusSeconds = timerState.lastCompletedSeconds
                    diaryInitialStreakDay = preferences.currentStreakDays
                    openDiaryComposerOnEntry = true
                    autoLaunchDiaryCamera = true
                    viewModel.dismissStreakCelebration()
                    overlayScreen = OverlayScreen.DIARY
                },
                onNoJustFinish = {
                    viewModel.dismissStreakCelebration()
                }
            )
        }

        // Start Focus Timer Modal Sheet (PDF Page 11)
        if (showStartTimerSheet) {
            StartTimerSheet(
                timerState = timerState,
                blockedApps = blockedApps,
                onDismiss = { showStartTimerSheet = false },
                onSelectMode = { viewModel.setTimerMode(it) },
                onSelectMinutes = { viewModel.setPlannedFocusMinutes(it) },
                onSelectBreaks = { viewModel.setPlannedBreaks(it) },
                onToggleUltraFocus = { viewModel.toggleUltraFocus() },
                onToggleStrictForSession = { viewModel.toggleStrictForSession() },
                onOpenBlockedApps = {
                    showStartTimerSheet = false
                    selectedTab = MainTab.BLOCKS
                },
                onContinueToStart = {
                    showStartTimerSheet = false
                    viewModel.startFocusSession()
                }
            )
        }

        // Customization Studio Sheet (Accent Theme, Floating Dock Shape, Bubble Shape, Filters, Haptics)
        if (showCustomizeSheet) {
            CustomizationSheet(
                preferences = preferences,
                onSelectAccentTheme = { viewModel.setAccentTheme(it) },
                onSelectDockStyle = { viewModel.setDockStyle(it) },
                onSelectBubbleStyle = { viewModel.setBubbleStyle(it) },
                onToggleStrictYoutube = { viewModel.toggleSetting("strictYoutubeStudyFilter", it) },
                onToggleHaptics = { viewModel.toggleSetting("hapticsEnabled", it) },
                onOpenAiSettings = {
                    showCustomizeSheet = false
                    showAiKeySettingsDialog = true
                },
                onDismiss = { showCustomizeSheet = false }
            )
        }

        if (showAiKeySettingsDialog) {
            AiConnectionSettingsDialog(
                isLiveFirebaseAvailable = firebaseReady,
                aiProviderMode = preferences.aiProviderMode,
                savedPersonalKey = preferences.customGeminiApiKey,
                onSelectMode = { viewModel.setAiProviderMode(it) },
                onSaveKey = { viewModel.setCustomGeminiApiKey(it) },
                onDismiss = { showAiKeySettingsDialog = false }
            )
        }

        // Quick Sticky Notes Dialog
        if (showStickyNotesDialog) {
            var newNoteText by remember { mutableStateOf("") }
            var selectedColor by remember { mutableStateOf("yellow") }
            val noteColors = listOf(
                "yellow" to Color(0xFFFFF3B0),
                "mint" to Color(0xFFCFF5E2),
                "blue" to Color(0xFFCBE8FF),
                "pink" to Color(0xFFFFD6E5)
            )
            AlertDialog(
                onDismissRequest = { showStickyNotesDialog = false },
                containerColor = ObsidianSurface,
                title = { Text("Sticky Notes", color = TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            noteColors.forEach { (key, col) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = col,
                                    border = if (selectedColor == key) {
                                        androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    } else null,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clickable { selectedColor = key }
                                ) {}
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newNoteText,
                                onValueChange = { newNoteText = it },
                                placeholder = { Text("Quick reminder...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newNoteText.isNotBlank()) {
                                        viewModel.addStickyNote(newNoteText, selectedColor)
                                        newNoteText = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = OnWhiteButton
                                )
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add note", modifier = Modifier.size(18.dp))
                            }
                        }
                        stickyNotes.take(6).forEach { note ->
                            val bg = noteColors.firstOrNull { it.first == note.colorKey }?.second ?: Color(0xFFFFF3B0)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = note.text,
                                        color = Color(0xFF232620),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.toggleStickyPin(note) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = "Pin",
                                            tint = if (note.isPinned) Color(0xFFD93025) else Color(0xFF6B6E68),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteStickyNote(note.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color(0xFF6B6E68), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        if (stickyNotes.isEmpty()) {
                            Text("Pin quick formulas, tasks, or reminders here.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showStickyNotesDialog = false }) {
                        Text("Done", color = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }

        // Hydrogen AI Study Coach Streaming Sheet (Firebase AI Logic + Local Personal API Key + Offline Guide)
        if (isAiSheetOpen) {
            AiCoachSheet(
                messages = chatMessages,
                aiState = aiState,
                isLiveAiAvailable = firebaseReady,
                aiProviderMode = preferences.aiProviderMode,
                savedPersonalKey = preferences.customGeminiApiKey,
                onSavePersonalKey = { viewModel.setCustomGeminiApiKey(it) },
                onSelectAiProviderMode = { viewModel.setAiProviderMode(it) },
                onDismiss = { viewModel.closeAiSheet() },
                onSendMessage = { viewModel.sendAiMessage(it) },
                onClearError = { viewModel.clearAiError() },
                onClearChat = { viewModel.clearChatHistory() }
            )
        }
    }
}
