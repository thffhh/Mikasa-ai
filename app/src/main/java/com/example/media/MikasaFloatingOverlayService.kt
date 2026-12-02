package com.example.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ai.MikasaAiEngine
import com.example.data.model.CharacterProfile
import com.example.data.model.CompanionMemory
import com.example.device.VoiceEngine
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.companionAccentColor
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

class MikasaFloatingOverlayService : Service() {

    class WindowState {
        var isExpanded by mutableStateOf(false)
        var chatInput by mutableStateOf("")
        var currentResponse by mutableStateOf("Tap the bubble or ask me anything...")
        var isThinking by mutableStateOf(false)
        var activeCompanionId by mutableStateOf("mikasa")
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val aiEngine = MikasaAiEngine()
    private lateinit var voiceEngine: VoiceEngine
    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private val windowState = WindowState()

    companion object {
        const val CHANNEL_ID = "mikasa_floating_overlay_channel"
        const val NOTIF_ID = 2002
        var isRunning = false
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        voiceEngine = VoiceEngine(this)
        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())
        setupFloatingWindow()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MIKASA Floating Companion Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps MIKASA AI floating companion bubble active over other apps"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("MIKASA Floating AI Active")
            .setContentText("Tap to open companion bubble overlay")
            .setSmallIcon(R.drawable.ic_mikasa_logo)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun setupFloatingWindow() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50
            y = 200
        }

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                MaterialTheme {
                    FloatingOverlayContent(
                        state = windowState,
                        onToggleExpand = {
                            windowState.isExpanded = !windowState.isExpanded
                            updateWindowFocus(params, windowState.isExpanded)
                        },
                        onSend = { prompt ->
                            sendPromptToAi(prompt)
                        },
                        onClose = {
                            stopSelf()
                        }
                    )
                }
            }
        }

        floatingView = composeView
        try {
            windowManager?.addView(composeView, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        composeView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    try {
                        windowManager?.updateViewLayout(composeView, params)
                    } catch (e: Exception) { }
                    true
                }
                else -> false
            }
        }
    }

    private fun updateWindowFocus(params: WindowManager.LayoutParams, isExpanded: Boolean) {
        if (isExpanded) {
            params.flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
        } else {
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        try {
            windowManager?.updateViewLayout(floatingView, params)
        } catch (e: Exception) { }
    }

    private fun sendPromptToAi(prompt: String) {
        if (prompt.isBlank()) return
        windowState.isThinking = true
        windowState.currentResponse = "Thinking..."

        serviceScope.launch(Dispatchers.IO) {
            try {
                val prefs = getSharedPreferences("mikasa_prefs", Context.MODE_PRIVATE)
                val customKey = prefs.getString("custom_gemini_api_key", "") ?: ""

                val companion = CharacterProfile(
                    id = windowState.activeCompanionId,
                    name = if (windowState.activeCompanionId == "eren") "Eren Jaeger" else "Mikasa Ackerman",
                    gender = "AI",
                    personality = "Loyal, sharp, and direct companion.",
                    systemPrompt = "You are an AI companion floating over the user's phone screen. Be concise, warm, and helpful."
                )

                val flow = aiEngine.streamCompanionReply(
                    companion = companion,
                    userPrompt = prompt,
                    historyPairs = emptyList(),
                    memories = emptyList(),
                    deviceSummary = "Android System Floating Overlay",
                    modelName = "gemini-3.8-flash",
                    customApiKey = customKey
                )

                var fullText = ""
                flow.collectLatest { text ->
                    fullText = text
                    withContext(Dispatchers.Main) {
                        windowState.currentResponse = text
                    }
                }
                withContext(Dispatchers.Main) {
                    windowState.isThinking = false
                    voiceEngine.speak(fullText)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    windowState.isThinking = false
                    windowState.currentResponse = "Error: ${e.localizedMessage ?: "Failed to get AI reply. Set Gemini API Key in Admin Panel."}"
                    voiceEngine.speak("Sorry, I encountered an error.")
                }
            }
        }
    }

    override fun onDestroy() {
        isRunning = false
        serviceScope.cancel()
        voiceEngine.release()
        if (floatingView != null && windowManager != null) {
            try {
                windowManager?.removeView(floatingView)
            } catch (e: Exception) { }
        }
        super.onDestroy()
    }
}

@Composable
fun FloatingOverlayContent(
    state: Any,
    onToggleExpand: () -> Unit,
    onSend: (String) -> Unit,
    onClose: () -> Unit
) {
    val s = state as MikasaFloatingOverlayService.WindowState
    val accent = companionAccentColor(s.activeCompanionId)

    Box(modifier = Modifier.padding(8.dp)) {
        if (!s.isExpanded) {
            Surface(
                shape = CircleShape,
                color = ObsidianVoid,
                border = BorderStroke(2.dp, Brush.linearGradient(listOf(accent, ElectricCyan))),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .size(64.dp)
                    .clickable { onToggleExpand() }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(
                            id = if (s.activeCompanionId == "eren") R.drawable.img_eren_avatar else R.drawable.img_mikasa_avatar
                        ),
                        contentDescription = "Floating AI Bubble",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianVoid,
                border = BorderStroke(1.5.dp, GlassBorder),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .width(320.dp)
                    .height(380.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = accent,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_mikasa_avatar),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp).clip(CircleShape)
                                    )
                                }
                            }
                            Text("MIKASA AI Overlay", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                        Row {
                            IconButton(onClick = {
                                s.activeCompanionId = if (s.activeCompanionId == "mikasa") "eren" else "mikasa"
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Switch", tint = ElectricCyan)
                            }
                            IconButton(onClick = { onToggleExpand() }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Minimize", tint = Color.LightGray)
                            }
                        }
                    }

                    HorizontalDivider(color = GlassBorder)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Box(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = s.currentResponse,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = s.chatInput,
                            onValueChange = { s.chatInput = it },
                            placeholder = { Text("Ask MIKASA...", style = MaterialTheme.typography.bodySmall) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        IconButton(
                            onClick = {
                                val prompt = s.chatInput
                                s.chatInput = ""
                                onSend(prompt)
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .background(accent, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = "Send", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
