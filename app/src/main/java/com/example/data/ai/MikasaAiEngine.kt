package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.example.data.model.CharacterProfile
import com.example.data.model.CompanionEmotion
import com.example.data.model.CompanionMemory
import com.example.data.model.GitHubRepoResult
import com.example.data.repository.SupabaseGeminiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

private const val TAG = "MikasaAiEngine"

data class ParsedDeviceCommand(
    val toolName: String,
    val targetAppOrQuery: String,
    val recipient: String,
    val messageBody: String,
    val companionTarget: String,
    val requiresConfirmation: Boolean,
    val summary: String
)

class MikasaAiEngine(context: Context) {
    private val gemini = SupabaseGeminiClient(context.applicationContext)
    private val httpClient by lazy {
        OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    }

    fun streamCompanionReply(
        companion: CharacterProfile,
        userPrompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<CompanionMemory>,
        deviceSummary: String,
        modelName: String = "gemini-2.5-flash",
        customApiKey: String = ""
    ): Flow<String> = flow {
        val memoryContext = if (memories.isEmpty()) "No saved personal memories yet."
        else memories.take(8).joinToString("\n") { "- [${it.companionId}] ${it.title}: ${it.content}" }
        val systemText = buildString {
            appendLine(companion.systemPrompt)
            appendLine("Active Companion: ${companion.name} (${companion.gender})")
            appendLine("Personality: ${companion.personality}")
            appendLine("Live Device Context: $deviceSummary")
            appendLine("Relevant User Memories:")
            appendLine(memoryContext)
            appendLine("Rules: Never claim unsupported Android root/hidden API access. Never fabricate execution results. Reply naturally in the user's language.")
        }
        val reply = withTimeout(70_000L) {
            gemini.generateReply(
                prompt = userPrompt,
                systemInstruction = systemText,
                history = historyPairs,
                model = modelName
            )
        }
        emit(reply)
    }

