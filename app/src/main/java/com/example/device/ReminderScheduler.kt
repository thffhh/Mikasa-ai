package com.example.device

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

data class LocalReminder(
    val id: Long,
    val title: String,
    val triggerAtMillis: Long
)

object ReminderScheduler {
    private const val PREFS = "mikasa_local_reminders"
    private const val KEY_PREFIX = "reminder_"
    internal const val ACTION_SHOW = "com.example.action.SHOW_REMINDER"
    internal const val EXTRA_ID = "reminder_id"
    internal const val EXTRA_TITLE = "reminder_title"
    private const val CHANNEL_ID = "mikasa_reminders"

    fun schedule(context: Context, title: String, triggerAtMillis: Long): Result<Long> = runCatching {
        val cleanTitle = title.trim().take(140)
        require(cleanTitle.isNotBlank()) { "Reminder title is required." }
        require(triggerAtMillis > System.currentTimeMillis()) { "Choose a future date and time." }
        val id = System.currentTimeMillis()
        val encodedTitle = Base64.encodeToString(cleanTitle.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        prefs(context).edit()
            .putString(KEY_PREFIX + id, "$triggerAtMillis|$encodedTitle")
            .apply()
        scheduleAlarm(context, LocalReminder(id, cleanTitle, triggerAtMillis))
        id
    }

    fun list(context: Context): List<LocalReminder> =
        prefs(context).all.mapNotNull { (key, value) ->
            if (!key.startsWith(KEY_PREFIX) || value !is String) return@mapNotNull null
            val id = key.removePrefix(KEY_PREFIX).toLongOrNull() ?: return@mapNotNull null
            val split = value.split("|", limit = 2)
            val triggerAt = split.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            val title = runCatching {
                String(Base64.decode(split.getOrNull(1).orEmpty(), Base64.NO_WRAP), Charsets.UTF_8)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            LocalReminder(id, title, triggerAt)
        }.sortedBy { it.triggerAtMillis }

    fun cancel(context: Context, id: Long) {
        val intent = reminderIntent(context, LocalReminder(id, "", 0L))
        val pending = PendingIntent.getBroadcast(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pending?.let { context.getSystemService(AlarmManager::class.java)?.cancel(it); it.cancel() }
        prefs(context).edit().remove(KEY_PREFIX + id).apply()
    }

    internal fun rescheduleAll(context: Context) {
        list(context).filter { it.triggerAtMillis > System.currentTimeMillis() }
            .forEach { scheduleAlarm(context, it) }
    }

    internal fun show(context: Context, id: Long, title: String) {
        createChannel(context)
        val openApp = PendingIntent.getActivity(
            context, id.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Mikasa reminder")
            .setContentText(title.take(180))
            .setStyle(NotificationCompat.BigTextStyle().bigText(title.take(500)))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val posted = runCatching { NotificationManagerCompat.from(context).notify(id.hashCode(), notification) }.isSuccess
        if (posted) prefs(context).edit().remove(KEY_PREFIX + id).apply()
    }

    private fun scheduleAlarm(context: Context, reminder: LocalReminder) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context, reminder.id.hashCode(), reminderIntent(context, reminder),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pending)
    }

    private fun reminderIntent(context: Context, reminder: LocalReminder) =
        Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_SHOW
            putExtra(EXTRA_ID, reminder.id)
            putExtra(EXTRA_TITLE, reminder.title)
        }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "MIKASA Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "User-created reminders and scheduled alerts"
                }
            )
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) ReminderScheduler.rescheduleAll(context)
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ReminderScheduler.ACTION_SHOW) {
            val id = intent.getLongExtra(ReminderScheduler.EXTRA_ID, -1L)
            val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
            if (id >= 0L && title.isNotBlank()) ReminderScheduler.show(context, id, title)
        }
    }
}
