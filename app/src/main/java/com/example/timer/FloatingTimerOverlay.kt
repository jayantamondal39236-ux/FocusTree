package com.example.timer

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import com.example.blocker.BlockerStateStore
import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import com.example.ui.components.formatTimerClock
import com.example.ui.theme.accentPaletteFor
import kotlin.math.abs

/**
 * Lightweight draggable floating mini-timer bubble drawn over other apps
 * using WindowManager (SYSTEM_ALERT_WINDOW). Snaps cleanly to screen edges
 * and lets students Pause/Resume, Take Break, or Return to FocusTree directly.
 */
class FloatingTimerOverlay(
    private val context: Context,
    private val onTogglePauseResume: () -> Unit,
    private val onToggleBreak: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var rootView: LinearLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var timeText: TextView? = null
    private var statusDot: View? = null
    private var controlsRow: LinearLayout? = null
    private var pauseBtn: TextView? = null
    private var breakBtn: TextView? = null
    private var isExpanded = false
    private var isShowing = false

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()

    @SuppressLint("ClickableViewAccessibility")
    fun showOrUpdate(state: TimerUiState) {
        if (!Settings.canDrawOverlays(context)) {
            hide()
            return
        }
        if (rootView == null) {
            createOverlayView()
        }
        if (!isShowing) {
            runCatching {
                windowManager.addView(rootView, layoutParams)
                isShowing = true
            }
        }
        bindState(state)
    }

    fun hide() {
        if (isShowing && rootView != null) {
            runCatching { windowManager.removeView(rootView) }
        }
        isShowing = false
        isExpanded = false
        controlsRow?.visibility = View.GONE
    }

    private fun bindState(state: TimerUiState) {
        val cfg = BlockerStateStore.readConfig(context)
        val palette = accentPaletteFor(cfg.accentTheme)
        val accentColor = Color.parseColor(palette.hex)
        val bgColor = Color.parseColor(palette.hexBg)
        val strokeColor = Color.parseColor(palette.hexBorder)
        val style = cfg.bubbleStyle.uppercase()

        val displaySeconds = when {
            state.isBreakMode -> state.breakRemainingSeconds
            state.mode == TimerMode.STOPWATCH -> state.elapsedSeconds
            else -> state.remainingSeconds
        }
        timeText?.text = if (style == "ROUND" && displaySeconds >= 3600) {
            "${displaySeconds / 60}m"
        } else {
            formatTimerClock(displaySeconds)
        }
        timeText?.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            when (style) {
                "COMPACT" -> 12f
                "ROUND" -> 13f
                else -> 14f
            }
        )

        rootView?.apply {
            val isRoundBubble = style == "ROUND" && !isExpanded
            background = GradientDrawable().apply {
                shape = if (isRoundBubble) GradientDrawable.OVAL else GradientDrawable.RECTANGLE
                if (!isRoundBubble) {
                    cornerRadius = when (style) {
                        "SQUARE" -> dp(10).toFloat()
                        "COMPACT" -> dp(14).toFloat()
                        else -> dp(24).toFloat()
                    }
                }
                setColor(bgColor)
                setStroke(dp(1), strokeColor)
            }
            if (isRoundBubble) {
                val diameter = dp(66)
                minimumWidth = diameter
                minimumHeight = diameter
                setPadding(dp(6), dp(6), dp(6), dp(6))
            } else {
                minimumWidth = 0
                minimumHeight = 0
                setPadding(
                    if (style == "COMPACT") dp(9) else dp(12),
                    if (style == "COMPACT") dp(5) else dp(8),
                    if (style == "COMPACT") dp(9) else dp(12),
                    if (style == "COMPACT") dp(5) else dp(8)
                )
            }
        }

        val dotBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(
                when {
                    state.isBreakMode -> Color.parseColor("#FFB74D")
                    state.isRunning -> accentColor
                    else -> Color.parseColor("#9EA89D")
                }
            )
        }
        statusDot?.background = dotBg
        statusDot?.visibility = if (style == "ROUND" && !isExpanded) View.GONE else View.VISIBLE
        pauseBtn?.text = if (state.isRunning) "Pause" else "Resume"
        pauseBtn?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(accentColor)
        }
        breakBtn?.text = if (state.isBreakMode) "Focus" else "Break"
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(20).toFloat()
                setColor(Color.parseColor("#EE141B12"))
                setStroke(dp(1), Color.parseColor("#669CFF57"))
            }
            elevation = dp(8).toFloat()
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dot = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                marginEnd = dp(7)
            }
        }
        statusDot = dot

        val clock = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            fontFeatureSettings = "tnum"
            text = "00:00"
        }
        timeText = clock

        topRow.addView(dot)
        topRow.addView(clock)
        container.addView(topRow)

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, dp(8), 0, 0)
        }

        val pause = createActionChip("Pause", "#9CFF57", "#10170E") {
            onTogglePauseResume()
        }
        val brk = createActionChip("Break", "#2B3626", "#FFFFFF") {
            onToggleBreak()
        }
        val open = createActionChip("Open", "#2B3626", "#9CFF57") {
            val launch = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            runCatching { context.startActivity(launch) }
        }

        pauseBtn = pause
        breakBtn = brk
        actions.addView(pause)
        actions.addView(brk)
        actions.addView(open)
        controlsRow = actions
        container.addView(actions)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val metrics = context.resources.displayMetrics
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.widthPixels - dp(112)
            y = metrics.heightPixels / 3
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                        moved = true
                    }
                    params.x = (startX + dx).coerceIn(0, metrics.widthPixels - dp(80))
                    params.y = (startY + dy).coerceIn(dp(40), metrics.heightPixels - dp(120))
                    if (isShowing) {
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        isExpanded = !isExpanded
                        controlsRow?.visibility = if (isExpanded) View.VISIBLE else View.GONE
                        if (isShowing) {
                            runCatching { windowManager.updateViewLayout(container, params) }
                        }
                    } else {
                        // Snap smoothly to nearest left or right screen edge
                        val center = params.x + container.width / 2
                        params.x = if (center < metrics.widthPixels / 2) {
                            dp(8)
                        } else {
                            (metrics.widthPixels - container.width - dp(8)).coerceAtLeast(dp(8))
                        }
                        if (isShowing) {
                            runCatching { windowManager.updateViewLayout(container, params) }
                        }
                    }
                    true
                }
                else -> false
            }
        }

        rootView = container
        layoutParams = params
    }

    private fun createActionChip(
        label: String,
        bgHex: String,
        textHex: String,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        text = label
        setTextColor(Color.parseColor(textHex))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        setPadding(dp(10), dp(7), dp(10), dp(7))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(Color.parseColor(bgHex))
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = dp(5)
        }
        setOnClickListener { onClick() }
    }
}
