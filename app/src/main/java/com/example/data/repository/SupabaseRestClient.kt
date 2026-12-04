package com.example.data.repository

import android.content.Context
import com.example.data.security.SecureSecretStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Small PostgREST transport for the Supabase mobile client.
 * It only uses the public publishable key plus the current user's JWT.
 * Never pass a service-role key to this class.
 */
class SupabaseRestClient(
    context: Context,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val secrets = SecureSecretStore(context.applicationContext)
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun currentUserId(): String = secrets.get(USER_ID)
        ?: throw IllegalStateException("Signed-in Supabase user is missing.")

    suspend fun select(
        table: String,
        filters: Map<String, String> = emptyMap(),
        columns: String = "*",
        order: String? = null,
        limit: Int = 100
    ): JSONArray = withContext(Dispatchers.IO) {
        requireTable(table)
        require(limit in 1..500)
        val url = (SupabaseAuthConfig.PROJECT_URL + "/rest/v1/" + table).toHttpUrl()
            .newBuilder()
            .addQueryParameter("select", columns)
            .addQueryParameter("limit", limit.toString())
        filters.forEach { (key, value) ->
            requireColumn(key)
            url.addQueryParameter(key, value)
        }
        order?.let { url.addQueryParameter("order", it) }
        val text = execute(url.build().toString(), "GET", null)
        JSONArray(text)
    }

    suspend fun insert(
        table: String,
        values: JSONObject,
        returnRepresentation: Boolean = true
    ): JSONArray = withContext(Dispatchers.IO) {
        requireTable(table)
        val prefer = if (returnRepresentation) "return=representation" else "return=minimal"
        val text = execute(
            url = SupabaseAuthConfig.PROJECT_URL + "/rest/v1/" + table,
            method = "POST",
            payload = values,
            prefer = prefer
        )
        if (text.isBlank()) JSONArray() else JSONArray(text)
    }

    suspend fun update(
        table: String,
        filters: Map<String, String>,
        values: JSONObject
    ): JSONArray = withContext(Dispatchers.IO) {
        requireTable(table)
        require(filters.isNotEmpty()) { "Update requires at least one filter." }
        val url = (SupabaseAuthConfig.PROJECT_URL + "/rest/v1/" + table).toHttpUrl()
            .newBuilder()
        filters.forEach { (key, value) ->
            requireColumn(key)
            url.addQueryParameter(key, value)
        }
        val text = execute(url.build().toString(), "PATCH", values, "return=representation")
        if (text.isBlank()) JSONArray() else JSONArray(text)
    }

    suspend fun delete(
        table: String,
        filters: Map<String, String>
    ): Unit = withContext(Dispatchers.IO) {
        requireTable(table)
        require(filters.isNotEmpty()) { "Delete requires at least one filter." }
        val url = (SupabaseAuthConfig.PROJECT_URL + "/rest/v1/" + table).toHttpUrl()
            .newBuilder()
        filters.forEach { (key, value) ->
            requireColumn(key)
            url.addQueryParameter(key, value)
        }
        execute(url.build().toString(), "DELETE", null, "return=minimal")
    }

    private fun execute(
        url: String,
        method: String,
        payload: JSONObject?,
        prefer: String? = null
    ): String {
        val accessToken = secrets.get(ACCESS_TOKEN)
            ?: throw IllegalStateException("Sign in to Mikasa before accessing cloud data.")
        val builder = Request.Builder()
            .url(url)
            .header("apikey", SupabaseAuthConfig.PUBLISHABLE_KEY)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
        prefer?.let { builder.header("Prefer", it) }
        val body = payload?.toString()?.toRequestBody(jsonType)
        builder.method(method, body)
        http.newCall(builder.build()).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching {
                    val json = JSONObject(bodyText)
                    json.optString("message").takeIf { it.isNotBlank() }
                        ?: json.optString("details").takeIf { it.isNotBlank() }
                }.getOrNull()
                throw IOException(message ?: "Supabase data request failed (HTTP ${response.code}).")
            }
            return bodyText
        }
    }

    private fun requireTable(table: String) {
        require(table.matches(Regex("^[a-z_]{1,64}$"))) { "Invalid table name." }
    }

    private fun requireColumn(column: String) {
        require(column.matches(Regex("^[a-z_]{1,64}$"))) { "Invalid column name." }
    }

    private companion object {
        const val ACCESS_TOKEN = "supabase_access_token"
        const val USER_ID = "supabase_user_id"
    }
}
