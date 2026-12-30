package com.example.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.blocker.BlockerStateStore
import com.example.blocker.PermissionHelper
import com.example.data.AppDatabase
import com.example.data.FocusRepository
import com.example.data.PreferencesRepository
import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import com.example.ui.components.formatTimerClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * True Android Foreground Service keeping focus sessions running reliably in the background
 * (even when minimized or on aggressive OEM battery managers like Realme/ColorOS),
 * updating an ongoing countdown notification, driving the draggable floating mini-timer bubble,
 * and persisting completed sessions directly to Room!
 */
class FocusTimerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var overlayJob: Job? = null

    private var accumulatedFocusedMs = 0L
    private var activeSegmentStartMs = 0L
    private var breakEndElapsedMs = 0L

    private lateinit var overlay: FloatingTimerOverlay
    private lateinit var repo: FocusRepository
    private lateinit var prefsRepo: PreferencesRepository

    companion object {
        const val CHANNEL_ID = "focustree_timer_channel"
        const val NOTIFICATION_ID = 7001

        const val ACTION_START = "com.example.timer.ACTION_START"
        const val ACTION_PAUSE_RESUME = "com.example.timer.ACTION_PAUSE_RESUME"
        const val ACTION_TOGGLE_BREAK = "com.example.timer.ACTION_TOGGLE_BREAK"
        const val ACTION_END = "com.example.timer.ACTION_END"
        const val ACTION_SYNC_OVERLAY = "com.example.timer.ACTION_SYNC_OVERLAY"

        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_MINUTES = "extra_minutes"
        const val EXTRA_BREAKS = "extra_breaks"
        const val EXTRA_ULTRA = "extra_ultra"
        const val EXTRA_STRICT = "extra_strict"
        const val EXTRA_TAG = "extra_tag"

        fun startSession(
            context: Context,
            mode: TimerMode,
            minutes: Int,
            breaks: Int,
            ultraFocus: Boolean,
            strictSession: Boolean,
            tag: String
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MODE, mode.name)
                putExtra(EXTRA_MINUTES, minutes)
                putExtra(EXTRA_BREAKS, breaks)
                putExtra(EXTRA_ULTRA, ultraFocus)
                putExtra(EXTRA_STRICT, strictSession && mode != TimerMode.STOPWATCH)
                putExtra(EXTRA_TAG, tag)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                this.action = action
            }
            runCatching { context.startService(intent) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repo = FocusRepository(AppDatabase.getInstance(this))
        prefsRepo = PreferencesRepository(this)
        overlay = FloatingTimerOverlay(
            context = this,
            onTogglePauseResume = { handlePauseResume() },
            onToggleBreak = { handleToggleBreak() }
        )
        createNotificationChannel()
        observeForegroundForOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val modeName = intent.getStringExtra(EXTRA_MODE) ?: TimerMode.TIMER.name
                val mode = runCatching { TimerMode.valueOf(modeName) }.getOrDefault(TimerMode.TIMER)
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 25).coerceIn(5, 180)
                val breaks = intent.getIntExtra(EXTRA_BREAKS, 1).coerceIn(0, 4)
                val ultra = intent.getBooleanExtra(EXTRA_ULTRA, false)
                val strict = intent.getBooleanExtra(EXTRA_STRICT, false) && mode != TimerMode.STOPWATCH
                val tag = intent.getStringExtra(EXTRA_TAG) ?: "Untagged"

                startNewSession(mode, minutes, breaks, ultra, strict, tag)
            }
            ACTION_PAUSE_RESUME -> handlePauseResume()
            ACTION_TOGGLE_BREAK -> handleToggleBreak()
            ACTION_END -> handleEndEarly()
            ACTION_SYNC_OVERLAY -> syncOverlayVisibility(FocusTimerStateHolder.current())
        }
        return START_STICKY
    }

    private fun startNewSession(
        mode: TimerMode,
        minutes: Int,
        breaks: Int,
        ultra: Boolean,
        strict: Boolean,
        tag: String
    ) {
        val totalSec = minutes * 60
        accumulatedFocusedMs = 0L
        activeSegmentStartMs = SystemClock.elapsedRealtime()
        breakEndElapsedMs = 0L

        val initialState = TimerUiState(
            isActiveScreenOpen = true,
            mode = mode,
            plannedFocusMinutes = minutes,
            plannedBreaks = breaks,
            ultraFocusEnabled = ultra,
            strictRequestedForSession = strict,
            isStrictSessionActive = strict,
            tag = tag,
            isRunning = true,
            isBreakMode = false,
            totalSessionSeconds = totalSec,
            remainingSeconds = totalSec,
            elapsedSeconds = 0,
            breakRemainingSeconds = 5 * 60
        )
        FocusTimerStateHolder.setState(initialState)
        updateBlockerActive(active = true, strict = strict)
        promoteForeground(buildNotification(initialState))

        serviceScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            if (prefs.blockNotifications) {
                PermissionHelper.setFocusDnd(this@FocusTimerService, true)
            }
        }
        startTicker()
    }

    private fun handlePauseResume() {
        val s = FocusTimerStateHolder.current()
        if (!s.isActiveScreenOpen) return
        val now = SystemClock.elapsedRealtime()
        if (s.isRunning) {
            if (!s.isBreakMode && activeSegmentStartMs > 0L) {
                accumulatedFocusedMs += (now - activeSegmentStartMs).coerceAtLeast(0L)
                activeSegmentStartMs = 0L
            }
            val updated = s.copy(
                isRunning = false,
                elapsedSeconds = (accumulatedFocusedMs / 1000L).toInt()
            )
            FocusTimerStateHolder.setState(updated)
            updateBlockerActive(active = false, strict = updated.isStrictSessionActive)
            PermissionHelper.setFocusDnd(this, false)
            tickerJob?.cancel()
            notifyUpdate(updated)
        } else {
            if (!s.isBreakMode) {
                activeSegmentStartMs = now
            } else {
                breakEndElapsedMs = now + s.breakRemainingSeconds * 1000L
            }
            val updated = s.copy(isRunning = true)
            FocusTimerStateHolder.setState(updated)
            updateBlockerActive(active = !updated.isBreakMode, strict = updated.isStrictSessionActive)
            serviceScope.launch {
                val prefs = prefsRepo.preferencesFlow.first()
                if (prefs.blockNotifications && !updated.isBreakMode) {
                    PermissionHelper.setFocusDnd(this@FocusTimerService, true)
                }
            }
            notifyUpdate(updated)
            startTicker()
        }
    }

    private fun handleToggleBreak() {
        val s = FocusTimerStateHolder.current()
        if (!s.isActiveScreenOpen) return
        val now = SystemClock.elapsedRealtime()
        val updated = if (!s.isBreakMode) {
            if (s.isRunning && activeSegmentStartMs > 0L) {
                accumulatedFocusedMs += (now - activeSegmentStartMs).coerceAtLeast(0L)
                activeSegmentStartMs = 0L
            }
            breakEndElapsedMs = now + 5 * 60 * 1000L
            PermissionHelper.setFocusDnd(this, false)
            updateBlockerActive(active = false, strict = s.isStrictSessionActive)
            s.copy(
                isBreakMode = true,
                isRunning = true,
                breakRemainingSeconds = 5 * 60,
                elapsedSeconds = (accumulatedFocusedMs / 1000L).toInt()
            )
        } else {
            activeSegmentStartMs = now
            breakEndElapsedMs = 0L
            updateBlockerActive(active = true, strict = s.isStrictSessionActive)
            serviceScope.launch {
                val prefs = prefsRepo.preferencesFlow.first()
                if (prefs.blockNotifications) {
                    PermissionHelper.setFocusDnd(this@FocusTimerService, true)
                }
            }
            s.copy(isBreakMode = false, isRunning = true)
        }
        FocusTimerStateHolder.setState(updated)
        notifyUpdate(updated)
        startTicker()
    }

    private fun handleEndEarly() {
        val s = FocusTimerStateHolder.current()
        // True Strict Mode lock: NEVER allow early ending during a strict countdown!
        if (s.isStrictSessionActive && s.mode != TimerMode.STOPWATCH && s.remainingSeconds > 0) {
            return
        }
        val focusedSec = currentFocusedSeconds()
        finalizeAndStop(focusedSec, completedNaturally = false)
    }

    private fun currentFocusedSeconds(): Int {
        val s = FocusTimerStateHolder.current()
        val live = if (s.isRunning && !s.isBreakMode && activeSegmentStartMs > 0L) {
            (SystemClock.elapsedRealtime() - activeSegmentStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return ((accumulatedFocusedMs + live) / 1000L).toInt()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (true) {
                delay(500L)
                val s = FocusTimerStateHolder.current()
                if (!s.isActiveScreenOpen || !s.isRunning) break
                val now = SystemClock.elapsedRealtime()
                if (s.isBreakMode) {
                    val rem = ((breakEndElapsedMs - now + 999L) / 1000L).toInt()
                    if (rem > 0) {
                        val updated = s.copy(breakRemainingSeconds = rem)
                        FocusTimerStateHolder.setState(updated)
                        notifyUpdate(updated)
                    } else {
                        activeSegmentStartMs = now
                        breakEndElapsedMs = 0L
                        val updated = s.copy(isBreakMode = false, breakRemainingSeconds = 5 * 60)
                        FocusTimerStateHolder.setState(updated)
                        updateBlockerActive(active = true, strict = updated.isStrictSessionActive)
                        notifyUpdate(updated)
                    }
                } else {
                    val elapsed = currentFocusedSeconds()
                    if (s.mode == TimerMode.STOPWATCH) {
                        val updated = s.copy(elapsedSeconds = elapsed)
                        FocusTimerStateHolder.setState(updated)
                        notifyUpdate(updated)
                    } else {
                        val rem = (s.totalSessionSeconds - elapsed).coerceAtLeast(0)
                        if (rem > 0) {
                            val updated = s.copy(elapsedSeconds = elapsed, remainingSeconds = rem)
                            FocusTimerStateHolder.setState(updated)
                            notifyUpdate(updated)
                        } else {
                            finalizeAndStop(s.totalSessionSeconds, completedNaturally = true)
                            break
                        }
                    }
                }
            }
        }
    }

    private fun finalizeAndStop(focusedSeconds: Int, completedNaturally: Boolean) {
        val s = FocusTimerStateHolder.current()
        tickerJob?.cancel()
        accumulatedFocusedMs = 0L
        activeSegmentStartMs = 0L
        breakEndElapsedMs = 0L
        PermissionHelper.setFocusDnd(this, false)
        updateBlockerActive(active = false, strict = false)
        overlay.hide()

        serviceScope.launch {
            val prefsBefore = prefsRepo.preferencesFlow.first()
            val prevStreak = prefsBefore.currentStreakDays
            var updatedStreak = prevStreak
            if (focusedSeconds >= 1) {
                val (newStreak, _, _) = repo.recordCompletedSession(
                    durationSeconds = focusedSeconds,
                    mode = s.mode.label,
                    tag = s.tag,
                    ultraFocus = s.ultraFocusEnabled
                )
                updatedStreak = newStreak
                prefsRepo.updateStreak(newStreak, maxOf(prefsBefore.bestStreakDays, newStreak))
            }
            val showCelebrate = completedNaturally || focusedSeconds >= 60
            val showPrompt = focusedSeconds >= 1 || completedNaturally
            FocusTimerStateHolder.update {
                it.copy(
                    isActiveScreenOpen = false,
                    isRunning = false,
                    isBreakMode = false,
                    isStrictSessionActive = false,
                    elapsedSeconds = 0,
                    showSessionCompletedCelebration = showCelebrate,
                    showSaveDiaryPrompt = showPrompt,
                    lastCompletedMinutes = if (completedNaturally) {
                        (focusedSeconds / 60).coerceAtLeast(1)
                    } else {
                        focusedSeconds / 60
                    },
                    lastCompletedSeconds = focusedSeconds.coerceAtLeast(0),
                    lastSessionCompletedNaturally = completedNaturally,
                    lastStreakBeforeSession = prevStreak,
                    lastSessionSavedTag = s.tag
                )
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun observeForegroundForOverlay() {
        overlayJob?.cancel()
        overlayJob = serviceScope.launch {
            FocusTimerStateHolder.isAppInForeground.collect {
                syncOverlayVisibility(FocusTimerStateHolder.current())
            }
        }
    }

    private fun syncOverlayVisibility(state: TimerUiState) {
        val inForeground = FocusTimerStateHolder.isAppInForeground.value
        val shouldShow = state.isActiveScreenOpen && !inForeground && PermissionHelper.canDrawOverlays(this)
        if (shouldShow) {
            serviceScope.launch {
                val prefs = prefsRepo.preferencesFlow.first()
                if (prefs.floatingBubbleEnabled) {
                    overlay.showOrUpdate(state)
                } else {
                    overlay.hide()
                }
            }
        } else {
            overlay.hide()
        }
    }

    private fun notifyUpdate(state: TimerUiState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(state))
        syncOverlayVisibility(state)
    }

    private fun promoteForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(state: TimerUiState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FocusTimerService::class.java).apply { action = ACTION_PAUSE_RESUME },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val breakIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, FocusTimerService::class.java).apply { action = ACTION_TOGGLE_BREAK },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val clockSeconds = when {
            state.isBreakMode -> state.breakRemainingSeconds
            state.mode == TimerMode.STOPWATCH -> state.elapsedSeconds
            else -> state.remainingSeconds
        }
        val title = when {
            state.isBreakMode -> "Break • ${formatTimerClock(clockSeconds)}"
            state.isStrictSessionActive -> "Strict Focus • ${formatTimerClock(clockSeconds)}"
            state.isRunning -> "${state.mode.label} • ${formatTimerClock(clockSeconds)}"
            else -> "Paused • ${formatTimerClock(clockSeconds)}"
        }
        val subtitle = when {
            state.isBreakMode -> "Rest a bit, then jump back into ${state.tag}"
            state.isRunning -> "Stay locked in (${state.tag}) • Tap to return"
            else -> "Tap Resume to continue your session"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, if (state.isRunning) "Pause" else "Resume", pauseIntent)
            .addAction(0, if (state.isBreakMode) "Focus" else "Break", breakIntent)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateBlockerActive(active: Boolean, strict: Boolean) {
        val current = BlockerStateStore.readConfig(this)
        BlockerStateStore.saveConfig(
            this,
            current.copy(isFocusSessionActive = active, isStrictSession = strict)
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows your live focus countdown while studying in the background."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        tickerJob?.cancel()
        overlayJob?.cancel()
        overlay.hide()
        serviceScope.cancel()
        super.onDestroy()
    }
}
