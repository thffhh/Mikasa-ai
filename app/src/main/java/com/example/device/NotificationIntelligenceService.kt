package com.example.device

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

data class NotificationDigestItem(
    val id: String,
    val appName: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postedAtMillis: Long,
    val priority: String = "NORMAL"
)

/**
 * Stores notification snippets only in memory. Nothing is written to Firestore,
 * analytics, logs, or disk. The user must enable notification access and select apps.
 */
object NotificationDigestStore {
    private val _items = MutableStateFlow<List<NotificationDigestItem>>(emptyList())
    val items: StateFlow<List<NotificationDigestItem>> = _items.asStateFlow()

    internal fun add(item: NotificationDigestItem) {
        _items.value = (listOf(item) + _items.value.filterNot { it.id == item.id }).take(30)
    }

    fun clear() {
        _items.value = emptyList()
    }
}

object NotificationIntelligenceStore {
    private const val PREFS = "mikasa_notification_intelligence"
    private const val KEY_ALLOWED = "allowed_packages"
    private const val KEY_QUIET_ENABLED = "quiet_enabled"
    private const val KEY_QUIET_START = "quiet_start_minute"
    private const val KEY_QUIET_END = "quiet_end_minute"
    private const val KEY_PRIORITIES = "app_priorities"

    fun allowedPackages(context: android.content.Context): Set<String> =
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getStringSet(KEY_ALLOWED, emptySet()).orEmpty().toSet()

    fun saveAllowedPackages(context: android.content.Context, packages: Set<String>) {
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_ALLOWED, packages.toSet()).apply()
    }

    fun priorities(context: android.content.Context): Map<String, String> =
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getStringSet(KEY_PRIORITIES, emptySet()).orEmpty()
            .mapNotNull { entry ->
                val split = entry.split("=", limit = 2)
                if (split.size == 2 && split[1] in setOf("NORMAL", "IMPORTANT", "MUTED")) split[0] to split[1] else null
            }.toMap()

    fun savePriorities(context: android.content.Context, values: Map<String, String>) {
        val safe = values.filterValues { it in setOf("NORMAL", "IMPORTANT", "MUTED") }
            .map { (pkg, priority) -> "$pkg=$priority" }.toSet()
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_PRIORITIES, safe).apply()
    }

    fun priority(context: android.content.Context, packageName: String): String =
        priorities(context)[packageName] ?: "NORMAL"

    fun quietHours(context: android.content.Context): Triple<Boolean, Int, Int> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        return Triple(
            prefs.getBoolean(KEY_QUIET_ENABLED, false),
            prefs.getInt(KEY_QUIET_START, 22 * 60),
            prefs.getInt(KEY_QUIET_END, 7 * 60)
        )
    }

    fun saveQuietHours(context: android.content.Context, enabled: Boolean, startMinute: Int, endMinute: Int) {
        context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_QUIET_ENABLED, enabled)
            .putInt(KEY_QUIET_START, startMinute.coerceIn(0, 1439))
            .putInt(KEY_QUIET_END, endMinute.coerceIn(0, 1439))
            .apply()
    }

    fun isQuietNow(context: android.content.Context): Boolean {
        val (enabled, start, end) = quietHours(context)
        if (!enabled || start == end) return false
        val now = Calendar.getInstance()
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return if (start < end) minute in start until end else minute >= start || minute < end
    }
}

class NotificationIntelligenceService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return
        if (sbn.isOngoing || sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (sbn.notification.flags and Notification.FLAG_NO_CLEAR != 0) return
        if (sbn.notification.category == Notification.CATEGORY_SERVICE) return
        if (sbn.notification.extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false) &&
            sbn.notification.extras.getCharSequence(Notification.EXTRA_TITLE).isNullOrBlank()
        ) return
        if (sbn.packageName !in NotificationIntelligenceStore.allowedPackages(this)) return
        if (NotificationIntelligenceStore.isQuietNow(this)) return
        val appPriority = NotificationIntelligenceStore.priority(this, sbn.packageName)
        if (appPriority == "MUTED") return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().take(120)
        val text = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
            )?.toString().orEmpty().take(280)
        if (title.isBlank() && text.isBlank()) return

        val label = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        NotificationDigestStore.add(
            NotificationDigestItem(
                id = "${sbn.packageName}:${sbn.key}",
                appName = label.take(80),
                packageName = sbn.packageName,
                title = title,
                text = text,
                postedAtMillis = sbn.postTime,
                priority = appPriority
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Keep a short-lived local digest until the user clears it; no remote sync.
    }
}