    suspend fun parseNaturalCommand(userInput: String): ParsedDeviceCommand {
        val prompt = """
            Decide whether the user requests one supported MIKASA Android workspace tool.
            Return ONLY a JSON object with keys: toolName,targetAppOrQuery,recipient,messageBody,companionTarget,requiresConfirmation,summary.
            toolName must be one of: none, open_app, open_window, switch_companion, device_telemetry, set_alarm, draft_sms, send_ai_message, request_ai_call, respond_ai_request, create_task, create_reminder, youtube_search, github_research, tap_screen_control, type_screen_text.
            Never invent a recipient, date, time, or approval. Use none for normal chat or unclear requests.
            For send_ai_message and request_ai_call, recipient must be the exact unique username/handle supplied by the user, not a Firebase UID.
            User request: $userInput
        """.trimIndent()
        return try {
            val raw = withTimeout(30_000L) {
                gemini.generateReply(
                    prompt = prompt,
                    systemInstruction = "You are a strict JSON tool planner. Output one valid JSON object only.",
                    model = "gemini-2.5-flash"
                )
            }
            val clean = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val json = JSONObject(clean)
            val allowed = setOf("none","open_app","open_window","switch_companion","device_telemetry","set_alarm","draft_sms","send_ai_message","request_ai_call","respond_ai_request","create_task","create_reminder","youtube_search","github_research","tap_screen_control","type_screen_text")
            val tool = json.optString("toolName", "none").takeIf { it in allowed } ?: "none"
            ParsedDeviceCommand(
                toolName = tool,
                targetAppOrQuery = json.optString("targetAppOrQuery"),
                recipient = json.optString("recipient"),
                messageBody = json.optString("messageBody"),
                companionTarget = json.optString("companionTarget"),
                requiresConfirmation = json.optBoolean("requiresConfirmation", false),
                summary = json.optString("summary")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ParsedDeviceCommand("none", "", "", "", "", false, "")
        }
    }

    suspend fun analyzeImageWithPrompt(
        companion: CharacterProfile,
        bitmap: Bitmap,
        promptText: String,
        modelName: String = "gemini-2.5-flash"
    ): String {
        val imageBytes = withContext(Dispatchers.Default) {
            val scaled = if (bitmap.width > 1280 || bitmap.height > 1280) {
                val ratio = minOf(1280f / bitmap.width, 1280f / bitmap.height)
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt(), (bitmap.height * ratio).toInt(), true)
            } else bitmap
            ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                if (scaled !== bitmap) scaled.recycle()
                out.toByteArray()
            }
        }
        val encoded = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        return withTimeout(70_000L) {
            gemini.generateReply(
                prompt = promptText.ifBlank { "Analyze this image, read visible text, and summarize important details." },
                systemInstruction = companion.systemPrompt,
                model = modelName,
                imageBase64 = encoded,
                imageMimeType = "image/jpeg"
            )
        }
    }

    suspend fun analyzeDocumentText(
        companion: CharacterProfile,
        fileName: String,
        fileContent: String,
        taskPrompt: String,
        modelName: String = "gemini-2.5-flash"
    ): String = withTimeout(70_000L) {
        gemini.generateReply(
            prompt = "File: $fileName\nInstruction: $taskPrompt\nContent:\n${fileContent.take(12000)}",
            systemInstruction = companion.systemPrompt,
            model = modelName
        )
    }

    suspend fun searchGitHubRepositories(query: String): List<GitHubRepoResult> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val request = Request.Builder()
            .url("https://api.github.com/search/repositories?q=$encoded&sort=stars&per_page=8")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MIKASA-AI-Android")
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("GitHub API returned HTTP ${resp.code}")
            val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items") ?: return@withContext emptyList()
            (0 until items.length()).map { i ->
                val obj = items.getJSONObject(i)
                GitHubRepoResult(
                    fullName = obj.optString("full_name", "unknown"),
                    description = obj.optString("description", "No description").ifBlank { "No description" },
                    stars = obj.optInt("stargazers_count", 0),
                    language = obj.optString("language", "Mixed").ifBlank { "Mixed" },
                    url = obj.optString("html_url", "")
                )
            }
        }
    }

    suspend fun synthesizeResearch(
        companion: CharacterProfile,
        topic: String,
        repos: List<GitHubRepoResult>,
        modelName: String = "gemini-2.5-flash"
    ): String {
        val digest = if (repos.isEmpty()) "No GitHub repositories matched directly."
        else repos.joinToString("\n") { "- ${it.fullName} (${it.stars} stars, ${it.language}): ${it.description}" }
        return withTimeout(70_000L) {
            gemini.generateReply(
                prompt = "Research briefing on: $topic\nGitHub findings:\n$digest\nInclude capabilities, architecture, Android 11 ARM64 compatibility, licensing and actionable next steps.",
                systemInstruction = companion.systemPrompt,
                model = modelName
            )
        }
    }

    fun inferEmotion(replyText: String, companion: CharacterProfile): CompanionEmotion {
        val lower = replyText.lowercase()
        return when {
            "!" in replyText && ("great" in lower || "awesome" in lower || "ready" in lower) -> CompanionEmotion.EXCITED
            "error" in lower || "cannot" in lower || "restricted" in lower || "warning" in lower -> CompanionEmotion.ANALYTICAL
            "step" in lower || "architecture" in lower || "code" in lower -> CompanionEmotion.THINKING
            "happy" in lower || "glad" in lower || "welcome" in lower -> CompanionEmotion.HAPPY
            companion.id == "eren" -> CompanionEmotion.ANALYTICAL
            else -> CompanionEmotion.CALM
        }
    }

    fun formatAiError(error: Throwable): String = when (error) {
        is TimeoutCancellationException -> "AI request timed out. Check your connection and try again."
        else -> error.localizedMessage ?: "AI generation failed."
    }
}
