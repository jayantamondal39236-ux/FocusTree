package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val durationSeconds: Int,
    val mode: String,
    val tag: String,
    val ultraFocus: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val id: String,
    val name: String,
    val packageName: String,
    val iconKey: String,
    val category: String,
    val dailyLimitMinutes: Int,
    val isLimitEnabled: Boolean,
    val isBlockedInFocus: Boolean
)

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val iconKey: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysMask: Int, // bit 0 = Mon .. bit 6 = Sun
    val isEnabled: Boolean
)

@Entity(tableName = "focus_groups")
data class FocusGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val membersLabel: String,
    val memberCount: Int,
    val isUserGroup: Boolean,
    val isJoined: Boolean,
    val categoryTag: String
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "streak_days")
data class StreakDayEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val status: String, // "STREAK", "FREEZE", "REPAIRED", "MISSED"
    val focusMinutes: Int
)

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val title: String,
    val note: String,
    val photoUri: String = "",
    val stamp: String = "LOCKED IN",
    val mood: String = "Focused",
    val focusMinutes: Int = 0,
    val focusSeconds: Int = 0,
    val streakDayAtSave: Int = 0,
    val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_habits")
data class DailyHabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isDone: Boolean = false,
    val dateKey: String = "",
    val sortOrder: Int = 0
)

@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val colorKey: String = "yellow", // "yellow", "mint", "blue", "pink"
    val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY timestamp DESC")
    suspend fun getAllSessionsOnce(): List<FocusSessionEntity>

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM focus_sessions WHERE dateKey = :dateKey")
    fun getFocusSecondsForDay(dateKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM focus_sessions WHERE dateKey = :dateKey")
    suspend fun getFocusSecondsForDayOnce(dateKey: String): Int

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM focus_sessions")
    suspend fun getTotalFocusSeconds(): Int

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)
}

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY name ASC")
    fun getAllApps(): Flow<List<BlockedAppEntity>>

    @Query("SELECT COUNT(*) FROM blocked_apps")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(apps: List<BlockedAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: BlockedAppEntity)

    @Update
    suspend fun update(app: BlockedAppEntity)

    @Query("DELETE FROM blocked_apps WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY startHour ASC, startMinute ASC")
    fun getAllSchedules(): Flow<List<ScheduleEntity>>

    @Query("SELECT COUNT(*) FROM schedules")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: ScheduleEntity)

    @Update
    suspend fun update(schedule: ScheduleEntity)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FocusGroupDao {
    @Query("SELECT * FROM focus_groups ORDER BY isJoined DESC, memberCount DESC")
    fun getAllGroups(): Flow<List<FocusGroupEntity>>

    @Query("SELECT COUNT(*) FROM focus_groups")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<FocusGroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: FocusGroupEntity)

    @Query("UPDATE focus_groups SET isJoined = :joined, memberCount = memberCount + :delta WHERE id = :id")
    suspend fun setJoined(id: String, joined: Boolean, delta: Int)

    @Query("DELETE FROM focus_groups WHERE isUserGroup = 0")
    suspend fun deleteNonUserGroups()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY id ASC")
    fun getAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface StreakDayDao {
    @Query("SELECT * FROM streak_days ORDER BY dateKey ASC")
    fun getAllStreakDays(): Flow<List<StreakDayEntity>>

    @Query("SELECT * FROM streak_days ORDER BY dateKey ASC")
    suspend fun getAllStreakDaysOnce(): List<StreakDayEntity>

    @Query("SELECT * FROM streak_days WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(dateKey: String): StreakDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(day: StreakDayEntity)

    @Query("DELETE FROM streak_days")
    suspend fun clearAll()
}

@Dao
interface DiaryEntryDao {
    @Query("SELECT * FROM diary_entries ORDER BY isPinned DESC, timestamp DESC")
    fun getAllEntries(): Flow<List<DiaryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DiaryEntryEntity)

    @Update
    suspend fun update(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DailyHabitDao {
    @Query("SELECT * FROM daily_habits ORDER BY sortOrder ASC, id ASC")
    fun getAllHabits(): Flow<List<DailyHabitEntity>>

    @Query("SELECT COUNT(*) FROM daily_habits")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: DailyHabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(habits: List<DailyHabitEntity>)

    @Update
    suspend fun update(habit: DailyHabitEntity)

    @Query("UPDATE daily_habits SET isDone = 0, dateKey = :todayKey WHERE dateKey != :todayKey")
    suspend fun resetIfNewDay(todayKey: String)

    @Query("DELETE FROM daily_habits WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface StickyNoteDao {
    @Query("SELECT * FROM sticky_notes ORDER BY isPinned DESC, timestamp DESC")
    fun getAllNotes(): Flow<List<StickyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: StickyNoteEntity)

    @Update
    suspend fun update(note: StickyNoteEntity)

    @Query("DELETE FROM sticky_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        FocusSessionEntity::class,
        BlockedAppEntity::class,
        ScheduleEntity::class,
        FocusGroupEntity::class,
        ChatMessageEntity::class,
        StreakDayEntity::class,
        DiaryEntryEntity::class,
        DailyHabitEntity::class,
        StickyNoteEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun focusGroupDao(): FocusGroupDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun streakDayDao(): StreakDayDao
    abstract fun diaryEntryDao(): DiaryEntryDao
    abstract fun dailyHabitDao(): DailyHabitDao
    abstract fun stickyNoteDao(): StickyNoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `diary_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `photoUri` TEXT NOT NULL,
                        `stamp` TEXT NOT NULL,
                        `mood` TEXT NOT NULL,
                        `focusMinutes` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_habits` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sticky_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `text` TEXT NOT NULL,
                        `colorKey` TEXT NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `diary_entries` ADD COLUMN `focusSeconds` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `diary_entries` ADD COLUMN `streakDayAtSave` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focustree.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
