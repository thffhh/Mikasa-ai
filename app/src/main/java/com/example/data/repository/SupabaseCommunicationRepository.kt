package com.example.data.repository

import org.json.JSONObject
import java.util.UUID

data class SupabasePublicUser(
    val id: String,
    val handle: String,
    val displayName: String,
    val avatarUrl: String?
)

data class SupabaseDirectMessage(
    val id: String,
    val fromUid: String,
    val toUid: String,
    val fromCompanionId: String,
    val toCompanionId: String,
    val body: String,
    val status: String
)

data class SupabaseCallInvitation(
    val id: String,
    val fromUid: String,
    val toUid: String,
    val fromCompanionId: String,
    val toCompanionId: String,
    val callType: String,
    val status: String
)

data class SupabaseCallSession(
    val id: String,
    val invitationId: String,
    val fromUid: String,
    val toUid: String,
    val status: String,
    val offerSdp: String?,
    val answerSdp: String?
)

/**
 * Consent-gated user-to-user messaging and WebRTC signaling on Supabase.
 * This repository only stores signaling metadata; audio/video media flows peer-to-peer.
 */
class SupabaseCommunicationRepository(context: android.content.Context) {
    private val rest = SupabaseRestClient(context)

    suspend fun findUserByHandle(handle: String): SupabasePublicUser? {
        val clean = handle.trim().removePrefix("@").lowercase()
        require(clean.matches(Regex("^[a-z0-9_]{3,24}$"))) { "Enter a valid username." }
        val rows = rest.select("profiles", mapOf("handle" to "eq.$clean"), limit = 1)
        if (rows.length() == 0) return null
        val row = rows.getJSONObject(0)
        return SupabasePublicUser(
            id = row.getString("id"),
            handle = row.getString("handle"),
            displayName = row.getString("display_name"),
            avatarUrl = row.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    suspend fun setCommunicationPreferences(allowMessages: Boolean, allowCalls: Boolean) {
        val userId = rest.currentUserId()
        val values = JSONObject()
            .put("user_id", userId)
            .put("allow_messages", allowMessages)
            .put("allow_calls", allowCalls)
        val existing = rest.select("communication_preferences", mapOf("user_id" to "eq.$userId"), limit = 1)
        if (existing.length() == 0) {
            rest.insert("communication_preferences", values, returnRepresentation = false)
        } else {
            rest.update("communication_preferences", mapOf("user_id" to "eq.$userId"), values)
        }
    }

    suspend fun sendMessage(
        recipientHandle: String,
        fromCompanionId: String,
        toCompanionId: String,
        body: String
    ): String {
        val senderId = rest.currentUserId()
        val recipient = findUserByHandle(recipientHandle)
            ?: throw IllegalArgumentException("That Mikasa user was not found.")
        require(recipient.id != senderId) { "You cannot message your own account." }
        require(fromCompanionId in setOf("mikasa", "eren") && toCompanionId in setOf("mikasa", "eren"))
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty() && cleanBody.length <= 4000) { "Message must contain 1–4000 characters." }
        val rows = rest.insert(
            "direct_messages",
            JSONObject()
                .put("from_uid", senderId)
                .put("to_uid", recipient.id)
                .put("from_companion_id", fromCompanionId)
                .put("to_companion_id", toCompanionId)
                .put("body", cleanBody)
        )
        return rows.getJSONObject(0).getString("id")
    }

    suspend fun respondToMessage(messageId: String, accept: Boolean) {
        requireUuid(messageId)
        rest.update(
            "direct_messages",
            mapOf("id" to "eq.$messageId", "to_uid" to "eq.${rest.currentUserId()}"),
            JSONObject().put("status", if (accept) "ACCEPTED" else "DECLINED")
        )
    }

    suspend fun markMessageRead(messageId: String) {
        requireUuid(messageId)
        rest.update(
            "direct_messages",
            mapOf("id" to "eq.$messageId", "to_uid" to "eq.${rest.currentUserId()}"),
            JSONObject().put("status", "READ")
        )
    }

    suspend fun listIncomingMessages(limit: Int = 50): List<SupabaseDirectMessage> {
        val rows = rest.select(
            "direct_messages",
            mapOf("to_uid" to "eq.${rest.currentUserId()}"),
            order = "created_at.desc",
            limit = limit.coerceIn(1, 100)
        )
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            SupabaseDirectMessage(
                id = row.getString("id"),
                fromUid = row.getString("from_uid"),
                toUid = row.getString("to_uid"),
                fromCompanionId = row.getString("from_companion_id"),
                toCompanionId = row.getString("to_companion_id"),
                body = row.getString("body"),
                status = row.getString("status")
            )
        }
    }

