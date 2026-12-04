package com.example.device

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.repository.SupabaseAuthClient
import com.example.data.repository.SupabaseRealtimeClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Firebase-free, device-local notification delivery while this foreground service
 * remains alive. Supabase Realtime is used as the live event transport; Android
 * notifications are created by this app. This is not a vendor push replacement:
 * force-stop, revoked permissions, lost connectivity or OS process termination
 * can stop delivery until the app is opened again.
 */
class MikasaRealtimeNotificationService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seenIds = LinkedHashSet<String>()

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startForeground(SERVICE_NOTIFICATION_ID, serviceNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        serviceScope.launch {
            try {
                val session = SupabaseAuthClient(applicationContext).restoreSession()
                if (session == null) {
                    stopSelf()
                    return@launch
                }
                serviceScope.launch { subscribe("direct_messages", session.user.id, "to_uid") }
                serviceScope.launch { subscribe("call_invitations", session.user.id, "to_uid") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep the foreground service alive; a later app launch can retry.
            }
        }
        return START_STICKY
    }

    private suspend fun subscribe(table: String, userId: String, recipientColumn: String) {
        val realtime = SupabaseRealtimeClient(applicationContext)
        while (true) {
            realtime.observeTableChanges(table, userId, event = "INSERT", filterColumn = recipientColumn)
                .catch { /* Reconnect below after the current stream ends. */ }
                .collect { payload -> showIncoming(table, payload) }
            delay(5_000L)
        }
    }

    private fun showIncoming(table: String, payload: JSONObject) {
        val data = payload.optJSONObject("data") ?: payload
        val record = data.optJSONObject("record")
            ?: payload.optJSONObject("record")
            ?: payload.optJSONObject("new")
            ?: return
        val id = record.optString("id").takeIf { it.isNotBlank() } ?: return
        val status = record.optString("status")
        if (status.isNotBlank() && status != "PENDING") return
        synchronized(seenIds) {
            if (!seenIds.add("$table:$id")) return
            while (seenIds.size > 300) seenIds.remove(seenIds.first())
        }

        val companion = when (record.optString("from_companion_id")) {
            "eren" -> "Eren"
            else -> "Mikasa"
        }
        val isCall = table == "call_invitations"
        val title = if (isCall) "Incoming audio call" else "New message request"
        val body = if (isCall) {
            "$companion is requesting an audio call. Open Mikasa to accept or reject."
        } else {
            "$companion has a new message request. Open Mikasa to review it."
        }
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "connect")
            putExtra("notification_type", if (isCall) "ai_call" else "ai_message")
            putExtra("notification_request_id", id)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, id.hashCode(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, INCOMING_CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        getSystemService(NotificationManager::class.java).notify(id.hashCode(), notification)
    }

    private fun serviceNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, "connect")
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 901, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, SERVICE_CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Mikasa connection is active")
            .setContentText("Listening for incoming messages and audio calls while Mikasa runs.")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(SERVICE_CHANNEL, "Mikasa background connection", NotificationManager.IMPORTANCE_LOW)
            )
            manager.createNotificationChannel(
                NotificationChannel(INCOMING_CHANNEL, "Mikasa messages and audio calls", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_OPEN_ROUTE = "mikasa_open_route"
        private const val SERVICE_CHANNEL = "mikasa_realtime_service"
        private const val INCOMING_CHANNEL = "mikasa_realtime_incoming"
        private const val SERVICE_NOTIFICATION_ID = 9101

        fun start(context: Context) {
            val intent = Intent(context, MikasaRealtimeNotificationService::class.java)
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }

        fun stop(context: Context) {
            context.applicationContext.stopService(
                Intent(context.applicationContext, MikasaRealtimeNotificationService::class.java)
            )
        }
    }
}
