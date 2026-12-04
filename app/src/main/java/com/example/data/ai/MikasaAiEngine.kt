package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.CharacterProfile
import com.example.data.model.CompanionEmotion
import com.example.data.model.CompanionMemory
import com.example.data.model.GitHubRepoResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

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

class MikasaAiEngine {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun buildModel(modelName: String, systemInstructionText: String? = null) =
        Firebase.ai.generativeModel(
            modelName = modelName.ifBlank { "gemini-3.8-flash" },
            systemInstruction = systemInstructionText?.let { content { text(it) } }
        )

    private val commandPlannerModel by lazy {
        val commandSchema = Schema.obj(
            properties = mapOf(
                "toolName" to Schema.enumeration(
                    values = listOf(
                        "none",
                        "open_app",
                        "open_window",
                        "switch_companion",
                        "device_telemetry",
                        "set_alarm",
                        "draft_sms",
                        "send_ai_message",
                        "request_ai_call",
                        "respond_ai_request",
                        "create_task",
                        "create_reminder",
                        "youtube_search",
                        "github_research",
                        "tap_screen_control",
                        "type_screen_text",
                        "scroll_screen",
                        "go_back",
                        "call_control"
                    ),
                    description = "Tool to execute inside MIKASA AI"
                ),
                "targetAppOrQuery" to Schema.string(description = "App name, window type, search query, or task title"),
                "recipient" to Schema.string(description = "Contact name or phone number if drafting a message"),
                "messageBody" to Schema.string(description = "Message text, alarm hour:minute, or reminder date-time in ISO local format yyyy-MM-ddTHH:mm"),
                "companionTarget" to Schema.string(description = "mikasa or eren if switching companion"),
                "requiresConfirmation" to Schema.boolean(description = "True for external launches, SMS, calls, or system actions"),
                "summary" to Schema.string(description = "Concise human explanation of the planned action")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = commandSchema
            }
        )
    }

    fun streamCompanionReply(
        companion: CharacterProfile,
        userPrompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<CompanionMemory>,
        deviceSummary: String,
        modelName: String = "gemini-3.8-flash",
        customApiKey: String = ""
    ): Flow<String> = flow {
        val memoryContext = if (memories.isEmpty()) {
            "No saved personal memories yet."
        } else {
            memories.take(8).joinToString("\n") { "- [${it.companionId}] ${it.title}: ${it.content}" }
        }
        val systemText = buildString {
            appendLine(companion.systemPrompt)
            appendLine()
            appendLine("Active Companion: ${companion.name} (${companion.gender})")
            appendLine("Personality: ${companion.personality}")
            appendLine("Live Device Context: $deviceSummary")
            appendLine("Relevant User Memories:")
            appendLine(memoryContext)
            appendLine()
            appendLine("Rules: Never claim unsupported Android root/hidden API access. Never fabricate execution results. Be helpful, natural, and concise.")
        }

        if (customApiKey.isNotBlank()) {
            val jsonBody = JSONObject().apply {
                put("contents", org.json.JSONArray().apply {
                    historyPairs.takeLast(8).forEach { (role, txt) ->
                        put(JSONObject().apply {
                            put("role", if (role == "model") "model" else "user")
                            put("parts", org.json.JSONArray().put(JSONObject().put("text", txt)))
                        })
                    }
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", org.json.JSONArray().put(JSONObject().put("text", "$systemText\n\nUser: $userPrompt")))
                    })
                })
            }
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = okhttp3.RequestBody.create(mediaType, jsonBody.toString())
            val modelId = if (modelName.contains("flash")) "gemini-1.5-flash" else "gemini-1.5-pro"
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent")
                .header("x-goog-api-key", customApiKey)
                .post(body)
                .build()

