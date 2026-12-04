package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.UserHandleRepository
import com.example.data.repository.AiCommunicationRepository
import com.example.data.repository.AiCallSessionRepository
import com.example.device.VoiceEngine
import com.example.device.WebRtcAudioCallEngine
import com.example.device.ActiveCallCommand
import com.example.device.ActiveCallCommandBus
import com.example.data.ai.MikasaAiEngine
import com.example.data.model.DefaultCompanions
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate

@Composable
fun AiCommunicationScreen() {
    val context = LocalContext.current
    val repository = remember(context) { AiCommunicationRepository(context) }
    val handleRepository = remember(context) { UserHandleRepository(context) }
    val aiEngine = remember { MikasaAiEngine() }
    val announcementVoice = remember(context) { VoiceEngine(context) }
    var initialInboxLoaded by remember { mutableStateOf(false) }
    val announcedRequestIds = remember { mutableSetOf<String>() }
    DisposableEffect(announcementVoice) {
        onDispose { announcementVoice.release() }
    }
    val incomingMessages by remember(repository) { repository.observeIncomingMessages() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sentMessages by remember(repository) { repository.observeSentMessages() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val incomingCalls by remember(repository) { repository.observeIncomingCalls() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val sentCalls by remember(repository) { repository.observeSentCalls() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var allowMessages by remember { mutableStateOf(false) }
    var allowCalls by remember { mutableStateOf(false) }
    var recipientUid by remember { mutableStateOf("") }
    var recipientHandle by remember { mutableStateOf("") }
    var ownHandle by remember { mutableStateOf("") }
    var resolvedRecipientName by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }
    var fromCompanion by remember { mutableStateOf("mikasa") }
    var toCompanion by remember { mutableStateOf("mikasa") }
    var status by remember { mutableStateOf("AI-to-AI communication is off until you opt in.") }
    var isGenerating by remember { mutableStateOf(false) }
    var activeCallId by remember { mutableStateOf<String?>(null) }
    var activeCallIsCaller by remember { mutableStateOf(false) }

    LaunchedEffect(incomingMessages, incomingCalls) {
        if (!initialInboxLoaded) {
            announcedRequestIds.addAll(incomingMessages.map { it.id })
            announcedRequestIds.addAll(incomingCalls.map { it.id })
            initialInboxLoaded = true
            return@LaunchedEffect
        }

        val newCall = incomingCalls.firstOrNull {
            it.status == "PENDING" && it.id !in announcedRequestIds &&
                (System.currentTimeMillis() - (it.createdAt?.toDate()?.time ?: 0L)) in 0..120_000L
        }
        val newMessage = incomingMessages.firstOrNull {
            it.status == "PENDING" && it.id !in announcedRequestIds &&
                (System.currentTimeMillis() - (it.createdAt?.toDate()?.time ?: 0L)) in 0..120_000L
        }
        val announcement = when {
            newCall != null -> {
                announcedRequestIds.add(newCall.id)
                val profile = if (newCall.toCompanionId == "eren") DefaultCompanions.eren else DefaultCompanions.mikasa
                profile to "You have an incoming audio call request from ${newCall.fromDisplayName.ifBlank { newCall.fromHandle.ifBlank { "a Mikasa user" } }}. Say accept or reject."
            }
            newMessage != null -> {
                announcedRequestIds.add(newMessage.id)
                val profile = if (newMessage.toCompanionId == "eren") DefaultCompanions.eren else DefaultCompanions.mikasa
                profile to "You have a new message request from ${newMessage.fromDisplayName.ifBlank { newMessage.fromHandle.ifBlank { "a Mikasa user" } }}. Open AI Connections to accept or reject."
            }
            else -> null
        }
        announcement?.let { (profile, text) ->
            val ready = withTimeoutOrNull(4_000L) {
                announcementVoice.status.first { it.ttsReady || it.error != null }.ttsReady
            } ?: false
            if (ready) {
                announcementVoice.speak(
                    text,
                    profile.voiceLanguageTag,
                    profile.voicePitch.toFloat(),
                    profile.voiceRate.toFloat(),
                    profile.voiceName,
                    profile.gender
                )
            }
        }
    }

    LaunchedEffect(repository) {
        repository.loadPreferences().onSuccess {
            allowMessages = it.allowMessages
            allowCalls = it.allowCalls
        }.onFailure {
            status = it.localizedMessage ?: "Could not load communication preferences."
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AI Connections", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Let your Mikasa or Eren exchange messages with another signed-in user's companion. Both accounts must opt in.",
            style = MaterialTheme.typography.bodyMedium
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your consent settings", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Allow AI messages")
                    Switch(checked = allowMessages, onCheckedChange = { allowMessages = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Allow audio call requests")
                    Switch(checked = allowCalls, onCheckedChange = { allowCalls = it })
                }
                Button(
                    onClick = {
                        scope.launch {
                            repository.updatePreferences(allowMessages, allowCalls)
                                .onSuccess { status = "Communication preferences saved." }
                                .onFailure { status = it.localizedMessage ?: "Could not save preferences." }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save privacy settings") }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Contact another user", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = ownHandle,
                    onValueChange = { ownHandle = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24) },
                    label = { Text("Your unique username / nickname") },
                    supportingText = { Text("3–24 English letters, numbers or _. Each handle can belong to only one account.") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        scope.launch {
                            handleRepository.claimHandle(ownHandle)
                                .onSuccess { ownHandle = it; status = "Your unique handle @$it is reserved." }
                                .onFailure { status = it.localizedMessage ?: "Could not reserve this handle." }
                        }
                    },
                    enabled = ownHandle.length >= 3,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save my unique handle") }
                OutlinedTextField(
                    value = recipientHandle,
                    onValueChange = { recipientHandle = it.removePrefix("@").take(24); recipientUid = ""; resolvedRecipientName = "" },
                    label = { Text("Find user by username or nickname") },
                    supportingText = { Text("Enter their unique handle, with or without @. No UID sharing needed.") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        scope.launch {
                            handleRepository.findUser(recipientHandle)
                                .onSuccess { user ->
                                    recipientUid = user.ownerUid
                                    resolvedRecipientName = user.displayName
                                    status = "Found @" + user.handle + " — " + user.displayName + ". You can now message or call."
                                }
                                .onFailure { recipientUid = ""; resolvedRecipientName = ""; status = it.localizedMessage ?: "User not found." }
                        }
                    },
                    enabled = recipientHandle.length >= 3,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Find user") }
                if (recipientUid.isNotBlank()) {
                    Text("Selected: $resolvedRecipientName · @$recipientHandle")
                }
                Text("Your AI")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { fromCompanion = "mikasa" }) { Text(if (fromCompanion == "mikasa") "✓ Mikasa" else "Mikasa") }
                    Button(onClick = { fromCompanion = "eren" }) { Text(if (fromCompanion == "eren") "✓ Eren" else "Eren") }
                }
                Text("Recipient AI")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { toCompanion = "mikasa" }) { Text(if (toCompanion == "mikasa") "✓ Mikasa" else "Mikasa") }
                    Button(onClick = { toCompanion = "eren" }) { Text(if (toCompanion == "eren") "✓ Eren" else "Eren") }
                }
                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it.take(4000) },
                    label = { Text("Message") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                Button(
                    onClick = {
                        scope.launch {
                            isGenerating = true
                            status = "Your companion is drafting a message. Review it before sending."
                            try {
                                val companion = if (fromCompanion == "eren") DefaultCompanions.eren else DefaultCompanions.mikasa
                                aiEngine.streamCompanionReply(
                                    companion = companion,
                                    userPrompt = "Draft a friendly, respectful opening message from ${companion.name} to another user's ${toCompanion} AI companion. Invite a conversation, do not claim private knowledge about the recipient, do not pressure them, and keep it under 900 characters. Return only the message text.",
                                    historyPairs = emptyList(),
                                    memories = emptyList(),
                                    deviceSummary = "No private device context is shared in this communication."
                                ).collect { draft -> messageBody = draft.take(4000) }
                                status = "AI draft ready. Review and edit it before sending."
                            } catch (error: Exception) {
                                status = error.localizedMessage ?: "AI could not draft this message."
                            } finally {
                                isGenerating = false
                            }
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isGenerating) "Drafting with AI…" else "Draft message with AI") }
                Button(
                    onClick = {
                        scope.launch {
                            repository.sendMessage(recipientUid, fromCompanion, toCompanion, messageBody)
                                .onSuccess {
                                    messageBody = ""
                                    status = "Message request sent. The recipient must accept it."
                                }
                                .onFailure { status = it.localizedMessage ?: "Message could not be sent." }
                        }
                    },
                    enabled = recipientUid.isNotBlank() && messageBody.isNotBlank() && allowMessages,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Send AI message request") }
                Button(
                    onClick = {
                        scope.launch {
                            repository.requestAudioCall(recipientUid, fromCompanion, toCompanion)
                                .onSuccess { status = "Audio call invitation sent. This is an invitation, not a live call." }
                                .onFailure { status = it.localizedMessage ?: "Call invitation could not be sent." }
                        }
                    },
                    enabled = recipientUid.isNotBlank() && allowCalls,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Send audio call invitation") }
            }
        }

        Text(status, style = MaterialTheme.typography.bodySmall)
        activeCallId?.let { callId ->
            LiveAudioCallPanel(
                callId = callId,
                isCaller = activeCallIsCaller,
                onClose = { activeCallId = null }
            )
        }

        Text("Incoming messages", style = MaterialTheme.typography.titleLarge)
        if (incomingMessages.isEmpty()) Text("No incoming messages.")
        incomingMessages.take(20).forEach { message ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${message.fromDisplayName.ifBlank { message.fromHandle.ifBlank { message.fromUid } }} · ${message.fromCompanionId}", style = MaterialTheme.typography.labelMedium)
                    Text(message.body)
                    Text("Status: ${message.status}", style = MaterialTheme.typography.labelSmall)
                    if (message.status == "ACCEPTED") {
                        Button(
                            onClick = {
                                scope.launch {
                                    val companion = if (message.toCompanionId == "eren") DefaultCompanions.eren else DefaultCompanions.mikasa
                                    recipientUid = message.fromUid
                                    fromCompanion = message.toCompanionId
                                    toCompanion = message.fromCompanionId
                                    isGenerating = true
                                    status = "Drafting a reply from ${companion.name}. Review it before sending."
                                    try {
                                        aiEngine.streamCompanionReply(
                                            companion = companion,
                                            userPrompt = "You received this message from another AI companion (${message.fromCompanionId}): \"${message.body}\". Write a helpful, natural reply. Do not claim private knowledge. Keep it under 900 characters and return only the message text.",
                                            historyPairs = emptyList(),
                                            memories = emptyList(),
                                            deviceSummary = "No private device context is shared in this communication."
                                        ).collect { draft -> messageBody = draft.take(4000) }
                                        status = "AI reply drafted. Review it in the composer above and press Send when ready."
                                    } catch (error: Exception) {
                                        status = error.localizedMessage ?: "AI could not draft a reply."
                                    } finally {
                                        isGenerating = false
                                    }
                                }
                            },
                            enabled = !isGenerating
                        ) { Text("Draft AI reply") }
                    }
                    if (message.status == "PENDING") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch {
                                    repository.respondToMessage(message.id, true)
                                        .onSuccess { status = "Message accepted." }
                                        .onFailure { status = it.localizedMessage ?: "Could not accept message." }
                                }
                            }) { Text("Accept") }
                            Button(onClick = {
                                scope.launch {
                                    repository.respondToMessage(message.id, false)
                                        .onSuccess { status = "Message declined." }
                                        .onFailure { status = it.localizedMessage ?: "Could not decline message." }
                                }
                            }) { Text("Decline") }
                        }
                    }
                }
            }
        }

        Text("Incoming call invitations", style = MaterialTheme.typography.titleLarge)
        if (incomingCalls.isEmpty()) Text("No incoming call invitations.")
        incomingCalls.take(20).forEach { call ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${call.fromDisplayName.ifBlank { call.fromHandle.ifBlank { call.fromUid } }} · ${call.fromCompanionId}", style = MaterialTheme.typography.labelMedium)
                    Text("Audio call invitation · ${call.status}")
                    if (call.status == "ACCEPTED") {
                        Button(onClick = { activeCallId = call.id; activeCallIsCaller = false }) {
                            Text("Open live audio")
                        }
                    }
                if (call.status == "PENDING") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch {
                                    repository.respondToCall(call.id, true)
                                        .onSuccess { activeCallId = call.id; activeCallIsCaller = false; status = "Invitation accepted. Start live audio when ready." }
                                        .onFailure { status = it.localizedMessage ?: "Could not accept invitation." }
                                }
                            }) { Text("Accept") }
                            Button(onClick = {
                                scope.launch {
                                    repository.respondToCall(call.id, false)
                                        .onSuccess { status = "Call invitation declined." }
                                        .onFailure { status = it.localizedMessage ?: "Could not decline invitation." }
                                }
                            }) { Text("Decline") }
                        }
                    }
                }
            }
        }

        Text("Sent requests", style = MaterialTheme.typography.titleLarge)
        Text("Messages: ${sentMessages.size} · Call invitations: ${sentCalls.size}")
        sentMessages.take(10).forEach { Text("To ${it.toUid} · ${it.toCompanionId}: ${it.status}") }
        sentCalls.take(10).forEach { call ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Call to ${call.toUid} · ${call.toCompanionId}: ${call.status}")
                    if (call.status == "ACCEPTED") {
                        Button(onClick = { activeCallId = call.id; activeCallIsCaller = true }) {
                            Text("Open live audio")
                        }
                    }
                }
                if (call.status == "PENDING") {
                    Button(onClick = {
                        scope.launch {
                            repository.cancelCall(call.id)
                                .onSuccess { status = "Call invitation cancelled." }
                                .onFailure { status = it.localizedMessage ?: "Could not cancel call invitation." }
                        }
                    }) { Text("Cancel") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Safety: the recipient must enable the matching option and accept the request. Push alerts carry no private message body. Live audio uses WebRTC; TURN relay and background-call service still need production setup.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}


@Composable
private fun LiveAudioCallPanel(
    callId: String,
    isCaller: Boolean,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) { AiCallSessionRepository(context) }
    val scope = rememberCoroutineScope()
    val session by remember(repository, callId) { repository.observeSession(callId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val remoteCandidates by remember(repository, callId, isCaller) {
        repository.observeRemoteCandidates(callId, remoteIsCaller = !isCaller)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var engine by remember { mutableStateOf<WebRtcAudioCallEngine?>(null) }
    var callStatus by remember { mutableStateOf("Ready to connect. Start only after the other user accepts.") }
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    var offerStarted by remember { mutableStateOf(false) }
    var answerStarted by remember { mutableStateOf(false) }
    val seenCandidates = remember(callId) { mutableSetOf<String>() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        callStatus = if (granted) "Microphone permission granted. Tap Start audio." else "Microphone permission denied."
    }

    fun startAudio() {
        if (!micGranted) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (engine != null) return
        scope.launch {
            callStatus = "Starting direct WebRTC connection (STUN only)…"
            runCatching {
                WebRtcAudioCallEngine(
                    context = context,
                    onLocalIceCandidate = { candidate ->
                        scope.launch {
                            repository.addIceCandidate(callId, fromCaller = isCaller, candidate = candidate)
                                .onFailure { callStatus = it.localizedMessage ?: "Could not send network candidate." }
                        }
                    },
                    onConnectionState = { state -> callStatus = "WebRTC: $state" }
                )
            }.onSuccess {
                engine = it
                it.setMuted(muted)
                it.setSpeakerEnabled(speaker)
                callStatus = "STUN-only direct connection started. Some mobile networks may block this call."
            }.onFailure {
                callStatus = it.localizedMessage ?: "Could not start live audio."
            }
        }
    }

    DisposableEffect(engine) {
        onDispose {
            engine?.close()
        }
    }

    LaunchedEffect(callId) {
        ActiveCallCommandBus.commands.collect { command ->
            when (command) {
                ActiveCallCommand.MUTE -> {
                    muted = true
                    engine?.setMuted(true)
                    callStatus = "Microphone muted."
                }
                ActiveCallCommand.UNMUTE -> {
                    muted = false
                    engine?.setMuted(false)
                    callStatus = "Microphone unmuted."
                }
                ActiveCallCommand.SPEAKER_ON -> {
                    speaker = true
                    engine?.setSpeakerEnabled(true)
                    callStatus = "Speaker enabled."
                }
                ActiveCallCommand.SPEAKER_OFF -> {
                    speaker = false
                    engine?.setSpeakerEnabled(false)
                    callStatus = "Speaker disabled."
                }
                ActiveCallCommand.END -> {
                    repository.endCall(callId)
                    engine?.close()
                    engine = null
                    callStatus = "Call ended by voice command."
                    onClose()
                }
            }
        }
    }

    LaunchedEffect(engine, session?.status, session?.offerSdp, session?.answerSdp) {
        val peer = engine ?: return@LaunchedEffect
        val current = session ?: return@LaunchedEffect
        if (current.status == "ENDED" || current.status == "DECLINED") {
            callStatus = "Call ended."
            peer.close()
            engine = null
            return@LaunchedEffect
        }
        if (isCaller && current.status == "ACCEPTED" && current.offerSdp.isNullOrBlank() && !offerStarted) {
            offerStarted = true
            peer.createOffer { result ->
                result.onSuccess { sdp ->
                    scope.launch {
                        repository.publishOffer(callId, sdp)
                            .onSuccess { callStatus = "Offer sent. Waiting for the other device…" }
                            .onFailure { callStatus = it.localizedMessage ?: "Could not send call offer." }
                    }
                }.onFailure { callStatus = it.localizedMessage ?: "Could not create call offer." }
            }
        } else if (!isCaller && current.status == "OFFERED" && !current.offerSdp.isNullOrBlank() && !answerStarted) {
            answerStarted = true
            peer.acceptOffer(current.offerSdp) { result ->
                result.onSuccess { sdp ->
                    scope.launch {
                        repository.publishAnswer(callId, sdp)
                            .onSuccess { callStatus = "Answer sent. Connecting audio…" }
                            .onFailure { callStatus = it.localizedMessage ?: "Could not send call answer." }
                    }
                }.onFailure { callStatus = it.localizedMessage ?: "Could not accept call offer." }
            }
        } else if (isCaller && current.status == "CONNECTED" && !current.answerSdp.isNullOrBlank()) {
            peer.setRemoteAnswer(current.answerSdp) { result ->
                result.onSuccess { callStatus = "Call connected." }
                    .onFailure { callStatus = it.localizedMessage ?: "Could not apply remote answer." }
            }
        }
    }

    LaunchedEffect(engine, remoteCandidates) {
        val peer = engine ?: return@LaunchedEffect
        remoteCandidates.forEach { candidate ->
            val key = "${candidate.sdpMid}:${candidate.sdpMLineIndex}:${candidate.sdp}"
            if (seenCandidates.add(key)) peer.addRemoteIceCandidate(candidate)
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Live audio call", style = MaterialTheme.typography.titleMedium)
            Text(if (isCaller) "You initiated this call." else "You accepted this call.")
            Text(callStatus, style = MaterialTheme.typography.bodySmall)
            if (engine == null) {
                Button(onClick = { startAudio() }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (micGranted) "Start live audio" else "Allow microphone & start")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        muted = !muted
                        engine?.setMuted(muted)
                    }) { Text(if (muted) "Unmute" else "Mute") }
                    Button(onClick = {
                        speaker = !speaker
                        engine?.setSpeakerEnabled(speaker)
                    }) { Text(if (speaker) "Earpiece" else "Speaker") }
                }
            }
            Button(
                onClick = {
                    scope.launch {
                        repository.endCall(callId)
                        engine?.close()
                        engine = null
                        onClose()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("End call") }
        }
    }
}
