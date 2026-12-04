package com.example.device

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.example.data.repository.SupabasePushTokenRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MikasaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        PushTokenManager.registerToken(applicationContext, token)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { SupabasePushTokenRepository(applicationContext).register(token) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val type = message.data["type"] ?: return
        val requestId = message.data["requestId"].orEmpty()
        val (title, body) = when (type) {
            "ai_message" -> "New AI message request" to "A user's AI wants to send a message. Open MIKASA to review it."
            "ai_call" -> "Incoming AI audio call request" to "A user's AI is requesting an audio call. Open MIKASA to accept or reject."
            else -> return
        }
        createChannel()
        val open = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_OPEN_ROUTE, "connect")
            putExtra("notification_type", type)
            putExtra("notification_request_id", requestId)
        }
        val pending = PendingIntent.getActivity(
            this, requestId.hashCode(), open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        getSystemService(NotificationManager::class.java).notify(requestId.hashCode(), notification)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "AI-to-AI requests", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "mikasa_open_route"
        private const val CHANNEL_ID = "ai_to_ai_requests"
    }
}
