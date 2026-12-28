package com.example.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.util.Calendar

data class AppUsageItem(
    val appName: String,
    val packageName: String,
    val minutes: Int,
    val category: String, // "Distracting", "Productive", "Others"
    val iconKey: String
)

data class UsageSummaryData(
    val hasUsagePermission: Boolean,
    val totalMinutes: Int,
    val distractingMinutes: Int,
    val productiveMinutes: Int,
    val othersMinutes: Int,
    val weeklyBars: List<DayUsageBar>,
    val appItems: List<AppUsageItem>
)

data class DayUsageBar(
    val dayLabel: String,
    val distractingMinutes: Int,
    val productiveMinutes: Int,
    val othersMinutes: Int
)

object UsageStatsHelper {
    private val distractingKeywords = listOf(
        "instagram", "facebook", "youtube", "tiktok", "snapchat", "reddit", "twitter", "x.", "reels", "shorts"
    )
    private val productiveKeywords = listOf(
        "focustree", "notion", "docs", "classroom", "duolingo", "khan", "udemy", "coursera", "calendar", "notes", "keep"
    )

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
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
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun loadUsageSummary(
        context: Context,
        todayFocusMinutesFromDb: Int
    ): UsageSummaryData {
        val hasPerm = hasUsageAccess(context)
        if (!hasPerm) {
            // Honest state: show tracked in-app focus sessions starting at 0m with zero fabricated device stats
            val prod = todayFocusMinutesFromDb.coerceAtLeast(0)
            return UsageSummaryData(
                hasUsagePermission = false,
                totalMinutes = prod,
                distractingMinutes = 0,
                productiveMinutes = prod,
                othersMinutes = 0,
                weeklyBars = buildEmptyWeekWithToday(prod),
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
        val cal = Calendar.getInstance()
        val endTime = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startTime = cal.timeInMillis

        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
            .orEmpty()
            .filter { it.totalTimeInForeground >= 60_000L }

        val merged = linkedMapOf<String, Long>()
        stats.forEach { stat ->
            merged[stat.packageName] = (merged[stat.packageName] ?: 0L) + stat.totalTimeInForeground
        }

        val items = merged.entries
            .sortedByDescending { it.value }
            .map { (pkg, ms) ->
                val label = resolveAppLabel(pm, pkg)
                val cat = classify(pkg, label)
                val iconKey = resolveIconKey(pkg)
                AppUsageItem(
                    appName = label,
                    packageName = pkg,
                    minutes = (ms / 60_000L).toInt().coerceAtLeast(1),
                    category = cat,
                    iconKey = iconKey
                )
            }

        val distracting = items.filter { it.category == "Distracting" }.sumOf { it.minutes }
        val productive = items.filter { it.category == "Productive" }.sumOf { it.minutes } +
            todayFocusMinutesFromDb.takeIf { items.none { a -> a.packageName == context.packageName } }.orZero()
        val others = items.filter { it.category == "Others" }.sumOf { it.minutes }
        val total = distracting + productive + others

        return UsageSummaryData(
            hasUsagePermission = true,
            totalMinutes = total,
            distractingMinutes = distracting,
            productiveMinutes = productive,
            othersMinutes = others,
            weeklyBars = buildWeeklyBars(usm, distracting, productive, others),
            appItems = items
        )
    }

    private fun Int?.orZero(): Int = this ?: 0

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
            if (idx == todayIndex) {
                DayUsageBar(label, 0, todayProd, 0)
            } else {
                DayUsageBar(label, 0, 0, 0)
            }
        }
    }

    private fun buildWeeklyBars(
        usm: UsageStatsManager,
        todayDist: Int,
        todayProd: Int,
        todayOthers: Int
    ): List<DayUsageBar> {
        val labels = listOf("M", "T", "W", "T", "F", "S", "S")
        val todayIndex = ((Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7)
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, -todayIndex)

        return labels.mapIndexed { idx, label ->
            if (idx == todayIndex) {
                DayUsageBar(label, todayDist, todayProd, todayOthers)
            } else if (idx < todayIndex) {
                val dayStart = cal.timeInMillis + idx * 86_400_000L
                val dayEnd = dayStart + 86_399_999L
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, dayStart, dayEnd).orEmpty()
                var d = 0; var p = 0; var o = 0
                stats.forEach { s ->
                    val mins = (s.totalTimeInForeground / 60_000L).toInt()
                    when (classify(s.packageName, s.packageName)) {
                        "Distracting" -> d += mins
                        "Productive" -> p += mins
                        else -> o += mins
                    }
                }
                DayUsageBar(label, d, p, o)
            } else {
                DayUsageBar(label, 0, 0, 0)
            }
        }
    }
}
