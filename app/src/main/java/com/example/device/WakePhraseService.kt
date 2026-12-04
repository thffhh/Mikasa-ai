package com.example.device

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

object WakePhrasePreferences {
    private const val PREFS = "mikasa_wake_phrase"
    private const val ENABLED = "enabled"
    private const val CLOUD_FALLBACK = "cloud_fallback"
    private const val LANGUAGE = "language"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun cloudFallback(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(CLOUD_FALLBACK, false)

    fun language(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(LANGUAGE, "en-US") ?: "en-US"

    fun save(context: Context, enabled: Boolean, cloudFallback: Boolean, language: String = "en-US") {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(ENABLED, enabled)
            .putBoolean(CLOUD_FALLBACK, cloudFallback)
            .putString(LANGUAGE, language.take(20))
            .apply()
    }
}

object WakePhraseMatcher {
    fun companionId(spokenText: String): String? {
        // Normalize Unicode and remove spacing/format marks so Bengali speech
        // recognizer variants (including invisible joiners) match reliably.
        val normalized = java.text.Normalizer.normalize(
            spokenText.lowercase(java.util.Locale.ROOT),
            java.text.Normalizer.Form.NFC
        ).replace(Regex("[\\p{P}\\p{S}\\s\\u200B-\\u200D\\uFEFF]+"), "")

        return when {
            normalized.contains("heymikasa") ||
                normalized.contains("হেইমিকাসা") ||
                normalized.contains("হেমিকাসা") -> "mikasa"
            normalized.contains("heyeren") ||
                normalized.contains("হেইএরেন") ||
                normalized.contains("হেএরেন") -> "eren"
            else -> null
        }
    }
}

class WakePhraseService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var stopped = false
    private var wakeTriggered = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                WakePhrasePreferences.save(this, false, WakePhrasePreferences.cloudFallback(this), WakePhrasePreferences.language(this))
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                stopped = false
                wakeTriggered = false
                startForeground(ONGOING_ID, buildListeningNotification())
                beginRecognition()
            }
        }
        return START_STICKY
    }

    private fun beginRecognition() {
        if (stopped || wakeTriggered) return
        val onDeviceAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
        val allowCloudFallback = WakePhrasePreferences.cloudFallback(this)
        if (!onDeviceAvailable && !allowCloudFallback) {
            WakePhrasePreferences.save(this, false, false, WakePhrasePreferences.language(this))
            postStatusNotification(
                "On-device wake detection unavailable",
                "Enable the optional system speech-recognition fallback in Wake Phrase settings, or turn wake detection off."
            )
            stopSelf()
            return
        }
        runCatching {
            recognizer?.destroy()
            recognizer = if (onDeviceAvailable) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
            } else {
                SpeechRecognizer.createSpeechRecognizer(this)
            }
            recognizer?.setRecognitionListener(listener)
            startListening()
        }.onFailure {
            WakePhrasePreferences.save(this, false, allowCloudFallback, WakePhrasePreferences.language(this))
            postStatusNotification("Wake detection could not start", it.localizedMessage ?: "Speech recognizer unavailable.")
            stopSelf()
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() { scheduleRestart(350L) }
        override fun onError(error: Int) { scheduleRestart(if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1200L else 700L) }
        override fun onResults(results: Bundle?) = inspect(results)
        override fun onPartialResults(partialResults: Bundle?) = inspect(partialResults)
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun startListening() {
        if (stopped || wakeTriggered) return
        val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, WakePhrasePreferences.language(this@WakePhraseService))
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 4)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, !WakePhrasePreferences.cloudFallback(this@WakePhraseService))
        }
        runCatching { recognizer?.startListening(request) }
            .onFailure { scheduleRestart(1200L) }
    }

    private fun inspect(bundle: Bundle?) {
        if (stopped || wakeTriggered) return
        val candidates = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        val match = candidates.firstNotNullOfOrNull(WakePhraseMatcher::companionId)
        if (match != null) {
            wakeTriggered = true
            postWakeNotification(match)
            stopSelf()
        } else {
            scheduleRestart(250L)
        }
    }

    private fun scheduleRestart(delay: Long) {
        if (stopped || wakeTriggered) return
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            if (!stopped && !wakeTriggered) startListening()
        }, delay)
    }

    private fun buildListeningNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_LISTENING)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("MIKASA wake phrase is listening")
            .setContentText("Microphone active · Say “Hey Mikasa” or “Hey Eren” · Tap Stop to disable")
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Stop listening",
                PendingIntent.getService(
                    this,
                    9002,
                    Intent(this, WakePhraseService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    private fun postWakeNotification(companionId: String) {
        val companionName = if (companionId == "eren") "Eren" else "Mikasa"
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_WAKE_COMPANION, companionId)
        }
        val pending = PendingIntent.getActivity(
            this, 9003, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("$companionName heard you")
            .setContentText("Tap to open MIKASA and start a voice conversation.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        getSystemService(NotificationManager::class.java).notify(WAKE_ID, notification)
    }

    private fun postStatusNotification(title: String, message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(WAKE_ID, notification)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_LISTENING, "Wake Phrase Listening", NotificationManager.IMPORTANCE_LOW)
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERTS, "Wake Phrase Alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    override fun onDestroy() {
        stopped = true
        handler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.mikasa.WAKE_START"
        const val ACTION_STOP = "com.example.mikasa.WAKE_STOP"
        const val EXTRA_WAKE_COMPANION = "wake_companion_id"
        private const val CHANNEL_LISTENING = "wake_phrase_listening"
        private const val CHANNEL_ALERTS = "wake_phrase_alerts"
        private const val ONGOING_ID = 9001
        private const val WAKE_ID = 9004

        fun start(context: Context) {
            val intent = Intent(context, WakePhraseService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WakePhraseService::class.java).setAction(ACTION_STOP))
        }
    }
}