    suspend fun listIncomingCalls(limit: Int = 50): List<SupabaseCallInvitation> {
        val rows = rest.select("call_invitations", mapOf("to_uid" to "eq." + rest.currentUserId()), order = "created_at.desc", limit = limit.coerceIn(1, 100))
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            SupabaseCallInvitation(row.getString("id"), row.getString("from_uid"), row.getString("to_uid"), row.getString("from_companion_id"), row.getString("to_companion_id"), row.getString("call_type"), row.getString("status"))
        }
    }

    suspend fun requestAudioCall(
        recipientHandle: String,
        fromCompanionId: String,
        toCompanionId: String
    ): String {
        val senderId = rest.currentUserId()
        val recipient = findUserByHandle(recipientHandle)
            ?: throw IllegalArgumentException("That Mikasa user was not found.")
        require(recipient.id != senderId) { "You cannot call your own account." }
        require(fromCompanionId in setOf("mikasa", "eren") && toCompanionId in setOf("mikasa", "eren"))
        val rows = rest.insert(
            "call_invitations",
            JSONObject()
                .put("from_uid", senderId)
                .put("to_uid", recipient.id)
                .put("from_companion_id", fromCompanionId)
                .put("to_companion_id", toCompanionId)
                .put("call_type", "AUDIO")
        )
        return rows.getJSONObject(0).getString("id")
    }

    suspend fun respondToCall(invitationId: String, accept: Boolean): String? {
        requireUuid(invitationId)
        val myId = rest.currentUserId()
        val rows = rest.select(
            "call_invitations",
            mapOf("id" to "eq.$invitationId"),
            limit = 1
        )
        require(rows.length() == 1) { "Call invitation was not found." }
        val invitation = rows.getJSONObject(0)
        require(invitation.getString("to_uid") == myId) { "Only the invited user can accept or decline this call." }
        require(invitation.getString("status") == "PENDING") { "This call invitation is no longer pending." }
        val status = if (accept) "ACCEPTED" else "DECLINED"
        rest.update(
            "call_invitations",
            mapOf("id" to "eq.$invitationId"),
            JSONObject().put("status", status)
        )
        if (!accept) return null

        val existing = rest.select("call_sessions", mapOf("invitation_id" to "eq.$invitationId"), limit = 1)
        if (existing.length() > 0) return existing.getJSONObject(0).getString("id")

        val sessionRows = rest.insert(
            "call_sessions",
            JSONObject()
                .put("invitation_id", invitationId)
                .put("from_uid", invitation.getString("from_uid"))
                .put("to_uid", invitation.getString("to_uid"))
                .put("status", "ACCEPTED")
        )
        return sessionRows.getJSONObject(0).getString("id")
    }

    suspend fun setCallOffer(sessionId: String, offerSdp: String) {
        requireUuid(sessionId)
        require(offerSdp.isNotBlank() && offerSdp.length <= 100_000)
        val session = getSessionForParticipant(sessionId)
        require(session.getString("from_uid") == rest.currentUserId()) { "Only the caller can publish the WebRTC offer." }
        rest.update(
            "call_sessions",
            mapOf("id" to "eq.$sessionId"),
            JSONObject().put("offer_sdp", offerSdp).put("status", "OFFERED")
        )
    }

    suspend fun setCallAnswer(sessionId: String, answerSdp: String) {
        requireUuid(sessionId)
        require(answerSdp.isNotBlank() && answerSdp.length <= 100_000)
        val session = getSessionForParticipant(sessionId)
        require(session.getString("to_uid") == rest.currentUserId()) { "Only the recipient can publish the WebRTC answer." }
        require(session.optString("offer_sdp").isNotBlank()) { "The caller has not published an offer yet." }
        rest.update(
            "call_sessions",
            mapOf("id" to "eq.$sessionId"),
            JSONObject().put("answer_sdp", answerSdp).put("status", "ANSWERED")
        )
    }

    suspend fun addIceCandidate(
        sessionId: String,
        candidate: String,
        sdpMid: String?,
        sdpMLineIndex: Int
    ) {
        requireUuid(sessionId)
        require(candidate.isNotBlank() && candidate.length <= 8000)
        require(sdpMLineIndex >= 0)
        rest.insert(
            "call_ice_candidates",
            JSONObject()
                .put("call_session_id", sessionId)
                .put("from_uid", rest.currentUserId())
                .put("candidate", candidate)
                .put("sdp_mid", sdpMid ?: "")
                .put("sdp_mline_index", sdpMLineIndex)
        )
    }

    suspend fun listIceCandidates(sessionId: String): List<JSONObject> {
        requireUuid(sessionId)
        val rows = rest.select(
            "call_ice_candidates",
            mapOf("call_session_id" to "eq.$sessionId"),
            order = "created_at.asc",
            limit = 200
        )
        return (0 until rows.length()).map(rows::getJSONObject)
    }

    suspend fun endCall(sessionId: String) {
        requireUuid(sessionId)
        val session = getSessionForParticipant(sessionId)
        rest.update("call_sessions", mapOf("id" to "eq.$sessionId"), JSONObject().put("status", "ENDED"))
        rest.update("call_invitations", mapOf("id" to "eq." + session.getString("invitation_id")), JSONObject().put("status", "ENDED"))
    }

    suspend fun getCallSession(sessionId: String): SupabaseCallSession? {
        requireUuid(sessionId)
        val row = getSessionForParticipant(sessionId)
        return row.toCallSession()
    }

    suspend fun getCallSessionForInvitation(invitationId: String): SupabaseCallSession? {
        requireUuid(invitationId)
        val rows = rest.select(
            "call_sessions",
            mapOf("invitation_id" to "eq.$invitationId"),
            limit = 1
        )
        if (rows.length() == 0) return null
        val row = rows.getJSONObject(0)
        val me = rest.currentUserId()
        require(row.getString("from_uid") == me || row.getString("to_uid") == me) {
            "You are not a participant in this call."
        }
        return row.toCallSession()
    }

    private fun JSONObject.toCallSession() = SupabaseCallSession(
        id = getString("id"),
        invitationId = getString("invitation_id"),
        fromUid = getString("from_uid"),
        toUid = getString("to_uid"),
        status = getString("status"),
        offerSdp = optString("offer_sdp").takeIf { it.isNotBlank() && it != "null" },
        answerSdp = optString("answer_sdp").takeIf { it.isNotBlank() && it != "null" }
    )

    private suspend fun getSessionForParticipant(sessionId: String): JSONObject {
        val rows = rest.select("call_sessions", mapOf("id" to "eq.$sessionId"), limit = 1)
        require(rows.length() == 1) { "Call session was not found." }
        val session = rows.getJSONObject(0)
        val me = rest.currentUserId()
        require(session.getString("from_uid") == me || session.getString("to_uid") == me) { "You are not a participant in this call." }
        return session
    }

    private fun requireUuid(value: String) {
        require(runCatching { UUID.fromString(value) }.isSuccess) { "Invalid identifier." }
    }
}
