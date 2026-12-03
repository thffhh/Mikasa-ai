package com.example.ui.screens

import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MediaUtils
import com.example.core.UiState
import com.example.device.AppDiscoveryEngine
import com.example.device.ScreenContextStore
import kotlinx.coroutines.launch
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryGaugeRing
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErenAzure
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MikasaViewModel

@Composable
fun PhoneAssistantScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val telemetry by viewModel.deviceTelemetry.collectAsStateWithLifecycle()
    val screenSnapshot by ScreenContextStore.snapshot.collectAsStateWithLifecycle()
    val logsState by viewModel.actionLogs.collectAsStateWithLifecycle()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()

    var phoneNumber by remember { mutableStateOf("") }
    var smsBody by remember { mutableStateOf("") }
    var alarmHour by remember { mutableStateOf("07") }
    var alarmMin by remember { mutableStateOf("30") }

    val diskFreeRatio = if (telemetry.totalStorageGb > 0.0) (telemetry.freeStorageGb / telemetry.totalStorageGb).toFloat() else 0.5f
    val ramFreeRatio = if (telemetry.totalRamMb > 0L) (telemetry.availableRamMb.toFloat() / telemetry.totalRamMb.toFloat()) else 0.5f

    CosmicBackdrop(accentColor = NeonEmerald) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Phone & Device Assistant", "${telemetry.manufacturer} ${telemetry.deviceModel}")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        TelemetryGaugeRing(
                            label = if (telemetry.charging) "Charging" else "Battery",
                            valueText = "${telemetry.batteryPercent}%",
                            progress = telemetry.batteryPercent / 100f,
                            accent = NeonEmerald
                        )
                    }
                    item {
                        TelemetryGaugeRing(
                            label = "Disk Free",
                            valueText = "%.1f GB".format(telemetry.freeStorageGb),
                            progress = diskFreeRatio,
                            accent = ElectricCyan
                        )
                    }
                    item {
                        TelemetryGaugeRing(
                            label = "RAM Free",
                            valueText = "${telemetry.availableRamMb} MB",
                            progress = ramFreeRatio,
                            accent = CyberViolet
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(accentColor = ElectricCyan) {
                    Text("ANDROID HARDWARE PROFILE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Android ${telemetry.androidVersion} (API ${telemetry.apiLevel}) · ABI: ${telemetry.primaryAbi}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("Storage: %.1f / %.1f GB free · RAM: ${telemetry.availableRamMb} / ${telemetry.totalRamMb} MB".format(telemetry.freeStorageGb, telemetry.totalStorageGb), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.refreshDeviceState() }) {
                            Text("Refresh Stats", color = ElectricCyan)
                        }
                        OutlinedButton(onClick = {
                            if (!AppDiscoveryEngine.openSystemSettings(context, Settings.ACTION_SETTINGS)) {
                                viewModel.reportBanner("Unable to open device settings.")
                            }
                        }) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("OS Settings", color = TextPrimary)
                        }
                    }
                }
            }

            item {
                GlassCard(accentColor = if (screenSnapshot.connected) NeonEmerald else ElectricCyan) {
                    Text("MIKASA SCREEN READER", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        if (screenSnapshot.connected) "Connected · opt-in accessibility is active"
                        else "Not connected · enable the service to read visible text from other apps",
                        color = if (screenSnapshot.connected) NeonEmerald else TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (!AppDiscoveryEngine.openSystemSettings(context, Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
                                viewModel.reportBanner("Unable to open Accessibility Settings.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open Accessibility Settings") }
                    Text(
                        screenSnapshot.packageName.ifBlank { "No external app captured yet" },
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        screenSnapshot.text.ifBlank { "After enabling the service, open another app. Visible non-password text will appear here." },
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { ScreenContextStore.goBack() }, enabled = screenSnapshot.connected, modifier = Modifier.weight(1f)) { Text("Back") }
                        OutlinedButton(onClick = { ScreenContextStore.scrollBackward() }, enabled = screenSnapshot.connected, modifier = Modifier.weight(1f)) { Text("Up") }
                        OutlinedButton(onClick = { ScreenContextStore.scrollForward() }, enabled = screenSnapshot.connected, modifier = Modifier.weight(1f)) { Text("Down") }
                    }
                    Text(
                        "Screen text stays temporarily in app memory. Password fields are skipped; this feature does not capture screenshots or record audio.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                GlassCard(accentColor = MikasaCrimson) {
                    Text("COMMUNICATION & ALARM INTENTS", style = MaterialTheme.typography.labelSmall, color = MikasaCrimson)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Phone number or recipient") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = smsBody,
                        onValueChange = { smsBody = it },
                        label = { Text("SMS message draft") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (!AppDiscoveryEngine.openDialer(context, phoneNumber)) {
                                    viewModel.reportBanner("No Dialer app available on this device.")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Dialer")
                        }
                        Button(
                            onClick = {
                                if (!AppDiscoveryEngine.openSmsComposer(context, phoneNumber, smsBody)) {
                                    viewModel.reportBanner("No SMS app available on this device.")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MikasaCrimson, contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SMS Draft")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = alarmHour,
                            onValueChange = { alarmHour = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Hour") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = alarmMin,
                            onValueChange = { alarmMin = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Min") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (!AppDiscoveryEngine.openAlarmIntent(
                                        context,
                                        alarmHour.toIntOrNull() ?: 7,
                                        alarmMin.toIntOrNull() ?: 30,
                                        "MIKASA Alarm"
                                    )
                                ) {
                                    viewModel.reportBanner("No Clock/Alarm handler found on this device.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Set Alarm")
                        }
                    }
                }
            }

            item { SectionHeader("Command Execution Logs") }

            if (logs.isEmpty()) {
                item {
                    EmptyStateCard(title = "No executed commands yet", description = "Device commands run by Mikasa or Eren appear here with verified status.")
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.toolName, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            Text(log.status, style = MaterialTheme.typography.labelSmall, color = if (log.status == "EXECUTED") NeonEmerald else AmberSignal)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(log.command, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val itemsState by viewModel.libraryItems.collectAsStateWithLifecycle()
    val itemsList = (itemsState as? UiState.Success)?.data.orEmpty()
    var customPrompt by remember { mutableStateOf("Summarize key insights, extract important points, and explain clearly.") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.decodeSampledSoftwareBitmap(context, uri, maxDimPx = 1280)
                    .onSuccess { bmp ->
                        viewModel.analyzeAndSaveImage("Image · ${uri.lastPathSegment ?: "Photo"}", bmp, customPrompt)
                    }
                    .onFailure { err ->
                        viewModel.reportBanner(err.localizedMessage ?: "Failed to decode selected image.")
                    }
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = MediaUtils.readBoundedTextFromUri(context, uri, maxChars = 120_000)
                val content = res.getOrNull().orEmpty()
                val mime = context.contentResolver.getType(uri) ?: "text/plain"
                val name = uri.lastPathSegment ?: "Document"
                if (content.isNotBlank()) {
                    viewModel.analyzeAndSaveDocument(name, mime, content, customPrompt)
                } else {
                    viewModel.reportBanner(res.exceptionOrNull()?.localizedMessage ?: "Selected file is empty or unreadable.")
                }
            }
        }
    }

    CosmicBackdrop(accentColor = ElectricCyan) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Multimodal Library", "Analyze images, code & documents with Gemini")
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(accentColor = ElectricCyan) {
                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it },
                        label = { Text("Analysis instruction") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("library_pick_image_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analyze Image")
                        }
                        Button(
                            onClick = { docPicker.launch(arrayOf("text/*", "application/json")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("library_pick_doc_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MikasaCrimson, contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analyze File")
                        }
                    }
                }
            }

            if (itemsList.isEmpty()) {
                item {
                    EmptyStateCard(title = "Library is empty", description = "Pick an image via Photo Picker or a text/JSON/code file via OpenDocument to analyze and save it here.")
                }
            } else {
                items(itemsList, key = { it.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricCyan.copy(alpha = 0.5f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(item.mimeType, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                            IconButton(onClick = { viewModel.deleteLibraryItem(item.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete item", tint = TextMuted)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(item.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun ResearchScreen(viewModel: MikasaViewModel) {
    val focusManager = LocalFocusManager.current
    val state by viewModel.researchState.collectAsStateWithLifecycle()
    var topic by remember { mutableStateOf("Android Jetpack Compose Media3") }
    val presetTopics = remember { listOf("Jetpack Compose Canvas", "Android Media3", "Kotlin Coroutines", "Firebase AI Logic") }

    CosmicBackdrop(accentColor = ErenAzure) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("AI Research Agent", "Live GitHub API discovery + Gemini synthesis")
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = { Text("Research topic or SDK...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focusManager.clearFocus()
                            if (!state.isLoading) viewModel.runResearchBriefing(topic)
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("research_topic_input")
                    )
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.runResearchBriefing(topic)
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("research_run_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ObsidianVoid)
                        } else {
                            Icon(Icons.Rounded.Science, contentDescription = "Run research")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presetTopics) { preset ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CharcoalElevated,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    topic = preset
                                    viewModel.runResearchBriefing(preset)
                                }
                        ) {
                            Text(preset, style = MaterialTheme.typography.labelMedium, color = ElectricCyan, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }

            if (state.stepLabel.isNotBlank()) {
                item { Text(state.stepLabel, style = MaterialTheme.typography.labelMedium, color = ElectricCyan) }
            }

            if (!state.error.isNullOrBlank()) {
                item {
                    GlassCard(accentColor = MikasaCrimson) {
                        Text(state.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MikasaCrimson)
                    }
                }
            }

            if (state.briefing.isNotBlank()) {
                item {
                    GlassCard(accentColor = NeonEmerald) {
                        Text("ENGINEERING BRIEFING", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(state.briefing, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            if (state.repos.isNotEmpty()) {
                item { SectionHeader("Discovered GitHub Repositories") }
                items(state.repos) { repo ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ErenAzure.copy(alpha = 0.5f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(repo.fullName, style = MaterialTheme.typography.titleMedium, color = ElectricCyan, modifier = Modifier.weight(1f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberSignal, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("${repo.stars}", style = MaterialTheme.typography.labelMedium, color = AmberSignal)
                            }
                        }
                        Text(repo.language, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(repo.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectsScreen(viewModel: MikasaViewModel) {
    val projectsState by viewModel.projects.collectAsStateWithLifecycle()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    CosmicBackdrop(accentColor = CyberViolet) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Projects", "${projects.size} cloud-synced workspaces")
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(accentColor = CyberViolet) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project title") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                viewModel.createProject(title, desc)
                                title = ""
                                desc = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Project", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (projects.isEmpty()) {
                item { EmptyStateCard(title = "No projects yet", description = "Create a project above to track milestones.") }
            } else {
                items(projects, key = { it.id }) { proj ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = CyberViolet.copy(alpha = 0.5f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(proj.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deleteProject(proj.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete project", tint = TextMuted)
                            }
                        }
                        if (proj.description.isNotBlank()) {
                            Text(proj.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ACTIVE", "PAUSED", "COMPLETED").forEach { st ->
                                FilterChip(
                                    selected = proj.status == st,
                                    onClick = { viewModel.updateProjectStatus(proj.id, st) },
                                    label = { Text(st) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TasksScreen(viewModel: MikasaViewModel) {
    val tasksState by viewModel.tasks.collectAsStateWithLifecycle()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("MEDIUM") }

    CosmicBackdrop(accentColor = AmberSignal) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionHeader("Tasks & Reminders", "${tasks.count { !it.completed }} pending")
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(accentColor = AmberSignal) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("New task") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (title.isNotBlank()) {
                                viewModel.addTask(title, "", priority)
                                title = ""
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                viewModel.addTask(title, "", priority)
                                title = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        Text("Add Task", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (tasks.isEmpty()) {
                item { EmptyStateCard(title = "No tasks yet", description = "Add tasks manually or ask Mikasa/Eren in chat.") }
            } else {
                items(tasks, key = { it.id }) { task ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (task.completed) NeonEmerald.copy(alpha = 0.45f) else AmberSignal.copy(alpha = 0.45f),
                        onClick = { viewModel.toggleTask(task.id, !task.completed) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle task",
                                tint = if (task.completed) NeonEmerald else ElectricCyan
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleMedium, color = if (task.completed) TextMuted else TextPrimary)
                                Text("Priority: ${task.priority}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MemoriesScreen(viewModel: MikasaViewModel) {
    val memState by viewModel.memories.collectAsStateWithLifecycle()
    val memories = (memState as? UiState.Success)?.data.orEmpty()
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var companionId by remember { mutableStateOf("mikasa") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(memories, search) {
        if (search.isBlank()) memories
        else memories.filter { it.title.contains(search, true) || it.content.contains(search, true) }
    }

    CosmicBackdrop(accentColor = MikasaCrimson) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionHeader("Personal Memory Engine", "Visible, editable & companion-scoped")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Search memories...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(accentColor = MikasaCrimson) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("mikasa", "eren", "shared").forEach { id ->
                            FilterChip(selected = companionId == id, onClick = { companionId = id }, label = { Text(id.uppercase()) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Memory title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Memory detail") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank() && content.isNotBlank()) {
                                viewModel.addMemory(companionId, title, content, "Manual")
                                title = ""
                                content = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        Text("Save Memory", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(title = "No memories stored", description = "Save facts above or bookmark any AI reply in Chat.") }
            } else {
                items(filtered, key = { it.id }) { mem ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = MikasaCrimson.copy(alpha = 0.45f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${mem.companionId.uppercase()} · ${mem.source}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            IconButton(onClick = { viewModel.deleteMemory(mem.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = TextMuted)
                            }
                        }
                        Text(mem.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(mem.content, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
