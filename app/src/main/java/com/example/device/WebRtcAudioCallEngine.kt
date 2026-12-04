package com.example.device

import android.content.Context
import android.media.AudioManager
import org.webrtc.audio.AudioDeviceModule
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.IceCandidate
import org.webrtc.audio.JavaAudioDeviceModule
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

/**
 * In-app audio-only WebRTC peer. Signaling and TURN credentials are supplied by
 * AiCallSessionRepository; no audio is recorded or stored by this class.
 */
class WebRtcAudioCallEngine(
    context: Context,
    private val onLocalIceCandidate: (IceCandidate) -> Unit,
    private val onConnectionState: (String) -> Unit,
    providedIceServers: List<PeerConnection.IceServer> = emptyList()
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val previousAudioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
    private val previousSpeakerState = audioManager?.isSpeakerphoneOn ?: false
    private val audioDeviceModule: AudioDeviceModule
    private val factory: PeerConnectionFactory
    private val audioSource: AudioSource
    private val localAudioTrack: AudioTrack
    private val peerConnection: PeerConnection
    private var remoteDescriptionReady = false
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()

    private val observer = object : PeerConnection.Observer {
        override fun onSignalingChange(state: PeerConnection.SignalingState) = Unit
        override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
            onConnectionState(state.name)
        }
        override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
        override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) = Unit
        override fun onIceCandidate(candidate: IceCandidate) = onLocalIceCandidate(candidate)
        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) = Unit
        override fun onAddStream(stream: org.webrtc.MediaStream) = Unit
        override fun onRemoveStream(stream: org.webrtc.MediaStream) = Unit
        override fun onDataChannel(channel: org.webrtc.DataChannel) = Unit
        override fun onRenegotiationNeeded() = Unit
        override fun onAddTrack(receiver: org.webrtc.RtpReceiver, streams: Array<out org.webrtc.MediaStream>) = Unit
    }

    init {
        initializeWebRtc(appContext)
        audioDeviceModule = JavaAudioDeviceModule.builder(appContext).createAudioDeviceModule()
        factory = PeerConnectionFactory.builder()
            .setAudioDeviceModule(audioDeviceModule)
            .createPeerConnectionFactory()
        audioSource = factory.createAudioSource(MediaConstraints())
        localAudioTrack = factory.createAudioTrack("mikasa-audio", audioSource)
        localAudioTrack.setEnabled(true)

        val iceServers = providedIceServers.ifEmpty {
            listOf(
                PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
                PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
            )
        }
        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        peerConnection = requireNotNull(factory.createPeerConnection(config, observer)) {
            "Could not initialize the WebRTC peer connection."
        }
        peerConnection.addTrack(localAudioTrack, listOf("mikasa-audio-stream"))
        audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
    }


    fun createOffer(onResult: (Result<String>) -> Unit) {
        peerConnection.createOffer(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription) {
                peerConnection.setLocalDescription(setObserver(onResult, description.description), description)
            }
            override fun onSetSuccess() = Unit
            override fun onCreateFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
            override fun onSetFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
        }, MediaConstraints())
    }

    fun acceptOffer(offerSdp: String, onResult: (Result<String>) -> Unit) {
        val offer = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        peerConnection.setRemoteDescription(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription) = Unit
            override fun onSetSuccess() {
                markRemoteDescriptionReady()
                peerConnection.createAnswer(object : SdpObserver {
                    override fun onCreateSuccess(answer: SessionDescription) {
                        peerConnection.setLocalDescription(setObserver(onResult, answer.description), answer)
                    }
                    override fun onSetSuccess() = Unit
                    override fun onCreateFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
                    override fun onSetFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
                }, MediaConstraints())
            }
            override fun onCreateFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
            override fun onSetFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
        }, offer)
    }

    fun setRemoteAnswer(answerSdp: String, onResult: (Result<Unit>) -> Unit = {}) {
        peerConnection.setRemoteDescription(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription) = Unit
            override fun onSetSuccess() {
                markRemoteDescriptionReady()
                onResult(Result.success(Unit))
            }
            override fun onCreateFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
            override fun onSetFailure(error: String) = onResult(Result.failure(IllegalStateException(error)))
        }, SessionDescription(SessionDescription.Type.ANSWER, answerSdp))
    }

    @Synchronized
    fun addRemoteIceCandidate(candidate: IceCandidate) {
        if (remoteDescriptionReady) peerConnection.addIceCandidate(candidate)
        else pendingRemoteCandidates.add(candidate)
    }

    @Synchronized
    private fun markRemoteDescriptionReady() {
        remoteDescriptionReady = true
        pendingRemoteCandidates.forEach { peerConnection.addIceCandidate(it) }
        pendingRemoteCandidates.clear()
    }

    fun setMuted(muted: Boolean) {
        localAudioTrack.setEnabled(!muted)
    }

    fun setSpeakerEnabled(enabled: Boolean) {
        audioManager?.isSpeakerphoneOn = enabled
    }

    fun close() {
        runCatching { peerConnection.close() }
        runCatching { peerConnection.dispose() }
        runCatching { localAudioTrack.dispose() }
        runCatching { audioSource.dispose() }
        runCatching { factory.dispose() }
        runCatching { audioDeviceModule.release() }
        audioManager?.mode = previousAudioMode
        audioManager?.isSpeakerphoneOn = previousSpeakerState
    }

    private fun setObserver(
        callback: (Result<String>) -> Unit,
        sdp: String
    ) = object : SdpObserver {
        override fun onCreateSuccess(description: SessionDescription) = Unit
        override fun onSetSuccess() = callback(Result.success(sdp))
        override fun onCreateFailure(error: String) = callback(Result.failure(IllegalStateException(error)))
        override fun onSetFailure(error: String) = callback(Result.failure(IllegalStateException(error)))
    }

    private fun initializeWebRtc(context: Context) {
        synchronized(WebRtcAudioCallEngine::class.java) {
            if (!initialized) {
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(context)
                        .setEnableInternalTracer(false)
                        .createInitializationOptions()
                )
                initialized = true
            }
        }
    }

    companion object {
        @Volatile private var initialized = false
    }
}
