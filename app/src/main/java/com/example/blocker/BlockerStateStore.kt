package com.example.blocker

import android.content.Context
import android.content.SharedPreferences

data class BlockerConfig(
    val isFocusSessionActive: Boolean,
    val blockedPackages: Set<String>,
    val limitEnabledPackages: Map<String, Int>,
    val blockYoutubeShorts: Boolean,
    val youtubeStudyMode: Boolean,
    val blockIgReels: Boolean,
    val blockFbReels: Boolean,
    val blockWebsites: Boolean,
    val blockHomeScreen: Boolean,
    val strictMode: Boolean
)

/**
 * Lightweight SharedPreferences bridge so FocusBlockerService (AccessibilityService)
 * can read the latest user block rules synchronously on every window event without waiting
 * for Room/DataStore coroutines.
 */
object BlockerStateStore {
    private const val PREFS_NAME = "focustree_blocker_state"
    private const val KEY_FOCUS_ACTIVE = "focus_active"
    private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
    private const val KEY_LIMIT_MAP = "limit_map"
    private const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
    private const val KEY_YT_STUDY_MODE = "yt_study_mode"
    private const val KEY_BLOCK_IG_REELS = "block_ig_reels"
    private const val KEY_BLOCK_FB_REELS = "block_fb_reels"
    private const val KEY_BLOCK_WEBSITES = "block_websites"
    private const val KEY_BLOCK_HOME_SCREEN = "block_home_screen"
    private const val KEY_STRICT_MODE = "strict_mode"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfig(context: Context, config: BlockerConfig) {
        val serializedLimits = config.limitEnabledPackages.entries
            .joinToString("|") { (pkg, mins) -> "$pkg=$mins" }
        prefs(context).edit()
            .putBoolean(KEY_FOCUS_ACTIVE, config.isFocusSessionActive)
            .putStringSet(KEY_BLOCKED_PACKAGES, config.blockedPackages)
            .putString(KEY_LIMIT_MAP, serializedLimits)
            .putBoolean(KEY_BLOCK_YT_SHORTS, config.blockYoutubeShorts)
            .putBoolean(KEY_YT_STUDY_MODE, config.youtubeStudyMode)
            .putBoolean(KEY_BLOCK_IG_REELS, config.blockIgReels)
            .putBoolean(KEY_BLOCK_FB_REELS, config.blockFbReels)
            .putBoolean(KEY_BLOCK_WEBSITES, config.blockWebsites)
            .putBoolean(KEY_BLOCK_HOME_SCREEN, config.blockHomeScreen)
            .putBoolean(KEY_STRICT_MODE, config.strictMode)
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
        return BlockerConfig(
            isFocusSessionActive = p.getBoolean(KEY_FOCUS_ACTIVE, false),
            blockedPackages = p.getStringSet(KEY_BLOCKED_PACKAGES, emptySet()).orEmpty().toSet(),
            limitEnabledPackages = limitMap,
            blockYoutubeShorts = p.getBoolean(KEY_BLOCK_YT_SHORTS, false),
            youtubeStudyMode = p.getBoolean(KEY_YT_STUDY_MODE, true),
            blockIgReels = p.getBoolean(KEY_BLOCK_IG_REELS, false),
            blockFbReels = p.getBoolean(KEY_BLOCK_FB_REELS, false),
            blockWebsites = p.getBoolean(KEY_BLOCK_WEBSITES, false),
            blockHomeScreen = p.getBoolean(KEY_BLOCK_HOME_SCREEN, false),
            strictMode = p.getBoolean(KEY_STRICT_MODE, false)
        )
    }
}
