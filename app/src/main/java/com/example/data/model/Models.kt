package com.example.data.model

import android.graphics.drawable.Drawable
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CompanionEmotion(val label: String) {
    NEUTRAL("Neutral"),
    HAPPY("Happy"),
    CALM("Calm"),
    THINKING("Thinking"),
    ANALYTICAL("Analytical"),
    LISTENING("Listening"),
    SPEAKING("Speaking"),
    EXCITED("Excited")
}

enum class AppOperatingMode(val label: String, val badge: String) {
    VIRTUAL("Mode A · Virtual Web Runtime", "VIRTUAL"),
    CONNECTED("Mode B · Connected Integration", "CONNECTED"),
    NATIVE("Mode C · Native Launch Fallback", "NATIVE")
}

enum class AppCategory(val label: String) {
    ALL("All"),
    SOCIAL("Social Media"),
    MESSAGING("Messaging"),
    BROWSER("Browser"),
    VIDEO("Video"),
    MUSIC("Music"),
    GALLERY("Gallery"),
    PRODUCTIVITY("Productivity"),
    SYSTEM("System Tools"),
    OTHER("Other")
}

enum class WindowType(val label: String) {
    AI_CHAT("AI Assistant"),
    BROWSER("Virtual Browser"),
    NOTES("Notes"),
    CALCULATOR("Calculator"),
    FILE_VIEWER("File & Telemetry"),
    YOUTUBE("YouTube Player"),
    MEDIA3("Media3 Player")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val activeCompanionId: String = "mikasa",
    val preferredLanguage: String = "en-US",
    val lowPerformanceMode: Boolean = false,
    val floatingAssistantOptIn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companionId: String = "mikasa",
    val title: String = "",
    val lastMessage: String = "",
    val archived: Boolean = false,
    val temporary: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companionId: String = "mikasa",
    val role: String = "user",
    val content: String = "",
    val emotion: String = "Neutral",
    val attachmentLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanionMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companionId: String = "mikasa",
    val title: String = "",
    val content: String = "",
    val source: String = "Chat",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceApp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packageName: String = "",
    val appName: String = "",
    val category: String = "Other",
    val operatingMode: String = "NATIVE",
    val compatibilityReason: String = "",
    val webUrl: String? = null,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceWindow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val windowType: String = "AI_CHAT",
    val targetPackage: String? = null,
    val urlOrPath: String? = null,
    val noteContent: String? = null,
    val minimized: Boolean = false,
    val maximized: Boolean = false,
    val posX: Double = 16.0,
    val posY: Double = 24.0,
    val widthDp: Double = 320.0,
    val heightDp: Double = 380.0,
    val zIndex: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val title: String = "",
    val notes: String = "",
    val priority: String = "MEDIUM",
    val completed: Boolean = false,
    val dueLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceType: String = "YOUTUBE",
    val uriOrVideoId: String = "",
    val positionMs: Long = 0L,
    val favorite: Boolean = false,
    val aiSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companionId: String = "mikasa",
    val command: String = "",
    val toolName: String = "",
    val status: String = "EXECUTED",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mimeType: String = "text/plain",
    val summary: String = "",
    val contentSnippet: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CharacterProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val gender: String = "Female",
    val tagline: String = "",
    val personality: String = "",
    val systemPrompt: String = "",
    val voicePitch: Double = 1.0,
    val voiceRate: Double = 1.0,
    val voiceName: String = "",
    val voiceLanguageTag: String = "bn-BD",
    val avatarImageUrl: String = "",
    val avatarModelUrl: String = "",
    val voiceAssetUrl: String = "",
    val idleAnimationName: String = "",
    val speakingAnimationName: String = "",
    val listeningAnimationName: String = "",
    val thinkingAnimationName: String = "",
    val accentColorHex: String = "#F43F5E",
    val enabled: Boolean = true,
    val version: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminConfig(
    @DocumentId val id: String = "",
    val defaultModel: String = "gemini-3.8-flash",
    val fastModel: String = "gemini-3.5-flash-lite",
    val reasoningModel: String = "gemini-4-argon",
    val customGeminiApiKey: String = "",
    val youtubeEnabled: Boolean = true,
    val virtualWebEnabled: Boolean = true,
    val floatingModeAllowed: Boolean = true,
    val voiceEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val target: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DiscoveredDeviceApp(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val category: AppCategory,
    val operatingMode: AppOperatingMode,
    val compatibilityReason: String,
    val webUrl: String?,
    val supportedCapabilities: List<String>,
    val icon: Drawable?
)

data class DeviceTelemetry(
    val deviceModel: String,
    val manufacturer: String,
    val androidVersion: String,
    val apiLevel: Int,
    val primaryAbi: String,
    val batteryPercent: Int,
    val charging: Boolean,
    val freeStorageGb: Double,
    val totalStorageGb: Double,
    val availableRamMb: Long,
    val totalRamMb: Long,
    val overlayGranted: Boolean
)

data class PendingConfirmationAction(
    val toolName: String,
    val title: String,
    val description: String,
    val targetLabel: String,
    val payload: Map<String, String>
)

data class GitHubRepoResult(
    val fullName: String,
    val description: String,
    val stars: Int,
    val language: String,
    val url: String
)

object DefaultCompanions {
    val mikasa = CharacterProfile(
        id = "mikasa",
        name = "Mikasa",
        gender = "Female",
        tagline = "Calm, protective & context-aware workspace orchestrator",
        personality = "Intelligent, caring, calm, helpful, confident, natural, and deeply focused on keeping your device and workflows organized.",
        systemPrompt = "You are MIKASA, an intelligent, calm, caring, and highly capable female AI companion inside MIKASA AI—a Personal Android AI Workspace. You speak naturally in English, Bangla, or Banglish when asked. You help organize apps, windows, media, files, and daily tasks accurately, and you never fabricate unavailable Android permissions or fake success.",
        voicePitch = 1.12,
        voiceRate = 1.0,
        idleAnimationName = "Idle_Breathing",
        speakingAnimationName = "Speaking",
        listeningAnimationName = "Listening",
        thinkingAnimationName = "Thinking",
        accentColorHex = "#F43F5E",
        enabled = true,
        version = 1L
    )

    val eren = CharacterProfile(
        id = "eren",
        name = "Eren",
        gender = "Male",
        tagline = "Direct, analytical & decisive technical strategist",
        personality = "Intelligent, confident, analytical, friendly, direct, and independent—built for deep research, coding, and decisive action.",
        systemPrompt = "You are EREN, an intelligent, analytical, confident, and direct male AI companion inside MIKASA AI—a Personal Android AI Workspace. You excel at technical research, architecture, GitHub analysis, device command planning, and clear explanations in English, Bangla, or Banglish. You are always honest about Android runtime constraints.",
        voicePitch = 0.85,
        voiceRate = 1.04,
        idleAnimationName = "Idle_Breathing",
        speakingAnimationName = "Speaking",
        listeningAnimationName = "Listening",
        thinkingAnimationName = "Thinking",
        accentColorHex = "#38BDF8",
        enabled = true,
        version = 1L
    )
}
