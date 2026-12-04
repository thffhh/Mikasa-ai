package com.example.device

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.webrtc.PeerConnection
import java.util.concurrent.TimeUnit

object TurnCredentialProvider {
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(18, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchIceServers(context: Context): Result<List<PeerConnection.IceServer>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val user = FirebaseAuth.getInstance().currentUser
                    ?: error("Sign in before requesting secure call relay credentials.")
                val idToken = user.getIdToken(false).await().token
                    ?: error("Could not verify your signed-in account.")
                val projectId = FirebaseApp.getInstance().options.projectId
                    ?: error("Firebase project ID is not configured.")
                val region = context.getString(R.string.firebase_functions_region)
                val url = "https://$region-$projectId.cloudfunctions.net/getTurnCredentials"
                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $idToken")
                    .post("{}".toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                        error(message?.takeIf { it.isNotBlank() } ?: "TURN credential service returned HTTP ${response.code}.")
                    }
                    val array = JSONObject(body).getJSONArray("iceServers")
                    buildList {
                        for (index in 0 until array.length()) {
                            val server = array.getJSONObject(index)
                            val urls = server.opt("urls")
                            val urlList = when (urls) {
                                is org.json.JSONArray -> (0 until urls.length()).mapNotNull { urls.optString(it).takeIf(String::isNotBlank) }
                                is String -> listOf(urls)
                                else -> emptyList()
                            }
                            val username = server.optString("username")
                            val credential = server.optString("credential")
                            urlList.forEach { iceUrl ->
                                val builder = PeerConnection.IceServer.builder(iceUrl)
                                if (username.isNotBlank()) builder.setUsername(username)
                                if (credential.isNotBlank()) builder.setPassword(credential)
                                add(builder.createIceServer())
                            }
                        }
                    }.also { require(it.isNotEmpty()) { "TURN service returned no usable ICE servers." } }
                }
            }
        }
}
