package com.example.data.repository

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.webrtc.IceCandidate

data class AiCallSession(
    val callId: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val status: String = "WAITING",
    val offerSdp: String? = null,
    val answerSdp: String? = null
)

data class AiCallIceCandidate(
    val candidate: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0
)

class AiCallSessionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)),
        FirebaseAuth.getInstance()
    )

    private fun uid(): String = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("Sign in before starting a live call.")

    private fun session(callId: String) = db.collection("ai_call_sessions").document(callId)

    fun observeSession(callId: String): Flow<AiCallSession?> =
        session(callId).snapshots().map { snapshot ->
            if (snapshot.exists()) snapshot.toObject(AiCallSession::class.java)?.copy(callId = snapshot.id)
            else null
        }

    suspend fun publishOffer(callId: String, sdp: String): Result<Unit> = execute {
        require(sdp.isNotBlank() && sdp.length <= 100_000)
        val ref = session(callId)
        val snapshot = ref.get().await()
        require(snapshot.getString("fromUid") == uid()) { "Only the caller can publish the offer." }
        require(snapshot.getString("status") in listOf("ACCEPTED", "OFFERED")) {
            "The recipient must accept the invitation first."
        }
        ref.update(
            mapOf(
                "offerSdp" to sdp,
                "status" to "OFFERED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun publishAnswer(callId: String, sdp: String): Result<Unit> = execute {
        require(sdp.isNotBlank() && sdp.length <= 100_000)
        val ref = session(callId)
        val snapshot = ref.get().await()
        require(snapshot.getString("toUid") == uid()) { "Only the recipient can publish the answer." }
        require(snapshot.getString("status") == "OFFERED") { "No accepted offer is waiting." }
        ref.update(
            mapOf(
                "answerSdp" to sdp,
                "status" to "CONNECTED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun addIceCandidate(callId: String, fromCaller: Boolean, candidate: IceCandidate): Result<Unit> = execute {
        require(candidate.sdp.isNotBlank() && candidate.sdp.length <= 8_000)
        val current = uid()
        val snapshot = session(callId).get().await()
        val caller = snapshot.getString("fromUid")
        val recipient = snapshot.getString("toUid")
        require(if (fromCaller) current == caller else current == recipient) {
            "You cannot publish ICE candidates for the other participant."
        }
        val collection = if (fromCaller) "caller_candidates" else "callee_candidates"
        session(callId).collection(collection).add(
            mapOf(
                "candidate" to candidate.sdp,
                "sdpMid" to (candidate.sdpMid ?: ""),
                "sdpMLineIndex" to candidate.sdpMLineIndex,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeRemoteCandidates(callId: String, remoteIsCaller: Boolean): Flow<List<IceCandidate>> {
        val collection = if (remoteIsCaller) "caller_candidates" else "callee_candidates"
        return session(callId).collection(collection).snapshots().map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                val data = doc.toObject(AiCallIceCandidate::class.java) ?: return@mapNotNull null
                if (data.candidate.isBlank()) return@mapNotNull null
                IceCandidate(data.sdpMid, data.sdpMLineIndex, data.candidate)
            }
        }
    }

    suspend fun endCall(callId: String): Result<Unit> = execute {
        val current = uid()
        val ref = session(callId)
        val snapshot = ref.get().await()
        require(snapshot.getString("fromUid") == current || snapshot.getString("toUid") == current)
        ref.update(
            mapOf(
                "status" to "ENDED",
                "endedBy" to current,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("ai_calls").document(callId).update(
            mapOf("status" to "ENDED", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    private suspend fun <T> execute(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
