package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FocusRepository(
    private val db: AppDatabase
) {
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = dateFormatter.format(Date())

    val allSessions: Flow<List<FocusSessionEntity>> = db.focusSessionDao().getAllSessions()
    val todayFocusSeconds: Flow<Int> = db.focusSessionDao().getFocusSecondsForDay(todayKey())
    val blockedApps: Flow<List<BlockedAppEntity>> = db.blockedAppDao().getAllApps()
    val schedules: Flow<List<ScheduleEntity>> = db.scheduleDao().getAllSchedules()
    val focusGroups: Flow<List<FocusGroupEntity>> = db.focusGroupDao().getAllGroups()
    val chatMessages: Flow<List<ChatMessageEntity>> = db.chatMessageDao().getAllMessages()
    val streakDays: Flow<List<StreakDayEntity>> = db.streakDayDao().getAllStreakDays()

    suspend fun seedIfNeeded() {
        if (db.blockedAppDao().count() == 0) {
            db.blockedAppDao().insertAll(
                listOf(
                    BlockedAppEntity("fb", "Facebook", "com.facebook.katana", "facebook", "Distracting", 60, true, true),
                    BlockedAppEntity("yt", "YouTube", "com.google.android.youtube", "youtube", "Distracting", 40, true, true),
                    BlockedAppEntity("ig", "Instagram", "com.instagram.android", "instagram", "Distracting", 30, false, true),
                    BlockedAppEntity("x", "X", "com.twitter.android", "x", "Distracting", 20, false, true),
                    BlockedAppEntity("reddit", "Reddit", "com.reddit.frontpage", "reddit", "Distracting", 25, false, true),
                    BlockedAppEntity("snap", "Snapchat", "com.snapchat.android", "snapchat", "Distracting", 20, false, true),
                    BlockedAppEntity("wa", "WhatsApp", "com.whatsapp", "whatsapp", "Others", 45, false, true),
                    BlockedAppEntity("games", "Mobile Games", "com.games.bundle", "games", "Others", 30, false, true),
                    BlockedAppEntity("browser", "Social Web", "com.android.chrome", "web", "Distracting", 30, false, true)
                )
            )
        }
        if (db.scheduleDao().count() == 0) {
            db.scheduleDao().insert(
                ScheduleEntity(
                    title = "Morning Study",
                    iconKey = "morning",
                    startHour = 6,
                    startMinute = 0,
                    endHour = 8,
                    endMinute = 0,
                    daysMask = 0b0111111, // Mon-Sun
                    isEnabled = true
                )
            )
            db.scheduleDao().insert(
                ScheduleEntity(
                    title = "Evening Revision",
                    iconKey = "evening",
                    startHour = 19,
                    startMinute = 0,
                    endHour = 21,
                    endMinute = 0,
                    daysMask = 0b0011111, // Mon-Fri
                    isEnabled = true
                )
            )
        }
        if (db.focusGroupDao().count() == 0) {
            db.focusGroupDao().insertAll(
                listOf(
                    FocusGroupEntity("g1", "10th topper", "16k+ members", 16240, false, false, "Board Exams"),
                    FocusGroupEntity("g2", "studious guyss!~♡10th", "883 members", 883, false, false, "Study Club"),
                    FocusGroupEntity("g3", "Next Toppers", "6.4k+ members", 6412, false, false, "Daily Goals"),
                    FocusGroupEntity("g4", "JEE & NEET Warriors", "12.1k+ members", 12104, false, false, "Competitive"),
                    FocusGroupEntity("g5", "Coding Night Owls", "4.2k+ members", 4218, false, false, "Deep Work")
                )
            )
        }
        // Start honestly at 0m focus and 0 day streak — no fake seeded session!
    }

    suspend fun getTotalFocusSeconds(): Int = db.focusSessionDao().getTotalFocusSeconds()

    suspend fun getStreakDay(dateKey: String): StreakDayEntity? = db.streakDayDao().getByDate(dateKey)

    suspend fun recordCompletedSession(
        durationSeconds: Int,
        mode: String,
        tag: String,
        ultraFocus: Boolean
    ): Triple<Int, Int, Int> { // (newStreak, dayTotalMinutes, newTotalFocusSeconds)
        val safeDuration = durationSeconds.coerceAtLeast(1)
        val today = todayKey()
        db.focusSessionDao().insertSession(
            FocusSessionEntity(
                dateKey = today,
                durationSeconds = safeDuration,
                mode = mode,
                tag = tag,
                ultraFocus = ultraFocus
            )
        )
        val existing = db.streakDayDao().getByDate(today)
        val addedMinutes = (safeDuration / 60).coerceAtLeast(if (safeDuration >= 60) 1 else 0)
        val newDayMinutes = (existing?.focusMinutes ?: 0) + addedMinutes
        // Require at least 1 full minute of focus to earn today's streak flame
        if (newDayMinutes >= 1) {
            db.streakDayDao().upsert(
                StreakDayEntity(
                    dateKey = today,
                    status = "STREAK",
                    focusMinutes = newDayMinutes
                )
            )
        }
        val streak = computeCurrentStreakDays()
        val totalSeconds = db.focusSessionDao().getTotalFocusSeconds()
        return Triple(streak, newDayMinutes, totalSeconds)
    }

    /**
     * Strict streak calculation:
     * - If today has a valid STREAK/FREEZE/REPAIRED day with >= 1 focus minute, count backward from today.
     * - Else if yesterday has a valid day, keep the streak alive while user still has today to focus.
     * - Else (neither today nor yesterday met the goal), automatically reset streak to 0!
     */
    suspend fun computeCurrentStreakDays(): Int {
        val cal = Calendar.getInstance()
        val todayEntry = db.streakDayDao().getByDate(dateFormatter.format(cal.time))
        val todayValid = isStreakEntryValid(todayEntry)

        if (!todayValid) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayEntry = db.streakDayDao().getByDate(dateFormatter.format(cal.time))
            if (!isStreakEntryValid(yesterdayEntry)) {
                return 0
            }
        }

        var streak = 0
        for (i in 0 until 365) {
            val key = dateFormatter.format(cal.time)
            val entry = db.streakDayDao().getByDate(key)
            if (isStreakEntryValid(entry)) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    private fun isStreakEntryValid(entry: StreakDayEntity?): Boolean {
        if (entry == null) return false
        return when (entry.status) {
            "FREEZE", "REPAIRED" -> true
            "STREAK" -> entry.focusMinutes >= 1
            else -> false
        }
    }

    suspend fun replaceWithCloudBackup(
        sessions: List<CloudFocusSession>,
        streakDays: List<CloudStreakDay>
    ): Int {
        db.focusSessionDao().clearAll()
        if (sessions.isNotEmpty()) {
            db.focusSessionDao().insertAll(
                sessions.map { s ->
                    FocusSessionEntity(
                        dateKey = s.dateKey,
                        durationSeconds = s.durationSeconds,
                        mode = s.mode,
                        tag = s.tag,
                        ultraFocus = s.ultraFocus,
                        timestamp = s.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }
            )
        }
        db.streakDayDao().clearAll()
        streakDays.forEach { d ->
            db.streakDayDao().upsert(
                StreakDayEntity(
                    dateKey = d.dateKey,
                    status = d.status,
                    focusMinutes = d.focusMinutes
                )
            )
        }
        return computeCurrentStreakDays()
    }

    suspend fun clearUserFocusData() {
        db.focusSessionDao().clearAll()
        db.streakDayDao().clearAll()
    }

    suspend fun toggleAppLimit(app: BlockedAppEntity) {
        db.blockedAppDao().update(app.copy(isLimitEnabled = !app.isLimitEnabled))
    }

    suspend fun toggleAppFocusBlock(app: BlockedAppEntity) {
        db.blockedAppDao().update(app.copy(isBlockedInFocus = !app.isBlockedInFocus))
    }

    suspend fun updateAppLimitMinutes(app: BlockedAppEntity, minutes: Int) {
        db.blockedAppDao().update(app.copy(dailyLimitMinutes = minutes.coerceIn(5, 360), isLimitEnabled = true))
    }

    suspend fun applyDistractingSelection(selectedIds: Set<String>) {
        // Pre-configure focus blocks cleanly without dropping defaults
        // Handled via caller reading current list and updating
    }

    suspend fun addCustomBlockedApp(name: String, limitMinutes: Int, category: String) {
        val id = "custom_${System.currentTimeMillis()}"
        db.blockedAppDao().upsert(
            BlockedAppEntity(
                id = id,
                name = name.trim(),
                packageName = "custom.${name.lowercase(Locale.US).replace(" ", ".")}",
                iconKey = "app",
                category = category,
                dailyLimitMinutes = limitMinutes.coerceIn(5, 360),
                isLimitEnabled = true,
                isBlockedInFocus = true
            )
        )
    }

    suspend fun addSchedule(
        title: String,
        iconKey: String,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        daysMask: Int
    ) {
        db.scheduleDao().insert(
            ScheduleEntity(
                title = title.trim(),
                iconKey = iconKey,
                startHour = startHour,
                startMinute = startMinute,
                endHour = endHour,
                endMinute = endMinute,
                daysMask = daysMask,
                isEnabled = true
            )
        )
    }

    suspend fun toggleSchedule(schedule: ScheduleEntity) {
        db.scheduleDao().update(schedule.copy(isEnabled = !schedule.isEnabled))
    }

    suspend fun deleteSchedule(id: Long) {
        db.scheduleDao().deleteById(id)
    }

    suspend fun toggleGroupJoin(group: FocusGroupEntity) {
        val joining = !group.isJoined
        db.focusGroupDao().setJoined(group.id, joining, if (joining) 1 else -1)
    }

    suspend fun createGroup(name: String, category: String) {
        val id = "user_group_${System.currentTimeMillis()}"
        db.focusGroupDao().upsert(
            FocusGroupEntity(
                id = id,
                name = name.trim(),
                membersLabel = "1 member",
                memberCount = 1,
                isUserGroup = true,
                isJoined = true,
                categoryTag = category.ifBlank { "Study Group" }
            )
        )
    }

    suspend fun saveChatMessage(role: String, text: String) {
        db.chatMessageDao().insert(ChatMessageEntity(role = role, text = text))
    }

    suspend fun clearChatHistory() {
        db.chatMessageDao().clearAll()
    }
}
