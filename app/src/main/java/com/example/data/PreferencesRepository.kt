package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "focustree_prefs")

data class FocusPreferences(
    val onboardingCompleted: Boolean = false,
    val userName: String = "J",
    val mainGoal: String = "Deep study & focus",
    val dailyGoalMinutes: Int = 480, // 8h default matching PDF Page 7
    val activeTheme: String = "Aurora",
    val activeMusic: String = "Off",
    val strictMode: Boolean = false,
    val youtubeStudyMode: Boolean = true,
    val uninstallProtection: Boolean = false,
    val blockNotifications: Boolean = false,
    val blockHomeScreen: Boolean = false,
    val blockYoutubeShorts: Boolean = false,
    val blockIgReels: Boolean = false,
    val blockFbReels: Boolean = false,
    val blockWebsites: Boolean = false,
    val blockKeywords: Boolean = false,
    val focusLock: Boolean = false,
    val streakFreezesLeft: Int = 2,
    val bestStreakDays: Int = 0,
    val currentStreakDays: Int = 0,
    val localModeSkipped: Boolean = false,
    val blockedKeywords: String = "shorts,reels,memes,prank,gaming",
    val floatingBubbleEnabled: Boolean = true,
    val strictYoutubeStudyFilter: Boolean = true,
    val accentTheme: String = "Lime", // "Lime", "Ocean", "Sunset", "Rose", "Violet"
    val dockStyle: String = "SPLIT", // "SPLIT", "ROUND", "PILL", "GLASS", "SQUARE"
    val bubbleStyle: String = "PILL", // "PILL", "ROUND", "COMPACT", "SQUARE"
    val hapticsEnabled: Boolean = true,
    val userWeightKg: Int = 60,
    val userHeightCm: Int = 170,
    val waterUnitMode: String = "GLASS", // "GLASS" (250ml) or "BOTTLE" (1000ml)
    val waterTodayDateKey: String = "",
    val waterConsumedMl: Int = 0,
    val customGeminiApiKey: String = "",
    val aiProviderMode: String = "AUTO" // "AUTO", "FIREBASE", "PERSONAL_KEY"
) {
    fun recommendedWaterMl(): Int {
        val raw = userWeightKg.coerceIn(30, 160) * 33 + ((userHeightCm.coerceIn(120, 220) - 150).coerceAtLeast(0)) * 5
        val clamped = raw.coerceIn(1500, 4500)
        return ((clamped + 125) / 250) * 250
    }
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USER_NAME = stringPreferencesKey("user_name")
        val MAIN_GOAL = stringPreferencesKey("main_goal")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val ACTIVE_THEME = stringPreferencesKey("active_theme")
        val ACTIVE_MUSIC = stringPreferencesKey("active_music")
        val STRICT_MODE = booleanPreferencesKey("strict_mode")
        val YOUTUBE_STUDY_MODE = booleanPreferencesKey("youtube_study_mode")
        val UNINSTALL_PROTECTION = booleanPreferencesKey("uninstall_protection")
        val BLOCK_NOTIFICATIONS = booleanPreferencesKey("block_notifications")
        val BLOCK_HOME_SCREEN = booleanPreferencesKey("block_home_screen")
        val BLOCK_YT_SHORTS = booleanPreferencesKey("block_yt_shorts")
        val BLOCK_IG_REELS = booleanPreferencesKey("block_ig_reels")
        val BLOCK_FB_REELS = booleanPreferencesKey("block_fb_reels")
        val BLOCK_WEBSITES = booleanPreferencesKey("block_websites")
        val BLOCK_KEYWORDS = booleanPreferencesKey("block_keywords")
        val FOCUS_LOCK = booleanPreferencesKey("focus_lock")
        val STREAK_FREEZES_LEFT = intPreferencesKey("streak_freezes_left")
        val BEST_STREAK_DAYS = intPreferencesKey("best_streak_days")
        val CURRENT_STREAK_DAYS = intPreferencesKey("current_streak_days")
        val LOCAL_MODE_SKIPPED = booleanPreferencesKey("local_mode_skipped")
        val BLOCKED_KEYWORDS = stringPreferencesKey("blocked_keywords")
        val FLOATING_BUBBLE_ENABLED = booleanPreferencesKey("floating_bubble_enabled")
        val STRICT_YT_FILTER = booleanPreferencesKey("strict_yt_filter")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val USER_WEIGHT_KG = intPreferencesKey("user_weight_kg")
        val USER_HEIGHT_CM = intPreferencesKey("user_height_cm")
        val WATER_UNIT_MODE = stringPreferencesKey("water_unit_mode")
        val WATER_DATE_KEY = stringPreferencesKey("water_date_key")
        val WATER_CONSUMED_ML = intPreferencesKey("water_consumed_ml")
        val CUSTOM_GEMINI_API_KEY = stringPreferencesKey("custom_gemini_api_key")
        val AI_PROVIDER_MODE = stringPreferencesKey("ai_provider_mode")
    }

    val preferencesFlow: Flow<FocusPreferences> = context.dataStore.data.map { prefs ->
        FocusPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "J",
            mainGoal = prefs[Keys.MAIN_GOAL] ?: "Deep study & focus",
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 480,
            activeTheme = prefs[Keys.ACTIVE_THEME] ?: "Aurora",
            activeMusic = prefs[Keys.ACTIVE_MUSIC] ?: "Off",
            strictMode = prefs[Keys.STRICT_MODE] ?: false,
            youtubeStudyMode = prefs[Keys.YOUTUBE_STUDY_MODE] ?: true,
            uninstallProtection = prefs[Keys.UNINSTALL_PROTECTION] ?: false,
            blockNotifications = prefs[Keys.BLOCK_NOTIFICATIONS] ?: false,
            blockHomeScreen = prefs[Keys.BLOCK_HOME_SCREEN] ?: false,
            blockYoutubeShorts = prefs[Keys.BLOCK_YT_SHORTS] ?: false,
            blockIgReels = prefs[Keys.BLOCK_IG_REELS] ?: false,
            blockFbReels = prefs[Keys.BLOCK_FB_REELS] ?: false,
            blockWebsites = prefs[Keys.BLOCK_WEBSITES] ?: false,
            blockKeywords = prefs[Keys.BLOCK_KEYWORDS] ?: false,
            focusLock = prefs[Keys.FOCUS_LOCK] ?: false,
            streakFreezesLeft = prefs[Keys.STREAK_FREEZES_LEFT] ?: 2,
            bestStreakDays = prefs[Keys.BEST_STREAK_DAYS] ?: 0,
            currentStreakDays = prefs[Keys.CURRENT_STREAK_DAYS] ?: 0,
            localModeSkipped = prefs[Keys.LOCAL_MODE_SKIPPED] ?: false,
            blockedKeywords = prefs[Keys.BLOCKED_KEYWORDS] ?: "shorts,reels,memes,prank,gaming",
            floatingBubbleEnabled = prefs[Keys.FLOATING_BUBBLE_ENABLED] ?: true,
            strictYoutubeStudyFilter = prefs[Keys.STRICT_YT_FILTER] ?: true,
            accentTheme = prefs[Keys.ACCENT_THEME] ?: "Lime",
            dockStyle = prefs[Keys.DOCK_STYLE] ?: "SPLIT",
            bubbleStyle = prefs[Keys.BUBBLE_STYLE] ?: "PILL",
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            userWeightKg = prefs[Keys.USER_WEIGHT_KG] ?: 60,
            userHeightCm = prefs[Keys.USER_HEIGHT_CM] ?: 170,
            waterUnitMode = prefs[Keys.WATER_UNIT_MODE] ?: "GLASS",
            waterTodayDateKey = prefs[Keys.WATER_DATE_KEY] ?: "",
            waterConsumedMl = prefs[Keys.WATER_CONSUMED_ML] ?: 0,
            customGeminiApiKey = prefs[Keys.CUSTOM_GEMINI_API_KEY] ?: "",
            aiProviderMode = prefs[Keys.AI_PROVIDER_MODE] ?: "AUTO"
        )
    }

    suspend fun completeOnboarding(userName: String, mainGoal: String, dailyGoalMinutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            if (userName.isNotBlank()) prefs[Keys.USER_NAME] = userName.trim()
            if (mainGoal.isNotBlank()) prefs[Keys.MAIN_GOAL] = mainGoal
            prefs[Keys.DAILY_GOAL_MINUTES] = dailyGoalMinutes.coerceIn(30, 720)
        }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim().ifBlank { "J" } }
    }

    suspend fun setDailyGoalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(30, 720) }
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { it[Keys.ACTIVE_THEME] = theme }
    }

    suspend fun setMusic(music: String) {
        context.dataStore.edit { it[Keys.ACTIVE_MUSIC] = music }
    }

    suspend fun toggleSetting(keyName: String, value: Boolean) {
        context.dataStore.edit { prefs ->
            when (keyName) {
                "strictMode" -> prefs[Keys.STRICT_MODE] = value
                "youtubeStudyMode" -> prefs[Keys.YOUTUBE_STUDY_MODE] = value
                "uninstallProtection" -> prefs[Keys.UNINSTALL_PROTECTION] = value
                "blockNotifications" -> prefs[Keys.BLOCK_NOTIFICATIONS] = value
                "blockHomeScreen" -> prefs[Keys.BLOCK_HOME_SCREEN] = value
                "blockYoutubeShorts" -> prefs[Keys.BLOCK_YT_SHORTS] = value
                "blockIgReels" -> prefs[Keys.BLOCK_IG_REELS] = value
                "blockFbReels" -> prefs[Keys.BLOCK_FB_REELS] = value
                "blockWebsites" -> prefs[Keys.BLOCK_WEBSITES] = value
                "blockKeywords" -> prefs[Keys.BLOCK_KEYWORDS] = value
                "focusLock" -> prefs[Keys.FOCUS_LOCK] = value
                "floatingBubbleEnabled" -> prefs[Keys.FLOATING_BUBBLE_ENABLED] = value
                "strictYoutubeStudyFilter" -> prefs[Keys.STRICT_YT_FILTER] = value
                "hapticsEnabled" -> prefs[Keys.HAPTICS_ENABLED] = value
            }
        }
    }

    suspend fun setAccentTheme(theme: String) {
        context.dataStore.edit { it[Keys.ACCENT_THEME] = theme }
    }

    suspend fun setDockStyle(style: String) {
        context.dataStore.edit { it[Keys.DOCK_STYLE] = style }
    }

    suspend fun setBubbleStyle(style: String) {
        context.dataStore.edit { it[Keys.BUBBLE_STYLE] = style }
    }

    suspend fun setWaterBodyMetrics(weightKg: Int, heightCm: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_WEIGHT_KG] = weightKg.coerceIn(30, 160)
            prefs[Keys.USER_HEIGHT_CM] = heightCm.coerceIn(120, 220)
        }
    }

    suspend fun setWaterUnitMode(mode: String) {
        context.dataStore.edit { it[Keys.WATER_UNIT_MODE] = mode }
    }

    suspend fun setWaterConsumedMl(dateKey: String, ml: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WATER_DATE_KEY] = dateKey
            prefs[Keys.WATER_CONSUMED_ML] = ml.coerceIn(0, 6000)
        }
    }

    suspend fun setCustomGeminiApiKey(apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setAiProviderMode(mode: String) {
        val safeMode = when (mode) {
            "FIREBASE", "PERSONAL_KEY" -> mode
            else -> "AUTO"
        }
        context.dataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER_MODE] = safeMode
        }
    }

    suspend fun setBlockedKeywords(csv: String) {
        val cleaned = csv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString(",")
        context.dataStore.edit { it[Keys.BLOCKED_KEYWORDS] = cleaned }
    }

    suspend fun updateStreak(current: Int, best: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENT_STREAK_DAYS] = current
            prefs[Keys.BEST_STREAK_DAYS] = maxOf(best, current)
        }
    }

    suspend fun applyCloudProfile(
        displayName: String,
        dailyGoalMinutes: Int,
        currentStreak: Int,
        bestStreak: Int,
        onboardingCompleted: Boolean
    ) {
        context.dataStore.edit { prefs ->
            if (displayName.isNotBlank()) prefs[Keys.USER_NAME] = displayName.trim()
            prefs[Keys.DAILY_GOAL_MINUTES] = dailyGoalMinutes.coerceIn(30, 720)
            prefs[Keys.CURRENT_STREAK_DAYS] = currentStreak.coerceAtLeast(0)
            prefs[Keys.BEST_STREAK_DAYS] = maxOf(bestStreak, currentStreak).coerceAtLeast(0)
            if (onboardingCompleted) prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setLocalModeSkipped(skipped: Boolean) {
        context.dataStore.edit { it[Keys.LOCAL_MODE_SKIPPED] = skipped }
    }

    suspend fun resetOnboarding() {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = false }
    }
}
