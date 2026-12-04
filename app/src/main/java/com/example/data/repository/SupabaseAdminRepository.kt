package com.example.data.repository

import android.content.Context
import com.example.data.model.AdminConfig
import com.example.data.model.AuditLog
import com.example.data.model.CharacterProfile
import org.json.JSONObject

/**
 * Supabase admin and character data access.
 * Postgres RLS is the authority; a client-side role flag never grants admin privileges.
 */
class SupabaseAdminRepository(context: Context) {
    private val rest = SupabaseRestClient(context)
    private val userId get() = rest.currentUserId()

    suspend fun isAdmin(): Boolean =
        rest.select("admin_users", mapOf("user_id" to "eq.$userId"), limit = 1).length() > 0

    suspend fun listCharacters(): List<CharacterProfile> {
        val rows = rest.select("characters", order = "id.asc", limit = 20)
        return (0 until rows.length()).map { i ->
            val r = rows.getJSONObject(i)
            CharacterProfile(
                id = r.getString("id"), name = r.getString("name"), gender = r.getString("gender"),
                tagline = r.getString("tagline"), personality = r.getString("personality"),
                systemPrompt = r.getString("system_prompt"), voicePitch = r.getDouble("voice_pitch"),
                voiceRate = r.getDouble("voice_rate"), voiceName = r.getString("voice_name"),
                voiceLanguageTag = r.getString("voice_language_tag"),
                voiceAssetUrl = r.getString("voice_asset_url"),
                accentColorHex = r.getString("accent_color_hex"), enabled = r.getBoolean("enabled"),
                version = r.getLong("version")
            )
        }
    }

    suspend fun saveCharacter(character: CharacterProfile) {
        require(character.id in setOf("mikasa", "eren"))
        require(character.name.isNotBlank() && character.name.length <= 80)
        require(character.systemPrompt.length <= 20000)
        require(character.voiceLanguageTag.length <= 40)
        val payload = JSONObject()
            .put("id", character.id).put("name", character.name.trim())
            .put("gender", character.gender.take(30)).put("tagline", character.tagline.take(300))
            .put("personality", character.personality.take(4000))
            .put("system_prompt", character.systemPrompt)
            .put("voice_pitch", character.voicePitch.coerceIn(0.5, 2.0))
            .put("voice_rate", character.voiceRate.coerceIn(0.5, 2.0))
            .put("voice_name", character.voiceName.take(120))
            .put("voice_language_tag", character.voiceLanguageTag)
            .put("voice_asset_url", character.voiceAssetUrl.take(2000))
            .put("accent_color_hex", character.accentColorHex.take(16))
            .put("enabled", character.enabled).put("version", character.version.coerceAtLeast(1))
        val exists = rest.select("characters", mapOf("id" to "eq.${character.id}"), limit = 1)
        if (exists.length() == 0) rest.insert("characters", payload)
        else rest.update("characters", mapOf("id" to "eq.${character.id}"), payload)
    }

    suspend fun getAdminConfig(): AdminConfig {
        val rows = rest.select("admin_config", mapOf("id" to "eq.global"), limit = 1)
        if (rows.length() == 0) return AdminConfig(id = "global")
        val r = rows.getJSONObject(0)
        return AdminConfig(
            id = r.getString("id"), defaultModel = r.getString("default_model"),
            fastModel = r.getString("fast_model"), reasoningModel = r.getString("reasoning_model"),
            customGeminiApiKey = "",
            youtubeEnabled = r.getBoolean("youtube_enabled"),
            virtualWebEnabled = r.getBoolean("virtual_web_enabled"),
            floatingModeAllowed = r.getBoolean("floating_mode_allowed"),
            voiceEnabled = r.getBoolean("voice_enabled"),
            maintenanceMode = r.getBoolean("maintenance_mode"),
            updatedBy = r.optString("updated_by")
        )
    }

    suspend fun saveAdminConfig(config: AdminConfig) {
        val payload = JSONObject().put("id", "global")
            .put("default_model", config.defaultModel.take(120))
            .put("fast_model", config.fastModel.take(120))
            .put("reasoning_model", config.reasoningModel.take(120))
            .put("youtube_enabled", config.youtubeEnabled)
            .put("virtual_web_enabled", config.virtualWebEnabled)
            .put("floating_mode_allowed", config.floatingModeAllowed)
            .put("voice_enabled", config.voiceEnabled)
            .put("maintenance_mode", config.maintenanceMode)
            .put("updated_by", userId)
        val existing = rest.select("admin_config", mapOf("id" to "eq.global"), limit = 1)
        if (existing.length() == 0) rest.insert("admin_config", payload)
        else rest.update("admin_config", mapOf("id" to "eq.global"), payload)
    }

    suspend fun listAuditLogs(limit: Int = 200): List<AuditLog> {
        require(limit in 1..500)
        val rows = rest.select("audit_logs", order = "created_at.desc", limit = limit)
        return (0 until rows.length()).map { i ->
            val r = rows.getJSONObject(i)
            AuditLog(id = r.getString("id"), actorUid = r.optString("actor_uid"),
                actorEmail = r.getString("actor_email"), action = r.getString("action"),
                target = r.getString("target"))
        }
    }

    suspend fun writeAuditLog(actorEmail: String, action: String, target: String = "") {
        require(action.isNotBlank() && action.length <= 160)
        rest.insert("audit_logs", JSONObject().put("actor_uid", userId)
            .put("actor_email", actorEmail.take(254)).put("action", action).put("target", target.take(500)))
    }
}
