package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CloudSyncRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private val allowedModes = setOf("Timer", "Stopwatch", "Pomodoro")
    private val allowedStatuses = setOf("STREAK", "FREEZE", "REPAIRED", "MISSED")

    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your focus data.")
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)

    fun observeProfile(uid: String): Flow<Result<CloudUserProfile?>> {
        val path = "users/$uid"
        return userDocRef(uid)
            .snapshots()
            .map { snapshot ->
                Result.success(
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CloudUserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && firestoreError == null) throw error
                val ex = firestoreError ?: (error as? Exception) ?: Exception(error.message)
                handleFirestoreError(ex, OperationType.GET, path)
                emit(Result.failure(ex))
            }
    }

    suspend fun pullOrCreateProfile(
        fallbackDisplayName: String,
        fallbackDailyGoalMinutes: Int,
        fallbackOnboardingCompleted: Boolean
    ): Result<CloudBackupSnapshot> {
        val uid = runCatching { requireUserId() }.getOrElse {
            return Result.failure(it)
        }
        val path = "users/$uid"
        return try {
            val doc = userDocRef(uid).get().await()
            val profile = if (doc.exists()) {
                doc.toObject(
                    CloudUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: CloudUserProfile(userId = uid)
            } else {
                val safeName = sanitizeDisplayName(fallbackDisplayName)
                val safeGoal = fallbackDailyGoalMinutes.coerceIn(30, 720)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "dailyGoalMinutes" to safeGoal,
                    "totalFocusSeconds" to 0,
                    "currentStreakDays" to 0,
                    "bestStreakDays" to 0,
                    "lastFocusDateKey" to "",
                    "onboardingCompleted" to fallbackOnboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef(uid).set(payload).await()
                CloudUserProfile(
                    userId = uid,
                    displayName = safeName,
                    dailyGoalMinutes = safeGoal,
                    totalFocusSeconds = 0,
                    currentStreakDays = 0,
                    bestStreakDays = 0,
                    lastFocusDateKey = "",
                    onboardingCompleted = fallbackOnboardingCompleted
                )
            }

            val sessionsSnap = userDocRef(uid).collection("sessions").get().await()
            val sessions = sessionsSnap.documents.mapNotNull { snap ->
                snap.toObject(
                    CloudFocusSession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

            val streaksSnap = userDocRef(uid).collection("streaks").get().await()
            val streaks = streaksSnap.documents.mapNotNull { snap ->
                snap.toObject(
                    CloudStreakDay::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

            Result.success(CloudBackupSnapshot(profile, sessions, streaks))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(
        displayName: String? = null,
        dailyGoalMinutes: Int? = null,
        totalFocusSeconds: Int? = null,
        currentStreakDays: Int? = null,
        bestStreakDays: Int? = null,
        lastFocusDateKey: String? = null,
        onboardingCompleted: Boolean? = null
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse {
            return Result.failure(it)
        }
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (displayName != null) updates["displayName"] = sanitizeDisplayName(displayName)
            if (dailyGoalMinutes != null) updates["dailyGoalMinutes"] = dailyGoalMinutes.coerceIn(30, 720)
            if (totalFocusSeconds != null) updates["totalFocusSeconds"] = totalFocusSeconds.coerceAtLeast(0)
            if (currentStreakDays != null) updates["currentStreakDays"] = currentStreakDays.coerceAtLeast(0)
            if (bestStreakDays != null) updates["bestStreakDays"] = bestStreakDays.coerceAtLeast(0)
            if (lastFocusDateKey != null) updates["lastFocusDateKey"] = lastFocusDateKey.take(16)
            if (onboardingCompleted != null) updates["onboardingCompleted"] = onboardingCompleted

            userDocRef(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCompletedSessionAndStreak(
        dateKey: String,
        durationSeconds: Int,
        mode: String,
        tag: String,
        ultraFocus: Boolean,
        dayTotalFocusMinutes: Int,
        dayStatus: String,
        newTotalFocusSeconds: Int,
        currentStreakDays: Int,
        bestStreakDays: Int
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse {
            return Result.failure(it)
        }
        val sessionId = "s_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val sessionPath = "users/$uid/sessions/$sessionId"
        val streakPath = "users/$uid/streaks/$dateKey"
        return try {
            val safeMode = if (mode in allowedModes) mode else "Timer"
            val safeTag = tag.trim().ifBlank { "Untagged" }.take(40)
            val safeStatus = if (dayStatus in allowedStatuses) dayStatus else "STREAK"
            val safeDuration = durationSeconds.coerceIn(1, 86400)
            val safeDateKey = dateKey.take(12)

            // 1. Write session doc (no `id` field in map!)
            val sessionPayload = mapOf(
                "userId" to uid,
                "dateKey" to safeDateKey,
                "durationSeconds" to safeDuration,
                "mode" to safeMode,
                "tag" to safeTag,
                "ultraFocus" to ultraFocus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDocRef(uid).collection("sessions").document(sessionId).set(sessionPayload).await()

            // 2. Create or update streak day doc preserving immutable createdAt
            val streakRef = userDocRef(uid).collection("streaks").document(safeDateKey)
            val existingStreak = streakRef.get().await()
            if (existingStreak.exists()) {
                streakRef.update(
                    mapOf(
                        "status" to safeStatus,
                        "focusMinutes" to dayTotalFocusMinutes.coerceIn(0, 1440),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                streakRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to safeDateKey,
                        "status" to safeStatus,
                        "focusMinutes" to dayTotalFocusMinutes.coerceIn(0, 1440),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 3. Update profile aggregate totals & streak
            userDocRef(uid).update(
                mapOf(
                    "totalFocusSeconds" to newTotalFocusSeconds.coerceAtLeast(0),
                    "currentStreakDays" to currentStreakDays.coerceAtLeast(0),
                    "bestStreakDays" to maxOf(bestStreakDays, currentStreakDays).coerceAtLeast(0),
                    "lastFocusDateKey" to safeDateKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$sessionPath | $streakPath")
            Result.failure(e)
        }
    }

    suspend fun uploadMergedLocalData(
        localOnlySessions: List<FocusSessionEntity>,
        mergedStreakDays: List<StreakDayEntity>,
        newTotalFocusSeconds: Int,
        currentStreakDays: Int,
        bestStreakDays: Int,
        lastFocusDateKey: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse {
            return Result.failure(it)
        }
        val basePath = "users/$uid"
        return try {
            // Upload each local-only session without an `id` field in the document map
            localOnlySessions.forEach { s ->
                val sessionId = "s_${s.timestamp}_${UUID.randomUUID().toString().take(8)}"
                val safeMode = if (s.mode in allowedModes) s.mode else "Timer"
                val safeTag = s.tag.trim().ifBlank { "Untagged" }.take(40)
                val safeDuration = s.durationSeconds.coerceIn(1, 86400)
                val safeDateKey = s.dateKey.take(12)
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to safeDateKey,
                    "durationSeconds" to safeDuration,
                    "mode" to safeMode,
                    "tag" to safeTag,
                    "ultraFocus" to s.ultraFocus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef(uid).collection("sessions").document(sessionId).set(payload).await()
            }

            // Upsert merged streak days preserving immutable createdAt
            mergedStreakDays.forEach { d ->
                val safeDateKey = d.dateKey.take(12)
                val safeStatus = if (d.status in allowedStatuses) d.status else "STREAK"
                val safeMins = d.focusMinutes.coerceIn(0, 1440)
                val streakRef = userDocRef(uid).collection("streaks").document(safeDateKey)
                val existing = streakRef.get().await()
                if (existing.exists()) {
                    val prevMins = existing.getLong("focusMinutes")?.toInt() ?: 0
                    if (safeMins > prevMins || existing.getString("status") != safeStatus) {
                        streakRef.update(
                            mapOf(
                                "status" to safeStatus,
                                "focusMinutes" to maxOf(prevMins, safeMins),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } else {
                    streakRef.set(
                        mapOf(
                            "userId" to uid,
                            "dateKey" to safeDateKey,
                            "status" to safeStatus,
                            "focusMinutes" to safeMins,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            userDocRef(uid).update(
                mapOf(
                    "totalFocusSeconds" to newTotalFocusSeconds.coerceAtLeast(0),
                    "currentStreakDays" to currentStreakDays.coerceAtLeast(0),
                    "bestStreakDays" to maxOf(bestStreakDays, currentStreakDays).coerceAtLeast(0),
                    "lastFocusDateKey" to lastFocusDateKey.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    private fun sanitizeDisplayName(raw: String): String {
        return raw.trim().ifBlank { "J" }.take(60)
    }
}
