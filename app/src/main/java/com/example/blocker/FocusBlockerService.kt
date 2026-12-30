package com.example.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.example.MainActivity
import com.example.data.UsageStatsHelper

/**
 * Full real Android AccessibilityService powering FocusTree (100% free):
 * 1. Uninstall Protection — blocks App Info / Uninstall dialogs targeting FocusTree
 * 2. Active Focus & Scheduled Auto-Focus App Blocking
 * 3. Block Home Screen — returns student smoothly back to FocusTree during active focus
 * 4. Daily App Limits via accurate UsageStatsHelper
 * 5. YouTube Study Mode — blocks Shorts AND distracting Home feed while keeping Search & videos open!
 * 6. Instagram Reels & Facebook Reels blocking
 * 7. Website & Keyword Shield across major mobile browsers + YouTube Search
 */
class FocusBlockerService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastToastMs = 0L
    private var lastActionMs = 0L
    private var lastHomeBounceMs = 0L
    private val lastLimitCheckByPkg = mutableMapOf<String, Long>()
    private val blockedLimitCache = mutableMapOf<String, Boolean>()

    companion object {
        private const val YT_PACKAGE = "com.google.android.youtube"
        private const val IG_PACKAGE = "com.instagram.android"
        private const val FB_PACKAGE = "com.facebook.katana"

        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "com.brave.browser",
            "org.mozilla.firefox",
            "com.microsoft.emmx",
            "com.sec.android.app.sbrowser",
            "com.opera.browser",
            "com.opera.mini.native",
            "com.heytap.browser",
            "com.coloros.browser",
            "com.mi.globalbrowser"
        )

        private val UNINSTALL_PACKAGES = setOf(
            "com.android.settings",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.coloros.safecenter",
            "com.oplus.safecenter",
            "com.miui.securitycenter"
        )

        private val BLOCKED_SITE_KEYWORDS = listOf(
            "youtube.com/shorts",
            "m.youtube.com/shorts",
            "instagram.com/reels",
            "instagram.com",
            "facebook.com/reel",
            "facebook.com",
            "tiktok.com",
            "reddit.com",
            "x.com",
            "twitter.com"
        )

        private val YT_SHORTS_VIEW_IDS = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_player_overlay_container",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_container"
        )

        private val YT_VIDEO_OR_SEARCH_IDS = listOf(
            "com.google.android.youtube:id/watch_player",
            "com.google.android.youtube:id/player_fragment_container",
            "com.google.android.youtube:id/watch_while_time_bar_view",
            "com.google.android.youtube:id/search_edit_text",
            "com.google.android.youtube:id/search_box"
        )

        private val IG_REELS_VIEW_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/clips_viewer_root"
        )

        private val FB_REELS_VIEW_IDS = listOf(
            "com.facebook.katana:id/reels_viewer",
            "com.facebook.katana:id/fb_shorts_viewer_container"
        )

        private val YT_VIDEO_TITLE_IDS = listOf(
            "com.google.android.youtube:id/title",
            "com.google.android.youtube:id/video_title",
            "com.google.android.youtube:id/player_title",
            "com.google.android.youtube:id/video_info_title"
        )

        private val YT_NON_STUDY_KEYWORDS = listOf(
            "prank", "comedy", "roast", "vlog", "reaction", "funny", "meme", "memes",
            "gameplay", "free fire", "bgmi", "pubg", "minecraft", "gta", "valorant",
            "movie", "full movie", "trailer", "teaser", "song", "music video", "lyrics video",
            "dj ", "remix", "gossip", "celebrity", "cartoon", "anime", "shorts", "reels",
            "viral", "whatsapp status", "highlights", "ipl", "cricket match", "unboxing",
            "challenge", "episode", "serial", "natok", "standup", "tiktok",
            "ফানি", "কমেডি", "গান", "মুভি", "গেম", "ভাইরাল", "রোস্ট", "নাটক", "ব্লগ", "ট্রেলার", "মজার"
        )

        private val YT_STUDY_ALLOW_KEYWORDS = listOf(
            "study", "lecture", "class", "chapter", "lesson", "tutorial", "course",
            "exam", "test", "mcq", "notes", "revision", "solved", "solution", "formula",
            "math", "maths", "physics", "chemistry", "biology", "science", "history",
            "geography", "economics", "english", "grammar", "bengali", "bangla", "hindi",
            "coding", "programming", "python", "java", "kotlin", "computer", "upsc",
            "neet", "jee", "ssc", "hsc", "wbcs", "cbse", "icse", "ncert", "board",
            "preparation", "guide", "explain", "concept", "one shot", "syllabus",
            "ক্লাস", "অধ্যায়", "পড়া", "গণিত", "পদার্থ", "রসায়ন", "জীববিজ্ঞান",
            "বিজ্ঞান", "ইংরেজি", "বাংলা", "ইতিহাস", "ভূগোল", "সমাধান", "নোটস", "পরীক্ষা", "মাধ্যমিক", "উচ্চ মাধ্যমিক"
        )

        private val SYSTEM_SAFE_PACKAGES = setOf(
            "com.android.systemui",
            "com.google.android.inputmethod.latin",
            "com.android.phone",
            "com.android.server.telecom"
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg in SYSTEM_SAFE_PACKAGES) return

        val config = BlockerStateStore.readConfig(this)
        val now = SystemClock.elapsedRealtime()
        val throttleMs = if (pkg == YT_PACKAGE) 350L else 600L
        if (now - lastActionMs < throttleMs) return

        val focusShieldOn = config.isAnyFocusShieldActive()
        val root = rootInActiveWindow

        // 1. Real Uninstall Protection (guard App Info & Uninstall confirmation targeting FocusTree)
        if ((config.uninstallProtection || config.isStrictSession) && pkg in UNINSTALL_PACKAGES && root != null) {
            if (isTryingToUninstallFocusTree(root)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_HOME)
                showThrottledToast("FocusTree Uninstall Protection is active!")
                return
            }
        }

        // Skip normal Settings screens unless trying to uninstall FocusTree above
        if (pkg == "com.android.settings") return

        // 2. Block Home Screen during active focus session (returns directly to FocusTree!)
        if (config.isFocusSessionActive && config.blockHomeScreen) {
            val isLauncher = (config.defaultLauncherPackage.isNotBlank() && pkg == config.defaultLauncherPackage) ||
                pkg.contains("launcher", ignoreCase = true)
            if (isLauncher && now - lastHomeBounceMs > 1_800L) {
                lastHomeBounceMs = now
                lastActionMs = now
                val backToFocus = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                runCatching { startActivity(backToFocus) }
                showThrottledToast("Home screen blocked — stay in your focus session!")
                return
            }
        }

        // 3. Active Focus Session OR Scheduled Study Window app block
        if (focusShieldOn && pkg in config.blockedPackages) {
            val allowYoutubeForStudy = (pkg == YT_PACKAGE && config.youtubeStudyMode)
            if (!allowYoutubeForStudy) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_HOME)
                showThrottledToast("FocusTree blocked ${friendlyName(pkg)} during focus time")
                return
            }
        }

        // 4. Daily App Limit enforcement (real usage via screen-state-aware UsageStatsHelper)
        val dailyLimitMins = config.limitEnabledPackages[pkg]
        if (dailyLimitMins != null && dailyLimitMins > 0 && UsageStatsHelper.hasUsageAccess(this)) {
            val allowYoutubeStudy = (pkg == YT_PACKAGE && config.youtubeStudyMode && focusShieldOn)
            if (!allowYoutubeStudy && isDailyLimitExceeded(pkg, dailyLimitMins, now)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_HOME)
                showThrottledToast("Daily ${dailyLimitMins}m limit reached for ${friendlyName(pkg)}")
                return
            }
        }

        if (root == null) return

        // 5. YouTube Study Mode (block Shorts, Home/Subscriptions feeds, AND non-study videos!)
        if (pkg == YT_PACKAGE) {
            val studyModeActive = config.youtubeStudyMode && focusShieldOn
            val shortsSelected = containsSelectedLabelPartial(root, "Shorts")
            if ((config.blockYoutubeShorts || studyModeActive) &&
                (shortsSelected || containsAnyViewId(root, YT_SHORTS_VIEW_IDS))
            ) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("YouTube Shorts blocked — keep studying!")
                return
            }
            if (studyModeActive && isOnYoutubeDistractingFeed(root)) {
                val clickedSearch = tryClickYoutubeSearch(root)
                lastActionMs = now
                if (!clickedSearch) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
                showThrottledToast("Study Mode: Home feed blocked — use Search for lessons!")
                return
            }
            if (config.blockKeywords && config.blockedKeywords.isNotEmpty() && containsBlockedKeywordInNode(root, YT_PACKAGE, config.blockedKeywords)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("Keyword Shield blocked distracting search!")
                return
            }
            if (studyModeActive && config.strictYoutubeStudyFilter) {
                val videoReason = checkNonStudyYoutubeContent(root, config.blockedKeywords)
                if (videoReason != null) {
                    lastActionMs = now
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    showThrottledToast("Study Mode blocked non-study video ($videoReason)")
                    return
                }
            }
        }

        // 6. Instagram Reels blocking
        if (pkg == IG_PACKAGE && config.blockIgReels) {
            if (containsAnyViewId(root, IG_REELS_VIEW_IDS)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("Instagram Reels blocked by FocusTree")
                return
            }
        }

        // 7. Facebook Reels blocking
        if (pkg == FB_PACKAGE && config.blockFbReels) {
            if (containsAnyViewId(root, FB_REELS_VIEW_IDS) || containsSelectedLabel(root, "Reels")) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("Facebook Reels blocked by FocusTree")
                return
            }
        }

        // 8. Browser Block Websites & Keyword Shield
        if (pkg in BROWSER_PACKAGES && (config.blockWebsites || (config.blockKeywords && config.blockedKeywords.isNotEmpty()))) {
            val urlText = extractBrowserUrlText(root, pkg)
            if (urlText.isNotBlank()) {
                val lowerUrl = urlText.lowercase()
                if (config.blockWebsites && BLOCKED_SITE_KEYWORDS.any { it in lowerUrl }) {
                    lastActionMs = now
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    showThrottledToast("Distracting site blocked by FocusTree")
                    return
                }
                if (config.blockKeywords && config.blockedKeywords.any { kw -> kw.isNotBlank() && kw.lowercase() in lowerUrl }) {
                    lastActionMs = now
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    showThrottledToast("Keyword Shield blocked this search/page")
                }
            }
        }
    }

    override fun onInterrupt() = Unit

    private fun isTryingToUninstallFocusTree(root: AccessibilityNodeInfo): Boolean {
        val hasAppName = runCatching {
            root.findAccessibilityNodeInfosByText("FocusTree")
        }.getOrNull().orEmpty().isNotEmpty() ||
            runCatching {
                root.findAccessibilityNodeInfosByText(packageName)
            }.getOrNull().orEmpty().isNotEmpty()
        if (!hasAppName) return false

        val uninstallSignals = listOf("Uninstall", "uninstall", "আনইনস্টল", "Force stop", "Deactivate")
        return uninstallSignals.any { term ->
            runCatching { root.findAccessibilityNodeInfosByText(term) }
                .getOrNull().orEmpty().isNotEmpty()
        }
    }

    private fun isOnYoutubeDistractingFeed(root: AccessibilityNodeInfo): Boolean {
        // Never interrupt active video watching or Search input
        if (containsAnyViewId(root, YT_VIDEO_OR_SEARCH_IDS)) return false
        return containsSelectedLabelPartial(root, "Home") ||
            containsSelectedLabelPartial(root, "Subscriptions") ||
            containsSelectedLabelPartial(root, "Shorts")
    }

    private fun checkNonStudyYoutubeContent(
        root: AccessibilityNodeInfo,
        userKeywords: Set<String>
    ): String? {
        // Check active search text or video title when player is open
        val candidateTexts = mutableListOf<String>()
        val searchIds = listOf(
            "com.google.android.youtube:id/search_edit_text",
            "com.google.android.youtube:id/search_query",
            "com.google.android.youtube:id/search_box"
        )
        for (id in searchIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull().orEmpty()
            nodes.forEach { n -> n.text?.toString()?.takeIf { it.isNotBlank() }?.let(candidateTexts::add) }
        }
        val isWatchingVideo = containsAnyViewId(root, listOf("com.google.android.youtube:id/watch_player", "com.google.android.youtube:id/player_fragment_container"))
        if (isWatchingVideo) {
            for (id in YT_VIDEO_TITLE_IDS) {
                val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull().orEmpty()
                nodes.forEach { n -> n.text?.toString()?.takeIf { it.length >= 4 }?.let(candidateTexts::add) }
            }
        }
        if (candidateTexts.isEmpty()) return null

        val combined = candidateTexts.joinToString(" ").lowercase()
        val matchedCustom = userKeywords.firstOrNull { kw -> kw.isNotBlank() && kw.lowercase() in combined }
        if (matchedCustom != null) return matchedCustom

        val hasStudySignal = YT_STUDY_ALLOW_KEYWORDS.any { it in combined }
        val matchedEntertainment = YT_NON_STUDY_KEYWORDS.firstOrNull { it in combined }
        if (matchedEntertainment != null && !hasStudySignal) {
            return matchedEntertainment
        }
        return null
    }

    private fun containsSelectedLabelPartial(root: AccessibilityNodeInfo, label: String): Boolean {
        val matches = runCatching { root.findAccessibilityNodeInfosByText(label) }.getOrNull().orEmpty()
        return matches.any { node ->
            val desc = node.contentDescription?.toString().orEmpty()
            val text = node.text?.toString().orEmpty()
            val matched = text.contains(label, ignoreCase = true) || desc.contains(label, ignoreCase = true)
            matched && (node.isSelected || node.parent?.isSelected == true)
        }
    }

    private fun tryClickYoutubeSearch(root: AccessibilityNodeInfo): Boolean {
        val searchMatches = runCatching {
            root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/menu_item_1")
        }.getOrNull().orEmpty() +
            runCatching {
                root.findAccessibilityNodeInfosByText("Search")
            }.getOrNull().orEmpty()
        val clickable = searchMatches.firstOrNull { node ->
            val desc = node.contentDescription?.toString().orEmpty()
            node.isClickable && desc.contains("Search", ignoreCase = true)
        }
        return clickable?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
    }

    private fun containsBlockedKeywordInNode(
        root: AccessibilityNodeInfo,
        pkg: String,
        keywords: Set<String>
    ): Boolean {
        val ids = listOf(
            "$pkg:id/search_edit_text",
            "$pkg:id/search_query",
            "$pkg:id/search_box"
        )
        for (id in ids) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull().orEmpty()
            for (node in nodes) {
                val query = node.text?.toString()?.lowercase().orEmpty()
                if (query.isNotBlank() && keywords.any { kw -> kw.isNotBlank() && kw.lowercase() in query }) {
                    return true
                }
            }
        }
        return false
    }

    private fun isDailyLimitExceeded(pkg: String, limitMins: Int, nowMs: Long): Boolean {
        val lastCheck = lastLimitCheckByPkg[pkg] ?: 0L
        if (nowMs - lastCheck < 12_000L) {
            return blockedLimitCache[pkg] ?: false
        }
        lastLimitCheckByPkg[pkg] = nowMs
        val usedMins = UsageStatsHelper.getAppUsageTodayMinutes(this, pkg)
        val exceeded = usedMins >= limitMins
        blockedLimitCache[pkg] = exceeded
        return exceeded
    }

    private fun containsAnyViewId(root: AccessibilityNodeInfo, viewIds: List<String>): Boolean {
        for (id in viewIds) {
            val found = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!found.isNullOrEmpty()) return true
        }
        return false
    }

    private fun containsSelectedLabel(root: AccessibilityNodeInfo, label: String): Boolean {
        val matches = runCatching { root.findAccessibilityNodeInfosByText(label) }.getOrNull().orEmpty()
        return matches.any { node ->
            val desc = node.contentDescription?.toString().orEmpty()
            val text = node.text?.toString().orEmpty()
            val matched = text.equals(label, ignoreCase = true) || desc.equals(label, ignoreCase = true)
            matched && (node.isSelected || node.parent?.isSelected == true)
        }
    }

    private fun extractBrowserUrlText(root: AccessibilityNodeInfo, browserPkg: String): String {
        val urlBarIds = listOf(
            "$browserPkg:id/url_bar",
            "$browserPkg:id/mozac_browser_toolbar_url_view",
            "$browserPkg:id/location_bar_edit_text",
            "$browserPkg:id/address_bar_text",
            "$browserPkg:id/search_box_text"
        )
        for (id in urlBarIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull().orEmpty()
            val text = nodes.firstOrNull { !it.text.isNullOrBlank() }?.text?.toString()
            if (!text.isNullOrBlank()) return text
        }
        return ""
    }

    private fun friendlyName(pkg: String): String = when (pkg) {
        YT_PACKAGE -> "YouTube"
        IG_PACKAGE -> "Instagram"
        FB_PACKAGE -> "Facebook"
        "com.twitter.android" -> "X"
        "com.reddit.frontpage" -> "Reddit"
        "com.snapchat.android" -> "Snapchat"
        "com.whatsapp" -> "WhatsApp"
        else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }

    private fun showThrottledToast(message: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastToastMs < 2_500L) return
        lastToastMs = now
        mainHandler.post {
            runCatching {
                Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
