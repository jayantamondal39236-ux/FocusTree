package com.example.blocker

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

data class ScheduleWindow(
    val startMinutesOfDay: Int,
    val endMinutesOfDay: Int,
    val daysMask: Int // bit 0 = Mon .. bit 6 = Sun
) {
    fun isActiveNow(cal: Calendar = Calendar.getInstance()): Boolean {
        val dayBit = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        if ((daysMask and (1 shl dayBit)) == 0) return false
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (startMinutesOfDay <= endMinutesOfDay) {
            nowMins in startMinutesOfDay until endMinutesOfDay
        } else {
            // Overnight schedule (e.g., 22:00 - 06:00)
            nowMins >= startMinutesOfDay || nowMins < endMinutesOfDay
        }
    }
}

data class BlockerConfig(
    val isFocusSessionActive: Boolean,
    val isStrictSession: Boolean,
    val blockedPackages: Set<String>,
    val limitEnabledPackages: Map<String, Int>,
    val blockYoutubeShorts: Boolean,
    val youtubeStudyMode: Boolean,
    val strictYoutubeStudyFilter: Boolean = true,
    val blockIgReels: Boolean,
    val blockFbReels: Boolean,
    val blockWebsites: Boolean,
    val blockKeywords: Boolean,
    val blockedKeywords: Set<String>,
    val blockHomeScreen: Boolean,
    val uninstallProtection: Boolean,
    val focusLock: Boolean,
    val strictMode: Boolean,
    val defaultLauncherPackage: String,
    val scheduleWindows: List<ScheduleWindow>,
    val bubbleStyle: String = "PILL",
    val accentTheme: String = "Lime"
) {
    fun isAnyFocusShieldActive(cal: Calendar = Calendar.getInstance()): Boolean =
        isFocusSessionActive || scheduleWindows.any { it.isActiveNow(cal) }
}

/**
 * Lightweight SharedPreferences bridge so FocusBlockerService (AccessibilityService)
 * and FocusDeviceAdminReceiver can read the latest user rules synchronously on every event.
 */
object BlockerStateStore {
    private const val PREFS_NAME = "focustree_blocker_state"
    private const val KEY_FOCUS_ACTIVE = "focus_active"
    private const val KEY_STRICT_SESSION = "strict_session"
    private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
    private const val KEY_LIMIT_MAP = "limit_map"
    private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
    private const val KEY_YT_STUDY_MODE = "yt_study_mode"
    private const val KEY_STRICT_YT_FILTER = "strict_yt_filter"
    private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
    private const val KEY_BLOCK_FB_REELS = "block_fb_reels"
    private const val KEY_BLOCK_WEBSITES = "block_websites"
    private const val KEY_BLOCK_KEYWORDS = "block_keywords"
    private const val KEY_KEYWORDS_SET = "keywords_set"
    private const val KEY_BLOCK_HOME_SCREEN = "block_home_screen"
    private const val KEY_UNINSTALL_PROTECT = "uninstall_protect"
    private const val KEY_FOCUS_LOCK = "focus_lock"
    private const val KEY_STRICT_MODE = "strict_mode"
    private const val KEY_LAUNCHER_PKG = "launcher_pkg"
    private const val KEY_SCHEDULES = "schedules_raw"
    private const val KEY_BUBBLE_STYLE = "bubble_style"
    private const val KEY_ACCENT_THEME = "accent_theme"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfig(context: Context, config: BlockerConfig) {
        val serializedLimits = config.limitEnabledPackages.entries
            .joinToString("|") { (pkg, mins) -> "$pkg=$mins" }
        val serializedSchedules = config.scheduleWindows
            .joinToString("|") { "${it.startMinutesOfDay},${it.endMinutesOfDay},${it.daysMask}" }
        prefs(context).edit()
            .putBoolean(KEY_FOCUS_ACTIVE, config.isFocusSessionActive)
            .putBoolean(KEY_STRICT_SESSION, config.isStrictSession)
            .putStringSet(KEY_BLOCKED_PACKAGES, config.blockedPackages)
            .putString(KEY_LIMIT_MAP, serializedLimits)
            .putBoolean(KEY_BLOCK_YT_SHORTS, config.blockYoutubeShorts)
            .putBoolean(KEY_YT_STUDY_MODE, config.youtubeStudyMode)
            .putBoolean(KEY_STRICT_YT_FILTER, config.strictYoutubeStudyFilter)
            .putBoolean(KEY_BLOCK_IG_REELS, config.blockIgReels)
            .putBoolean(KEY_BLOCK_FB_REELS, config.blockFbReels)
            .putBoolean(KEY_BLOCK_WEBSITES, config.blockWebsites)
            .putBoolean(KEY_BLOCK_KEYWORDS, config.blockKeywords)
            .putStringSet(KEY_KEYWORDS_SET, config.blockedKeywords)
            .putBoolean(KEY_BLOCK_HOME_SCREEN, config.blockHomeScreen)
            .putBoolean(KEY_UNINSTALL_PROTECT, config.uninstallProtection)
            .putBoolean(KEY_FOCUS_LOCK, config.focusLock)
            .putBoolean(KEY_STRICT_MODE, config.strictMode)
            .putString(KEY_LAUNCHER_PKG, config.defaultLauncherPackage)
            .putString(KEY_SCHEDULES, serializedSchedules)
            .putString(KEY_BUBBLE_STYLE, config.bubbleStyle)
            .putString(KEY_ACCENT_THEME, config.accentTheme)
            .apply()
    }

