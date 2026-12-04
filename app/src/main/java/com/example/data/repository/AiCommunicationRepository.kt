package com.example.data.repository

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Consent-gated transport for companion-to-companion messages and audio-call invitations.
 * Accepting an invitation is not a live call until the WebRTC call engine is connected.
 */
data class AiCommunicationPreferences(
    val userId: String = "",
    val allowMessages: Boolean = false,
    val allowCalls: Boolean = false,
    val updatedAt: Timestamp? = null
)

data class AiDirectMessage(
    val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromCompanionId: String = "mikasa",
    val toCompanionId: String = "mikasa",
    val fromHandle: String = "",
    val fromDisplayName: String = "",
    val body: String = "",
    val status: String = "PENDING",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class AiCallInvitation(
    val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromCompanionId: String = "mikasa",
    val toCompanionId: String = "mikasa",
    val fromHandle: String = "",
    val fromDisplayName: String = "",
    val callType: String = "AUDIO",
    val status: String = "PENDING",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

class AiCommunicationRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)),
        FirebaseAuth.getInstance()
    )
    private fun currentUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Sign in before using AI-to-AI communication.")

    private suspend fun <T> execute(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun requireCompanion(id: String): String =
        id.takeIf { it == "mikasa" || it == "eren" }
            ?: throw IllegalArgumentException("Unknown companion.")

    suspend fun updatePreferences(allowMessages: Boolean, allowCalls: Boolean): Result<Unit> =
        execute {
            val uid = currentUid()
            db.collection("users").document(uid)
                .collection("communication_settings").document("preferences")
                .set(
                    mapOf(
                        "userId" to uid,
                        "allowMessages" to allowMessages,
                        "allowCalls" to allowCalls,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun loadPreferences(): Result<AiCommunicationPreferences> = execute {
        val uid = currentUid()
        val snapshot = db.collection("users").document(uid)
            .collection("communication_settings").document("preferences").get().await()
        snapshot.toObject(AiCommunicationPreferences::class.java)
            ?: AiCommunicationPreferences(userId = uid)
    }

    private fun observeMessages(field: String, uid: String): Flow<List<AiDirectMessage>> =
        db.collection("ai_messages")
            .whereEqualTo(field, uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(AiDirectMessage::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeIncomingMessages(): Flow<List<AiDirectMessage>> =
        observeMessages("toUid", currentUid())

    fun observeSentMessages(): Flow<List<AiDirectMessage>> =
        observeMessages("fromUid", currentUid())

    private fun observeCalls(field: String, uid: String): Flow<List<AiCallInvitation>> =
        db.collection("ai_calls")
            .whereEqualTo(field, uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(AiCallInvitation::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeIncomingCalls(): Flow<List<AiCallInvitation>> =
        observeCalls("toUid", currentUid())

    fun observeSentCalls(): Flow<List<AiCallInvitation>> =
        observeCalls("fromUid", currentUid())

    suspend fun sendMessage(
        recipientUid: String,
        fromCompanionId: String,
        toCompanionId: String,
        body: String
    ): Result<String> = execute {
        val senderUid = currentUid()
        require(recipientUid.isNotBlank() && recipientUid != senderUid) {
            "Choose another signed-in user."
        }
        val senderProfile = db.collection("public_users").document(senderUid).get().await()
        val senderHandle = senderProfile.getString("handle") ?: throw IllegalStateException("Set your unique username/nickname first.")
        val senderName = senderProfile.getString("displayName") ?: senderHandle
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty() && cleanBody.length <= 4000) {
            "Message must contain 1–4000 characters."
        }
        val ref = db.collection("ai_messages").document()
        ref.set(
            mapOf(
                "fromUid" to senderUid,
                "toUid" to recipientUid,
                "fromCompanionId" to requireCompanion(fromCompanionId),
                "toCompanionId" to requireCompanion(toCompanionId),
                "fromHandle" to senderHandle,
                "fromDisplayName" to senderName,
                "body" to cleanBody,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    suspend fun respondToMessage(messageId: String, accept: Boolean): Result<Unit> =
        execute {
            require(messageId.isNotBlank())
            db.collection("ai_messages").document(messageId)
                .update(
                    mapOf(
                        "status" to if (accept) "ACCEPTED" else "DECLINED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun markMessageRead(messageId: String): Result<Unit> = execute {
        require(messageId.isNotBlank())
        db.collection("ai_messages").document(messageId)
            .update(
                mapOf(
                    "status" to "READ",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun requestAudioCall(
        recipientUid: String,
        fromCompanionId: String,
        toCompanionId: String
    ): Result<String> = execute {
        val senderUid = currentUid()
        require(recipientUid.isNotBlank() && recipientUid != senderUid) {
            "Choose another signed-in user."
        }
        val senderProfile = db.collection("public_users").document(senderUid).get().await()
        val senderHandle = senderProfile.getString("handle") ?: throw IllegalStateException("Set your unique username/nickname first.")
        val senderName = senderProfile.getString("displayName") ?: senderHandle
        val ref = db.collection("ai_calls").document()
        val now = FieldValue.serverTimestamp()
        val batch = db.batch()
        batch.set(
            ref,
            mapOf(
                "fromUid" to senderUid,
                "toUid" to recipientUid,
                "fromCompanionId" to requireCompanion(fromCompanionId),
                "toCompanionId" to requireCompanion(toCompanionId),
                "fromHandle" to senderHandle,
                "fromDisplayName" to senderName,
                "callType" to "AUDIO",
                "status" to "PENDING",
                "createdAt" to now,
                "updatedAt" to now
            )
        )
        batch.set(
            db.collection("ai_call_sessions").document(ref.id),
            mapOf(
                "callId" to ref.id,
                "fromUid" to senderUid,
                "toUid" to recipientUid,
                "status" to "WAITING",
                "offerSdp" to null,
                "answerSdp" to null,
                "createdAt" to now,
                "updatedAt" to now
            )
        )
        batch.commit().await()
        ref.id
    }

    suspend fun respondToCall(callId: String, accept: Boolean): Result<Unit> =
        execute {
            require(callId.isNotBlank())
            val callRef = db.collection("ai_calls").document(callId)
            val sessionRef = db.collection("ai_call_sessions").document(callId)
            val now = FieldValue.serverTimestamp()
            db.batch()
                .update(callRef, mapOf(
                    "status" to if (accept) "ACCEPTED" else "DECLINED",
                    "updatedAt" to now
                ))
                .update(sessionRef, mapOf(
                    "status" to if (accept) "ACCEPTED" else "DECLINED",
                    "updatedAt" to now
                ))
                .commit().await()
        }

    suspend fun respondToLatestPendingMessage(accept: Boolean): Result<Boolean> = execute {
        val uid = currentUid()
        val snapshot = db.collection("ai_messages").whereEqualTo("toUid", uid).get().await()
        val latest = snapshot.documents
            .filter { it.getString("status") == "PENDING" }
            .maxByOrNull { it.getTimestamp("createdAt")?.seconds ?: 0L }
            ?: return@execute false
        latest.reference.update(
            mapOf(
                "status" to if (accept) "ACCEPTED" else "DECLINED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        true
    }

    suspend fun respondToLatestPendingCall(accept: Boolean): Result<Boolean> = execute {
        val uid = currentUid()
        val snapshot = db.collection("ai_calls").whereEqualTo("toUid", uid).get().await()
        val latest = snapshot.documents
            .filter { it.getString("status") == "PENDING" }
            .maxByOrNull { it.getTimestamp("createdAt")?.seconds ?: 0L }
            ?: return@execute false
        latest.reference.update(
            mapOf(
                "status" to if (accept) "ACCEPTED" else "DECLINED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        true
    }

    suspend fun cancelCall(callId: String): Result<Unit> = execute {
        require(callId.isNotBlank())
        db.collection("ai_calls").document(callId)
            .update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }
}
