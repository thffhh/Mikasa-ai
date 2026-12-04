package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.UiState
import com.example.ui.components.CompanionEnergyStage
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryGaugeRing
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErenAzure
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.companionAccentColor
import com.example.ui.viewmodel.MikasaViewModel

private data class BentoModuleTile(
    val label: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun HomeScreen(
    viewModel: MikasaViewModel,
    onNavigate: (String) -> Unit
) {
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val charactersState by viewModel.characters.collectAsStateWithLifecycle()
    val aiStream by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceEngine.status.collectAsStateWithLifecycle()
    val telemetry by viewModel.deviceTelemetry.collectAsStateWithLifecycle()
    val workspaceAppsState by viewModel.workspaceApps.collectAsStateWithLifecycle()
    val windowsState by viewModel.workspaceWindows.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasks.collectAsStateWithLifecycle()
    val projectsState by viewModel.projects.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val activeProfile = (profileState as? UiState.Success)?.data
    val companion = remember(activeProfile, charactersState) { viewModel.activeCompanion() }
    val compAccent = companionAccentColor(companion.id)
    var quickCommand by remember { mutableStateOf("") }

    val pinnedApps = (workspaceAppsState as? UiState.Success)?.data.orEmpty().filter { it.pinned }
    val activeWindows = (windowsState as? UiState.Success)?.data.orEmpty()
    val recentConvs = (conversationsState as? UiState.Success)?.data.orEmpty().take(3)
    val openTasks = (tasksState as? UiState.Success)?.data.orEmpty().filter { !it.completed }
    val activeProjects = (projectsState as? UiState.Success)?.data.orEmpty()

    val quickPrompts = remember {
        listOf(
            "Check battery & RAM",
            "Open Browser window",
            "Search Lo-Fi on YouTube",
            "Research Compose UI"
        )
    }

    val bentoModules = remember {
        listOf(
            BentoModuleTile("Workspace", "${activeWindows.size} windows", "workspace", Icons.Rounded.Window, ElectricCyan),
            BentoModuleTile("My Apps", "Modes A/B/C", "apps", Icons.Rounded.Apps, NeonEmerald),
            BentoModuleTile("Capability Center", "Features & setup status", "hub", Icons.Rounded.Psychology, MikasaCrimson),
            BentoModuleTile("YouTube", "Embed & AI Q&A", "youtube", Icons.Rounded.PlayCircle, MikasaCrimson),
            BentoModuleTile("Live Voice", "Speech + TTS", "voice", Icons.Rounded.Mic, CyberViolet),
            BentoModuleTile("Media3", "Audio & Video", "media", Icons.Rounded.Movie, AmberSignal),
            BentoModuleTile("Research", "GitHub + Gemini", "research", Icons.Rounded.Science, ErenAzure),
            BentoModuleTile("Library", "Photo & Docs AI", "library", Icons.Rounded.FolderCopy, ElectricCyan),
            BentoModuleTile("Phone Tools", "Intents & Logs", "phone", Icons.Rounded.PhoneAndroid, NeonEmerald),
            BentoModuleTile("Projects", "Roadmaps", "projects", Icons.Rounded.Layers, CyberViolet),
            BentoModuleTile("Tasks", "Reminders", "tasks", Icons.Rounded.TaskAlt, AmberSignal),
            BentoModuleTile("Memories", "Context Graph", "memories", Icons.Rounded.Psychology, MikasaCrimson),
            BentoModuleTile("Settings", "System Prefs", "settings", Icons.Rounded.Settings, TextSecondary)
        )
    }

    CosmicBackdrop(accentColor = compAccent) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Holographic Companion Command Deck
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = CharcoalElevated.copy(alpha = 0.90f),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(compAccent.copy(alpha = 0.7f), GlassBorder, ElectricCyan.copy(alpha = 0.45f)))
                    ),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_workspace_banner),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.26f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            compAccent.copy(alpha = 0.08f),
                                            ObsidianVoid.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(NeonEmerald)
                                        )
                                        Text(
                                            text = "ONLINE · ${(activeProfile?.displayName ?: viewModel.userDisplayName).uppercase()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = compAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "MIKASA Command Deck",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary
                                    )
                                }
                                if (isAdmin) {
                                    Surface(
                                        modifier = Modifier
                                            .testTag("home_admin_chip")
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onNavigate("admin") },
                                        color = MikasaCrimson.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, MikasaCrimson.copy(alpha = 0.7f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.AdminPanelSettings,
                                                contentDescription = "Admin",
                                                tint = MikasaCrimson,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ADMIN", style = MaterialTheme.typography.labelSmall, color = MikasaCrimson)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            CompanionEnergyStage(
                                companion = companion,
                                emotion = aiStream.emotion,
                                isSpeaking = voiceStatus.speaking,
                                isListening = voiceStatus.listening,
                                size = 108.dp,
                                onSwitchCompanion = { id -> viewModel.switchCompanion(id) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = companion.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = quickCommand,
                                    onValueChange = { quickCommand = it },
                                    placeholder = {
                                        Text(
                                            "Ask ${companion.name} or run a command...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = {
                                        if (quickCommand.isNotBlank()) {
                                            viewModel.sendChatMessage(quickCommand)
                                            quickCommand = ""
                                            onNavigate("chat")
                                        }
                                    }),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = compAccent,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedContainerColor = ObsidianVoid.copy(alpha = 0.85f),
                                        unfocusedContainerColor = ObsidianVoid.copy(alpha = 0.75f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_quick_command_input")
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ElectricCyan,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("home_quick_send_button")
                                        .clickable {
                                            if (quickCommand.isNotBlank()) {
                                                viewModel.sendChatMessage(quickCommand)
                                                quickCommand = ""
                                                onNavigate("chat")
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send command",
                                            tint = ObsidianVoid
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = compAccent.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, compAccent.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .size(52.dp)
                                        .testTag("home_quick_voice_button")
                                        .clickable { onNavigate("voice") }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Mic,
                                            contentDescription = "Live Voice",
                                            tint = compAccent
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(quickPrompts) { suggestion ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = ObsidianDeep.copy(alpha = 0.82f),
                                        border = BorderStroke(1.dp, GlassBorder),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                viewModel.sendChatMessage(suggestion)
                                                onNavigate("chat")
                                            }
                                    ) {
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Circular Telemetry Gauges
            item {
                val diskUsedRatio = if (telemetry.totalStorageGb > 0.0) {
                    (telemetry.freeStorageGb / telemetry.totalStorageGb).toFloat()
                } else 0.5f
                val ramAvailRatio = if (telemetry.totalRamMb > 0L) {
                    (telemetry.availableRamMb.toFloat() / telemetry.totalRamMb.toFloat())
                } else 0.5f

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
                            progress = diskUsedRatio,
                            accent = ElectricCyan
                        )
                    }
                    item {
                        TelemetryGaugeRing(
                            label = "RAM Free",
                            valueText = "${telemetry.availableRamMb} MB",
                            progress = ramAvailRatio,
                            accent = CyberViolet
                        )
                    }
                    item {
                        GlassCard(
                            accentColor = compAccent.copy(alpha = 0.6f),
                            containerColor = ObsidianDeep.copy(alpha = 0.88f)
                        ) {
                            Text("RUNTIME ABI", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "API ${telemetry.apiLevel} · ${telemetry.primaryAbi}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Daily Briefing from on-device telemetry and current tasks
            item {
                GlassCard(
                    accentColor = compAccent,
                    onClick = { onNavigate("tasks") }
                ) {
                    Text("DAILY BRIEFING", style = MaterialTheme.typography.labelSmall, color = compAccent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${telemetry.batteryPercent}% battery · ${telemetry.availableRamMb} MB RAM available",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "%.1f GB storage free · %d open tasks · %d recent conversations".format(
                            telemetry.freeStorageGb,
                            openTasks.size,
                            recentConvs.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text("Tap to review your tasks and next actions", style = MaterialTheme.typography.labelSmall, color = compAccent)
                }
            }

            // Bento Subsystem Matrix (2-row horizontal launcher)
            item {
                SectionHeader("Subsystem Matrix", "Tap any workspace engine", "View All") {
                    onNavigate("hub")
                }
                Spacer(modifier = Modifier.height(10.dp))
                val pairedRows = bentoModules.chunked(2)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(pairedRows) { columnPair ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            columnPair.forEach { tile ->
                                BentoQuickCard(
                                    tile = tile,
                                    modifier = Modifier
                                        .width(134.dp)
                                        .testTag("home_module_${tile.route}"),
                                    onClick = { onNavigate(tile.route) }
                                )
                            }
                        }
                    }
                }
            }

            // Pinned Apps & Active Windows
            item {
                SectionHeader(
                    title = "Pinned Apps & Windows",
                    subtitle = "${pinnedApps.size} pinned · ${activeWindows.size} open windows",
                    actionLabel = "Workspace",
                    onAction = { onNavigate("workspace") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (pinnedApps.isEmpty() && activeWindows.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Apps,
                        title = "Workspace canvas ready",
                        description = "Pin installed apps in My Apps or launch spatial Browser, Notes & AI panels in Workspace."
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeWindows) { win ->
                            GlassCard(
                                modifier = Modifier.width(176.dp),
                                accentColor = ElectricCyan,
                                onClick = {
                                    viewModel.focusWindow(win)
                                    onNavigate("workspace")
                                }
                            ) {
                                Text("WINDOW", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(win.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (win.minimized) "Minimized" else "Active · Z${win.zIndex}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        items(pinnedApps) { app ->
                            GlassCard(
                                modifier = Modifier.width(176.dp),
                                accentColor = NeonEmerald,
                                onClick = { onNavigate("apps") }
                            ) {
                                Text(app.operatingMode, style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(app.appName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.category, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Recent Conversations
            item {
                SectionHeader(
                    title = "Recent Conversations",
                    actionLabel = "Open Chat",
                    onAction = { onNavigate("chat") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (recentConvs.isEmpty()) {
                    EmptyStateCard(
                        title = "Start talking with Mikasa or Eren",
                        description = "Tap any quick command chip above or open AI Chat for streaming multimodal conversations."
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentConvs.forEach { conv ->
                            val cAccent = companionAccentColor(conv.companionId)
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentColor = cAccent.copy(alpha = 0.55f),
                                onClick = {
                                    viewModel.selectConversation(conv.id)
                                    onNavigate("chat")
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        conv.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = cAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            conv.companionId.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (conv.lastMessage.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(conv.lastMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Active Tasks & Projects Summary
            item {
                SectionHeader(
                    title = "Tasks & Projects",
                    subtitle = "${openTasks.size} open tasks · ${activeProjects.size} projects",
                    actionLabel = "Manage",
                    onAction = { onNavigate("tasks") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (openTasks.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = "All caught up",
                        description = "Ask ${companion.name} to add a task or open Tasks to organize milestones."
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        openTasks.take(3).forEach { task ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentColor = AmberSignal.copy(alpha = 0.45f),
                                onClick = { viewModel.toggleTask(task.id, true) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "Complete task", tint = ElectricCyan)
                                    Text(task.title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MikasaCrimson.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            task.priority,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MikasaCrimson,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoQuickCard(
    tile: BentoModuleTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        accentColor = tile.accent.copy(alpha = 0.6f),
        containerColor = CharcoalCard.copy(alpha = 0.88f),
        onClick = onClick
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tile.accent.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.45f)),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(tile.icon, contentDescription = tile.label, tint = tile.accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = tile.label,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = tile.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = tile.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
