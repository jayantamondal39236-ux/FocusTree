package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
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
import com.example.ui.screens.ActiveFocusScreen
import com.example.ui.screens.AiCoachSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BlocksScreen
import com.example.ui.screens.BotIntroScreen
import com.example.ui.screens.CalendarStreakScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeFocusScreen
import com.example.ui.screens.OnboardingRadarScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.StartTimerSheet
import com.example.ui.screens.StreakCelebrationScreen
import com.example.ui.screens.UsageStatsScreen
import com.example.ui.theme.FocusTreeTheme
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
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
    USAGE_STATS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            FocusTreeTheme {
                FocusTreeRoot()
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
                                    "Sign-in cancelled. You can tap Skip below to save locally."
                                } else {
                                    err.localizedMessage ?: "Couldn't sign in with Google. Please try again."
                                }
                            }
                        )
                        isSigningIn = false
                    }
                },
                onSkipClick = {
                    scope.launch {
                        localPrefsRepo.setLocalModeSkipped(true)
                    }
                    skippedToLocal = true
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
            onSignInRequest = if (firebaseReady && user == null) {
                { showAuthPromptFromProfile = true }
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

            // 2. Streak Celebration Screen (PDF Page 6 — after onboarding or completing >= 1 min session)
            showStreakAfterOnboarding || timerState.showSessionCompletedCelebration -> {
                val subtitle = if (timerState.showSessionCompletedCelebration) {
                    "Awesome work! You completed ${timerState.lastCompletedMinutes} min of deep focus."
                } else {
                    "Everything starts at 0m — complete 1 min today to ignite your streak!"
                }
                StreakCelebrationScreen(
                    streakDays = preferences.currentStreakDays,
                    subtitle = subtitle,
                    onContinue = { viewModel.dismissStreakCelebration() }
                )
            }

            // 3. Active Focus Timer Screen (PDF Pages 13, 3, 4)
            timerState.isActiveScreenOpen -> {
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

            // 5. Main App Shell with Floating Split Dock (PDF Pages 7, 8, 10)
            else -> {
                if (selectedTab != MainTab.FOCUS) {
                    BackHandler { selectedTab = MainTab.FOCUS }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        MainTab.FOCUS -> HomeFocusScreen(
                            preferences = preferences,
                            todayFocusSeconds = todayFocusSeconds,
                            usageSummary = usageSummary,
                            upcomingSchedule = schedules.firstOrNull { it.isEnabled } ?: schedules.firstOrNull(),
                            userEmail = user?.email,
                            cloudSyncState = cloudSyncState,
                            onOpenStartTimerSheet = { showStartTimerSheet = true },
                            onOpenStreakCalendar = { overlayScreen = OverlayScreen.CALENDAR_STREAK },
                            onOpenUsageStats = { overlayScreen = OverlayScreen.USAGE_STATS },
                            onOpenScheduleTab = { selectedTab = MainTab.SCHEDULE },
                            onOpenAiCoach = { prompt -> viewModel.openAiSheet(prompt) },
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
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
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

        // Sprout AI Study Coach Streaming Sheet (Real Gemini via Firebase AI Logic + Built-in Offline Guide)
        if (isAiSheetOpen) {
            AiCoachSheet(
                messages = chatMessages,
                aiState = aiState,
                isLiveAiAvailable = firebaseReady,
                onDismiss = { viewModel.closeAiSheet() },
                onSendMessage = { viewModel.sendAiMessage(it) },
                onClearError = { viewModel.clearAiError() },
                onClearChat = { viewModel.clearChatHistory() }
            )
        }
    }
}