            val response = withContext(Dispatchers.IO) { httpClient.newCall(request).execute() }
            if (!response.isSuccessful) {
                throw IllegalStateException("Gemini API Error: ${response.code} ${response.message}")
            }
            val respString = response.body?.string().orEmpty()
            val json = JSONObject(respString)
            val text = json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            emit(text)
            return@flow
        }

        val model = buildModel(modelName, systemText)
        val chatHistory = historyPairs.takeLast(12).map { (role, text) ->
            content(role = if (role == "model") "model" else "user") { text(text) }
        }
        val chat = model.startChat(history = chatHistory)
        val fullBuffer = StringBuilder()
        withTimeout(60_000L) {
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    fullBuffer.append(part)
                    emit(fullBuffer.toString())
                }
            }
        }
        if (fullBuffer.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
    }

    suspend fun parseNaturalCommand(userInput: String): ParsedDeviceCommand {
        return try {
            val prompt = """
                Analyze this user request in MIKASA AI (Android Personal Workspace) and decide if a workspace/device tool should run.
                Supported tools:
                - open_app: open an installed phone app (e.g., Chrome, Messenger, WhatsApp, Camera, Settings)
                - open_window: open internal workspace window (AI_CHAT, BROWSER, NOTES, CALCULATOR, FILE_VIEWER, YOUTUBE, MEDIA3)
                - switch_companion: switch between Mikasa and Eren
                - device_telemetry: check battery, storage, RAM, or Android OS info
                - set_alarm: set an alarm or timer (put HH:MM in messageBody, label in targetAppOrQuery)
                - draft_sms: prepare an SMS message (put recipient in recipient, text in messageBody)
                - send_ai_message: send a message request to another MIKASA user (put their exact Firebase Auth UID in recipient, message text in messageBody, and recipient companion id mikasa or eren in companionTarget). The owner must approve before sending.
                - request_ai_call: request an audio call with another MIKASA user (put their exact Firebase Auth UID in recipient and recipient companion id in companionTarget). This is only an invitation; the other user must accept.
                - respond_ai_request: accept or reject the latest incoming request (put 'call' or 'message' in targetAppOrQuery and 'accept' or 'reject' in messageBody).
                - create_task: create a todo task (put task title in targetAppOrQuery)
                - create_reminder: create a private on-device reminder only when the user clearly gives a future date and time; put reminder title in targetAppOrQuery and local date-time in messageBody as yyyy-MM-ddTHH:mm. Never invent a date or time; if missing, use none and ask a follow-up.
                - youtube_search: search YouTube workspace (put query in targetAppOrQuery)
                - github_research: search GitHub repositories (put query in targetAppOrQuery)
                - scroll_screen: scroll the currently visible app once (put forward or backward in targetAppOrQuery); explicit confirmation is always required
                - go_back: perform Android Back once; explicit confirmation is always required
                - call_control: control an active AI audio call (put mute, unmute, speaker_on, speaker_off, or end in targetAppOrQuery); always ask for confirmation
                - none: normal conversation or Q&A

                User input: "$userInput"
            """.trimIndent()

            val response = withTimeout(30_000L) {
                commandPlannerModel.generateContent(prompt)
            }
            val raw = response.text ?: return ParsedDeviceCommand("none", "", "", "", "", false, "")
            val json = JSONObject(raw)
            ParsedDeviceCommand(
                toolName = json.optString("toolName", "none"),
                targetAppOrQuery = json.optString("targetAppOrQuery", ""),
                recipient = json.optString("recipient", ""),
                messageBody = json.optString("messageBody", ""),
                companionTarget = json.optString("companionTarget", ""),
                requiresConfirmation = json.optBoolean("requiresConfirmation", false),
                summary = json.optString("summary", "")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Command parsing fallback to chat: ${e.message}")
            ParsedDeviceCommand("none", "", "", "", "", false, "")
        }
    }

    suspend fun analyzeImageWithPrompt(
        companion: CharacterProfile,
        bitmap: Bitmap,
        promptText: String,
        modelName: String = "gemini-3.8-flash"
    ): String {
        val model = buildModel(modelName, companion.systemPrompt)
        val response = withTimeout(60_000L) {
            model.generateContent(
                content {
                    image(bitmap)
                    text(promptText.ifBlank { "Analyze this image clearly, extract any visible text, and summarize key insights." })
                }
            )
        }
        return response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Empty multimodal response.")
    }

    suspend fun analyzeDocumentText(
        companion: CharacterProfile,
        fileName: String,
        fileContent: String,
        taskPrompt: String,
        modelName: String = "gemini-3.8-flash"
    ): String {
        val model = buildModel(modelName, companion.systemPrompt)
        val prompt = """
            File: $fileName
            Instruction: $taskPrompt
            Content excerpt:
            ${fileContent.take(12000)}
        """.trimIndent()
        val response = withTimeout(60_000L) {
            model.generateContent(prompt)
        }
        return response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Empty document analysis response.")
    }

    suspend fun searchGitHubRepositories(query: String): List<GitHubRepoResult> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val request = Request.Builder()
            .url("https://api.github.com/search/repositories?q=$encoded&sort=stars&per_page=8")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MIKASA-AI-Android")
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub API returned HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty()
            val items = JSONObject(body).optJSONArray("items") ?: return@withContext emptyList()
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
        modelName: String = "gemini-3.8-flash"
    ): String {
        val repoDigest = if (repos.isEmpty()) {
            "No GitHub repositories matched directly."
        } else {
            repos.joinToString("\n") { "- ${it.fullName} (${it.stars}★, ${it.language}): ${it.description}" }
        }
        val model = buildModel(modelName, companion.systemPrompt)
        val prompt = """
            Conduct a concise engineering & product research briefing on: "$topic".
            Live GitHub repositories discovered:
            $repoDigest

            Include:
            1. Key capabilities & architecture recommendations
            2. Compatibility/licensing considerations for Android 11 ARM64
            3. Next actionable steps inside MIKASA Workspace
        """.trimIndent()
        val response = withTimeout(60_000L) {
            model.generateContent(prompt)
        }
        return response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Empty research synthesis.")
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

    fun formatAiError(error: Throwable): String {
        return when (error) {
            is TimeoutCancellationException -> "AI request timed out after 60 seconds. Please check your connection and try again."
            else -> error.localizedMessage ?: "AI generation failed."
        }
    }
}
