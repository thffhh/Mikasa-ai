package com.example.data.repository

import android.content.Context
import com.example.data.security.SecureSecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Supabase Auth REST client.
 *
 * The publishable key is intentionally client-visible. User access/refresh tokens are
 * encrypted with Android Keystore through SecureSecretStore and are never logged.
 */
data class SupabaseIdentity(
    val id: String,
    val email: String,
    val displayName: String
)

data class SupabaseAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val user: SupabaseIdentity
)

sealed interface SupabaseAuthResult {
    data class Authenticated(val session: SupabaseAuthSession) : SupabaseAuthResult
    data class EmailConfirmationRequired(val user: SupabaseIdentity?) : SupabaseAuthResult
    data class Failure(val message: String) : SupabaseAuthResult
}

object SupabaseAuthConfig {
    const val PROJECT_URL = "https://vfotxarwwexfpoeqvqol.supabase.co"
    // Publishable/anon key: safe to include in a mobile client; never use a service-role key here.
    const val PUBLISHABLE_KEY = "sb_publishable_GinkT4pEDfs7SwEI_rzy-A_Tm53pPuq"
}

class SupabaseAuthClient(
    context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val secrets = SecureSecretStore(context.applicationContext)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun signUp(
        email: String,
        password: String,
        displayName: String
    ): SupabaseAuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()
        validateCredentials(cleanEmail, password, cleanName)?.let {
            return@withContext SupabaseAuthResult.Failure(it)
        }

        val metadata = JSONObject().put("display_name", cleanName)
        val payload = JSONObject()
            .put("email", cleanEmail)
            .put("password", password)
            .put("data", metadata)

        requestAuth("/auth/v1/signup", payload, persistSession = true)
    }

    suspend fun signIn(email: String, password: String): SupabaseAuthResult =
        withContext(Dispatchers.IO) {
            val cleanEmail = email.trim().lowercase()
            if (cleanEmail.isBlank() || password.isBlank()) {
                return@withContext SupabaseAuthResult.Failure("Email and password are required.")
            }
            val payload = JSONObject()
                .put("email", cleanEmail)
                .put("password", password)
            requestAuth("/auth/v1/token?grant_type=password", payload, persistSession = true)
        }

    suspend fun restoreSession(): SupabaseAuthSession? = withContext(Dispatchers.IO) {
        val access = secrets.get(KEY_ACCESS_TOKEN) ?: return@withContext null
        val refresh = secrets.get(KEY_REFRESH_TOKEN) ?: return@withContext null
        val expiresAt = secrets.get(KEY_EXPIRES_AT)?.toLongOrNull() ?: 0L
        val userId = secrets.get(KEY_USER_ID) ?: return@withContext null
        val email = secrets.get(KEY_USER_EMAIL).orEmpty()
        val displayName = secrets.get(KEY_DISPLAY_NAME).orEmpty()

        if (expiresAt > (System.currentTimeMillis() / 1000L) + 90L) {
            return@withContext SupabaseAuthSession(
                accessToken = access,
                refreshToken = refresh,
                expiresAtEpochSeconds = expiresAt,
                user = SupabaseIdentity(userId, email, displayName)
            )
        }

        val response = requestAuth(
            path = "/auth/v1/token?grant_type=refresh_token",
            payload = JSONObject().put("refresh_token", refresh),
            persistSession = true
        )
        (response as? SupabaseAuthResult.Authenticated)?.session
    }

    suspend fun signOut(): Unit = withContext(Dispatchers.IO) {
        val access = secrets.get(KEY_ACCESS_TOKEN)
        if (!access.isNullOrBlank()) {
            runCatching {
                execute(
                    path = "/auth/v1/logout",
                    method = "POST",
                    payload = JSONObject(),
                    bearerToken = access
                )
            }
        }
        clearStoredSession()
    }

    private fun requestAuth(
        path: String,
        payload: JSONObject,
        persistSession: Boolean
    ): SupabaseAuthResult {
        return try {
            val responseText = execute(path, "POST", payload)
            val json = if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
            val userJson = json.optJSONObject("user")
            val identity = userJson?.let(::parseIdentity)

            val accessToken = json.optString("access_token").takeIf(String::isNotBlank)
            val refreshToken = json.optString("refresh_token").takeIf(String::isNotBlank)

            if (accessToken == null || refreshToken == null || identity == null) {
                if (identity != null && path.endsWith("/signup")) {
                    SupabaseAuthResult.EmailConfirmationRequired(identity)
                } else {
                    SupabaseAuthResult.Failure("Supabase did not return a complete login session.")
                }
            } else {
                val session = SupabaseAuthSession(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    expiresAtEpochSeconds = (System.currentTimeMillis() / 1000L) +
                        json.optLong("expires_in", 3600L),
                    user = identity
                )
                if (persistSession) persistSession(session)
                SupabaseAuthResult.Authenticated(session)
            }
        } catch (error: Exception) {
            SupabaseAuthResult.Failure(error.message ?: "Unable to connect to Supabase.")
        }
    }

    private fun execute(
        path: String,
        method: String,
        payload: JSONObject,
        bearerToken: String? = null
    ): String {
        val builder = Request.Builder()
            .url(SupabaseAuthConfig.PROJECT_URL + path)
            .header("apikey", SupabaseAuthConfig.PUBLISHABLE_KEY)
            .header("Accept", "application/json")
        if (!bearerToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $bearerToken")
        }

        val body = payload.toString().toRequestBody(jsonMediaType)
        builder.method(method, body)
        httpClient.newCall(builder.build()).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(parseErrorMessage(responseBody, response.code))
            }
            return responseBody
        }
    }

    private fun parseIdentity(json: JSONObject): SupabaseIdentity {
        val metadata = json.optJSONObject("user_metadata") ?: JSONObject()
        return SupabaseIdentity(
            id = json.optString("id"),
            email = json.optString("email"),
            displayName = metadata.optString("display_name")
        )
    }

    private fun persistSession(session: SupabaseAuthSession) {
        secrets.put(KEY_ACCESS_TOKEN, session.accessToken)
        secrets.put(KEY_REFRESH_TOKEN, session.refreshToken)
        secrets.put(KEY_EXPIRES_AT, session.expiresAtEpochSeconds.toString())
        secrets.put(KEY_USER_ID, session.user.id)
        secrets.put(KEY_USER_EMAIL, session.user.email)
        secrets.put(KEY_DISPLAY_NAME, session.user.displayName)
    }

    private fun clearStoredSession() {
        listOf(
            KEY_ACCESS_TOKEN,
            KEY_REFRESH_TOKEN,
            KEY_EXPIRES_AT,
            KEY_USER_ID,
            KEY_USER_EMAIL,
            KEY_DISPLAY_NAME
        ).forEach(secrets::remove)
    }

    private fun parseErrorMessage(body: String, statusCode: Int): String {
        if (body.isNotBlank()) {
            runCatching {
                val json = JSONObject(body)
                listOf("msg", "message", "error_description", "error")
                    .firstNotNullOfOrNull { key ->
                        json.optString(key).takeIf { it.isNotBlank() && it != "null" }
                    }
            }.getOrNull()?.let { return it }
        }
        return "Supabase authentication failed (HTTP $statusCode)."
    }

    private fun validateCredentials(email: String, password: String, displayName: String): String? {
        if (!EMAIL_PATTERN.matches(email)) return "Enter a valid email address."
        if (password.length < 8) return "Password must be at least 8 characters."
        if (displayName.isBlank() || displayName.length > 80) {
            return "Display name must contain 1–80 characters."
        }
        return null
    }

    private companion object {
        const val KEY_ACCESS_TOKEN = "supabase_access_token"
        const val KEY_REFRESH_TOKEN = "supabase_refresh_token"
        const val KEY_EXPIRES_AT = "supabase_expires_at"
        const val KEY_USER_ID = "supabase_user_id"
        const val KEY_USER_EMAIL = "supabase_user_email"
        const val KEY_DISPLAY_NAME = "supabase_display_name"
        val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}
