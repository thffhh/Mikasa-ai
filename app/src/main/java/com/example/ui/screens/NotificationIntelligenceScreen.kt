package com.example.ui.screens

import android.content.ComponentName
import android.content.Intent
import android.app.TimePickerDialog
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.device.AppDiscoveryEngine
import com.example.data.model.DiscoveredDeviceApp
import com.example.device.NotificationDigestItem
import com.example.device.NotificationDigestStore
import com.example.device.NotificationIntelligenceService
import com.example.device.NotificationIntelligenceStore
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationIntelligenceScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val digest by NotificationDigestStore.items.collectAsState()
    var apps by remember { mutableStateOf<List<DiscoveredDeviceApp>>(emptyList()) }
    var selected by remember { mutableStateOf(NotificationIntelligenceStore.allowedPackages(context)) }
    var priorities by remember { mutableStateOf(NotificationIntelligenceStore.priorities(context)) }
    var status by remember { mutableStateOf("") }
    var summaryCandidate by remember { mutableStateOf<NotificationDigestItem?>(null) }
    var accessEnabled by remember { mutableStateOf(false) }
    val savedQuiet = remember { NotificationIntelligenceStore.quietHours(context) }
    var quietEnabled by remember { mutableStateOf(savedQuiet.first) }
    var quietStart by remember { mutableStateOf(savedQuiet.second) }
    var quietEnd by remember { mutableStateOf(savedQuiet.third) }

    fun chooseQuietTime(currentMinute: Int, onSelected: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, hour, minute -> onSelected(hour * 60 + minute) },
            currentMinute / 60,
            currentMinute % 60,
            true
        ).show()
    }

    fun formatMinute(value: Int): String = "%02d:%02d".format(value / 60, value % 60)

    fun refreshAccess() {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        accessEnabled = enabled.split(':').any {
            ComponentName.unflattenFromString(it)?.packageName == context.packageName &&
                ComponentName.unflattenFromString(it)?.className == NotificationIntelligenceService::class.java.name
        }
    }

    LaunchedEffect(Unit) {
        apps = AppDiscoveryEngine.discoverInstalledApps(context)
        refreshAccess()
    }

    CosmicBackdrop(accentColor = ElectricCyan) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Notification Intelligence", "Local digest · AI sharing only after your confirmation")
            }
            item {
                GlassCard(accentColor = if (accessEnabled) NeonEmerald else AmberSignal) {
                    Text(if (accessEnabled) "NOTIFICATION ACCESS ENABLED" else "NOTIFICATION ACCESS REQUIRED", color = if (accessEnabled) NeonEmerald else AmberSignal, style = MaterialTheme.typography.labelSmall)
                    Text(
                        "Android requires you to enable notification access in system settings. Mikasa reads only the apps you select below. Snippets stay in memory and are not sent to Firebase or AI unless you explicitly confirm a summary.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }.onFailure { status = "Could not open notification access settings." }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open Android notification access") }
                    OutlinedButton(
                        onClick = { refreshAccess(); status = if (accessEnabled) "Access is enabled." else "Access is still off. Enable MIKASA in Android settings." },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Refresh access status") }
                }
            }
            item {
                GlassCard(accentColor = AmberSignal) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("QUIET HOURS", color = AmberSignal, style = MaterialTheme.typography.labelSmall)
                            Text("Pause local digest capture during selected hours", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = quietEnabled, onCheckedChange = { quietEnabled = it })
                    }
                    if (quietEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { chooseQuietTime(quietStart) { quietStart = it } },
                                modifier = Modifier.weight(1f)
                            ) { Text("From ${formatMinute(quietStart)}") }
                            OutlinedButton(
                                onClick = { chooseQuietTime(quietEnd) { quietEnd = it } },
                                modifier = Modifier.weight(1f)
                            ) { Text("Until ${formatMinute(quietEnd)}") }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            NotificationIntelligenceStore.saveQuietHours(context, quietEnabled, quietStart, quietEnd)
                            NotificationIntelligenceStore.saveAllowedPackages(context, selected)
                            NotificationIntelligenceStore.savePriorities(context, priorities)
                            status = "Notification preferences saved."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save notification preferences") }
                }
            }
            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("APP ALLOWLIST (${selected.size} selected)", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                    Text("Only selected apps are inspected. Unselected apps are ignored.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    apps.forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.packageName in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + app.packageName else selected - app.packageName
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, color = TextPrimary)
                                Text(app.packageName, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NORMAL" to "Normal", "IMPORTANT" to "Important", "MUTED" to "Mute").forEach { (key, label) ->
                                FilterChip(
                                    selected = (priorities[app.packageName] ?: "NORMAL") == key,
                                    onClick = { priorities = priorities + (app.packageName to key) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            NotificationIntelligenceStore.saveAllowedPackages(context, selected)
                            NotificationIntelligenceStore.saveQuietHours(context, quietEnabled, quietStart, quietEnd)
                            NotificationIntelligenceStore.savePriorities(context, priorities)
                            status = "Saved ${selected.size} selected apps and notification priorities."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save selected apps") }
                    if (status.isNotBlank()) Text(status, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("Recent local digest (${digest.size})")
                    OutlinedButton(onClick = { NotificationDigestStore.clear() }) { Text("Clear") }
                }
            }
            if (digest.isEmpty()) {
                item {
                    GlassCard(accentColor = TextSecondary) {
                        Text("No selected-app notifications captured yet.", color = TextSecondary)
                    }
                }
            } else {
                items(digest, key = { it.id }) { item ->
                    GlassCard(accentColor = MikasaCrimson) {
                        Text("${item.appName} · ${item.priority}", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                        Text(item.title.ifBlank { "Notification" }, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        if (item.text.isNotBlank()) Text(item.text, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        Text(SimpleDateFormat("HH:mm · dd MMM", Locale.getDefault()).format(Date(item.postedAtMillis)), color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        if (item.text.isNotBlank()) {
                            OutlinedButton(onClick = { summaryCandidate = item }, modifier = Modifier.fillMaxWidth()) {
                                Text("Ask Mikasa to summarize")
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(accentColor = NeonEmerald) {
                    Text("PRIVACY BOUNDARY", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                    Text(
                        "Notification access is powerful. Keep the allowlist small. The current digest is temporary in-memory text only; it is cleared when the process is killed and is never used as silent message access or automatic replies.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

        }
        summaryCandidate?.let { item ->
            AlertDialog(
                onDismissRequest = { summaryCandidate = null },
                title = { Text("Send notification to AI?") },
                text = {
                    Text(
                        "The notification title and text from ${item.appName} will be sent to your selected AI provider for a summary. Continue only if you are comfortable sharing this content."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val prompt = "Summarize this notification from ${item.appName}. Title: ${item.title}. Message: ${item.text}"
                            summaryCandidate = null
                            viewModel.sendChatMessage(prompt, speakAloud = false)
                        }
                    ) { Text("Send to Mikasa/Eren") }
                },
                dismissButton = {
                    TextButton(onClick = { summaryCandidate = null }) { Text("Cancel") }
                }
            )
        }
    }
}
