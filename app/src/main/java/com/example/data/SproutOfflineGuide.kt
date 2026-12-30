package com.example.data

/**
 * Built-in FocusTree Offline Guide used ONLY when live Gemini AI (Firebase) is not
 * configured in a standalone APK build. Always clearly badged in the UI as "Offline Guide"
 * so the user gets instant Bengali & English help without dead-end errors.
 */
object SproutOfflineGuide {
    private val bengaliRegex = Regex("[\\u0980-\\u09FF]")

    fun reply(prompt: String): String {
        val q = prompt.lowercase()
        val isBn = bengaliRegex.containsMatchIn(prompt) ||
            q.contains("bengali") ||
            q.contains("bangla") ||
            q.contains("বাংলা")

        return when {
            q.contains("reel") || q.contains("short") || q.contains("scroll") || q.contains("রিল") || q.contains("শর্ট") -> {
                if (isBn) {
                    """
                    Reels ও Shorts স্ক্রলিং থামাতে ৩টি সহজ ধাপ:
                    • Blocks ট্যাবে গিয়ে FocusTree Blocker (Accessibility) চালু করো।
                    • YouTube Shorts, IG Reels এবং Facebook Reels অন করে দাও।
                    • পড়াশোনার সময় YouTube Study Mode চালু রাখো — এতে Shorts ও Home feed ব্লক হবে, কিন্তু Search ও পড়ার ভিডিও খোলা থাকবে।
                    """.trimIndent()
                } else {
                    """
                    To break the Reels & Shorts loop:
                    • Open the Blocks tab and enable FocusTree Blocker (Accessibility).
                    • Turn on YouTube Shorts, IG Reels, and Facebook Reels blocking.
                    • Keep YouTube Study Mode ON — Shorts and the Home feed stay blocked while Search and study videos remain open.
                    """.trimIndent()
                }
            }

            q.contains("pomodoro") || q.contains("পোমোডোরো") -> {
                if (isBn) {
                    """
                    Pomodoro হলো ছোট ছোট ফোকাস ব্লকে পড়ার সেরা পদ্ধতি:
                    • ২৫ মিনিট পুরো মনোযোগে পড়ো (ফোন স্পর্শ না করে)।
                    • তারপর ৫ মিনিট ছোট ব্রেক নাও — চোখ ও মনকে বিশ্রাম দাও।
                    • ৪ বার শেষ হলে ১৫-২০ মিনিটের বড় ব্রেক নাও।
                    FocusTree-এর টাইমার ৫ মিনিট থেকে ৩ ঘণ্টা পর্যন্ত যেকোনো সময়ে সেট করা যায়!
                    """.trimIndent()
                } else {
                    """
                    Pomodoro helps you stay sharp without burning out:
                    • Focus deeply for 25 minutes with blocked distractions.
                    • Take a short 5-minute break to stretch and rest your eyes.
                    • Repeat 4 rounds, then take a longer 15–20 minute break.
                    In FocusTree, you can set durations in 5-minute steps all the way up to 3 hours.
                    """.trimIndent()
                }
            }

            q.contains("plan") || q.contains("4-hour") || q.contains("4 hour") || q.contains("রুটিন") || q.contains("প্ল্যান") -> {
                if (isBn) {
                    """
                    ৪ ঘণ্টার দারুণ স্টাডি প্ল্যান:
                    • সেশন ১ (৫০ মি.): সবচেয়ে কঠিন অধ্যায় + ১০ মি. ব্রেক
                    • সেশন ২ (৫০ মি.): অনুশীলন / প্রশ্ন সমাধান + ১০ মি. ব্রেক
                    • সেশন ৩ (৫০ মি.): নোটস রিভিশন + ১০ মি. ব্রেক
                    • সেশন ৪ (৫০ মি.): কুইজ / মক টেস্ট + ১০ মি. রিভিউ
                    শুরু করার আগে Strict Mode ও YouTube Study Mode অন করে নিতে পারো!
                    """.trimIndent()
                } else {
                    """
                    Here is a clean 4-hour deep study plan:
                    • Block 1 (50m): Hardest subject + 10m break
                    • Block 2 (50m): Practice problems + 10m break
                    • Block 3 (50m): Active recall & notes + 10m break
                    • Block 4 (50m): Mini test & mistake review + 10m wrap-up
                    Turn on Strict Mode and YouTube Study Mode before starting Block 1!
                    """.trimIndent()
                }
            }

            q.contains("quiz") || q.contains("কুইজ") -> {
                if (isBn) {
                    """
                    চটজলদি ফোকাস কুইজ (নিজেকে পরীক্ষা করো):
                    1. পড়া শুরু করার সময় তোমার সবচেয়ে বড় ডিস্ট্রাকশন কোনটি?
                    2. পরের ২৫ মিনিটে ঠিক কোন ১টি টপিক শেষ করতে চাও?
                    3. এখন কি ফোন পাশে রেখে Strict Mode চালু করতে পারবে?
                    নিজের উত্তর মনে ঠিক করে "Start focus timer"-এ ট্যাপ করো!
                    """.trimIndent()
                } else {
                    """
                    Quick Focus Check-in Quiz:
                    1. What is the #1 app pulling your attention right now?
                    2. Which single chapter or task will you finish in the next 25 minutes?
                    3. Are you ready to put your phone down and lock in with Strict Mode?
                    Pick your answer mentally, then tap Start focus timer!
                    """.trimIndent()
                }
            }

            q.contains("strict") || q.contains("স্ট্রিক") || q.contains("streak") || q.contains("স্ট্রেক") -> {
                if (isBn) {
                    """
                    Strict Mode ও Streak কীভাবে কাজ করে:
                    • Timer বা Pomodoro মোডে Strict Mode চালু করলে টাইমার ০:০০ না হওয়া পর্যন্ত সেশন বন্ধ করা যাবে না (প্রয়োজনে Pause বা Break নিতে পারবে)।
                    • Stopwatch মোডে Strict Mode বন্ধ রাখা হয়েছে যাতে তুমি কখনোই অসীম টাইমারে আটকে না যাও।
                    • প্রতিদিন অন্তত ১ মিনিট ফোকাস করলেই Streak বজায় থাকবে; একদিন মিস হলে পরের দিন আবার ০ থেকে শুরু হবে।
                    """.trimIndent()
                } else {
                    """
                    How Strict Mode & Streaks work:
                    • In Timer & Pomodoro modes, Strict Mode locks the session until 00:00 — you can pause or take a break, but you cannot quit early.
                    • Strict Mode is disabled in Stopwatch mode so you can never get trapped in an infinite timer.
                    • Focus at least 1 full minute daily to keep your streak alive.
                    """.trimIndent()
                }
            }

            q.contains("permission") || q.contains("পারমিশন") || q.contains("youtube") || q.contains("study mode") || q.contains("uninstall") -> {
                if (isBn) {
                    """
                    সব ফিচার পুরোপুরি কাজ করাতে Blocks ট্যাবে এই পারমিশনগুলো অন করো:
                    • Accessibility Blocker — অ্যাপ ব্লক, Shorts, Reels, YouTube Study Mode ও Keyword Shield-এর জন্য।
                    • Usage Access — সঠিক দৈনিক ও আগের দিনের Screen Time ও App Limits-এর জন্য।
                    • Display Over Other Apps — স্ক্রিনের ধারে ভাসমান ছোট টাইমার বাবলের জন্য।
                    • Do Not Disturb — ফোকাসের সময় নোটিফিকেশন সাইলেন্ট রাখতে।
                    • Device Admin (ঐচ্ছিক) — শক্তিশালী Uninstall Protection-এর জন্য।
                    """.trimIndent()
                } else {
                    """
                    Enable these permissions in the Blocks tab so every control works on your phone:
                    • Accessibility Blocker — enforces App Blocks, Shorts/Reels, YouTube Study Mode, and Keyword Shield.
                    • Usage Access — powers accurate multi-day Screen Time and daily app limits.
                    • Display Over Other Apps — shows the draggable floating mini-timer bubble.
                    • Do Not Disturb — silences notifications during active focus.
                    • Device Admin (optional) — locks Uninstall Protection at the OS level.
                    """.trimIndent()
                }
            }

            q.contains("explain") || q.contains("focustree") || q.contains("how") || q.contains("ব্যবহার") || q.contains("কিভাবে") -> {
                if (isBn) {
                    """
                    FocusTree হলো তোমার ১০০% ফ্রি ও অ্যাড-ফ্রি স্টাডি পার্টনার:
                    • Focus — ৫ মি. থেকে ৩ ঘণ্টা টাইমার, ব্যাকগ্রাউন্ড সার্ভিস ও ফ্লোটিং মিনি বাবল।
                    • Schedule — সকাল ও সন্ধ্যার অটো-ফোকাস রুটিন যা নিজে থেকেই অ্যাপ ব্লক করে।
                    • Blocks — অ্যাপ লিমিট, Shorts/Reels ব্লক, YouTube Study Mode (Search খোলা, Home ও Shorts বন্ধ), Keyword Shield ও Uninstall Protection।
                    • Usage Stats — আজকের ও আগের দিনের সঠিক স্ক্রিন টাইম ও সাপ্তাহিক চার্ট।
                    • Diary, Water & Games — সেশনের ছবি + স্ট্যাম্প পিন করো, ওজন/উচ্চতা অনুযায়ী জলের লক্ষ্য রাখো এবং ব্রেকে মাইন্ড-ফ্রেশ গেম খেলো।
                    • Customization — ফ্লোটিং বার, টাইমার বাবল ও অ্যাকসেন্ট থিম নিজের মতো সাজাও।
                    সব ফিচারই সবার জন্য সম্পূর্ণ ফ্রি!
                    """.trimIndent()
                } else {
                    """
                    FocusTree is your 100% free, ad-free study companion:
                    • Focus — 5m to 3h timer with background service & draggable floating mini-timer bubble.
                    • Schedule — automatic daily study blocks that shield distracting apps.
                    • Blocks — App Limits, Shorts/Reels blocker, YouTube Study Mode (Search & study videos open, Shorts/Home/entertainment blocked), Keyword Shield, and Uninstall Protection.
                    • Diary, Water & Games — pin stamped session photos, track daily hydration by weight & height, and play quick focus games on breaks.
                    • Customization Studio — customize your floating bottom bar, timer bubble shape, and accent colors.
                    Every feature is unlocked free forever!
                    """.trimIndent()
                }
            }

            else -> {
                if (isBn) {
                    """
                    আমি Hydrogen (Offline Guide)! আমি তোমাকে সাহায্য করতে পারি:
                    • FocusTree কীভাবে ব্যবহার করবে ও কোন পারমিশন কী কাজ করে
                    • ৪ ঘণ্টার স্টাডি প্ল্যান বা Pomodoro টেকনিক
                    • YouTube Shorts / IG Reels আসক্তি কমানোর টিপস
                    • Diary, Water Calculator, Games ও Customization গাইড
                    যেকোনো একটা লিখে জিজ্ঞেস করো!
                    """.trimIndent()
                } else {
                    """
                    Hi! I'm Hydrogen (Offline Guide). Ask me about:
                    • How FocusTree features & permissions work
                    • Building a 4-hour study plan or Pomodoro routine
                    • Stopping YouTube Shorts & Instagram Reels scrolling
                    • Diary, Water Calculator, Games & Customization tips
                    Pick a quick chip below or type your question!
                    """.trimIndent()
                }
            }
        }
    }
}
