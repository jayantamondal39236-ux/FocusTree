package com.example.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AppUsageItem(
    val appName: String,
    val packageName: String,
    val minutes: Int,
    val exactMs: Long = minutes * 60_000L,
    val category: String, // "Distracting", "Productive", "Others"
    val iconKey: String
)

data class UsageSummaryData(
    val hasUsagePermission: Boolean,
    val selectedDayOffset: Int = 0, // 0 = Today, -1 = Yesterday, etc.
    val selectedDateLabel: String = "",
    val totalMinutes: Int,
    val distractingMinutes: Int,
    val productiveMinutes: Int,
    val othersMinutes: Int,
    val weeklyBars: List<DayUsageBar>,
    val weeklyTotalMinutes: Int = 0,
    val weeklyDistractingMinutes: Int = 0,
    val weeklyProductiveMinutes: Int = 0,
    val weeklyOthersMinutes: Int = 0,
    val appItems: List<AppUsageItem>
)

data class DayUsageBar(
    val dayLabel: String,
    val dayOffset: Int, // relative to today (<= 0)
    val distractingMinutes: Int,
    val productiveMinutes: Int,
    val othersMinutes: Int
)

object UsageStatsHelper {
    private val distractingKeywords = listOf(
        "instagram", "facebook", "youtube", "tiktok", "snapchat", "reddit", "twitter", "x.", "reels", "shorts"
    )
    private val productiveKeywords = listOf(
        "focustree", "notion", "docs", "classroom", "duolingo", "khan", "udemy", "coursera", "calendar", "notes", "keep", "quizlet"
    )

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val specific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(specific) }.isSuccess
        if (!launched) {
            val general = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(general) }
        }
    }

    private val excludedSystemSubstrings = listOf(
        "launcher",
        "recents",
        "inputmethod",
        "honeyboard",
        "gboard",
        "swiftkey",
        "permissioncontroller",
        "packageinstaller",
        "systemui",
        "setupwizard"
    )

    private fun isExcludedSystemPackage(pkg: String): Boolean {
        val lower = pkg.lowercase(Locale.US)
        if (lower == "android" || lower == "com.android.settings.intelligence") return true
        return excludedSystemSubstrings.any { it in lower }
    }

    /**
     * Screen-state-aware foreground timer pairing:
     * - Looks back 4 hours before midnight to know if the screen was ACTUALLY on or asleep at 00:00
     *   (defaults screenOn = false when unknown so sleeping hours NEVER inflate totals!)
     * - Tracks the single active foreground package at a time (closing previous on switch!)
     * - Immediately closes active usage on SCREEN_NON_INTERACTIVE, KEYGUARD_SHOWN, or DEVICE_SHUTDOWN
     * - Supports both API 29+ ACTIVITY_RESUMED/PAUSED and legacy MOVE_TO_FOREGROUND/BACKGROUND
     */
    private fun queryAccurateForegroundMsMap(
        usm: UsageStatsManager,
        startTime: Long,
        endTime: Long,
        isToday: Boolean
    ): Map<String, Long> {
        val totals = linkedMapOf<String, Long>()
        var currentPkg: String? = null
        var currentStartMs = 0L
        var screenOn = false // Safe default: phone is asleep at 00:00 unless proven interactive

        // 4-hour lookback strictly to seed initial screenOn/keyguard state before startTime
        val lookbackStart = (startTime - 4 * 3_600_000L).coerceAtLeast(0L)
        val events = runCatching { usm.queryEvents(lookbackStart, endTime) }.getOrNull()
        if (events != null) {
            val ev = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val rawTs = ev.timeStamp
                val inWindow = rawTs >= startTime
                val ts = rawTs.coerceIn(startTime, endTime)

                if (!inWindow) {
                    // Only track screen/lock state before midnight (never carry foreground duration over midnight blindly)
                    when (ev.eventType) {
                        UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                        UsageEvents.Event.KEYGUARD_SHOWN,
                        UsageEvents.Event.DEVICE_SHUTDOWN -> {
                            screenOn = false
                            currentPkg = null
                        }
                        UsageEvents.Event.SCREEN_INTERACTIVE,
                        UsageEvents.Event.KEYGUARD_HIDDEN -> {
                            screenOn = true
                        }
                        UsageEvents.Event.ACTIVITY_RESUMED -> {
                            if (screenOn) {
                                currentPkg = ev.packageName
                                currentStartMs = startTime
                            }
                        }
                    }
                    continue
                }

                when (ev.eventType) {
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                    UsageEvents.Event.KEYGUARD_SHOWN,
                    UsageEvents.Event.DEVICE_SHUTDOWN -> {
                        if (currentPkg != null && currentStartMs > 0L && ts > currentStartMs) {
                            val delta = (ts - currentStartMs).coerceAtMost(2 * 3_600_000L)
                            totals[currentPkg!!] = (totals[currentPkg!!] ?: 0L) + delta
                        }
                        currentPkg = null
                        currentStartMs = 0L
                        screenOn = false
                    }
                    UsageEvents.Event.SCREEN_INTERACTIVE,
                    UsageEvents.Event.KEYGUARD_HIDDEN -> {
                        screenOn = true
                    }
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        val pkg = ev.packageName ?: continue
                        // Always close previous app when ANY activity resumes (including launcher/recents)
                        if (currentPkg != null && currentPkg != pkg && currentStartMs > 0L && ts > currentStartMs) {
                            val delta = (ts - currentStartMs).coerceAtMost(2 * 3_600_000L)
                            totals[currentPkg!!] = (totals[currentPkg!!] ?: 0L) + delta
                            currentPkg = null
                            currentStartMs = 0L
                        }
                        if (screenOn && currentPkg == null) {
                            currentPkg = pkg
                            currentStartMs = ts
                        } else if (!screenOn) {
                            // Some OEM ROMs emit ACTIVITY_RESUMED right as user unlocks without SCREEN_INTERACTIVE
                            if (!isExcludedSystemPackage(pkg)) {
                                screenOn = true
                                currentPkg = pkg
                                currentStartMs = ts
                            }
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val pkg = ev.packageName ?: continue
                        if (currentPkg == pkg && currentStartMs > 0L && ts > currentStartMs) {
                            val delta = (ts - currentStartMs).coerceAtMost(2 * 3_600_000L)
                            totals[pkg] = (totals[pkg] ?: 0L) + delta
                            currentPkg = null
                            currentStartMs = 0L
                        }
                    }
                }
            }

            // Only count the currently open session up to "now" when inspecting Today & screen is on
            if (isToday && screenOn && currentPkg != null && currentStartMs > 0L && endTime > currentStartMs) {
                val delta = (endTime - currentStartMs).coerceAtMost(90 * 60_000L)
                totals[currentPkg!!] = (totals[currentPkg!!] ?: 0L) + delta
            }
        }

        // Only fall back to INTERVAL_DAILY if queryEvents returned nothing at all (older OEM builds)
        if (totals.isEmpty()) {
            val stats = runCatching {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
            }.getOrNull().orEmpty()
            stats.forEach { stat ->
                if (stat.lastTimeUsed in startTime..endTime && stat.totalTimeInForeground > 0L) {
                    val capped = stat.totalTimeInForeground.coerceAtMost(endTime - startTime)
                    totals[stat.packageName] = (totals[stat.packageName] ?: 0L) + capped
                }
            }
        }
        return totals
    }

    fun getAppUsageTodayMinutes(context: Context, packageName: String): Int {
        if (!hasUsageAccess(context)) return 0
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0
        val (start, end) = dayBounds(0)
        val ms = queryAccurateForegroundMsMap(usm, start, end, isToday = true)[packageName] ?: 0L
        return (ms / 60_000L).toInt()
    }

    private fun dayBounds(dayOffset: Int): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        val end = if (dayOffset == 0) {
            now
        } else {
            start + 86_400_000L - 1L
        }
        return start to end
    }

    private fun formatDayLabel(dayOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        val dateStr = SimpleDateFormat("EEE, d MMM", Locale.US).format(cal.time)
        return when (dayOffset) {
            0 -> "Today - $dateStr"
            -1 -> "Yesterday - $dateStr"
            else -> dateStr
        }
    }

    fun loadUsageSummary(
        context: Context,
        todayFocusMinutesFromDb: Int,
        dayOffset: Int = 0
    ): UsageSummaryData {
        val safeOffset = dayOffset.coerceIn(-14, 0)
        val dateLabel = formatDayLabel(safeOffset)
        val hasPerm = hasUsageAccess(context)

        if (!hasPerm) {
            val prod = if (safeOffset == 0) todayFocusMinutesFromDb.coerceAtLeast(0) else 0
            val bars = buildEmptyWeekWithToday(todayFocusMinutesFromDb.coerceAtLeast(0))
            return UsageSummaryData(
                hasUsagePermission = false,
                selectedDayOffset = safeOffset,
                selectedDateLabel = dateLabel,
                totalMinutes = prod,
                distractingMinutes = 0,
                productiveMinutes = prod,
                othersMinutes = 0,
                weeklyBars = bars,
                weeklyTotalMinutes = prod,
                weeklyDistractingMinutes = 0,
                weeklyProductiveMinutes = prod,
                weeklyOthersMinutes = 0,
                appItems = listOf(
                    AppUsageItem(
                        appName = "FocusTree Sessions",
                        packageName = context.packageName,
                        minutes = prod,
                        category = "Productive",
                        iconKey = "focustree"
                    )
                )
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val pm = context.packageManager
        val (startTime, endTime) = dayBounds(safeOffset)

        val rawMap = queryAccurateForegroundMsMap(usm, startTime, endTime, isToday = safeOffset == 0)
            .filter { (pkg, ms) ->
                ms >= 15_000L && !isExcludedSystemPackage(pkg)
            }

        var distMs = 0L
        var prodMs = 0L
        var otherMs = 0L

        val items = rawMap.entries
            .sortedByDescending { it.value }
            .map { (pkg, ms) ->
                val label = resolveAppLabel(pm, pkg)
                val cat = classify(pkg, label)
                when (cat) {
                    "Distracting" -> distMs += ms
                    "Productive" -> prodMs += ms
                    else -> otherMs += ms
                }
                AppUsageItem(
                    appName = label,
                    packageName = pkg,
                    minutes = (ms / 60_000L).toInt().coerceAtLeast(if (ms >= 30_000L) 1 else 0),
                    exactMs = ms,
                    category = cat,
                    iconKey = resolveIconKey(pkg)
                )
            }
            .filter { it.minutes >= 1 }
            .toMutableList()

        if (safeOffset == 0 && todayFocusMinutesFromDb > 0 && items.none { it.packageName == context.packageName }) {
            prodMs += todayFocusMinutesFromDb * 60_000L
            items.add(
                0,
                AppUsageItem(
                    appName = "FocusTree Sessions",
                    packageName = context.packageName,
                    minutes = todayFocusMinutesFromDb,
                    exactMs = todayFocusMinutesFromDb * 60_000L,
                    category = "Productive",
                    iconKey = "focustree"
                )
            )
        }

        // Convert exact summed ms to rounded minutes (matches Android Digital Wellbeing!)
        val distracting = ((distMs + 30_000L) / 60_000L).toInt()
        val productive = ((prodMs + 30_000L) / 60_000L).toInt()
        val others = ((otherMs + 30_000L) / 60_000L).toInt()
        val total = distracting + productive + others

        val bars = buildWeeklyBars(usm, pm, context.packageName, todayFocusMinutesFromDb)
        val wDist = bars.sumOf { it.distractingMinutes }
        val wProd = bars.sumOf { it.productiveMinutes }
        val wOther = bars.sumOf { it.othersMinutes }

        return UsageSummaryData(
            hasUsagePermission = true,
            selectedDayOffset = safeOffset,
            selectedDateLabel = dateLabel,
            totalMinutes = total,
            distractingMinutes = distracting,
            productiveMinutes = productive,
            othersMinutes = others,
            weeklyBars = bars,
            weeklyTotalMinutes = wDist + wProd + wOther,
            weeklyDistractingMinutes = wDist,
            weeklyProductiveMinutes = wProd,
            weeklyOthersMinutes = wOther,
            appItems = items
        )
    }

    private fun resolveAppLabel(pm: PackageManager, pkg: String): String {
        return try {
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    private fun classify(pkg: String, label: String): String {
        val hay = "$pkg $label".lowercase()
        return when {
            distractingKeywords.any { it in hay } -> "Distracting"
            productiveKeywords.any { it in hay } -> "Productive"
            else -> "Others"
        }
    }

    private fun resolveIconKey(pkg: String): String = when {
        "youtube" in pkg -> "youtube"
        "instagram" in pkg -> "instagram"
        "facebook" in pkg -> "facebook"
        "reddit" in pkg -> "reddit"
        "snapchat" in pkg -> "snapchat"
        "twitter" in pkg -> "x"
        "whatsapp" in pkg -> "whatsapp"
        "focustree" in pkg -> "focustree"
        else -> "app"
    }

    private fun buildEmptyWeekWithToday(todayProd: Int): List<DayUsageBar> {
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        val todayIndex = ((Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7)
        return labels.mapIndexed { idx, label ->
            val offset = idx - todayIndex
            if (idx == todayIndex) {
                DayUsageBar(label, offset, 0, todayProd, 0)
            } else {
                DayUsageBar(label, offset, 0, 0, 0)
            }
        }
    }

    private fun buildWeeklyBars(
        usm: UsageStatsManager,
        pm: PackageManager,
        selfPkg: String,
        todayFocusMinsDb: Int
    ): List<DayUsageBar> {
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        val todayIndex = ((Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7)

        return labels.mapIndexed { idx, label ->
            val offset = idx - todayIndex
            if (offset > 0) {
                DayUsageBar(label, offset, 0, 0, 0)
            } else {
                val (s, e) = dayBounds(offset)
                val dayMap = queryAccurateForegroundMsMap(usm, s, e, isToday = offset == 0)
                    .filter { (pkg, ms) ->
                        ms >= 15_000L && !isExcludedSystemPackage(pkg)
                    }
                var dMs = 0L; var pMs = 0L; var oMs = 0L
                dayMap.forEach { (pkg, ms) ->
                    when (classify(pkg, resolveAppLabel(pm, pkg))) {
                        "Distracting" -> dMs += ms
                        "Productive" -> pMs += ms
                        else -> oMs += ms
                    }
                }
                if (offset == 0 && todayFocusMinsDb > 0 && selfPkg !in dayMap) {
                    pMs += todayFocusMinsDb * 60_000L
                }
                DayUsageBar(
                    dayLabel = label,
                    dayOffset = offset,
                    distractingMinutes = (dMs / 60_000L).toInt(),
                    productiveMinutes = (pMs / 60_000L).toInt(),
                    othersMinutes = (oMs / 60_000L).toInt()
                )
            }
        }
    }
}
