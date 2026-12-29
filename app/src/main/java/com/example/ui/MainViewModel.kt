package com.example.ui

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.blocker.BlockerConfig
import com.example.blocker.BlockerStateStore
import com.example.blocker.PermissionHelper
import com.example.data.AiCoachRepository
import com.example.data.AmbientSoundEngine
import com.example.data.AppDatabase
import com.example.data.BlockedAppEntity
import com.example.data.ChatMessageEntity
import com.example.data.CloudSyncRepository
import com.example.data.FocusGroupEntity
import com.example.data.FocusPreferences
import com.example.data.FocusRepository
import com.example.data.FocusSessionEntity
import com.example.data.PreferencesRepository
import com.example.data.ScheduleEntity
import com.example.data.StreakDayEntity
import com.example.data.UsageStatsHelper
import com.example.data.UsageSummaryData
import com.example.firebase.isFirebaseInitialized
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TimerMode(val label: String) {
    TIMER("Timer"),
    STOPWATCH("Stopwatch"),
    POMODORO("Pomodoro")
}

data class TimerUiState(
    val isActiveScreenOpen: Boolean = false,
    val mode: TimerMode = TimerMode.TIMER,
    val plannedFocusMinutes: Int = 25,
    val plannedBreaks: Int = 1,
    val ultraFocusEnabled: Boolean = false,
    val tag: String = "Untagged",
    val isRunning: Boolean = false,
    val isBreakMode: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val totalSessionSeconds: Int = 25 * 60,
    val breakRemainingSeconds: Int = 5 * 60,
    val showSessionCompletedCelebration: Boolean = false,
    val lastCompletedMinutes: Int = 0
)

sealed interface AiCoachUiState {
    data object Idle : AiCoachUiState
    data object Loading : AiCoachUiState
    data class Streaming(val partialText: String) : AiCoachUiState
    data class Error(val message: String) : AiCoachUiState
}

enum class MainTab(val route: String) {
    FOCUS("focus"),
    SCHEDULE("schedule"),
    GROUPS("groups"),
    BLOCKS("blocks")
}

sealed interface CloudSyncState {
    data object Idle : CloudSyncState
    data object Syncing : CloudSyncState
    data object Synced : CloudSyncState
    data object LocalOnly : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = FocusRepository(db)
    private val prefsRepo = PreferencesRepository(application)
    private val cloudSync: CloudSyncRepository? by lazy {
        if (isFirebaseInitialized(application)) {
            runCatching { CloudSyncRepository(application) }.getOrNull()
        } else {
            null
        }
    }
    private val aiCoach = AiCoachRepository()
    private val ambientEngine = AmbientSoundEngine()

    private val _cloudSyncState = MutableStateFlow<CloudSyncState>(
        if (isFirebaseInitialized(application)) CloudSyncState.Idle else CloudSyncState.LocalOnly
    )
    val cloudSyncState: StateFlow<CloudSyncState> = _cloudSyncState.asStateFlow()

    private var profileSyncJob: Job? = null
    private var syncedUserId: String? = null

