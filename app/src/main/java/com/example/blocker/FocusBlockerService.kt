package com.example.blocker

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.example.data.UsageStatsHelper

/**
 * Real Android AccessibilityService powering FocusTree's 100% free blocker:
 * - Blocks distracting apps during active focus sessions
 * - Enforces daily app limits (when Usage Access is granted)
 * - Blocks YouTube Shorts while keeping normal study videos playable (YouTube Study Mode)
 * - Blocks Instagram Reels & Facebook Reels
 * - Blocks distracting social websites in common mobile browsers
 */
class FocusBlockerService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastToastMs = 0L
    private var lastActionMs = 0L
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
            "com.opera.mini.native"
        )

        private val BLOCKED_SITE_KEYWORDS = listOf(
            "youtube.com/shorts",
            "m.youtube.com/shorts",
            "instagram.com/reels",
            "facebook.com/reel",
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

        private val IG_REELS_VIEW_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/clips_viewer_root"
        )

        private val FB_REELS_VIEW_IDS = listOf(
            "com.facebook.katana:id/reels_viewer",
            "com.facebook.katana:id/fb_shorts_viewer_container"
        )

        private val SYSTEM_SAFE_PACKAGES = setOf(
            "com.android.systemui",
            "com.android.settings",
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
        // Prevent action spam loops while leaving the blocked screen
        if (now - lastActionMs < 650L) return

        // 1. Active Focus Session full app block (keeps YouTube allowed if YouTube Study Mode is ON)
        if (config.isFocusSessionActive && pkg in config.blockedPackages) {
            val allowYoutubeForStudy = (pkg == YT_PACKAGE && config.youtubeStudyMode)
            if (!allowYoutubeForStudy) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_HOME)
                showThrottledToast("FocusTree blocked ${friendlyName(pkg)} during your session")
                return
            }
        }

        // 2. Daily App Limit enforcement (real usage via UsageStatsManager)
        val dailyLimitMins = config.limitEnabledPackages[pkg]
        if (dailyLimitMins != null && dailyLimitMins > 0 && UsageStatsHelper.hasUsageAccess(this)) {
            val allowYoutubeStudy = (pkg == YT_PACKAGE && config.youtubeStudyMode && config.isFocusSessionActive)
            if (!allowYoutubeStudy && isDailyLimitExceeded(pkg, dailyLimitMins, now)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_HOME)
                showThrottledToast("Daily ${dailyLimitMins}m limit reached for ${friendlyName(pkg)}")
                return
            }
        }

        val root = rootInActiveWindow ?: return

        // 3. YouTube Shorts blocking (keeps normal/long study videos open!)
        if (pkg == YT_PACKAGE && (config.blockYoutubeShorts || (config.youtubeStudyMode && config.isFocusSessionActive))) {
            if (containsAnyViewId(root, YT_SHORTS_VIEW_IDS)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("YouTube Shorts blocked — keep studying!")
                return
            }
        }

        // 4. Instagram Reels blocking
        if (pkg == IG_PACKAGE && config.blockIgReels) {
            if (containsAnyViewId(root, IG_REELS_VIEW_IDS)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("Instagram Reels blocked by FocusTree")
                return
            }
        }

        // 5. Facebook Reels blocking
        if (pkg == FB_PACKAGE && config.blockFbReels) {
            if (containsAnyViewId(root, FB_REELS_VIEW_IDS) || containsReelsOverlayText(root)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("Facebook Reels blocked by FocusTree")
                return
            }
        }

        // 6. Browser distracting social site blocking
        if (pkg in BROWSER_PACKAGES && config.blockWebsites) {
            if (containsBlockedUrl(root, pkg)) {
                lastActionMs = now
                performGlobalAction(GLOBAL_ACTION_BACK)
                showThrottledToast("Distracting site blocked by FocusTree")
            }
        }
    }

    override fun onInterrupt() {
        // No continuous feedback active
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
            if (!found.isNullOrEmpty()) {
                return true
            }
        }
        return false
    }

    private fun containsReelsOverlayText(root: AccessibilityNodeInfo): Boolean {
        val matches = runCatching { root.findAccessibilityNodeInfosByText("Reels") }.getOrNull().orEmpty()
        return matches.any { node ->
            val desc = node.contentDescription?.toString().orEmpty()
            val text = node.text?.toString().orEmpty()
            val cls = node.className?.toString().orEmpty()
            (text.equals("Reels", ignoreCase = true) || desc.contains("Reels", ignoreCase = true)) &&
                (cls.contains("TextView") || cls.contains("ViewGroup")) &&
                node.isSelected
        }
    }

    private fun containsBlockedUrl(root: AccessibilityNodeInfo, browserPkg: String): Boolean {
        val urlBarIds = listOf(
            "$browserPkg:id/url_bar",
            "$browserPkg:id/mozac_browser_toolbar_url_view",
            "$browserPkg:id/location_bar_edit_text"
        )
        for (id in urlBarIds) {
            val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull().orEmpty()
            for (node in nodes) {
                val url = node.text?.toString()?.lowercase().orEmpty()
                if (url.isNotBlank() && BLOCKED_SITE_KEYWORDS.any { it in url }) {
                    return true
                }
            }
        }
        return false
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
