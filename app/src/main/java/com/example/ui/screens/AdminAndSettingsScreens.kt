package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.example.ui.theme.GlassBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.model.AdminConfig
import com.example.data.model.CharacterProfile
import com.example.data.security.SecureSecretStore
import com.example.device.PushTokenManager
import com.example.data.repository.signOutUser
import com.example.media.MediaPlaybackBus
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErenAzure
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MikasaViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.FirebaseAuth
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private data class AdminUserRow(
    val uid: String,
    val displayName: String,
    val email: String,
    val handle: String,
    val createdAt: String,
    val lastSignInAt: String,
    val disabled: Boolean
)

private data class HubDestination(
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun UniverseHubScreen(
    isAdmin: Boolean,
    onNavigate: (String) -> Unit
) {
    val destinations = remember(isAdmin) {
        buildList {
            add(HubDestination("YouTube", "Official embed & AI Q&A", "youtube", Icons.Rounded.PlayCircle, MikasaCrimson))
            add(HubDestination("Media3", "Audio & video player", "media", Icons.Rounded.Movie, AmberSignal))
            add(HubDestination("Live Voice", "Multi-language TTS/STT", "voice", Icons.Rounded.Mic, CyberViolet))
            add(HubDestination("Phone Tools", "Telemetry & intents", "phone", Icons.Rounded.PhoneAndroid, NeonEmerald))
            add(HubDestination("Library", "Photo & document AI", "library", Icons.Rounded.FolderCopy, ElectricCyan))
            add(HubDestination("Research", "Live GitHub briefings", "research", Icons.Rounded.Science, ErenAzure))
            add(HubDestination("Projects", "Goals & roadmaps", "projects", Icons.Rounded.Layers, CyberViolet))
            add(HubDestination("Tasks", "Goals & task status", "tasks", Icons.Rounded.TaskAlt, AmberSignal))
            add(HubDestination("Reminder Center", "On-device scheduled alerts", "reminders", Icons.Rounded.Alarm, AmberSignal))
            add(HubDestination("Notifications", "Opt-in app notification digest", "notifications", Icons.Rounded.Notifications, ElectricCyan))
            add(HubDestination("Wake Phrase", "Optional hands-free activation", "wake", Icons.Rounded.Mic, MikasaCrimson))
            add(HubDestination("Privacy Center", "Permission inventory & controls", "privacy", Icons.Rounded.Settings, NeonEmerald))
            add(HubDestination("Mission Planner", "AI goal-to-action task plan", "mission", Icons.Rounded.Psychology, CyberViolet))
            add(HubDestination("Memories", "Personal AI context", "memories", Icons.Rounded.Psychology, MikasaCrimson))
            add(HubDestination("Settings", "Performance & privacy", "settings", Icons.Rounded.Settings, TextSecondary))
            add(HubDestination("Profile", "Google ID & account", "profile", Icons.Rounded.Person, ElectricCyan))
            if (isAdmin) {
                add(HubDestination("Admin Center", "RBAC & remote studio", "admin", Icons.Rounded.AdminPanelSettings, MikasaCrimson))
            }
        }
    }

    CosmicBackdrop(accentColor = CyberViolet) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            SectionHeader("MIKASA Universe Hub", "${destinations.size} integrated Android subsystems")
            Spacer(modifier = Modifier.height(14.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(destinations) { dest ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_tile_${dest.route}"),
                        accentColor = dest.accent.copy(alpha = 0.7f),
                        onClick = { onNavigate(dest.route) }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = dest.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, dest.accent.copy(alpha = 0.4f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(dest.icon, contentDescription = dest.title, tint = dest.accent, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(dest.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(dest.subtitle, style = MaterialTheme.typography.labelSmall, color = dest.accent)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val telemetry by viewModel.deviceTelemetry.collectAsStateWithLifecycle()
    val bgMediaStatus by MediaPlaybackBus.status.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    CosmicBackdrop(accentColor = ElectricCyan) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Workspace Settings", "Performance, background media & privacy controls")
            }
            item {
                GlassCard(accentColor = if (bgMediaStatus.isPlaying) NeonEmerald else ElectricCyan) {
                    Text("BACKGROUND PLAYBACK & BATTERY", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (bgMediaStatus.active) {
                            "Background Media3 active: ${bgMediaStatus.title.ifBlank { "Playing" }}"
                        } else {
                            "Media3 runs as an Android Foreground Media Service so audio keeps playing when you switch apps or turn off your screen."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Enable Media Notification", color = NeonEmerald)
                            }
                        }
                        OutlinedButton(onClick = {
                            runCatching {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        }) {
                            Text("App Battery Settings", color = ElectricCyan)
                        }
                        if (bgMediaStatus.active) {
                            OutlinedButton(onClick = { MediaPlaybackBus.stopPlayback() }) {
                                Text("Stop Media", color = MikasaCrimson)
                            }
                        }
                    }
                }
            }
            item {
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low-Performance / Battery Saver", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Optimized for Android 11 ARM64 RAM & thermal efficiency", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = profile?.lowPerformanceMode == true,
                            onCheckedChange = { viewModel.updatePerformanceMode(it) }
                        )
                    }
                }
            }
            item {
                GlassCard(accentColor = ElectricCyan) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Optional External Floating Companion", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Internal multi-window workspace NEVER needs overlay permission. Optional system overlay status: ${if (telemetry.overlayGranted) "Granted" else "Disabled"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = profile?.floatingAssistantOptIn == true,
                            onCheckedChange = { viewModel.updateFloatingOptIn(it) }
                        )
                    }
                    if (profile?.floatingAssistantOptIn == true && !telemetry.overlayGranted) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            runCatching {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        }) {
                            Text("Manage Android Overlay Permission", color = ElectricCyan)
                        }
                    }
                }
            }
            item {
                GlassCard(accentColor = NeonEmerald) {
                    Text("SECURITY & PRIVACY GUARANTEE", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "• Google Sign-In scopes all data strictly to your UID.\n" +
                            "• External app launches & SMS drafts always ask explicit confirmation.\n" +
                            "• Microphone access is strictly consent-based on Live Voice.\n" +
                            "• No DRM bypass, no hidden API scraping, no hardcoded secrets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    viewModel: MikasaViewModel,
    onOpenAdmin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    CosmicBackdrop(accentColor = if (isAdmin) MikasaCrimson else ElectricCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader("Profile & Account")
            GlassCard(accentColor = ElectricCyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = ElectricCyan.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Person, contentDescription = "User avatar", tint = ElectricCyan, modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(profile?.displayName ?: viewModel.userDisplayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(viewModel.userEmail.ifBlank { "Google Authenticated" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("UID: ${viewModel.currentUserId.take(12)}...", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }

            if (isAdmin) {
                Button(
                    onClick = onOpenAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_open_admin_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MikasaCrimson, contentColor = TextPrimary)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Admin Control Center", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            OutlinedButton(
                onClick = { PushTokenManager.unregisterCurrentToken(context) { signOutUser(credentialManager, scope) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button"),
                border = BorderStroke(1.dp, MikasaCrimson)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MikasaCrimson)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = MikasaCrimson, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AdminControlScreen(viewModel: MikasaViewModel) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val configState by viewModel.adminConfig.collectAsStateWithLifecycle()
    val charsState by viewModel.characters.collectAsStateWithLifecycle()
    val auditState by viewModel.auditLogs.collectAsStateWithLifecycle()
    val installedTtsVoices by viewModel.voiceEngine.availableVoices.collectAsStateWithLifecycle()

    if (!isAdmin) {
        CosmicBackdrop(accentColor = MikasaCrimson) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(accentColor = MikasaCrimson) {
                    Text("ACCESS RESTRICTED", style = MaterialTheme.typography.labelMedium, color = MikasaCrimson)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Admin Control Center requires verified Super Admin / Admin role in Firestore RBAC.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }
        return
    }

    val currentConfig = (configState as? UiState.Success)?.data ?: AdminConfig()
    val chars = (charsState as? UiState.Success)?.data.orEmpty()
    val audits = (auditState as? UiState.Success)?.data.orEmpty()
    val context = LocalContext.current
    val secretStore = remember(context) { SecureSecretStore(context).also { it.migrateLegacyApiKey() } }
    val adminDb = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val adminScope = rememberCoroutineScope()
    var adminUsers by remember { mutableStateOf<List<AdminUserRow>>(emptyList()) }
    var userSearch by remember { mutableStateOf("") }
    var userLoading by remember { mutableStateOf(false) }
    var userError by remember { mutableStateOf("") }
    var nextUserPageToken by remember { mutableStateOf("") }

    fun loadAdminUsers(reset: Boolean) {
        if (userLoading) return
        adminScope.launch {
            userLoading = true
            userError = ""
            try {
                val idToken = FirebaseAuth.getInstance().currentUser
                    ?.getIdToken(false)?.await()?.token
                    ?: throw IllegalStateException("Admin sign-in required.")
                val body = JSONObject().apply {
                    put("limit", 100)
                    put("pageToken", if (reset) "" else nextUserPageToken)
                }
                val request = Request.Builder()
                    .url("https://us-central1-mikasa-ai-96abe.cloudfunctions.net/adminListUsers")
                    .header("Authorization", "Bearer $idToken")
                    .post(RequestBody.create("application/json; charset=utf-8".toMediaType(), body.toString()))
                    .build()
                val raw = withContext(Dispatchers.IO) {
                    OkHttpClient().newCall(request).execute().use { response ->
                        val text = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            val message = runCatching { JSONObject(text).optString("error") }.getOrNull()
                            throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Admin directory HTTP ${response.code}")
                        }
                        text
                    }
                }
                val payload = JSONObject(raw)
                val pageUsers = payload.optJSONArray("users") ?: org.json.JSONArray()
                val handles = adminDb.collection("user_handles").get().await()
                    .documents.associate { it.getString("ownerUid").orEmpty() to it.id }
                val rows = (0 until pageUsers.length()).map { index ->
                    val user = pageUsers.getJSONObject(index)
                    val uid = user.optString("uid")
                    AdminUserRow(
                        uid = uid,
                        displayName = user.optString("displayName").ifBlank { "Unnamed user" },
                        email = user.optString("email"),
                        handle = handles[uid].orEmpty(),
                        createdAt = user.optString("createdAt"),
                        lastSignInAt = user.optString("lastSignInAt"),
                        disabled = user.optBoolean("disabled", false)
                    )
                }
                adminUsers = if (reset) rows else adminUsers + rows
                nextUserPageToken = payload.optString("nextPageToken")
            } catch (error: Exception) {
                userError = error.localizedMessage ?: "Could not load registered users."
            } finally {
                userLoading = false
            }
        }
    }

    LaunchedEffect(isAdmin) {
        if (isAdmin && adminUsers.isEmpty()) loadAdminUsers(true)
    }

    var defaultModel by remember(currentConfig.defaultModel) { mutableStateOf(currentConfig.defaultModel) }
    var ytEnabled by remember(currentConfig.youtubeEnabled) { mutableStateOf(currentConfig.youtubeEnabled) }
    var voiceEnabled by remember(currentConfig.voiceEnabled) { mutableStateOf(currentConfig.voiceEnabled) }
    var virtualWebEnabled by remember(currentConfig.virtualWebEnabled) { mutableStateOf(currentConfig.virtualWebEnabled) }
    var customApiKey by remember(currentConfig.customGeminiApiKey) { mutableStateOf(secretStore.get("gemini_api_key") ?: currentConfig.customGeminiApiKey) }

    var editingCharacterId by remember { mutableStateOf("") }
    var newCharName by remember { mutableStateOf("") }
    var newCharGender by remember { mutableStateOf("Female") }
    var newCharTagline by remember { mutableStateOf("Custom Admin Companion") }
    var newCharPersonality by remember { mutableStateOf("") }
    var newCharPrompt by remember { mutableStateOf("") }
    var newCharEnabled by remember { mutableStateOf(true) }
    var newCharVoicePitch by remember { mutableStateOf(1.1f) }
    var newCharVoiceRate by remember { mutableStateOf(1.0f) }
    var newCharVoiceName by remember { mutableStateOf("") }
    var newCharVoiceLanguage by remember { mutableStateOf("bn-BD") }
    var newCharVoiceAssetUrl by remember { mutableStateOf("") }

    fun uploadTargetId(): String = editingCharacterId.ifBlank {
        newCharName.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(64)
    }
    val voiceAssetPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && uploadTargetId().isNotBlank()) {
            viewModel.adminUploadCharacterAsset(uploadTargetId(), "voice", uri) { newCharVoiceAssetUrl = it }
        } else if (uri != null) {
            viewModel.reportBanner("Enter the companion name before uploading an asset.")
        }
    }

    CosmicBackdrop(accentColor = MikasaCrimson) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Admin Control Center", "Server-enforced RBAC · Remote Config, users & Companion Studio")
            }

            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("REGISTERED USER DIRECTORY · ${adminUsers.size}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text("Browse every Firebase Authentication account, including accounts without a Firestore profile. Loaded 100 at a time.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        label = { Text("Search name, email, nickname or UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (userError.isNotBlank()) Text(userError, color = MikasaCrimson, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { loadAdminUsers(true) }, enabled = !userLoading) {
                            Text(if (userLoading) "Loading…" else "Refresh users")
                        }
                        if (nextUserPageToken.isNotBlank()) {
                            OutlinedButton(onClick = { loadAdminUsers(false) }, enabled = !userLoading) {
                                Text("Load next 100")
                            }
                        }
                    }
                }
            }
            items(
                adminUsers.filter { user ->
                    val q = userSearch.trim().removePrefix("@").lowercase()
                    q.isBlank() || user.displayName.lowercase().contains(q) ||
                        user.email.lowercase().contains(q) || user.handle.lowercase().contains(q) ||
                        user.uid.lowercase().contains(q)
                },
                key = { it.uid }
            ) { user ->
                GlassCard(accentColor = ElectricCyan) {
                    Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    if (user.handle.isNotBlank()) Text("@${user.handle}", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
                    Text(user.email.ifBlank { "No email on profile" }, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text("UID: ${user.uid}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    Text(if (user.disabled) "Account: Disabled" else "Account: Active", color = if (user.disabled) MikasaCrimson else NeonEmerald, style = MaterialTheme.typography.labelSmall)
                    if (user.createdAt.isNotBlank()) Text("Joined: ${user.createdAt}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    if (user.lastSignInAt.isNotBlank()) Text("Last sign-in: ${user.lastSignInAt}", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                }
            }

            item {
                GlassCard(accentColor = NeonEmerald) {
                    Text("OPENAI CONVERSATION ENGINE", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Mikasa and Eren text conversations use the OpenAI Responses API through the protected Firebase backend.", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    Text("Model: gpt-6.2-astra · Up to 60 requests per account per UTC day · API key stored in Firebase Secret Manager, never in this APK.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text("To activate or rotate the key, use the secure setup steps in docs/OPENAI_SETUP.md. OpenAI API billing is separate from ChatGPT.", color = AmberSignal, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("AI MODEL ROUTING & FEATURE FLAGS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-4-argon").forEach { m ->
                            FilterChip(selected = defaultModel == m, onClick = { defaultModel = m }, label = { Text(m) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customApiKey,
                        onValueChange = { customApiKey = it },
                        label = { Text("Custom Gemini API Key") },
                        placeholder = { Text("AIzaSy...") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("YouTube Workspace", color = TextPrimary)
                        Switch(checked = ytEnabled, onCheckedChange = { ytEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Live Voice Engine", color = TextPrimary)
                        Switch(checked = voiceEnabled, onCheckedChange = { voiceEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mode A Virtual Web Runtime", color = TextPrimary)
                        Switch(checked = virtualWebEnabled, onCheckedChange = { virtualWebEnabled = it })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.adminSaveConfig(
                                currentConfig.copy(
                                    defaultModel = defaultModel,
                                    youtubeEnabled = ytEnabled,
                                    voiceEnabled = voiceEnabled,
                                    virtualWebEnabled = virtualWebEnabled,
                                    customGeminiApiKey = customApiKey
                                )
                            )
                            runCatching { secretStore.put("gemini_api_key", customApiKey) }
                                .onFailure { viewModel.reportBanner("Could not securely save the API key: ${it.localizedMessage ?: "Keystore error"}") }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        Text("Publish Global Config & API Key", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                context.startActivity(intent)
                            } else {
                                val intent = Intent(context, com.example.media.MikasaFloatingOverlayService::class.java)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, ElectricCyan)
                    ) {
                        Text("Launch System-Wide Floating AI Bubble", color = ElectricCyan)
                    }
                }
            }

            item {
                GlassCard(accentColor = MikasaCrimson) {
                    Text("COMPANION PROFILE & VOICE STUDIO", style = MaterialTheme.typography.labelSmall, color = MikasaCrimson)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = newCharName, onValueChange = { newCharName = it }, label = { Text("Companion name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Female", "Male").forEach { g ->
                            FilterChip(selected = newCharGender == g, onClick = { newCharGender = g; newCharVoicePitch = if (g == "Female") 1.1f else 0.85f }, label = { Text(g) })
                        }
                    }
                    OutlinedTextField(value = newCharTagline, onValueChange = { newCharTagline = it.take(160) }, label = { Text("Companion tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newCharPersonality, onValueChange = { newCharPersonality = it.take(600) }, label = { Text("Personality summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newCharPrompt, onValueChange = { newCharPrompt = it }, label = { Text("System Prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Companion enabled", color = TextPrimary)
                        Switch(checked = newCharEnabled, onCheckedChange = { newCharEnabled = it })
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Voice pitch · ${"%.2f".format(newCharVoicePitch)}", color = TextPrimary)
                    Slider(value = newCharVoicePitch, onValueChange = { newCharVoicePitch = it }, valueRange = 0.5f..1.5f)
                    Text("Voice speed · ${"%.2f".format(newCharVoiceRate)}", color = TextPrimary)
                    Slider(value = newCharVoiceRate, onValueChange = { newCharVoiceRate = it }, valueRange = 0.65f..1.35f)
                    Text("Installed Android TTS voices · ${installedTtsVoices.size}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    if (installedTtsVoices.isEmpty()) {
                        Text("TTS voice list is loading or unavailable. The device default voice will be used.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        installedTtsVoices.take(12).forEach { voice ->
                            FilterChip(
                                selected = newCharVoiceName == voice.name,
                                onClick = { newCharVoiceName = if (newCharVoiceName == voice.name) "" else voice.name; newCharVoiceLanguage = voice.languageTag },
                                label = { Text("${voice.languageTag} · ${voice.name.take(24)}${if (voice.networkRequired) " · online" else ""}") }
                            )
                        }
                    }
                    OutlinedTextField(value = newCharVoiceLanguage, onValueChange = { newCharVoiceLanguage = it.take(20) }, label = { Text("Voice language tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newCharVoiceAssetUrl, onValueChange = { newCharVoiceAssetUrl = it.take(500) }, label = { Text("Voice sample URL (HTTPS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (viewModel.userEmail.equals("devineitachi6@gmail.com", ignoreCase = true)) {
                        OutlinedButton(onClick = { voiceAssetPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Upload Voice Sample", color = ElectricCyan)
                        }
                    } else {
                        Text("Direct Storage uploads are temporarily restricted to the verified owner account. Admins can still enter HTTPS asset URLs above.", style = MaterialTheme.typography.bodySmall, color = AmberSignal)
                    }
                    Text(
                        if (newCharVoiceAssetUrl.isBlank()) "Voice sample not uploaded. Uploaded audio is stored as an asset reference; it is not a custom TTS voice until a compatible voice provider is integrated."
                        else "Voice sample uploaded. Save the profile to publish the asset reference.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text("Voice selection uses installed Android TTS voices. Mikasa is Female and Eren is Male; matching gender-labelled voices are preferred when the device exposes them, otherwise pitch and the device default voice are used.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    OutlinedButton(
                        onClick = { viewModel.voiceEngine.speak("হ্যালো, আমি ${newCharName.ifBlank { "তোমার AI companion" }}। কেমন আছো?", newCharVoiceLanguage, newCharVoicePitch, newCharVoiceRate, newCharVoiceName, newCharGender) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Preview Bangla Voice", color = ElectricCyan)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (newCharName.isNotBlank() && newCharPrompt.isNotBlank()) {
                                viewModel.adminSaveCharacter(
                                    CharacterProfile(
                                        id = editingCharacterId,
                                        name = newCharName,
                                        gender = newCharGender,
                                        tagline = newCharTagline.ifBlank { "AI Companion" },
                                        personality = newCharPersonality.ifBlank { newCharPrompt.take(200) },
                                        systemPrompt = newCharPrompt,
                                        voicePitch = newCharVoicePitch.toDouble(),
                                        voiceRate = newCharVoiceRate.toDouble(),
                                        voiceName = newCharVoiceName,
                                        voiceLanguageTag = newCharVoiceLanguage,
                                        voiceAssetUrl = newCharVoiceAssetUrl.takeIf { it.startsWith("https://", true) }.orEmpty(),
                                        accentColorHex = if (newCharGender == "Female") "#F43F5E" else "#38BDF8",
                                        enabled = newCharEnabled
                                    )
                                )
                                editingCharacterId = ""
                                newCharName = ""
                                newCharTagline = "Custom Admin Companion"
                                newCharPersonality = ""
                                newCharPrompt = ""
                                newCharEnabled = true
                                newCharVoicePitch = if (newCharGender == "Female") 1.1f else 0.85f
                                newCharVoiceRate = 1.0f
                                newCharVoiceName = ""
                                newCharVoiceAssetUrl = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MikasaCrimson, contentColor = TextPrimary)
                    ) {
                        Text(if (editingCharacterId.isBlank()) "Publish Character Remotely" else "Update Existing Companion", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                SectionHeader("Active Companions (${chars.size})")
            }
            items(chars, key = { it.id.ifBlank { it.name } }) { c ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        editingCharacterId = c.id
                        newCharName = c.name
                        newCharGender = c.gender
                        newCharTagline = c.tagline
                        newCharPersonality = c.personality
                        newCharPrompt = c.systemPrompt
                        newCharEnabled = c.enabled
                        newCharVoicePitch = c.voicePitch.toFloat()
                        newCharVoiceRate = c.voiceRate.toFloat()
                        newCharVoiceName = c.voiceName
                        newCharVoiceLanguage = c.voiceLanguageTag.ifBlank { "bn-BD" }
                        newCharVoiceAssetUrl = c.voiceAssetUrl
                    }
                ) {
                    Text("${c.name} (${c.gender}) · v${c.version}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(c.tagline, style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                    Text("Tap to edit voice and personality settings", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }

            item {
                SectionHeader("Immutable Audit Logs (${audits.size})")
            }
            items(audits, key = { it.id }) { a ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("${a.action} -> ${a.target}", style = MaterialTheme.typography.labelLarge, color = NeonEmerald)
                    Text("By ${a.actorEmail}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}
