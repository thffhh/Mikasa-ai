package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.SupabaseAuthClient
import com.example.data.repository.SupabaseCallInvitation
import com.example.data.repository.SupabaseCommunicationRepository
import com.example.data.repository.SupabaseP2pCallCoordinator
import com.example.data.repository.SupabaseRealtimeClient
import com.example.data.model.DefaultCompanions
import com.example.device.VoiceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Supabase-backed audio-only AI Connections screen.
 * Media is direct P2P WebRTC (STUN-only); Supabase carries invitations and signaling.
 */
@Composable
fun SupabaseAudioCallScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember(context) { SupabaseAuthClient(context) }
    val repository = remember(context) { SupabaseCommunicationRepository(context) }
    val realtime = remember(context) { SupabaseRealtimeClient(context) }
    val voice = remember(context) { VoiceEngine(context) }

    var userId by remember { mutableStateOf<String?>(null) }
    var recipientHandle by remember { mutableStateOf("") }
    var incoming by remember { mutableStateOf<List<SupabaseCallInvitation>>(emptyList()) }
    var status by remember { mutableStateOf("Checking your secure Mikasa session…") }
    var active by remember { mutableStateOf(false) }
    var microphoneEnabled by remember { mutableStateOf(true) }
    var speakerEnabled by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var announced by remember { mutableStateOf(setOf<String>()) }

    val coordinator = remember(userId) {
        userId?.let { id ->
            SupabaseP2pCallCoordinator(context.applicationContext, id) {
                status = it
                if (it.contains("connected", ignoreCase = true)) active = true
            }
        }
    }

    fun refreshIncoming() {
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.listIncomingCalls() } }
                .onSuccess { rows ->
                    val newPending = rows.filter { it.status == "PENDING" }
                    val newOnes = newPending.filter { it.id !in announced }
                    if (newOnes.isNotEmpty()) {
                        announced = announced + newOnes.map { it.id }
                        val caller = newOnes.first()
                        val companion = if (caller.toCompanionId == "eren") DefaultCompanions.eren else DefaultCompanions.mikasa
                        voice.speak(
                            "You have an incoming audio call. Say accept or reject, or open Mikasa to respond.",
                            companion.voiceLanguageTag,
                            companion.voicePitch.toFloat(),
                            companion.voiceRate.toFloat(),
                            companion.voiceName,
                            companion.gender
                        )
                    }
                    incoming = newPending
                    status = if (newPending.isEmpty()) "No pending audio calls." else "You have ${newPending.size} incoming audio call request(s)."
                }
                .onFailure { status = it.localizedMessage ?: "Could not load incoming calls." }
        }
    }

    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingAction?.invoke()
        else status = "Microphone permission is required for audio calls."
        pendingAction = null
    }

    LaunchedEffect(Unit) {
        val session = withContext(Dispatchers.IO) { auth.restoreSession() }
        userId = session?.user?.id
        if (session == null) status = "Sign in with your Supabase email and password first."
        else {
            status = "Signed in. Loading incoming calls…"
            refreshIncoming()
        }
    }

    LaunchedEffect(userId) {
        val id = userId ?: return@LaunchedEffect
        realtime.observeTableChanges("call_invitations", id, filterColumn = "to_uid")
            .collect { refreshIncoming() }
    }

    DisposableEffect(coordinator, voice) {
        onDispose {
            coordinator?.close()
            voice.release()
        }
    }

    fun withMicPermission(action: () -> Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            action()
        } else {
            pendingAction = action
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Mikasa Audio Connections", style = MaterialTheme.typography.headlineSmall)
        Text("Audio-only peer-to-peer calls. No video and no dedicated 24/7 TURN server.")
        Text(status, style = MaterialTheme.typography.bodyMedium)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Call another user", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = recipientHandle,
                    onValueChange = { recipientHandle = it.take(24) },
                    label = { Text("Unique username") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = userId != null && !active && recipientHandle.trim().isNotBlank(),
                    onClick = {
                        withMicPermission {
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        coordinator?.placeAudioCall(recipientHandle, "mikasa", "mikasa")
                                    }
                                }.onSuccess { status = "Call request sent. Waiting for acceptance…" }
                                    .onFailure { status = it.localizedMessage ?: "Could not place the call." }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Call with Mikasa") }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Incoming calls", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = ::refreshIncoming) { Text("Refresh") }
                }
                if (incoming.isEmpty()) Text("No incoming calls.")
                incoming.forEach { call ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("From companion: ${call.fromCompanionId}")
                            Text("Status: ${call.status}", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                withMicPermission {
                                    scope.launch {
                                        runCatching {
                                            withContext(Dispatchers.IO) {
                                                coordinator?.acceptIncomingCall(call.id)
                                            }
                                        }.onSuccess {
                                            incoming = incoming.filterNot { it.id == call.id }
                                            status = "Accepted. Connecting directly to the other phone…"
                                        }.onFailure { status = it.localizedMessage ?: "Could not accept call." }
                                    }
                                }
                            }
                        ) { Text("Accept") }
                        Button(onClick = {
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) { repository.respondToCall(call.id, false) }
                                }.onSuccess {
                                    incoming = incoming.filterNot { it.id == call.id }
                                    status = "Call declined."
                                }.onFailure { status = it.localizedMessage ?: "Could not decline call." }
                            }
                        }) { Text("Reject") }
                    }
                }
            }
        }

        if (coordinator != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active audio call", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Microphone")
                        Switch(
                            checked = microphoneEnabled,
                            onCheckedChange = {
                                microphoneEnabled = it
                                coordinator.setMicrophoneEnabled(it)
                            }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Speaker")
                        Switch(
                            checked = speakerEnabled,
                            onCheckedChange = {
                                speakerEnabled = it
                                coordinator.setSpeakerEnabled(it)
                            }
                        )
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                runCatching { withContext(Dispatchers.IO) { coordinator.endCall() } }
                                    .onSuccess { active = false }
                                    .onFailure { status = it.localizedMessage ?: "Could not end call cleanly." }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("End call") }
                }
            }
        }
    }
}
