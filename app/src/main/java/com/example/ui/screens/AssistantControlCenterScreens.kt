package com.example.ui.screens

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.device.NotificationIntelligenceService
import com.example.device.WakePhrasePreferences
import com.example.device.WakePhraseService
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MikasaViewModel

@Composable
fun WakePhraseSettingsScreen() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(WakePhrasePreferences.enabled(context)) }
    var cloudFallback by remember { mutableStateOf(WakePhrasePreferences.cloudFallback(context)) }
    var language by remember { mutableStateOf(WakePhrasePreferences.language(context)) }
    var status by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val notificationGranted = Build.VERSION.SDK_INT < 33 || grants[Manifest.permission.POST_NOTIFICATIONS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (micGranted && notificationGranted) {
            enabled = true
            WakePhrasePreferences.save(context, true, cloudFallback, language)
            runCatching { WakePhraseService.start(context) }
                .onSuccess { status = "Wake phrase listener start requested. Check the persistent notification." }
                .onFailure {
                    enabled = false
                    WakePhrasePreferences.save(context, false, cloudFallback, language)
                    status = it.localizedMessage ?: "Could not start wake phrase listener."
                }
        } else {
            enabled = false
            status = if (!micGranted) "Microphone permission was not granted. Wake phrase remains off." else "Notification permission is required so the foreground listener remains visible. Wake phrase remains off."
        }
    }

    CosmicBackdrop(accentColor = MikasaCrimson) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader("Wake Phrase", "Optional “Hey Mikasa” / “Hey Eren” hands-free trigger") }
            item {
                GlassCard(accentColor = if (enabled) NeonEmerald else AmberSignal) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WAKE PHRASE LISTENER", color = if (enabled) NeonEmerald else AmberSignal, style = MaterialTheme.typography.labelSmall)
                            Text("A visible foreground service listens only after you turn it on.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { turnOn ->
                                if (turnOn) {
                                    val permissions = buildList {
                                        add(Manifest.permission.RECORD_AUDIO)
                                        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                                    }.toTypedArray()
                                    permissionLauncher.launch(permissions)
                                } else {
                                    enabled = false
                                    WakePhrasePreferences.save(context, false, cloudFallback, language)
                                    WakePhraseService.stop(context)
                                    status = "Wake phrase listener stopped."
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Language preference: $language", color = TextPrimary)
                    OutlinedButton(
                        onClick = { language = if (language == "en-US") "bn-BD" else "en-US"; WakePhrasePreferences.save(context, enabled, cloudFallback, language) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Switch language to ${if (language == "en-US") "Bangla" else "English"}") }
                    if (status.isNotBlank()) Text(status, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("RECOGNITION MODE", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                    Text(
                        "MIKASA tries Android on-device speech recognition first. Some Android 11 phones do not provide an on-device recognizer.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow system speech fallback", color = TextPrimary)
                            Text("If local recognition is unavailable, the Android speech provider may process audio remotely. Off by default.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = cloudFallback,
                            onCheckedChange = {
                                cloudFallback = it
                                WakePhrasePreferences.save(context, enabled, it, language)
                                if (enabled) {
                                    WakePhraseService.stop(context)
                                    if (it) WakePhraseService.start(context)
                                    else { enabled = false; WakePhrasePreferences.save(context, false, false, language) }
                                }
                            }
                        )
                    }
                }
            }
            item {
                GlassCard(accentColor = AmberSignal) {
                    Text("IMPORTANT", color = AmberSignal, style = MaterialTheme.typography.labelSmall)
                    Text(
                        "This is an optional foreground speech-recognition listener, not a dedicated ultra-low-power DSP hotword chip. It keeps a persistent microphone notification, may use more battery, and can only trigger the app to open. It does not silently record a conversation or auto-send anything. Tap Stop in the notification or turn this switch off to stop it.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyCenterScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    var exportJson by remember { mutableStateOf<String?>(null) }
    var exportStatus by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val payload = exportJson
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload) }
                    ?: error("Could not open the selected file destination.")
            }.onSuccess { exportStatus = "Personal data export saved." }
                .onFailure { exportStatus = it.localizedMessage ?: "Export failed." }
        } else if (uri == null) exportStatus = "Export cancelled."
        exportJson = null
    }
    val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val notifications = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val overlay = Settings.canDrawOverlays(context)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        exportStatus = if (granted) "Notifications enabled." else "Notification permission remains off."
        refresh++
    }
    val accessibilityEnabled = remember(refresh) {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        enabledServices.split(':').any {
            ComponentName.unflattenFromString(it)?.packageName == context.packageName
        }
    }
    val notificationAccess = remember(refresh) {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        enabledListeners.split(':').any {
            ComponentName.unflattenFromString(it)?.className == NotificationIntelligenceService::class.java.name
        }
    }

    fun openSettings(action: String) {
        val intent = if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS || action == Settings.ACTION_MANAGE_OVERLAY_PERMISSION) {
            Intent(action, Uri.parse("package:${context.packageName}"))
        } else Intent(action)
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    CosmicBackdrop(accentColor = ElectricCyan) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader("Privacy & Permissions", "Review what MIKASA can access on this device") }
            item {
                GlassCard(accentColor = NeonEmerald) {
                    Text("PERMISSION INVENTORY", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                    PermissionLine("Microphone", mic, "Used only when you start voice or wake phrase features")
                    PermissionLine("Notifications", notifications, "Needed for reminders, alerts and foreground-service visibility")
                    PermissionLine("Floating overlay", overlay, "Allows the optional Energy Circle bubble")
                    PermissionLine("Accessibility service", accessibilityEnabled, "Reads visible non-password UI only after you enable it")
                    PermissionLine("Notification access", notificationAccess, "Reads only the apps you selected in Notification Intelligence")
                    if (!notifications && Build.VERSION.SDK_INT >= 33) {
                        Button(
                            onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Enable notification permission") }
                    }
                    OutlinedButton(onClick = { refresh++ }, modifier = Modifier.fillMaxWidth()) { Text("Refresh permission status") }
                }
            }
            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("SYSTEM CONTROLS", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                    OutlinedButton(onClick = { openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS); }, modifier = Modifier.fillMaxWidth()) { Text("App information & permissions") }
                    OutlinedButton(onClick = { openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("Accessibility settings") }
                    OutlinedButton(onClick = { openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("Notification access settings") }
                    OutlinedButton(onClick = { openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) }, modifier = Modifier.fillMaxWidth()) { Text("Floating overlay permission") }
                    OutlinedButton(onClick = { openSettings(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("Manage installed apps") }
                }
            }
            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("YOUR DATA", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                    Text(
                        "Export your profile and your own memories, tasks, projects, workspace items, media history, action logs, library items, conversations and messages as a JSON file. API secrets and tokens are excluded.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            exportStatus = "Preparing your personal data export…"
                            viewModel.exportPersonalData { result ->
                                result.onSuccess { payload ->
                                    exportJson = payload
                                    exportLauncher.launch("mikasa-personal-data.json")
                                }.onFailure {
                                    exportStatus = it.localizedMessage ?: "Could not export personal data."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export my personal data") }
                    if (exportStatus.isNotBlank()) Text(exportStatus, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                GlassCard(accentColor = AmberSignal) {
                    Text("PRIVACY PROMISE", color = AmberSignal, style = MaterialTheme.typography.labelSmall)
                    Text(
                        "No hidden microphone, camera, notification or screen collection. Wake phrase listening is opt-in and visible. Notification digest stays in memory. Sensitive actions such as messaging, calling, screen taps and text entry require confirmation.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionLine(label: String, granted: Boolean, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
            Text(description, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Text(if (granted) "Allowed" else "Off", color = if (granted) NeonEmerald else AmberSignal, style = MaterialTheme.typography.labelMedium)
    }
}
