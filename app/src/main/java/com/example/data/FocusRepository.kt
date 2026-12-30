package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FocusRepository(
    private val db: AppDatabase
) {
    private fun formatDateKey(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun todayKey(): String = formatDateKey(Date())

    fun focusSecondsForDay(dateKey: String): Flow<Int> =
        db.focusSessionDao().getFocusSecondsForDay(dateKey)

    val allSessions: Flow<List<FocusSessionEntity>> = db.focusSessionDao().getAllSessions()
    val todayFocusSeconds: Flow<Int> = db.focusSessionDao().getFocusSecondsForDay(todayKey())
    val blockedApps: Flow<List<BlockedAppEntity>> = db.blockedAppDao().getAllApps()
    val schedules: Flow<List<ScheduleEntity>> = db.scheduleDao().getAllSchedules()
    val focusGroups: Flow<List<FocusGroupEntity>> = db.focusGroupDao().getAllGroups()
    val chatMessages: Flow<List<ChatMessageEntity>> = db.chatMessageDao().getAllMessages()
    val streakDays: Flow<List<StreakDayEntity>> = db.streakDayDao().getAllStreakDays()
    val diaryEntries: Flow<List<DiaryEntryEntity>> = db.diaryEntryDao().getAllEntries()
    val dailyHabits: Flow<List<DailyHabitEntity>> = db.dailyHabitDao().getAllHabits()
    val stickyNotes: Flow<List<StickyNoteEntity>> = db.stickyNoteDao().getAllNotes()
    val totalFocusSecondsFlow: Flow<List<FocusSessionEntity>> = allSessions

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
        val today = todayKey()
        if (db.dailyHabitDao().count() == 0) {
            db.dailyHabitDao().insertAll(
                listOf(
                    DailyHabitEntity(title = "Exercise · 30 min", isDone = false, dateKey = today, sortOrder = 0),
                    DailyHabitEntity(title = "Read · 10 pages", isDone = false, dateKey = today, sortOrder = 1),
                    DailyHabitEntity(title = "Revise yesterday", isDone = false, dateKey = today, sortOrder = 2),
                    DailyHabitEntity(title = "No phone before bed", isDone = false, dateKey = today, sortOrder = 3),
                    DailyHabitEntity(title = "Stretch · 5 min", isDone = false, dateKey = today, sortOrder = 4)
                )
            )
        } else {
            db.dailyHabitDao().resetIfNewDay(today)
        }
        // Clean out any legacy fake pre-seeded groups so users never see fabricated member counts
        db.focusGroupDao().deleteNonUserGroups()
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
        val totalDaySeconds = db.focusSessionDao().getFocusSecondsForDayOnce(today)
        val newDayMinutes = totalDaySeconds / 60
        // Require at least 1 full minute of total focus today to earn today's streak flame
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
     * Strict midnight-to-midnight (12:00 AM -> 12:00 AM) streak calculation from Day 0:
     * - A calendar day counts ONLY if the user logged >= 60 total focus seconds (>= 1 minute)
     *   within that local calendar day.
     * - If today has >= 1 minute, count consecutive qualifying days backward from today.
     * - Else if yesterday has >= 1 minute, keep the streak alive until midnight tonight.
     * - Else (neither today nor yesterday reached 1 minute), reset strictly to 0!
     */
    suspend fun computeCurrentStreakDays(): Int {
        val allSessions = db.focusSessionDao().getAllSessionsOnce()
        val secondsByDay = allSessions
            .groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.durationSeconds } }

        // Keep streak_days table honest with actual session logs
        val allStreakRows = db.streakDayDao().getAllStreakDaysOnce().associateBy { it.dateKey }

        fun isDayQualified(dateKey: String): Boolean {
            val loggedSeconds = secondsByDay[dateKey] ?: 0
            if (loggedSeconds >= 60) return true
            val row = allStreakRows[dateKey]
            return row != null && row.status == "STREAK" && row.focusMinutes >= 1
        }

        val cal = Calendar.getInstance()
        val todayKeyStr = formatDateKey(cal.time)
        if (!isDayQualified(todayKeyStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayKeyStr = formatDateKey(cal.time)
            if (!isDayQualified(yesterdayKeyStr)) {
                return 0
            }
        }

        var streak = 0
        for (i in 0 until 3650) {
            val key = formatDateKey(cal.time)
            if (isDayQualified(key)) {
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
        return entry.status == "STREAK" && entry.focusMinutes >= 1
    }

    data class CloudMergeResult(
        val recomputedStreak: Int,
        val mergedTotalSeconds: Int,
        val localOnlySessions: List<FocusSessionEntity>,
        val mergedStreakDays: List<StreakDayEntity>,
        val latestDateKey: String
    )

    private fun statusRank(status: String): Int = when (status) {
        "STREAK" -> 3
        "REPAIRED" -> 2
        "FREEZE" -> 2
        else -> 1
    }

    /**
     * Non-destructive merge when a user signs in after already using FocusTree locally.
     * NEVER clears existing Room sessions or streaks — only adds missing cloud records,
     * combines streak days using max focus minutes & strongest status, and returns
     * local-only records so they can be uploaded to Firestore immediately.
     */
    suspend fun mergeWithCloudBackup(
        cloudSessions: List<CloudFocusSession>,
        cloudStreakDays: List<CloudStreakDay>
    ): CloudMergeResult {
        val localSessions = db.focusSessionDao().getAllSessionsOnce()
        val localStreaks = db.streakDayDao().getAllStreakDaysOnce()

        // Signature key to prevent duplicate copies on repeated sign-ins
        // Uses dateKey + duration + mode + tag + timestamp rounded to 5s bucket
        fun exactKey(dateKey: String, duration: Int, mode: String, tag: String, timeMs: Long): String =
            "$dateKey|$duration|$mode|${tag.trim()}|${timeMs / 5000L}"

        // Track remaining unmatched counts per loose key (dateKey|duration|mode|tag)
        // in case Firestore serverTimestamp differed slightly from local clock
        fun looseKey(dateKey: String, duration: Int, mode: String, tag: String): String =
            "$dateKey|$duration|$mode|${tag.trim()}"

        val localExactCounts = mutableMapOf<String, Int>()
        val localLooseCounts = mutableMapOf<String, Int>()
        localSessions.forEach { s ->
            val ek = exactKey(s.dateKey, s.durationSeconds, s.mode, s.tag, s.timestamp)
            val lk = looseKey(s.dateKey, s.durationSeconds, s.mode, s.tag)
            localExactCounts[ek] = (localExactCounts[ek] ?: 0) + 1
            localLooseCounts[lk] = (localLooseCounts[lk] ?: 0) + 1
        }

        val cloudExactCounts = mutableMapOf<String, Int>()
        val cloudLooseCounts = mutableMapOf<String, Int>()
        val sessionsToInsertLocally = mutableListOf<FocusSessionEntity>()

        val remLocalExact = localExactCounts.toMutableMap()
        val remLocalLoose = localLooseCounts.toMutableMap()

        cloudSessions.forEach { cs ->
            val ts = cs.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            val ek = exactKey(cs.dateKey, cs.durationSeconds, cs.mode, cs.tag, ts)
            val lk = looseKey(cs.dateKey, cs.durationSeconds, cs.mode, cs.tag)
            cloudExactCounts[ek] = (cloudExactCounts[ek] ?: 0) + 1
            cloudLooseCounts[lk] = (cloudLooseCounts[lk] ?: 0) + 1

            val exactMatch = remLocalExact[ek] ?: 0
            val looseMatch = remLocalLoose[lk] ?: 0
            when {
                exactMatch > 0 -> {
                    remLocalExact[ek] = exactMatch - 1
                    remLocalLoose[lk] = (looseMatch - 1).coerceAtLeast(0)
                }
                looseMatch > 0 -> {
                    remLocalLoose[lk] = looseMatch - 1
                }
                else -> {
                    sessionsToInsertLocally.add(
                        FocusSessionEntity(
                            dateKey = cs.dateKey,
                            durationSeconds = cs.durationSeconds,
                            mode = cs.mode,
                            tag = cs.tag,
                            ultraFocus = cs.ultraFocus,
                            timestamp = ts
                        )
                    )
                }
            }
        }

        if (sessionsToInsertLocally.isNotEmpty()) {
            db.focusSessionDao().insertAll(sessionsToInsertLocally)
        }

        // Identify local-only sessions to back up to Firestore
        val remCloudExact = cloudExactCounts.toMutableMap()
        val remCloudLoose = cloudLooseCounts.toMutableMap()
        val localOnlySessions = mutableListOf<FocusSessionEntity>()
        localSessions.forEach { ls ->
            val ek = exactKey(ls.dateKey, ls.durationSeconds, ls.mode, ls.tag, ls.timestamp)
            val lk = looseKey(ls.dateKey, ls.durationSeconds, ls.mode, ls.tag)
            val exactMatch = remCloudExact[ek] ?: 0
            val looseMatch = remCloudLoose[lk] ?: 0
            when {
                exactMatch > 0 -> {
                    remCloudExact[ek] = exactMatch - 1
                    remCloudLoose[lk] = (looseMatch - 1).coerceAtLeast(0)
                }
                looseMatch > 0 -> {
                    remCloudLoose[lk] = looseMatch - 1
                }
                else -> localOnlySessions.add(ls)
            }
        }

        // Recompute daily totals from merged sessions so day minutes stay accurate
        val mergedSessions = db.focusSessionDao().getAllSessionsOnce()
        val minutesByDate = mergedSessions
            .groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.durationSeconds } / 60 }

        val mergedStreakMap = mutableMapOf<String, StreakDayEntity>()
        localStreaks.forEach { mergedStreakMap[it.dateKey] = it }
        cloudStreakDays.forEach { cd ->
            val existing = mergedStreakMap[cd.dateKey]
            val bestMinutes = maxOf(
                existing?.focusMinutes ?: 0,
                cd.focusMinutes,
                minutesByDate[cd.dateKey] ?: 0
            )
            val bestStatus = if (existing != null && statusRank(existing.status) >= statusRank(cd.status)) {
                existing.status
            } else {
                cd.status
            }
            mergedStreakMap[cd.dateKey] = StreakDayEntity(
                dateKey = cd.dateKey,
                status = bestStatus,
                focusMinutes = bestMinutes
            )
        }
        // Ensure every day with >= 1 focus minute from local/merged sessions gets a STREAK day
        minutesByDate.forEach { (dateKey, mins) ->
            if (mins >= 1) {
                val existing = mergedStreakMap[dateKey]
                val nextStatus = if (existing != null && statusRank(existing.status) >= statusRank("STREAK")) {
                    existing.status
                } else {
                    "STREAK"
                }
                mergedStreakMap[dateKey] = StreakDayEntity(
                    dateKey = dateKey,
                    status = nextStatus,
                    focusMinutes = maxOf(existing?.focusMinutes ?: 0, mins)
                )
            }
        }

        mergedStreakMap.values.forEach { day ->
            db.streakDayDao().upsert(day)
        }

        val recomputedStreak = computeCurrentStreakDays()
        val totalSeconds = db.focusSessionDao().getTotalFocusSeconds()
        val latestDateKey = mergedStreakMap.keys.maxOrNull() ?: ""
        return CloudMergeResult(
            recomputedStreak = recomputedStreak,
            mergedTotalSeconds = totalSeconds,
            localOnlySessions = localOnlySessions,
            mergedStreakDays = mergedStreakMap.values.sortedBy { it.dateKey },
            latestDateKey = latestDateKey
        )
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

    // Personal Focus Diary
    suspend fun saveDiaryEntry(
        title: String,
        note: String,
        photoUri: String,
        stamp: String,
        mood: String,
        focusMinutes: Int,
        focusSeconds: Int = focusMinutes * 60,
        streakDayAtSave: Int = 0,
        isPinned: Boolean = false
    ) {
        db.diaryEntryDao().insert(
            DiaryEntryEntity(
                dateKey = todayKey(),
                title = title.trim().ifBlank { "Focus Session" },
                note = note.trim(),
                photoUri = photoUri,
                stamp = stamp,
                mood = mood,
                focusMinutes = focusMinutes,
                focusSeconds = focusSeconds.coerceAtLeast(focusMinutes * 60),
                streakDayAtSave = streakDayAtSave.coerceAtLeast(0),
                isPinned = isPinned
            )
        )
    }

    suspend fun toggleDiaryPin(entry: DiaryEntryEntity) {
        db.diaryEntryDao().update(entry.copy(isPinned = !entry.isPinned))
    }

    suspend fun deleteDiaryEntry(id: Long) {
        db.diaryEntryDao().deleteById(id)
    }

    // Daily Habits
    suspend fun resetHabitsIfNewDay() {
        db.dailyHabitDao().resetIfNewDay(todayKey())
    }

    suspend fun addHabit(title: String) {
        if (title.isBlank()) return
        db.dailyHabitDao().insert(
            DailyHabitEntity(
                title = title.trim(),
                isDone = false,
                dateKey = todayKey(),
                sortOrder = 99
            )
        )
    }

    suspend fun toggleHabit(habit: DailyHabitEntity) {
        db.dailyHabitDao().update(habit.copy(isDone = !habit.isDone, dateKey = todayKey()))
    }

    suspend fun deleteHabit(id: Long) {
        db.dailyHabitDao().deleteById(id)
    }

    // Sticky Notes
    suspend fun addStickyNote(text: String, colorKey: String = "yellow") {
        if (text.isBlank()) return
        db.stickyNoteDao().insert(
            StickyNoteEntity(
                text = text.trim(),
                colorKey = colorKey,
                isPinned = false
            )
        )
    }

    suspend fun toggleStickyPin(note: StickyNoteEntity) {
        db.stickyNoteDao().update(note.copy(isPinned = !note.isPinned))
    }

    suspend fun deleteStickyNote(id: Long) {
        db.stickyNoteDao().deleteById(id)
    }
}
