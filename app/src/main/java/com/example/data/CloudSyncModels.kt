package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    val userId: String = "",
    val displayName: String = "J",
    val dailyGoalMinutes: Int = 480,
    val totalFocusSeconds: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val lastFocusDateKey: String = "",
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val durationSeconds: Int = 0,
    val mode: String = "Timer",
    val tag: String = "Untagged",
    val ultraFocus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudStreakDay(
    val userId: String = "",
    val dateKey: String = "",
    val status: String = "STREAK",
    val focusMinutes: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudBackupSnapshot(
    val profile: CloudUserProfile,
    val sessions: List<CloudFocusSession>,
    val streakDays: List<CloudStreakDay>
)
