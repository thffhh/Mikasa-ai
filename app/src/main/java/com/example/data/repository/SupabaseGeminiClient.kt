package com.example.data.repository

import android.content.Context
import com.example.data.security.SecureSecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Authenticated Gemini transport. The provider key remains in Supabase Edge Function secrets. */
class SupabaseGeminiClient(
    context: Context,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(75, TimeUnit.SECONDS)
        .build()
) {
    private val secrets = SecureSecretStore(context.applicationContext)
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateReply(
        prompt: String,
        systemInstruction: String,
        history: List<Pair<String, String>> = emptyList(),
        model: String = "gemini-2.5-flash",
        imageBase64: String? = null,
        imageMimeType: String = "image/jpeg"
    ): String = withContext(Dispatchers.IO) {
        require(prompt.isNotBlank()) { "Write a message before sending." }
        val accessToken = secrets.get(ACCESS_TOKEN)
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Sign in to Mikasa before using AI chat.")

        val historyJson = JSONArray()
        history.takeLast(16).forEach { (role, text) ->
            if (text.isNotBlank()) {
                historyJson.put(
                    JSONObject()
                        .put("role", if (role == "model" || role == "assistant") "model" else "user")
                        .put("content", text.take(12_000))
                )
            }
        }

        val payload = JSONObject()
            .put("prompt", prompt.take(24_000))
            .put("systemInstruction", systemInstruction.take(12_000))
            .put("model", model)
            .put("history", historyJson)
        if (!imageBase64.isNullOrBlank()) {
            require(imageBase64.length <= 5_500_000) { "Image is too large. Choose a smaller image." }
            require(imageMimeType in setOf("image/jpeg", "image/png", "image/webp")) { "Unsupported image type." }
            payload.put("imageBase64", imageBase64)
            payload.put("imageMimeType", imageMimeType)
        }

        val request = Request.Builder()
            .url("${SupabaseAuthConfig.PROJECT_URL}/functions/v1/mikasa-gemini-chat")
            .header("apikey", SupabaseAuthConfig.PUBLISHABLE_KEY)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody(jsonType))
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (!response.isSuccessful) {
                val message = json?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "Mikasa AI request failed (HTTP ${response.code})."
                throw IOException(message)
            }
            json?.optString("text")?.takeIf { it.isNotBlank() }
                ?: throw IOException("Gemini returned an empty response.")
        }
    }

    private companion object {
        const val ACCESS_TOKEN = "supabase_access_token"
    }
}
