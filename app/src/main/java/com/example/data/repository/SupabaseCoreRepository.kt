package com.example.data.repository

import android.content.Context
import org.json.JSONObject
import java.util.UUID

data class SupabaseProfile(
    val id: String,
    val handle: String,
    val displayName: String,
    val avatarUrl: String?,
    val bio: String?
)

data class SupabaseConversation(
    val id: String,
    val companionId: String,
    val title: String,
    val lastMessage: String,
    val archived: Boolean,
    val temporary: Boolean
)

data class SupabaseChatMessage(
    val id: String,
    val conversationId: String,
    val companionId: String,
    val role: String,
    val content: String,
    val emotion: String
)

/**
 * First migrated data slice. This repository is deliberately additive until the
 * ViewModel and all legacy Firebase-backed modules are migrated together.
 */
class SupabaseCoreRepository(context: Context) {
    private val rest = SupabaseRestClient(context)

    suspend fun getMyProfile(): SupabaseProfile? {
        val rows = rest.select("profiles", mapOf("id" to "eq.${currentUserId()}"), limit = 1)
        if (rows.length() == 0) return null
        val row = rows.getJSONObject(0)
        return SupabaseProfile(
            id = row.getString("id"),
            handle = row.getString("handle"),
            displayName = row.getString("display_name"),
            avatarUrl = row.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" },
            bio = row.optString("bio").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    suspend fun updateMyProfile(displayName: String, bio: String?, avatarUrl: String?): SupabaseProfile? {
        require(displayName.isNotBlank() && displayName.length <= 80)
        val payload = JSONObject()
            .put("display_name", displayName.trim())
            .put("bio", bio?.take(500))
            .put("avatar_url", avatarUrl?.take(1000))
        val rows = rest.update(
            "profiles",
            mapOf("id" to "eq.${currentUserId()}"),
            payload
        )
        if (rows.length() == 0) return null
        val row = rows.getJSONObject(0)
        return SupabaseProfile(
            id = row.getString("id"),
            handle = row.getString("handle"),
            displayName = row.getString("display_name"),
            avatarUrl = row.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" },
            bio = row.optString("bio").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    suspend fun updateSettings(
        activeCompanionId: String? = null,
        preferredLanguage: String? = null,
        lowPerformanceMode: Boolean? = null,
        floatingAssistantOptIn: Boolean? = null
    ) {
        require(activeCompanionId == null || activeCompanionId in setOf("mikasa", "eren"))
        val payload = JSONObject()
        activeCompanionId?.let { payload.put("active_companion_id", it) }
        preferredLanguage?.let { payload.put("preferred_language", it.take(20)) }
        lowPerformanceMode?.let { payload.put("low_performance_mode", it) }
        floatingAssistantOptIn?.let { payload.put("floating_assistant_opt_in", it) }
        if (payload.length() == 0) return
        rest.update(
            "user_settings",
            mapOf("user_id" to "eq.${currentUserId()}"),
            payload
        )
    }

    suspend fun listConversations(): List<SupabaseConversation> {
        val rows = rest.select(
            "conversations",
            mapOf("user_id" to "eq.${currentUserId()}"),
            order = "updated_at.desc"
        )
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            SupabaseConversation(
                id = row.getString("id"),
                companionId = row.getString("companion_id"),
                title = row.getString("title"),
                lastMessage = row.getString("last_message"),
                archived = row.getBoolean("archived"),
                temporary = row.getBoolean("temporary")
            )
        }
    }

    suspend fun createConversation(companionId: String, title: String, temporary: Boolean = false): String {
        require(companionId in setOf("mikasa", "eren"))
        val rows = rest.insert(
            "conversations",
            JSONObject()
                .put("user_id", currentUserId())
                .put("companion_id", companionId)
                .put("title", title.take(160))
                .put("temporary", temporary)
        )
        return rows.getJSONObject(0).getString("id")
    }

    suspend fun listMessages(conversationId: String): List<SupabaseChatMessage> {
        requireUuid(conversationId)
        val rows = rest.select(
            "chat_messages",
            mapOf(
                "user_id" to "eq.${currentUserId()}",
                "conversation_id" to "eq.$conversationId"
            ),
            order = "created_at.asc",
            limit = 500
        )
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            SupabaseChatMessage(
                id = row.getString("id"),
                conversationId = row.getString("conversation_id"),
                companionId = row.getString("companion_id"),
                role = row.getString("role"),
                content = row.getString("content"),
                emotion = row.getString("emotion")
            )
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        companionId: String,
        role: String,
        content: String,
        emotion: String = "Neutral"
    ): String {
        requireUuid(conversationId)
        require(companionId in setOf("mikasa", "eren"))
        require(role in setOf("user", "model", "system"))
        require(content.isNotBlank() && content.length <= 20000)
        val userId = currentUserId()
        val rows = rest.insert(
            "chat_messages",
            JSONObject()
                .put("user_id", userId)
                .put("conversation_id", conversationId)
                .put("companion_id", companionId)
                .put("role", role)
                .put("content", content)
                .put("emotion", emotion.take(40))
        )
        rest.update(
            "conversations",
            mapOf("id" to "eq.$conversationId", "user_id" to "eq.$userId"),
            JSONObject().put("last_message", content.take(500))
        )
        return rows.getJSONObject(0).getString("id")
    }

    suspend fun deleteConversation(conversationId: String) {
        requireUuid(conversationId)
        rest.delete(
            "conversations",
            mapOf("id" to "eq.$conversationId", "user_id" to "eq.${currentUserId()}")
        )
    }

    private fun currentUserId(): String {
        // The Auth client stores the signed-in user's immutable Supabase UUID encrypted.
        return SupabaseIdentityStore.currentUserId(rest)
    }

    private fun requireUuid(value: String) {
        require(runCatching { UUID.fromString(value) }.isSuccess) { "Invalid conversation ID." }
    }
}
