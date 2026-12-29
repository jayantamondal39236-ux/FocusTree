package com.example.timer

import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Process-wide single source of truth shared between FocusTimerService,
 * FloatingTimerOverlay, and MainViewModel so background ticks, pause/resume,
 * breaks, and strict locks stay 100% synchronized everywhere.
 */
object FocusTimerStateHolder {
    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _isAppInForeground = MutableStateFlow(true)
    val isAppInForeground: StateFlow<Boolean> = _isAppInForeground.asStateFlow()

    fun setAppInForeground(inForeground: Boolean) {
        _isAppInForeground.value = inForeground
    }

    fun update(transform: (TimerUiState) -> TimerUiState) {
        _timerState.update(transform)
    }

    fun setState(newState: TimerUiState) {
        _timerState.value = newState
    }

    fun current(): TimerUiState = _timerState.value

    fun setMode(mode: TimerMode) {
        _timerState.update { state ->
            val strictAllowed = mode != TimerMode.STOPWATCH
            val mins = if (mode == TimerMode.POMODORO && state.plannedFocusMinutes == 90) 25 else state.plannedFocusMinutes
            state.copy(
                mode = mode,
                plannedFocusMinutes = mins,
                strictRequestedForSession = if (strictAllowed) state.strictRequestedForSession else false
            )
        }
    }
}
