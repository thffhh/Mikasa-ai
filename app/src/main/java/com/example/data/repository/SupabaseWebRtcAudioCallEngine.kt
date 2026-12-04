package com.example.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoDecoderFactory
import org.webrtc.VideoEncoderFactory
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * TURN-less, audio-only peer-to-peer WebRTC transport.
 *
 * Supabase is used only for authenticated signaling (SDP/ICE). Media packets are
 * exchanged directly between devices. STUN helps discover public mappings; without
 * TURN, symmetric-NAT/firewall combinations can still prevent a connection.
 *
 * The caller must hold RECORD_AUDIO permission before creating this engine.
 */
class SupabaseWebRtcAudioCallEngine(
    context: Context,
    private val onLocalIceCandidate: (IceCandidate) -> Unit,
    private val onConnectionState: (PeerConnection.IceConnectionState) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var factory: PeerConnectionFactory? = null
    private var peer: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null

    fun start() {
        check(ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            "Microphone permission is required before starting a call."
        }
        if (peer != null) return
        ensureFactory()
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        }
        val source = requireNotNull(factory).createAudioSource(constraints)
        val track = requireNotNull(factory).createAudioTrack("mikasa-local-audio", source)
        track.setEnabled(true)
        audioSource = source
        localAudioTrack = track

        val stun = PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        val configuration = PeerConnection.RTCConfiguration(listOf(stun)).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
            rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
        }
        peer = requireNotNull(factory).createPeerConnection(configuration, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                state?.let(onConnectionState)
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) = Unit
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate?.let(onLocalIceCandidate)
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: org.webrtc.MediaStream?) = Unit
            override fun onRemoveStream(stream: org.webrtc.MediaStream?) = Unit
            override fun onDataChannel(channel: org.webrtc.DataChannel?) = Unit
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: org.webrtc.RtpReceiver?, mediaStreams: Array<out org.webrtc.MediaStream>?) = Unit
        }) ?: error("Unable to create WebRTC peer connection.")
        requireNotNull(peer).addTrack(track, listOf("mikasa-audio"))
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
    }

    suspend fun createOffer(): String {
        val connection = requirePeer()
        val offer = createDescription { observer -> connection.createOffer(observer, MediaConstraints()) }
        setLocalDescription(connection, offer)
        return offer.description
    }

    suspend fun acceptOfferAndCreateAnswer(offerSdp: String): String {
        require(offerSdp.isNotBlank())
        val connection = requirePeer()
        setRemoteDescription(connection, SessionDescription(SessionDescription.Type.OFFER, offerSdp))
        val answer = createDescription { observer -> connection.createAnswer(observer, MediaConstraints()) }
        setLocalDescription(connection, answer)
        return answer.description
    }

    suspend fun acceptAnswer(answerSdp: String) {
        require(answerSdp.isNotBlank())
        setRemoteDescription(requirePeer(), SessionDescription(SessionDescription.Type.ANSWER, answerSdp))
    }

    fun addRemoteIceCandidate(candidate: String, sdpMid: String?, sdpMLineIndex: Int): Boolean {
        require(candidate.isNotBlank())
        return requirePeer().addIceCandidate(IceCandidate(sdpMid, sdpMLineIndex, candidate))
    }

    fun setMicrophoneEnabled(enabled: Boolean) {
        localAudioTrack?.setEnabled(enabled)
    }

    fun setSpeakerEnabled(enabled: Boolean) {
        audioManager.isSpeakerphoneOn = enabled
    }

    fun close() {
        runCatching { peer?.close() }
        runCatching { peer?.dispose() }
        peer = null
        runCatching { localAudioTrack?.dispose() }
        localAudioTrack = null
        runCatching { audioSource?.dispose() }
        audioSource = null
        audioManager.isSpeakerphoneOn = false
        audioManager.mode = AudioManager.MODE_NORMAL
    }

    private fun requirePeer(): PeerConnection = peer ?: error("Start the WebRTC engine first.")

    private fun ensureFactory() {
        if (factory != null) return
        synchronized(FACTORY_LOCK) {
            if (factory != null) return
            if (!initialized) {
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(appContext)
                        .createInitializationOptions()
                )
                initialized = true
            }
            factory = PeerConnectionFactory.builder().createPeerConnectionFactory()
        }
    }

    private suspend fun createDescription(
        create: (SdpObserver) -> Unit
    ): SessionDescription = suspendCancellableCoroutine { continuation ->
        create(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription?) {
                if (description == null) continuation.resumeWithException(IllegalStateException("WebRTC returned an empty SDP description."))
                else if (continuation.isActive) continuation.resume(description)
            }
            override fun onSetSuccess() = Unit
            override fun onCreateFailure(error: String?) {
                if (continuation.isActive) continuation.resumeWithException(IllegalStateException(error ?: "Unable to create SDP description."))
            }
            override fun onSetFailure(error: String?) = Unit
        })
    }

    private suspend fun setLocalDescription(connection: PeerConnection, description: SessionDescription) {
        setDescription { observer -> connection.setLocalDescription(observer, description) }
    }

    private suspend fun setRemoteDescription(connection: PeerConnection, description: SessionDescription) {
        setDescription { observer -> connection.setRemoteDescription(observer, description) }
    }

    private suspend fun setDescription(set: (SdpObserver) -> Unit) {
        suspendCancellableCoroutine { continuation ->
            set(object : SdpObserver {
                override fun onCreateSuccess(description: SessionDescription?) = Unit
                override fun onSetSuccess() {
                    if (continuation.isActive) continuation.resume(Unit)
                }
                override fun onCreateFailure(error: String?) = Unit
                override fun onSetFailure(error: String?) {
                    if (continuation.isActive) continuation.resumeWithException(IllegalStateException(error ?: "Unable to apply SDP description."))
                }
            })
        }
    }

    companion object {
        private val FACTORY_LOCK = Any()
        @Volatile private var initialized = false
    }
}