    fun readConfig(context: Context): BlockerConfig {
        val p = prefs(context)
        val rawLimits = p.getString(KEY_LIMIT_MAP, "").orEmpty()
        val limitMap = buildMap<String, Int> {
            rawLimits.split("|").forEach { entry ->
                val idx = entry.lastIndexOf('=')
                if (idx > 0 && idx < entry.lastIndex) {
                    val pkg = entry.substring(0, idx)
                    val mins = entry.substring(idx + 1).toIntOrNull()
                    if (pkg.isNotBlank() && mins != null && mins > 0) {
                        put(pkg, mins)
                    }
                }
            }
        }
        val rawSchedules = p.getString(KEY_SCHEDULES, "").orEmpty()
        val windows = buildList {
            rawSchedules.split("|").forEach { item ->
                val parts = item.split(",")
                if (parts.size == 3) {
                    val s = parts[0].toIntOrNull()
                    val e = parts[1].toIntOrNull()
                    val m = parts[2].toIntOrNull()
                    if (s != null && e != null && m != null) {
                        add(ScheduleWindow(s, e, m))
                    }
                }
            }
        }
        return BlockerConfig(
            isFocusSessionActive = p.getBoolean(KEY_FOCUS_ACTIVE, false),
            isStrictSession = p.getBoolean(KEY_STRICT_SESSION, false),
            blockedPackages = p.getStringSet(KEY_BLOCKED_PACKAGES, emptySet()).orEmpty().toSet(),
            limitEnabledPackages = limitMap,
            blockYoutubeShorts = p.getBoolean(KEY_BLOCK_YT_SHORTS, false),
            youtubeStudyMode = p.getBoolean(KEY_YT_STUDY_MODE, true),
            strictYoutubeStudyFilter = p.getBoolean(KEY_STRICT_YT_FILTER, true),
            blockIgReels = p.getBoolean(KEY_BLOCK_IG_REELS, false),
            blockFbReels = p.getBoolean(KEY_BLOCK_FB_REELS, false),
            blockWebsites = p.getBoolean(KEY_BLOCK_WEBSITES, false),
            blockKeywords = p.getBoolean(KEY_BLOCK_KEYWORDS, false),
            blockedKeywords = p.getStringSet(KEY_KEYWORDS_SET, emptySet()).orEmpty().toSet(),
            blockHomeScreen = p.getBoolean(KEY_BLOCK_HOME_SCREEN, false),
            uninstallProtection = p.getBoolean(KEY_UNINSTALL_PROTECT, false),
            focusLock = p.getBoolean(KEY_FOCUS_LOCK, false),
            strictMode = p.getBoolean(KEY_STRICT_MODE, false),
            defaultLauncherPackage = p.getString(KEY_LAUNCHER_PKG, "").orEmpty(),
            scheduleWindows = windows,
            bubbleStyle = p.getString(KEY_BUBBLE_STYLE, "PILL").orEmpty().ifBlank { "PILL" },
            accentTheme = p.getString(KEY_ACCENT_THEME, "Lime").orEmpty().ifBlank { "Lime" }
        )
    }
}
