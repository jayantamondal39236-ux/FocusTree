package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.security.MessageDigest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.firebase.isFirebaseInitialized
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun Context?.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"

    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    @Suppress("DEPRECATION")
    private fun getAppSigningSha1(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                if (signingInfo == null) return@runCatching null
                val signatures = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                signatures?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }

    private fun buildFriendlyAuthError(context: Context, error: Throwable): String {
        val raw = error.message.orEmpty()
        val lower = raw.lowercase()
        val sha1 = getAppSigningSha1(context)
        val isConfigError = lower.contains("28444") ||
            lower.contains("developer_error") ||
            lower.contains("developer console") ||
            lower.contains("sha-1") ||
            lower.contains("sha1") ||
            lower.contains("not set up correctly") ||
            lower.contains("reauth") ||
            lower.contains("10:") ||
            lower.contains("api_not_connected") ||
            lower.contains("invalid client") ||
            error is NoCredentialException

        return when {
            lower.contains("network") || lower.contains("connection") ->
                "No internet connection. Please connect and try Google Sign-In again."
            error is NoCredentialException -> {
                val shaHint = if (!sha1.isNullOrBlank()) "\nApp SHA-1: $sha1" else ""
                "No Google account credential found for this build. Make sure a Google account is added on your phone. If you built this APK from GitHub, add its SHA-1 fingerprint in Firebase Console.$shaHint"
            }
            isConfigError -> {
                val shaHint = if (!sha1.isNullOrBlank()) "\nApp SHA-1: $sha1" else ""
                "Google Sign-In configuration mismatch for this APK. Add this app's SHA-1 fingerprint in Firebase Console → Project Settings and rebuild.$shaHint"
            }
            raw.isNotBlank() -> raw
            else -> "Couldn't sign in with Google. Please try again."
        }
    }

    private suspend fun exchangeGoogleCredential(
        credential: androidx.credentials.Credential
    ): Result<FirebaseUser> {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
            val user = Firebase.auth.signInWithCredential(firebaseCred).await().user
            return if (user != null) {
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Google Sign-In returned no account."))
            }
        }
        return Result.failure(IllegalStateException("Unexpected credential returned from Google."))
    }

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        if (!isFirebaseInitialized(context)) return null
        val current = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (current != null) return current
        val activity = context.findActivity() ?: return null
        val serverClientId = resolveWebClientId(context) ?: return null

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = CredentialManager.create(activity).getCredential(activity, request)
            exchangeGoogleCredential(response.credential).getOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            null
        } catch (_: GetCredentialCancellationException) {
            null
        } catch (e: Exception) {
            Log.d(TAG, "Silent sign-in skipped: ${e.message}")
            null
        }
    }

    suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
        if (!isFirebaseInitialized(context)) {
            return Result.failure(
                IllegalStateException("Google Cloud (google-services.json) is not configured in this build. Your data stays safe locally on this phone.")
            )
        }
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Unable to open Google Sign-In right now."))
        val serverClientId = resolveWebClientId(context)
            ?: return Result.failure(
                IllegalStateException("Missing Google Web Client ID (default_web_client_id). Check google-services.json and rebuild.")
            )

        val credentialManager = CredentialManager.create(activity)

        // Primary flow: dedicated Google Sign-In bottom sheet button
        val primaryError: Throwable? = try {
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val response = credentialManager.getCredential(activity, request)
            return exchangeGoogleCredential(response.credential)
        } catch (e: GetCredentialCancellationException) {
            return Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Primary GetSignInWithGoogleOption failed, trying fallback", e)
            e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase auth error on primary sign-in", e)
            return Result.failure(IllegalStateException(buildFriendlyAuthError(context, e), e))
        }

        // Fallback flow: GetGoogleIdOption (helps on Oppo/Realme/ColorOS & older Play Services)
        return try {
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(fallbackOption)
                .build()
            val response = credentialManager.getCredential(activity, fallbackRequest)
            exchangeGoogleCredential(response.credential)
        } catch (e: GetCredentialCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback GetGoogleIdOption failed", e)
            val bestError = if (e is NoCredentialException && primaryError != null) primaryError else e
            Result.failure(IllegalStateException(buildFriendlyAuthError(context, bestError), bestError))
        }
    }

    suspend fun signOutGoogle(context: Context) {
        withContext(NonCancellable + Dispatchers.IO) {
            runCatching {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching {
                Firebase.auth.signOut()
            }
        }
    }
}
