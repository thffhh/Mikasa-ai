package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Supabase Realtime Postgres Changes transport.
 *
 * The signed-in user's JWT is sent in the Phoenix join payload. Database RLS remains
 * the authorization boundary; this class never uses a service-role key.
 */
class SupabaseRealtimeClient(
    context: Context,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()
) {
    private val appContext = context.applicationContext
    private val refs = AtomicLong(1L)

    fun observeTableChanges(
        table: String,
        userId: String,
        event: String = "*",
        filterColumn: String? = "user_id"
    ): Flow<JSONObject> {
        require(table.matches(Regex("^[a-z_]{1,64}$"))) { "Invalid Realtime table." }
        require(userId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid user ID." }
        require(event in setOf("*", "INSERT", "UPDATE", "DELETE")) { "Invalid Realtime event." }
        require(filterColumn == null || filterColumn.matches(Regex("^[a-z_]{1,64}$"))) {
            "Invalid Realtime filter column."
        }

        return flow {
            val session = SupabaseAuthClient(appContext).restoreSession()
                ?: throw IllegalStateException("Sign in to Mikasa before subscribing to Realtime.")
            emitAll(connect(table, userId, event, filterColumn, session.accessToken))
        }.retryWhen { cause, attempt ->
            if (cause is IOException && attempt < 5) {
                delay((1_000L shl attempt.toInt().coerceIn(0, 4)))
                true
            } else {
                false
            }
        }
    }

    private fun connect(
        table: String,
        userId: String,
        event: String,
        filterColumn: String?,
        accessToken: String
    ): Flow<JSONObject> = callbackFlow {
        val output = this
        val scope = this
        val topic = "realtime:public:$table"
        val url = (SupabaseAuthConfig.PROJECT_URL + "/realtime/v1/websocket").toHttpUrl()
            .newBuilder()
            .scheme("wss")
            .addQueryParameter("apikey", SupabaseAuthConfig.PUBLISHABLE_KEY)
            .addQueryParameter("vsn", "1.0.0")
            .build()

        val request = Request.Builder().url(url).build()
        var heartbeatJob: kotlinx.coroutines.Job? = null
        lateinit var socket: WebSocket

        socket = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val changeConfig = JSONObject()
                    .put("event", event)
                    .put("schema", "public")
                    .put("table", table)
                filterColumn?.let { changeConfig.put("filter", "$it=eq.$userId") }
                val postgresChanges = JSONArray().put(changeConfig)
                val joinPayload = JSONObject()
                    .put("config", JSONObject()
                        .put("broadcast", JSONObject().put("ack", false).put("self", false))
                        .put("presence", JSONObject().put("key", ""))
                        .put("postgres_changes", postgresChanges)
                    )
                    .put("access_token", accessToken)

                webSocket.send(
                    JSONObject()
                        .put("topic", topic)
                        .put("event", "phx_join")
                        .put("payload", joinPayload)
                        .put("ref", refs.getAndIncrement().toString())
                        .toString()
                )

                heartbeatJob = scope.launch(Dispatchers.IO) {
                    while (true) {
                        delay(25_000L)
                        webSocket.send(
                            JSONObject()
                                .put("topic", "phoenix")
                                .put("event", "heartbeat")
                                .put("payload", JSONObject())
                                .put("ref", refs.getAndIncrement().toString())
                                .toString()
                        )
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val frame = JSONObject(text)
                    val frameEvent = frame.optString("event")
                    val payload = frame.optJSONObject("payload") ?: JSONObject()
                    when (frameEvent) {
                        "phx_reply" -> {
                            val status = payload.optString("status")
                            if (status == "error") {
                                output.close(IOException(
                                    payload.optJSONObject("response")?.optString("reason")
                                        ?: "Supabase Realtime subscription was rejected."
                                ))
                            }
                        }
                        "postgres_changes" -> {
                            output.trySend(payload)
                        }
                        "system" -> {
                            if (payload.optString("status") == "error") {
                                output.close(IOException(payload.optString("message", "Realtime connection error.")))
                            }
                        }
                    }
                }.onFailure { output.close(IOException("Invalid Supabase Realtime frame.", it)) }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                heartbeatJob?.cancel()
                output.close(IOException("Supabase Realtime disconnected.", t))
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                heartbeatJob?.cancel()
                output.close(IOException("Supabase Realtime closed ($code): $reason"))
            }
        })

        awaitClose {
            heartbeatJob?.cancel()
            socket.close(1000, "Client stopped")
        }
    }
}
