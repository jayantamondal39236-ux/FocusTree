package com.example.ui

import android.app.Application
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.blocker.BlockerConfig
import com.example.blocker.BlockerStateStore
import com.example.blocker.PermissionHelper
import com.example.blocker.ScheduleWindow
import com.example.data.AiCoachRepository
import com.example.data.AmbientSoundEngine
import com.example.data.AppDatabase
import com.example.data.BlockedAppEntity
import com.example.data.ChatMessageEntity
import com.example.data.CloudSyncRepository
import com.example.data.DailyHabitEntity
import com.example.data.DiaryEntryEntity
import com.example.data.FocusGroupEntity
import com.example.data.FocusPreferences
import com.example.data.FocusRepository
import com.example.data.FocusSessionEntity
import com.example.data.PreferencesRepository
import com.example.data.ScheduleEntity
import com.example.data.SproutOfflineGuide
import com.example.data.StickyNoteEntity
import com.example.data.StreakDayEntity
import com.example.data.UsageStatsHelper
import com.example.data.UsageSummaryData
import com.example.firebase.isFirebaseInitialized
import kotlinx.coroutines.flow.map
import com.example.timer.FocusTimerService
import com.example.timer.FocusTimerStateHolder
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
    val strictRequestedForSession: Boolean = false,
    val isStrictSessionActive: Boolean = false,
    val tag: String = "Untagged",
    val isRunning: Boolean = false,
    val isBreakMode: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val totalSessionSeconds: Int = 25 * 60,
    val breakRemainingSeconds: Int = 5 * 60,
    val showSessionCompletedCelebration: Boolean = false,
    val showSaveDiaryPrompt: Boolean = false,
    val lastCompletedMinutes: Int = 0,
    val lastCompletedSeconds: Int = 0,
    val lastSessionCompletedNaturally: Boolean = false,
    val lastStreakBeforeSession: Int = 0,
    val lastSessionSavedTag: String = ""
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

    val diaryEntries: StateFlow<List<DiaryEntryEntity>> = repository.diaryEntries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dailyHabits: StateFlow<List<DailyHabitEntity>> = repository.dailyHabits.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val stickyNotes: StateFlow<List<StickyNoteEntity>> = repository.stickyNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val totalFocusSeconds: StateFlow<Int> = repository.totalFocusSecondsFlow
        .map { sessions -> sessions.sumOf { it.durationSeconds } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val timerState: StateFlow<TimerUiState> = FocusTimerStateHolder.timerState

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

    private val selectedUsageDayOffset = MutableStateFlow(0)
    private var lastCelebratedCompletion = false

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
                refreshUsageStats(seconds / 60, selectedUsageDayOffset.value)
            }
        }
        // Drive ambient audio and post-session refreshes from the process-wide timer service state
        viewModelScope.launch {
            combine(timerState, preferences) { timer, prefs -> timer to prefs.activeMusic }
                .collect { (timer, music) ->
                    if (timer.isActiveScreenOpen && timer.isRunning && !timer.isBreakMode && music != "Off") {
                        ambientEngine.setMode(music)
                    } else {
                        ambientEngine.stop()
                    }
                    if ((timer.showSessionCompletedCelebration || timer.showSaveDiaryPrompt) && !lastCelebratedCompletion) {
                        lastCelebratedCompletion = true
                        todayDateKey.value = repository.todayKey()
                        recheckStrictStreak()
                        refreshUsageStats(todayFocusSeconds.value / 60, selectedUsageDayOffset.value)
                        if (timer.lastCompletedSeconds >= 1 && syncedUserId != null) {
                            val mins = timer.lastCompletedSeconds / 60
                            val updatedDayMins = (todayFocusSeconds.value + timer.lastCompletedSeconds) / 60
                            val nextTotal = totalFocusSeconds.value + timer.lastCompletedSeconds
                            val curStreak = preferences.value.currentStreakDays
                            val best = maxOf(preferences.value.bestStreakDays, curStreak)
                            syncSessionIfSignedIn(
                                durationSeconds = timer.lastCompletedSeconds,
                                mode = timer.mode.label,
                                tag = timer.lastSessionSavedTag.ifBlank { timer.tag },
                                ultraFocus = timer.ultraFocusEnabled,
                                dayMinutes = maxOf(updatedDayMins, mins),
                                totalSeconds = nextTotal,
                                currentStreak = curStreak,
                                bestStreak = best
                            )
                        }
                    } else if (!timer.showSessionCompletedCelebration && !timer.showSaveDiaryPrompt) {
                        lastCelebratedCompletion = false
                    }
                }
        }
        // Keep FocusBlockerService rules continuously synced with UI state, schedules & preferences
        viewModelScope.launch {
            val launcherPkg = PermissionHelper.getDefaultLauncherPackage(getApplication())
            combine(preferences, blockedApps, schedules, timerState) { prefs, apps, scheds, timer ->
                val activeFocus = timer.isActiveScreenOpen && timer.isRunning && !timer.isBreakMode
                val blockedPkgs = apps
                    .filter { it.isBlockedInFocus && !it.packageName.startsWith("custom.") }
                    .map { it.packageName }
                    .toSet()
                val limitMap = apps
                    .filter { it.isLimitEnabled && !it.packageName.startsWith("custom.") && it.dailyLimitMinutes > 0 }
                    .associate { it.packageName to it.dailyLimitMinutes }
                val keywords = prefs.blockedKeywords
                    .split(",")
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() }
                    .toSet()
                val windows = scheds
                    .filter { it.isEnabled }
                    .map { s ->
                        ScheduleWindow(
                            startMinutesOfDay = s.startHour * 60 + s.startMinute,
                            endMinutesOfDay = s.endHour * 60 + s.endMinute,
                            daysMask = s.daysMask
                        )
                    }
                BlockerConfig(
                    isFocusSessionActive = activeFocus,
                    isStrictSession = timer.isStrictSessionActive && timer.mode != TimerMode.STOPWATCH,
                    blockedPackages = blockedPkgs,
                    limitEnabledPackages = limitMap,
                    blockYoutubeShorts = prefs.blockYoutubeShorts,
                    youtubeStudyMode = prefs.youtubeStudyMode,
                    strictYoutubeStudyFilter = prefs.strictYoutubeStudyFilter,
                    blockIgReels = prefs.blockIgReels,
                    blockFbReels = prefs.blockFbReels,
                    blockWebsites = prefs.blockWebsites,
                    blockKeywords = prefs.blockKeywords,
                    blockedKeywords = keywords,
                    blockHomeScreen = prefs.blockHomeScreen,
                    uninstallProtection = prefs.uninstallProtection,
                    focusLock = prefs.focusLock,
                    strictMode = prefs.strictMode,
                    defaultLauncherPackage = launcherPkg,
                    scheduleWindows = windows,
                    bubbleStyle = prefs.bubbleStyle,
                    accentTheme = prefs.accentTheme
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
            viewModelScope.launch { repository.resetHabitsIfNewDay() }
        }
        recheckStrictStreak()
        refreshUsageStats(todayFocusSeconds.value / 60, selectedUsageDayOffset.value)
        FocusTimerService.sendAction(getApplication(), FocusTimerService.ACTION_SYNC_OVERLAY)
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
            val localPrefs = preferences.value
            val localName = localPrefs.userName.trim()
            val fallbackName = when {
                localName.isNotBlank() && localName != "J" -> localName
                !user.displayName.isNullOrBlank() -> user.displayName!!
                else -> "J"
            }
            val result = syncRepo.pullOrCreateProfile(
                fallbackDisplayName = fallbackName,
                fallbackDailyGoalMinutes = localPrefs.dailyGoalMinutes,
                fallbackOnboardingCompleted = localPrefs.onboardingCompleted
            )
            result.fold(
                onSuccess = { snapshot ->
                    val merge = repository.mergeWithCloudBackup(
                        cloudSessions = snapshot.sessions,
                        cloudStreakDays = snapshot.streakDays
                    )
                    val best = maxOf(
                        snapshot.profile.bestStreakDays,
                        localPrefs.bestStreakDays,
                        merge.recomputedStreak
                    )
                    val mergedDisplayName = when {
                        snapshot.profile.displayName.isNotBlank() && snapshot.profile.displayName != "J" -> snapshot.profile.displayName
                        localName.isNotBlank() && localName != "J" -> localName
                        !user.displayName.isNullOrBlank() -> user.displayName!!
                        else -> "J"
                    }
                    val cloudIsEmpty = snapshot.sessions.isEmpty() && snapshot.profile.totalFocusSeconds == 0
                    val mergedGoal = if (cloudIsEmpty) localPrefs.dailyGoalMinutes else snapshot.profile.dailyGoalMinutes
                    val mergedOnboarding = snapshot.profile.onboardingCompleted || localPrefs.onboardingCompleted

                    prefsRepo.applyCloudProfile(
                        displayName = mergedDisplayName,
                        dailyGoalMinutes = mergedGoal,
                        currentStreak = merge.recomputedStreak,
                        bestStreak = best,
                        onboardingCompleted = mergedOnboarding
                    )

                    val needsDataUpload = merge.localOnlySessions.isNotEmpty() ||
                        merge.mergedTotalSeconds != snapshot.profile.totalFocusSeconds ||
                        merge.recomputedStreak != snapshot.profile.currentStreakDays ||
                        best != snapshot.profile.bestStreakDays
                    if (needsDataUpload) {
                        syncRepo.uploadMergedLocalData(
                            localOnlySessions = merge.localOnlySessions,
                            mergedStreakDays = merge.mergedStreakDays,
                            newTotalFocusSeconds = merge.mergedTotalSeconds,
                            currentStreakDays = merge.recomputedStreak,
                            bestStreakDays = best,
                            lastFocusDateKey = merge.latestDateKey.ifBlank { snapshot.profile.lastFocusDateKey }
                        )
                    }

                    if (mergedDisplayName != snapshot.profile.displayName ||
                        mergedGoal != snapshot.profile.dailyGoalMinutes ||
                        mergedOnboarding != snapshot.profile.onboardingCompleted
                    ) {
                        syncRepo.updateProfileFields(
                            displayName = mergedDisplayName,
                            dailyGoalMinutes = mergedGoal,
                            onboardingCompleted = mergedOnboarding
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
            runCatching {
                getApplication<Application>().stopService(Intent(getApplication(), FocusTimerService::class.java))
            }
            FocusTimerStateHolder.setState(TimerUiState())
            ambientEngine.stop()
            _cloudSyncState.value = CloudSyncState.Idle
            repository.clearUserFocusData()
            prefsRepo.updateStreak(current = 0, best = 0)
        }
    }

    fun refreshUsageStats(
        todayFocusMins: Int = todayFocusSeconds.value / 60,
        dayOffset: Int = selectedUsageDayOffset.value
    ) {
        val safeOffset = dayOffset.coerceIn(-14, 0)
        selectedUsageDayOffset.value = safeOffset
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                UsageStatsHelper.loadUsageSummary(getApplication(), todayFocusMins, safeOffset)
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
        FocusTimerStateHolder.update {
            it.copy(
                showSessionCompletedCelebration = false,
                showSaveDiaryPrompt = false
            )
        }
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
            val s = timerState.value
            if (s.isActiveScreenOpen && s.isRunning && !s.isBreakMode && music != "Off") {
                ambientEngine.setMode(music)
            } else if (music == "Off") {
                ambientEngine.stop()
            }
        }
    }

    fun toggleSetting(keyName: String, value: Boolean) {
        viewModelScope.launch {
            prefsRepo.toggleSetting(keyName, value)
            if (keyName == "floatingBubbleEnabled") {
                FocusTimerService.sendAction(getApplication(), FocusTimerService.ACTION_SYNC_OVERLAY)
            }
        }
    }

    fun setBlockedKeywords(csv: String) {
        viewModelScope.launch {
            prefsRepo.setBlockedKeywords(csv)
        }
    }

    // Customization Studio & Floating Bar styles
    fun setAccentTheme(theme: String) {
        viewModelScope.launch {
            prefsRepo.setAccentTheme(theme)
            FocusTimerService.sendAction(getApplication(), FocusTimerService.ACTION_SYNC_OVERLAY)
        }
    }

    fun setDockStyle(style: String) {
        viewModelScope.launch { prefsRepo.setDockStyle(style) }
    }

    fun setBubbleStyle(style: String) {
        viewModelScope.launch {
            prefsRepo.setBubbleStyle(style)
            FocusTimerService.sendAction(getApplication(), FocusTimerService.ACTION_SYNC_OVERLAY)
        }
    }

    // Water Tracker & Calculator
    fun todayWaterConsumedMl(prefs: FocusPreferences): Int {
        return if (prefs.waterTodayDateKey == repository.todayKey()) prefs.waterConsumedMl else 0
    }

    fun setWaterConsumedMl(ml: Int) {
        viewModelScope.launch {
            prefsRepo.setWaterConsumedMl(repository.todayKey(), ml)
        }
    }

    fun setWaterUnitMode(mode: String) {
        viewModelScope.launch { prefsRepo.setWaterUnitMode(mode) }
    }

    fun updateWaterBodyMetrics(weightKg: Int, heightCm: Int) {
        viewModelScope.launch { prefsRepo.setWaterBodyMetrics(weightKg, heightCm) }
    }

    // Daily Habits
    fun toggleHabit(habit: DailyHabitEntity) {
        viewModelScope.launch { repository.toggleHabit(habit) }
    }

    fun addHabit(title: String) {
        viewModelScope.launch { repository.addHabit(title) }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { repository.deleteHabit(id) }
    }

    // Personal Focus Diary
    fun saveDiaryEntry(
        title: String,
        note: String,
        photoUri: String,
        stamp: String,
        mood: String,
        focusMinutes: Int,
        focusSeconds: Int,
        streakDayAtSave: Int,
        isPinned: Boolean
    ) {
        viewModelScope.launch {
            repository.saveDiaryEntry(
                title = title,
                note = note,
                photoUri = photoUri,
                stamp = stamp,
                mood = mood,
                focusMinutes = focusMinutes,
                focusSeconds = focusSeconds,
                streakDayAtSave = streakDayAtSave,
                isPinned = isPinned
            )
        }
    }

    fun toggleDiaryPin(entry: DiaryEntryEntity) {
        viewModelScope.launch { repository.toggleDiaryPin(entry) }
    }

    fun deleteDiaryEntry(id: Long) {
        viewModelScope.launch { repository.deleteDiaryEntry(id) }
    }

    // Sticky Notes
    fun addStickyNote(text: String, colorKey: String = "yellow") {
        viewModelScope.launch { repository.addStickyNote(text, colorKey) }
    }

    fun toggleStickyPin(note: StickyNoteEntity) {
        viewModelScope.launch { repository.toggleStickyPin(note) }
    }

    fun deleteStickyNote(id: Long) {
        viewModelScope.launch { repository.deleteStickyNote(id) }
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

    // Timer Configuration & Execution (delegated to FocusTimerService so timers run in background!)
    fun setTimerMode(mode: TimerMode) {
        FocusTimerStateHolder.setMode(mode)
    }

    fun setPlannedFocusMinutes(minutes: Int) {
        val snapped = ((minutes + 2) / 5 * 5).coerceIn(5, 180)
        FocusTimerStateHolder.update { it.copy(plannedFocusMinutes = snapped) }
    }

    fun setPlannedBreaks(breaks: Int) {
        FocusTimerStateHolder.update { it.copy(plannedBreaks = breaks.coerceIn(0, 4)) }
    }

    fun toggleUltraFocus() {
        FocusTimerStateHolder.update { it.copy(ultraFocusEnabled = !it.ultraFocusEnabled) }
    }

    fun toggleStrictForSession() {
        FocusTimerStateHolder.update { state ->
            if (state.mode == TimerMode.STOPWATCH) {
                state.copy(strictRequestedForSession = false)
            } else {
                state.copy(strictRequestedForSession = !state.strictRequestedForSession)
            }
        }
    }

    fun setTimerTag(tag: String) {
        FocusTimerStateHolder.update { it.copy(tag = tag) }
    }

    fun startFocusSession() {
        val cfg = timerState.value
        val strictEnabled = (cfg.strictRequestedForSession || preferences.value.strictMode) &&
            cfg.mode != TimerMode.STOPWATCH
        todayDateKey.value = repository.todayKey()
        FocusTimerService.startSession(
            context = getApplication(),
            mode = cfg.mode,
            minutes = cfg.plannedFocusMinutes,
            breaks = cfg.plannedBreaks,
            ultraFocus = cfg.ultraFocusEnabled,
            strictSession = strictEnabled,
            tag = cfg.tag
        )
    }

    fun togglePauseResume() {
        FocusTimerService.sendAction(getApplication(), FocusTimerService.ACTION_PAUSE_RESUME)
    }

    fun toggleBreakMode() {
        FocusTimerService.sendAction(getApplication(), FocusTimerService.ACTION_TOGGLE_BREAK)
    }

    fun endFocusSessionEarly() {
        val s = timerState.value
        // True Strict Mode lock: never allow ending a strict countdown session early
        if (s.isStrictSessionActive && s.mode != TimerMode.STOPWATCH && s.remainingSeconds > 0) {
            return
        }
        FocusTimerService.sendAction(getApplication(), FocusTimerService.ACTION_END)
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

    // Hydrogen AI Study Coach (supports Firebase AI Logic + local Personal API Key + Offline Guide)
    fun setCustomGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            prefsRepo.setCustomGeminiApiKey(apiKey.trim())
            _aiState.value = AiCoachUiState.Idle
        }
    }

    fun setAiProviderMode(mode: String) {
        viewModelScope.launch {
            prefsRepo.setAiProviderMode(mode)
            _aiState.value = AiCoachUiState.Idle
        }
    }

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

        val prefs = preferences.value
        val personalKey = prefs.customGeminiApiKey.trim()
        val hasPersonalKey = personalKey.isNotEmpty()
        val firebaseAvailable = isFirebaseInitialized(getApplication())
        val mode = prefs.aiProviderMode

        val usePersonalFirst = when (mode) {
            "PERSONAL_KEY" -> hasPersonalKey
            "FIREBASE" -> false
            else -> !firebaseAvailable && hasPersonalKey
        }
        val canTryFirebase = when (mode) {
            "PERSONAL_KEY" -> false
            else -> firebaseAvailable
        }

        // Neither Firebase nor a personal key is available — respond immediately with Offline Guide.
        if (!usePersonalFirst && !canTryFirebase) {
            viewModelScope.launch {
                val historySnapshot = chatMessages.value
                val lastMessage = historySnapshot.lastOrNull()
                if (lastMessage == null || lastMessage.role != "user" || lastMessage.text != trimmed) {
                    repository.saveChatMessage("user", trimmed)
                }
                val guideReply = SproutOfflineGuide.reply(trimmed)
                repository.saveChatMessage("model_offline", guideReply)
                _aiState.value = AiCoachUiState.Idle
            }
            return
        }

        viewModelScope.launch {
            val historySnapshot = chatMessages.value
            val lastMessage = historySnapshot.lastOrNull()
            // Avoid duplicating identical user bubbles if user taps Retry after a failed call
            if (lastMessage == null || lastMessage.role != "user" || lastMessage.text != trimmed) {
                repository.saveChatMessage("user", trimmed)
            }
            val cleanHistory = historySnapshot.filter { it.role != "model_offline" }
            _aiState.value = AiCoachUiState.Loading

            try {
                val reply = if (usePersonalFirst) {
                    aiCoach.replyWithPersonalKey(
                        apiKey = personalKey,
                        historyMessages = cleanHistory,
                        userPrompt = trimmed
                    )
                } else {
                    aiCoach.streamReply(
                        historyMessages = cleanHistory,
                        userPrompt = trimmed
                    ) { partial ->
                        _aiState.value = AiCoachUiState.Streaming(partial)
                    }
                }
                if (reply.isNotBlank()) {
                    repository.saveChatMessage("model", reply)
                    _aiState.value = AiCoachUiState.Idle
                } else {
                    _aiState.value = AiCoachUiState.Error("Hydrogen returned an empty reply. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "AI Coach timed out", e)
                _aiState.value = AiCoachUiState.Error("Request timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Primary AI path failed", e)
                // In AUTO mode, if Firebase failed (e.g., App Check on standalone APK) and user has a personal key, seamlessly try the personal key!
                if (!usePersonalFirst && mode == "AUTO" && hasPersonalKey) {
                    try {
                        val fallbackReply = aiCoach.replyWithPersonalKey(
                            apiKey = personalKey,
                            historyMessages = cleanHistory,
                            userPrompt = trimmed
                        )
                        if (fallbackReply.isNotBlank()) {
                            repository.saveChatMessage("model", fallbackReply)
                            _aiState.value = AiCoachUiState.Idle
                            return@launch
                        }
                    } catch (personalErr: CancellationException) {
                        throw personalErr
                    } catch (personalErr: Exception) {
                        Log.e("MainViewModel", "Personal key fallback failed", personalErr)
                        _aiState.value = AiCoachUiState.Error(
                            personalErr.localizedMessage?.ifBlank { null }
                                ?: "Personal API key request failed. Check your key in AI Settings."
                        )
                        return@launch
                    }
                }

                val msg = e.localizedMessage.orEmpty()
                if (msg.contains("FirebaseApp", ignoreCase = true) || msg.contains("initializeApp", ignoreCase = true)) {
                    repository.saveChatMessage("model_offline", SproutOfflineGuide.reply(trimmed))
                    _aiState.value = AiCoachUiState.Idle
                } else {
                    _aiState.value = AiCoachUiState.Error(
                        msg.ifBlank { "Couldn't reach Hydrogen right now. Please try again." }
                    )
                }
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
        ambientEngine.stop()
        super.onCleared()
    }
}
