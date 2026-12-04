package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection

/**
 * Coordinates authenticated Supabase signaling with direct WebRTC audio media.
 * No media is sent through Supabase. STUN-only connectivity is best-effort.
 */
class SupabaseP2pCallCoordinator(
    context: Context,
    private val userId: String,
    private val onStatus: (String) -> Unit
) {
    private val repository = SupabaseCommunicationRepository(context.applicationContext)
    private val realtime = SupabaseRealtimeClient(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val remoteCandidateMutex = Mutex()
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    private val seenCandidates = mutableSetOf<String>()
    @Volatile private var activeSessionId: String? = null
    @Volatile private var remoteDescriptionReady = false
    @Volatile private var remoteDescriptionApplied = false
    private var signalingJob: Job? = null
    private var candidateJob: Job? = null

    private val engine = SupabaseWebRtcAudioCallEngine(
        context = context.applicationContext,
        onLocalIceCandidate = { candidate ->
            val sessionId = activeSessionId
            if (sessionId != null) {
                scope.launch {
                    runCatching {
                        repository.addIceCandidate(
                            sessionId = sessionId,
                            candidate = candidate.sdp,
                            sdpMid = candidate.sdpMid,
                            sdpMLineIndex = candidate.sdpMLineIndex
                        )
                    }.onFailure { onStatus("Unable to send network candidate: ${it.message ?: "network error"}") }
                }
            }
        },
        onConnectionState = { state -> onStatus(state.toUserMessage()) }
    )

    suspend fun placeAudioCall(
        recipientHandle: String,
        fromCompanionId: String,
        toCompanionId: String
    ): String {
        check(activeSessionId == null) { "End the current call before starting another." }
        val invitationId = repository.requestAudioCall(recipientHandle, fromCompanionId, toCompanionId)
        onStatus("Calling @$recipientHandle. Waiting for the other user to accept…")
        signalingJob?.cancel()
        signalingJob = scope.launch {
            runCatching {
                // Realtime receives accepted-session inserts and subsequent answer updates.
                realtime.observeTableChanges("call_sessions", userId, filterColumn = "from_uid").collect { payload ->
                    val row = payload.recordOrSelf()
                    if (row.optString("invitation_id") != invitationId) return@collect
                    val sessionId = row.optString("id").takeIf { it.isNotBlank() } ?: return@collect
                    if (activeSessionId == null) {
                        activeSessionId = sessionId
                        engine.start()
                        startCandidateWatcher(sessionId)
                        val offer = engine.createOffer()
                        repository.setCallOffer(sessionId, offer)
                        onStatus("Call accepted. Connecting peer-to-peer…")
                    }
                    val answer = row.optString("answer_sdp")
                    if (answer.isNotBlank() && !remoteDescriptionApplied) {
                        engine.acceptAnswer(answer)
                        remoteDescriptionApplied = true
                        markRemoteDescriptionReady()
                    }
                }
            }.onFailure { onStatus("Call signaling stopped: ${it.message ?: "connection error"}") }
        }
        // Cover the case where the recipient accepted just before the Realtime socket joined.
        scope.launch {
            runCatching { repository.getCallSessionForInvitation(invitationId) }
                .onSuccess { session ->
                    if (session != null && activeSessionId == null) {
                        activeSessionId = session.id
                        engine.start()
                        startCandidateWatcher(session.id)
                        val offer = engine.createOffer()
                        repository.setCallOffer(session.id, offer)
                        session.answerSdp?.takeIf { it.isNotBlank() }?.let {
                            engine.acceptAnswer(it)
                            remoteDescriptionApplied = true
                            markRemoteDescriptionReady()
                        }
                    }
                }
        }
        return invitationId
    }

    suspend fun acceptIncomingCall(invitationId: String) {
        check(activeSessionId == null) { "End the current call before accepting another." }
        val sessionId = repository.respondToCall(invitationId, accept = true)
            ?: error("The accepted call did not create a session.")
        activeSessionId = sessionId
        engine.start()
        startCandidateWatcher(sessionId)
        onStatus("Call accepted. Connecting peer-to-peer…")

        signalingJob?.cancel()
        signalingJob = scope.launch {
            runCatching {
                // The caller may publish the offer just after the invitation is accepted.
                val initial = repository.getCallSession(sessionId)
                initial?.offerSdp?.takeIf { it.isNotBlank() }?.let { applyIncomingOffer(sessionId, it) }
                realtime.observeTableChanges("call_sessions", userId, filterColumn = "to_uid").collect { payload ->
                    val row = payload.recordOrSelf()
                    if (row.optString("id") != sessionId) return@collect
                    val offer = row.optString("offer_sdp")
                    if (offer.isNotBlank() && !remoteDescriptionApplied) applyIncomingOffer(sessionId, offer)
                }
            }.onFailure { onStatus("Call signaling stopped: ${it.message ?: "connection error"}") }
        }
    }

    suspend fun rejectIncomingCall(invitationId: String) {
        repository.respondToCall(invitationId, accept = false)
        onStatus("Call declined.")
    }

    suspend fun endCall() {
        val sessionId = activeSessionId
        signalingJob?.cancel()
        candidateJob?.cancel()
        if (sessionId != null) runCatching { repository.endCall(sessionId) }
        resetCall()
        onStatus("Call ended.")
    }

    fun setMicrophoneEnabled(enabled: Boolean) = engine.setMicrophoneEnabled(enabled)
    fun setSpeakerEnabled(enabled: Boolean) = engine.setSpeakerEnabled(enabled)

    fun close() {
        signalingJob?.cancel()
        candidateJob?.cancel()
        engine.close()
        scope.cancel()
        activeSessionId = null
    }

    private suspend fun applyIncomingOffer(sessionId: String, offerSdp: String) {
        if (remoteDescriptionApplied) return
        val answer = engine.acceptOfferAndCreateAnswer(offerSdp)
        remoteDescriptionApplied = true
        markRemoteDescriptionReady()
        repository.setCallAnswer(sessionId, answer)
        onStatus("Peer-to-peer audio connected. You can talk now.")
    }

    private fun startCandidateWatcher(sessionId: String) {
        candidateJob?.cancel()
        candidateJob = scope.launch {
            runCatching {
                repository.listIceCandidates(sessionId)
                    .filter { it.optString("from_uid") != userId }
                    .forEach { applyCandidateRow(it) }
                realtime.observeTableChanges(
                    table = "call_ice_candidates",
                    userId = sessionId,
                    filterColumn = "call_session_id"
                ).collect { payload ->
                    val row = payload.recordOrSelf()
                    if (row.optString("from_uid") != userId) applyCandidateRow(row)
                }
            }.onFailure { onStatus("Network candidate channel stopped: ${it.message ?: "connection error"}") }
        }
    }

    private suspend fun applyCandidateRow(row: JSONObject) {
        val candidate = row.optString("candidate")
        if (candidate.isBlank()) return
        val mid = row.optString("sdp_mid").takeIf { it.isNotBlank() && it != "null" }
        val line = row.optInt("sdp_mline_index", 0)
        val key = "$candidate|$mid|$line"
        remoteCandidateMutex.withLock {
            if (!seenCandidates.add(key)) return
            val ice = IceCandidate(mid, line, candidate)
            if (remoteDescriptionReady) {
                engine.addRemoteIceCandidate(ice.sdp, ice.sdpMid, ice.sdpMLineIndex)
            } else {
                pendingRemoteCandidates.add(ice)
            }
        }
    }

    private fun markRemoteDescriptionReady() {
        remoteDescriptionReady = true
        scope.launch {
            remoteCandidateMutex.withLock {
                pendingRemoteCandidates.forEach {
                    engine.addRemoteIceCandidate(it.sdp, it.sdpMid, it.sdpMLineIndex)
                }
                pendingRemoteCandidates.clear()
            }
        }
    }

    private fun resetCall() {
        engine.close()
        activeSessionId = null
        remoteDescriptionReady = false
        remoteDescriptionApplied = false
        pendingRemoteCandidates.clear()
        seenCandidates.clear()
    }

    private fun JSONObject.recordOrSelf(): JSONObject {
        val data = optJSONObject("data")
        return data?.optJSONObject("record")
            ?: optJSONObject("record")
            ?: optJSONObject("new")
            ?: this
    }

    private fun PeerConnection.IceConnectionState.toUserMessage(): String = when (this) {
        PeerConnection.IceConnectionState.CHECKING -> "Finding a direct peer-to-peer route…"
        PeerConnection.IceConnectionState.CONNECTED,
        PeerConnection.IceConnectionState.COMPLETED -> "Peer-to-peer audio connected."
        PeerConnection.IceConnectionState.DISCONNECTED -> "Connection interrupted. Trying to recover…"
        PeerConnection.IceConnectionState.FAILED -> "Direct connection failed. This network may require a TURN relay."
        PeerConnection.IceConnectionState.CLOSED -> "Call connection closed."
        else -> "Call connection: ${name.lowercase()}."
    }
}
