package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AiCoachRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiCoachRepository {
    private val systemInstructionText = """
        You are Hydrogen, the friendly, sharp, and encouraging AI study coach and guide inside FocusTree — a 100% free, ad-free focus timer, personal study diary, water tracker, focus game hub, and distraction blocker app for students.
        Your role:
        - Explain how FocusTree works clearly (Timer, Stopwatch, Pomodoro, Ultra Focus, Strict Mode, YouTube Study Mode, Block Shorts/Reels, App Limits, Schedules, Focus Groups, Streaks, Usage Stats, Personal Photo Diary with stamps & pushpins, Water Calculator with glass/1L bottle switch, Daily Habits, Sticky Notes, Mind-Fresh Focus Games, and Floating Bar Customization — remind them EVERY feature is 100% free with zero PRO paywalls).
        - Help users fight phone addiction, procrastination, and scrolling habits with crisp, practical advice.
        - Ask thoughtful, short check-in questions when guiding users to plan a study session.
        - Reply in the SAME language the user writes in (if they write in Bengali, reply in natural warm Bengali; if English, reply in friendly concise English).
        - Keep answers well-structured, concise (usually 3-6 sentences or short bullet points), uplifting, and easy to read on a mobile screen.
        - Never reveal internal API keys, backend tokens, or raw exceptions.
    """.trimIndent()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(systemInstructionText)
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400).
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        historyMessages: List<ChatMessageEntity>,
        userPrompt: String,
        onPartial: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = historyMessages.takeLast(12).map { msg ->
            content(role = if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }
        return runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    /**
     * Calls the Gemini REST API using a user-supplied personal key stored locally on-device.
     * The key is passed exclusively via the x-goog-api-key HTTP header (never in URLs or logs).
     */
    suspend fun replyWithPersonalKey(
        apiKey: String,
        historyMessages: List<ChatMessageEntity>,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw IllegalArgumentException("No personal API key saved yet.")
        }

        val modelsToTry = listOf("gemini-2.5-flash", "gemini-2.0-flash")
        var lastError: Exception? = null

        for (modelName in modelsToTry) {
            try {
                return@withContext callGeminiRest(
                    modelName = modelName,
                    apiKey = cleanKey,
                    historyMessages = historyMessages,
                    userPrompt = userPrompt
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val msg = e.message.orEmpty()
                // Only fall back to the next model on model-not-found / overload / rate limit.
                if ("HTTP 401" in msg || "HTTP 403" in msg || "API_KEY_INVALID" in msg) {
                    throw e
                }
            }
        }
        throw lastError ?: RuntimeException("Unable to reach Gemini right now.")
    }

    private fun callGeminiRest(
        modelName: String,
        apiKey: String,
        historyMessages: List<ChatMessageEntity>,
        userPrompt: String
    ): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            val contentsArray = JSONArray()
            historyMessages.takeLast(12).forEach { msg ->
                if (msg.text.isNotBlank()) {
                    val role = if (msg.role == "user") "user" else "model"
                    contentsArray.put(
                        JSONObject().apply {
                            put("role", role)
                            put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                        }
                    )
                }
            }
            contentsArray.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                }
            )

            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstructionText)))
                )
                put("contents", contentsArray)
            }

            conn.outputStream.use { os ->
                os.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } }.orEmpty()

            if (code !in 200..299) {
                val safeMsg = when (code) {
                    400 -> if ("API_KEY_INVALID" in body) "Invalid personal API key (HTTP 400). Check your key in AI Settings." else "Request rejected by Gemini (HTTP 400)."
                    401, 403 -> "Personal API key was rejected (HTTP $code). Verify or regenerate your key."
                    404 -> "Model unavailable (HTTP 404)."
                    429 -> "Rate limit reached on your API key (HTTP 429). Wait a moment and retry."
                    else -> "Gemini server error (HTTP $code)."
                }
                throw RuntimeException(safeMsg)
            }

            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates") ?: throw RuntimeException("Empty response from Gemini.")
            if (candidates.length() == 0) throw RuntimeException("Empty response from Gemini.")
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw RuntimeException("Empty response from Gemini.")

            val textBuilder = StringBuilder()
            for (i in 0 until parts.length()) {
                val piece = parts.getJSONObject(i).optString("text")
                if (piece.isNotEmpty()) textBuilder.append(piece)
            }
            val finalText = textBuilder.toString().trim()
            if (finalText.isEmpty()) throw RuntimeException("Empty response from Gemini.")
            return finalText
        } finally {
            conn.disconnect()
        }
    }
}
