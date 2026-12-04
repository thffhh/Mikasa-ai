package com.example.data.repository

import android.content.Context
import org.json.JSONObject

/**
 * Registers this installation's FCM token against the authenticated Supabase user.
 * The token is a delivery address, not an authentication credential. Row-level
 * security restricts registration and deletion to the signed-in owner.
 */
class SupabasePushTokenRepository(context: Context) {
    private val rest = SupabaseRestClient(context.applicationContext)

    suspend fun register(token: String) {
        require(token.isNotBlank() && token.length <= 4096) { "Invalid push token." }
        val userId = rest.currentUserId()
        val existing = rest.select(
            "push_tokens",
            mapOf("token" to "eq.$token"),
            columns = "id,user_id",
            limit = 1
        )
        val payload = JSONObject()
            .put("user_id", userId)
            .put("platform", "android")
            .put("token", token)
            .put("updated_at", java.time.Instant.now().toString())
        if (existing.length() == 0) {
            rest.insert("push_tokens", payload, returnRepresentation = false)
        } else {
            val row = existing.getJSONObject(0)
            require(row.getString("user_id") == userId) {
                "This device token is still registered to another account. Sign out there first."
            }
            rest.update(
                "push_tokens",
                mapOf("id" to "eq.${row.getString("id")}", "user_id" to "eq.$userId"),
                JSONObject().put("updated_at", java.time.Instant.now().toString())
            )
        }
    }

    suspend fun unregister(token: String) {
        if (token.isBlank()) return
        val userId = rest.currentUserId()
        rest.delete("push_tokens", mapOf("user_id" to "eq.$userId", "token" to "eq.$token"))
    }
}