    val preferences: StateFlow<FocusPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FocusPreferences()
    )

    val preferencesLoaded: StateFlow<Boolean> get() = _preferencesLoaded.asStateFlow()
    private val _preferencesLoaded = MutableStateFlow(false)

    private val todayDateKey = MutableStateFlow(repository.todayKey())

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayFocusSeconds: StateFlow<Int> = todayDateKey
        .flatMapLatest { key -> repository.focusSecondsForDay(key) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val allSessions: StateFlow<List<FocusSessionEntity>> = repository.allSessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val blockedApps: StateFlow<List<BlockedAppEntity>> = repository.blockedApps.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val schedules: StateFlow<List<ScheduleEntity>> = repository.schedules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val focusGroups: StateFlow<List<FocusGroupEntity>> = repository.focusGroups.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val streakDays: StateFlow<List<StreakDayEntity>> = repository.streakDays.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _aiState = MutableStateFlow<AiCoachUiState>(AiCoachUiState.Idle)
    val aiState: StateFlow<AiCoachUiState> = _aiState.asStateFlow()

    private val _usageSummary = MutableStateFlow(
        UsageSummaryData(
            hasUsagePermission = false,
            totalMinutes = 0,
            distractingMinutes = 0,
            productiveMinutes = 0,
            othersMinutes = 0,
            weeklyBars = emptyList(),
            appItems = emptyList()
        )
    )
    val usageSummary: StateFlow<UsageSummaryData> = _usageSummary.asStateFlow()

    private val _showStreakAfterOnboarding = MutableStateFlow(false)
    val showStreakAfterOnboarding: StateFlow<Boolean> = _showStreakAfterOnboarding.asStateFlow()

    private val _isAiSheetOpen = MutableStateFlow(false)
    val isAiSheetOpen: StateFlow<Boolean> = _isAiSheetOpen.asStateFlow()

    private val _aiSheetContextPrompt = MutableStateFlow<String?>(null)
    val aiSheetContextPrompt: StateFlow<String?> = _aiSheetContextPrompt.asStateFlow()

    private var timerJob: Job? = null
    // Wall-clock anchors so locking the screen or minimizing the app never freezes focus progress
    private var accumulatedFocusedMs: Long = 0L
    private var activeSegmentStartMs: Long = 0L
    private var breakEndElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            repository.seedIfNeeded()
            recheckStrictStreak()
            prefsRepo.preferencesFlow.collect {
                _preferencesLoaded.value = true
            }
        }
        viewModelScope.launch {
            todayFocusSeconds.collect { seconds ->
                refreshUsageStats(seconds / 60)
            }
        }
        // Keep FocusBlockerService rules continuously synced with UI state & preferences
        viewModelScope.launch {
            combine(preferences, blockedApps, _timerState) { prefs, apps, timer ->
                val activeFocus = timer.isActiveScreenOpen && timer.isRunning && !timer.isBreakMode
                val blockedPkgs = apps
                    .filter { it.isBlockedInFocus && !it.packageName.startsWith("custom.") }
                    .map { it.packageName }
                    .toSet()
                val limitMap = apps
                    .filter { it.isLimitEnabled && !it.packageName.startsWith("custom.") && it.dailyLimitMinutes > 0 }
                    .associate { it.packageName to it.dailyLimitMinutes }
                BlockerConfig(
                    isFocusSessionActive = activeFocus,
                    blockedPackages = blockedPkgs,
                    limitEnabledPackages = limitMap,
                    blockYoutubeShorts = prefs.blockYoutubeShorts,
                    youtubeStudyMode = prefs.youtubeStudyMode,
                    blockIgReels = prefs.blockIgReels,
                    blockFbReels = prefs.blockFbReels,
                    blockWebsites = prefs.blockWebsites,
                    blockHomeScreen = prefs.blockHomeScreen,
                    strictMode = prefs.strictMode
                )
            }.collect { config ->
                BlockerStateStore.saveConfig(getApplication(), config)
            }
        }
    }

    fun onAppResumed() {
        val currentKey = repository.todayKey()
        if (todayDateKey.value != currentKey) {
            todayDateKey.value = currentKey
        }
        recheckActiveTimer()
        recheckStrictStreak()
        refreshUsageStats()
    }

    fun recheckStrictStreak() {
        viewModelScope.launch {
            val actualStreak = repository.computeCurrentStreakDays()
            val currentPrefs = preferences.value
            if (actualStreak != currentPrefs.currentStreakDays) {
                prefsRepo.updateStreak(actualStreak, currentPrefs.bestStreakDays)
                if (syncedUserId != null) {
                    cloudSync?.updateProfileFields(
                        currentStreakDays = actualStreak,
                        bestStreakDays = maxOf(currentPrefs.bestStreakDays, actualStreak)
                    )
                }
            }
        }
    }

    fun skipSignInToLocalMode() {
        viewModelScope.launch {
            prefsRepo.setLocalModeSkipped(true)
        }
    }

    fun onUserSignedIn(user: FirebaseUser) {
        val syncRepo = cloudSync ?: return
        if (syncedUserId == user.uid) return
        syncedUserId = user.uid
        profileSyncJob?.cancel()
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncState.Syncing
            val fallbackName = user.displayName?.takeIf { it.isNotBlank() }
                ?: preferences.value.userName
            val result = syncRepo.pullOrCreateProfile(
                fallbackDisplayName = fallbackName,
                fallbackDailyGoalMinutes = preferences.value.dailyGoalMinutes,
                fallbackOnboardingCompleted = preferences.value.onboardingCompleted
            )
            result.fold(
                onSuccess = { snapshot ->
                    val recomputedStreak = repository.replaceWithCloudBackup(
                        sessions = snapshot.sessions,
                        streakDays = snapshot.streakDays
                    )
                    val best = maxOf(snapshot.profile.bestStreakDays, recomputedStreak)
                    prefsRepo.applyCloudProfile(
                        displayName = snapshot.profile.displayName.ifBlank { fallbackName },
                        dailyGoalMinutes = snapshot.profile.dailyGoalMinutes,
                        currentStreak = recomputedStreak,
                        bestStreak = best,
                        onboardingCompleted = snapshot.profile.onboardingCompleted
                    )
                    // If user missed a day since last backup, persist the reset streak (0) to Firestore immediately
                    if (recomputedStreak != snapshot.profile.currentStreakDays || best != snapshot.profile.bestStreakDays) {
                        syncRepo.updateProfileFields(
                            currentStreakDays = recomputedStreak,
                            bestStreakDays = best
                        )
                    }
                    _cloudSyncState.value = CloudSyncState.Synced
                    startProfileObserver(user.uid)
                },
                onFailure = { error ->
                    _cloudSyncState.value = CloudSyncState.Error(
                        error.localizedMessage ?: "Cloud backup unavailable offline."
                    )
                }
            )
        }
    }

    private fun startProfileObserver(uid: String) {
        val syncRepo = cloudSync ?: return
        profileSyncJob?.cancel()
        profileSyncJob = viewModelScope.launch {
            syncRepo.observeProfile(uid).collect { res ->
                res.onFailure { error ->
                    _cloudSyncState.value = CloudSyncState.Error(
                        error.localizedMessage ?: "Cloud sync paused."
                    )
                }
            }
        }
    }

    suspend fun prepareSignOut() {
        withContext(NonCancellable) {
            profileSyncJob?.cancel()
            profileSyncJob = null
            syncedUserId = null
            timerJob?.cancel()
            ambientEngine.stop()
            _cloudSyncState.value = CloudSyncState.Idle
            repository.clearUserFocusData()
            prefsRepo.updateStreak(current = 0, best = 0)
        }
    }

    fun refreshUsageStats(todayFocusMins: Int = todayFocusSeconds.value / 60) {
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                UsageStatsHelper.loadUsageSummary(getApplication(), todayFocusMins)
            }
            _usageSummary.value = summary
        }
    }

    fun completeOnboarding(
        userName: String,
        mainGoal: String,
        dailyGoalMinutes: Int,
        selectedDistractionIds: Set<String>
    ) {
        viewModelScope.launch {
            prefsRepo.completeOnboarding(userName, mainGoal, dailyGoalMinutes)
            if (selectedDistractionIds.isNotEmpty()) {
                val apps = blockedApps.value
                apps.forEach { app ->
                    val shouldBlock = app.id in selectedDistractionIds
                    if (app.isBlockedInFocus != shouldBlock) {
                        repository.toggleAppFocusBlock(app)
                    }
                }
            }
            _showStreakAfterOnboarding.value = true
            if (syncedUserId != null) {
                cloudSync?.updateProfileFields(
                    displayName = userName,
                    dailyGoalMinutes = dailyGoalMinutes,
                    onboardingCompleted = true
                )
            }
        }
    }

    fun dismissStreakCelebration() {
        _showStreakAfterOnboarding.value = false
        _timerState.update { it.copy(showSessionCompletedCelebration = false) }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            prefsRepo.setUserName(name)
            if (syncedUserId != null) {
                cloudSync?.updateProfileFields(displayName = name)
            }
        }
    }

    fun updateDailyGoal(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setDailyGoalMinutes(minutes)
            if (syncedUserId != null) {
                cloudSync?.updateProfileFields(dailyGoalMinutes = minutes)
            }
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch { prefsRepo.resetOnboarding() }
    }

    fun setTheme(theme: String) {
        viewModelScope.launch { prefsRepo.setTheme(theme) }
    }

    fun setMusic(music: String) {
        viewModelScope.launch {
            prefsRepo.setMusic(music)
            if (_timerState.value.isActiveScreenOpen && _timerState.value.isRunning) {
                ambientEngine.setMode(music)
            } else if (music == "Off") {
                ambientEngine.stop()
            }
        }
    }

    fun toggleSetting(keyName: String, value: Boolean) {
        viewModelScope.launch { prefsRepo.toggleSetting(keyName, value) }
    }

    fun toggleAppLimit(app: BlockedAppEntity) {
        viewModelScope.launch { repository.toggleAppLimit(app) }
    }

    fun toggleAppFocusBlock(app: BlockedAppEntity) {
        viewModelScope.launch { repository.toggleAppFocusBlock(app) }
    }

    fun updateAppLimitMinutes(app: BlockedAppEntity, minutes: Int) {
        viewModelScope.launch { repository.updateAppLimitMinutes(app, minutes) }
    }

    fun addCustomBlockedApp(name: String, limitMinutes: Int, category: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.addCustomBlockedApp(name, limitMinutes, category) }
    }

    fun addSchedule(
        title: String,
        iconKey: String,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysMask: Int
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addSchedule(title, iconKey, startHour, startMinute, endHour, endMinute, daysMask)
        }
    }

    fun toggleSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch { repository.toggleSchedule(schedule) }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch { repository.deleteSchedule(id) }
    }

    fun toggleGroupJoin(group: FocusGroupEntity) {
        viewModelScope.launch { repository.toggleGroupJoin(group) }
    }

    fun createGroup(name: String, category: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createGroup(name, category) }
    }

    // Timer Configuration & Execution
    fun setTimerMode(mode: TimerMode) {
        _timerState.update { state ->
            val mins = if (mode == TimerMode.POMODORO && state.plannedFocusMinutes == 90) 25 else state.plannedFocusMinutes
            state.copy(mode = mode, plannedFocusMinutes = mins)
        }
    }

    fun setPlannedFocusMinutes(minutes: Int) {
        val snapped = ((minutes + 2) / 5 * 5).coerceIn(5, 180)
        _timerState.update { it.copy(plannedFocusMinutes = snapped) }
    }

    fun setPlannedBreaks(breaks: Int) {
        _timerState.update { it.copy(plannedBreaks = breaks.coerceIn(0, 4)) }
    }

    fun toggleUltraFocus() {
        _timerState.update { it.copy(ultraFocusEnabled = !it.ultraFocusEnabled) }
    }

    fun setTimerTag(tag: String) {
        _timerState.update { it.copy(tag = tag) }
    }

    fun startFocusSession() {
        val cfg = _timerState.value
        val totalSec = cfg.plannedFocusMinutes * 60
        accumulatedFocusedMs = 0L
        activeSegmentStartMs = SystemClock.elapsedRealtime()
        breakEndElapsedMs = 0L
        todayDateKey.value = repository.todayKey()

        _timerState.update {
            it.copy(
                isActiveScreenOpen = true,
                isRunning = true,
                isBreakMode = false,
                totalSessionSeconds = totalSec,
                remainingSeconds = totalSec,
                elapsedSeconds = 0,
                breakRemainingSeconds = 5 * 60
            )
        }
        if (preferences.value.blockNotifications) {
            PermissionHelper.setFocusDnd(getApplication(), true)
        }
        val music = preferences.value.activeMusic
        if (music != "Off") {
            ambientEngine.setMode(music)
        }
        startTicker()
    }

    fun togglePauseResume() {
        val s = _timerState.value
        val now = SystemClock.elapsedRealtime()
        if (s.isRunning) {
            if (!s.isBreakMode && activeSegmentStartMs > 0L) {
                accumulatedFocusedMs += (now - activeSegmentStartMs).coerceAtLeast(0L)
                activeSegmentStartMs = 0L
            }
            _timerState.update {
                it.copy(
                    isRunning = false,
                    elapsedSeconds = (accumulatedFocusedMs / 1000L).toInt()
                )
            }
            timerJob?.cancel()
            ambientEngine.stop()
            PermissionHelper.setFocusDnd(getApplication(), false)
        } else {
            if (!s.isBreakMode) {
                activeSegmentStartMs = now
            } else {
                breakEndElapsedMs = now + s.breakRemainingSeconds * 1000L
            }
            _timerState.update { it.copy(isRunning = true) }
            if (preferences.value.blockNotifications && !s.isBreakMode) {
                PermissionHelper.setFocusDnd(getApplication(), true)
            }
            val music = preferences.value.activeMusic
            if (music != "Off") ambientEngine.setMode(music)
            startTicker()
        }
    }

    fun toggleBreakMode() {
        val current = _timerState.value
        val now = SystemClock.elapsedRealtime()
        if (!current.isBreakMode) {
            if (current.isRunning && activeSegmentStartMs > 0L) {
                accumulatedFocusedMs += (now - activeSegmentStartMs).coerceAtLeast(0L)
                activeSegmentStartMs = 0L
            }
            breakEndElapsedMs = now + 5 * 60 * 1000L
            PermissionHelper.setFocusDnd(getApplication(), false)
            _timerState.update {
                it.copy(
                    isBreakMode = true,
                    breakRemainingSeconds = 5 * 60,
                    isRunning = true,
                    elapsedSeconds = (accumulatedFocusedMs / 1000L).toInt()
                )
            }
        } else {
            activeSegmentStartMs = now
            breakEndElapsedMs = 0L
            if (preferences.value.blockNotifications) {
                PermissionHelper.setFocusDnd(getApplication(), true)
            }
            _timerState.update { it.copy(isBreakMode = false, isRunning = true) }
        }
        startTicker()
    }

    private fun currentFocusedSeconds(): Int {
        val s = _timerState.value
        val live = if (s.isRunning && !s.isBreakMode && activeSegmentStartMs > 0L) {
            (SystemClock.elapsedRealtime() - activeSegmentStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return ((accumulatedFocusedMs + live) / 1000L).toInt()
    }

    private fun recheckActiveTimer() {
        val s = _timerState.value
        if (!s.isActiveScreenOpen || !s.isRunning) return
        val now = SystemClock.elapsedRealtime()
        if (s.isBreakMode) {
            val rem = ((breakEndElapsedMs - now) / 1000L).toInt()
            if (rem <= 0) {
                activeSegmentStartMs = now
                breakEndElapsedMs = 0L
                _timerState.update { it.copy(isBreakMode = false, breakRemainingSeconds = 5 * 60) }
            } else {
                _timerState.update { it.copy(breakRemainingSeconds = rem) }
            }
        } else {
            val elapsed = currentFocusedSeconds()
            if (s.mode == TimerMode.STOPWATCH) {
                _timerState.update { it.copy(elapsedSeconds = elapsed) }
            } else {
                val rem = (s.totalSessionSeconds - elapsed).coerceAtLeast(0)
                if (rem <= 0) {
                    timerJob?.cancel()
                    finishSessionAndCelebrate(s.totalSessionSeconds)
                } else {
                    _timerState.update { it.copy(elapsedSeconds = elapsed, remainingSeconds = rem) }
                }
            }
        }
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val s = _timerState.value
                if (!s.isRunning || !s.isActiveScreenOpen) break
                val now = SystemClock.elapsedRealtime()
                if (s.isBreakMode) {
                    val rem = ((breakEndElapsedMs - now + 999L) / 1000L).toInt()
                    if (rem > 0) {
                        _timerState.update { it.copy(breakRemainingSeconds = rem) }
                    } else {
                        activeSegmentStartMs = now
                        breakEndElapsedMs = 0L
                        if (preferences.value.blockNotifications) {
                            PermissionHelper.setFocusDnd(getApplication(), true)
                        }
                        _timerState.update { it.copy(isBreakMode = false, breakRemainingSeconds = 5 * 60) }
                    }
                } else {
                    val elapsed = currentFocusedSeconds()
                    if (s.mode == TimerMode.STOPWATCH) {
                        _timerState.update { it.copy(elapsedSeconds = elapsed) }
                    } else {
                        val rem = (s.totalSessionSeconds - elapsed).coerceAtLeast(0)
                        if (rem > 0) {
                            _timerState.update {
                                it.copy(
                                    remainingSeconds = rem,
                                    elapsedSeconds = elapsed
                                )
                            }
                        } else {
                            finishSessionAndCelebrate(s.totalSessionSeconds)
                            break
                        }
                    }
                }
            }
        }
    }

    fun endFocusSessionEarly() {
        val s = _timerState.value
        val focusedSeconds = currentFocusedSeconds()
        timerJob?.cancel()
        ambientEngine.stop()
        PermissionHelper.setFocusDnd(getApplication(), false)
        accumulatedFocusedMs = 0L
        activeSegmentStartMs = 0L
        breakEndElapsedMs = 0L

        if (focusedSeconds >= 1) {
            viewModelScope.launch {
                val key = repository.todayKey()
                todayDateKey.value = key
                val (newStreak, dayMinutes, totalSeconds) = repository.recordCompletedSession(
                    durationSeconds = focusedSeconds,
                    mode = s.mode.label,
                    tag = s.tag,
                    ultraFocus = s.ultraFocusEnabled
                )
                val newBest = maxOf(preferences.value.bestStreakDays, newStreak)
                prefsRepo.updateStreak(newStreak, newBest)
                syncSessionIfSignedIn(
                    durationSeconds = focusedSeconds,
                    mode = s.mode.label,
                    tag = s.tag,
                    ultraFocus = s.ultraFocusEnabled,
                    dayMinutes = dayMinutes,
                    totalSeconds = totalSeconds,
                    currentStreak = newStreak,
                    bestStreak = newBest
                )
                refreshUsageStats(dayMinutes)
                _timerState.update {
                    it.copy(
                        isActiveScreenOpen = false,
                        isRunning = false,
                        isBreakMode = false,
                        elapsedSeconds = 0,
                        showSessionCompletedCelebration = focusedSeconds >= 60,
                        lastCompletedMinutes = focusedSeconds / 60
                    )
                }
            }
        } else {
            _timerState.update {
                it.copy(
                    isActiveScreenOpen = false,
                    isRunning = false,
                    isBreakMode = false,
                    elapsedSeconds = 0
                )
            }
        }
    }

    private fun finishSessionAndCelebrate(durationSec: Int) {
        val s = _timerState.value
        ambientEngine.stop()
        PermissionHelper.setFocusDnd(getApplication(), false)
        accumulatedFocusedMs = 0L
        activeSegmentStartMs = 0L
        breakEndElapsedMs = 0L

        viewModelScope.launch {
            val key = repository.todayKey()
            todayDateKey.value = key
            val (newStreak, dayMinutes, totalSeconds) = repository.recordCompletedSession(
                durationSeconds = durationSec,
                mode = s.mode.label,
                tag = s.tag,
                ultraFocus = s.ultraFocusEnabled
            )
            val newBest = maxOf(preferences.value.bestStreakDays, newStreak)
            prefsRepo.updateStreak(newStreak, newBest)
            syncSessionIfSignedIn(
                durationSeconds = durationSec,
                mode = s.mode.label,
                tag = s.tag,
                ultraFocus = s.ultraFocusEnabled,
                dayMinutes = dayMinutes,
                totalSeconds = totalSeconds,
                currentStreak = newStreak,
                bestStreak = newBest
            )
            refreshUsageStats(dayMinutes)
            _timerState.update {
                it.copy(
                    isActiveScreenOpen = false,
                    isRunning = false,
                    isBreakMode = false,
                    elapsedSeconds = 0,
                    showSessionCompletedCelebration = true,
                    lastCompletedMinutes = (durationSec / 60).coerceAtLeast(1)
                )
            }
        }
    }

    private suspend fun syncSessionIfSignedIn(
        durationSeconds: Int,
        mode: String,
        tag: String,
        ultraFocus: Boolean,
        dayMinutes: Int,
        totalSeconds: Int,
        currentStreak: Int,
        bestStreak: Int
    ) {
        val syncRepo = cloudSync ?: return
        if (syncedUserId == null) return
        _cloudSyncState.value = CloudSyncState.Syncing
        val status = if (dayMinutes >= 1) "STREAK" else "MISSED"
        val res = syncRepo.syncCompletedSessionAndStreak(
            dateKey = repository.todayKey(),
            durationSeconds = durationSeconds,
            mode = mode,
            tag = tag,
            ultraFocus = ultraFocus,
            dayTotalFocusMinutes = dayMinutes,
            dayStatus = status,
            newTotalFocusSeconds = totalSeconds,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak
        )
        _cloudSyncState.value = res.fold(
            onSuccess = { CloudSyncState.Synced },
            onFailure = { CloudSyncState.Error(it.localizedMessage ?: "Cloud backup failed — will retry.") }
        )
    }

    // Sprout AI Study Coach
    fun openAiSheet(initialPrompt: String? = null) {
        _aiSheetContextPrompt.value = initialPrompt
        _isAiSheetOpen.value = true
        if (initialPrompt != null) {
            sendAiMessage(initialPrompt)
            _aiSheetContextPrompt.value = null
        }
    }

    fun closeAiSheet() {
        _isAiSheetOpen.value = false
    }

    fun sendAiMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return
        if (_aiState.value is AiCoachUiState.Loading || _aiState.value is AiCoachUiState.Streaming) return

        // Friendly guard when APK was built without GOOGLE_SERVICES_JSON — never show raw FirebaseApp exception!
        if (!isFirebaseInitialized(getApplication())) {
            _aiState.value = AiCoachUiState.Error(
                "Sprout AI কোচ চালু করতে GitHub Build-এ GOOGLE_SERVICES_JSON Secret যোগ করতে হবে। অ্যাপের টাইমার, স্ক্রিন টাইম ও ব্লকার সম্পূর্ণ অফলাইনে ফ্রি কাজ করবে!"
            )
            return
        }

        viewModelScope.launch {
            val historySnapshot = chatMessages.value
            val lastMessage = historySnapshot.lastOrNull()
            // Avoid duplicating identical user bubbles if user taps Retry after a failed call
            if (lastMessage == null || lastMessage.role != "user" || lastMessage.text != trimmed) {
                repository.saveChatMessage("user", trimmed)
            }
            _aiState.value = AiCoachUiState.Loading
            try {
                val reply = aiCoach.streamReply(
                    historyMessages = historySnapshot,
                    userPrompt = trimmed
                ) { partial ->
                    _aiState.value = AiCoachUiState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    repository.saveChatMessage("model", reply)
                    _aiState.value = AiCoachUiState.Idle
                } else {
                    _aiState.value = AiCoachUiState.Error("Sprout returned an empty reply. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "AI Coach timed out", e)
                _aiState.value = AiCoachUiState.Error("Request timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "AI Coach failed", e)
                val msg = e.localizedMessage.orEmpty()
                val friendly = if (msg.contains("FirebaseApp", ignoreCase = true) || msg.contains("initializeApp", ignoreCase = true)) {
                    "Sprout AI কোচ চালু করতে GOOGLE_SERVICES_JSON Secret কনফিগার করা প্রয়োজন।"
                } else {
                    msg.ifBlank { "Couldn't reach Sprout right now. Please try again." }
                }
                _aiState.value = AiCoachUiState.Error(friendly)
            }
        }
    }

    fun clearAiError() {
        _aiState.value = AiCoachUiState.Idle
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _aiState.value = AiCoachUiState.Idle
        }
    }

    override fun onCleared() {
        profileSyncJob?.cancel()
        timerJob?.cancel()
        ambientEngine.stop()
        super.onCleared()
    }
}
