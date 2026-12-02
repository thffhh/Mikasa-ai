package com.example.ui.screens

import android.graphics.drawable.Drawable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.model.AppCategory
import com.example.data.model.AppOperatingMode
import com.example.data.model.DiscoveredDeviceApp
import com.example.data.model.WindowType
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ModeBadge
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MikasaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsDiscoveryScreen(
    viewModel: MikasaViewModel,
    onOpenWorkspace: () -> Unit,
    onOpenYouTube: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val apps by viewModel.discoveredApps.collectAsStateWithLifecycle()
    val scanning by viewModel.isScanningApps.collectAsStateWithLifecycle()
    val workspaceAppsState by viewModel.workspaceApps.collectAsStateWithLifecycle()

    val pinnedPackages = remember(workspaceAppsState) {
        (workspaceAppsState as? UiState.Success)?.data
            ?.filter { it.pinned }
            ?.map { it.packageName }
            ?.toSet() ?: emptySet()
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var selectedMode by remember { mutableStateOf<AppOperatingMode?>(null) }
    var isGridView by remember { mutableStateOf(true) }
    var selectedApp by remember { mutableStateOf<DiscoveredDeviceApp?>(null) }

    val modeCounts = remember(apps) {
        mapOf(
            AppOperatingMode.VIRTUAL to apps.count { it.operatingMode == AppOperatingMode.VIRTUAL },
            AppOperatingMode.CONNECTED to apps.count { it.operatingMode == AppOperatingMode.CONNECTED },
            AppOperatingMode.NATIVE to apps.count { it.operatingMode == AppOperatingMode.NATIVE }
        )
    }

    val filtered = remember(apps, searchQuery, selectedCategory, selectedMode) {
        apps.filter { app ->
            val matchesCat = selectedCategory == AppCategory.ALL || app.category == selectedCategory
            val matchesMode = selectedMode == null || app.operatingMode == selectedMode
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesMode && matchesQuery
        }
    }

    CosmicBackdrop(accentColor = ElectricCyan) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = CharcoalElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("My Phone Apps", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text(
                                "${apps.size} launcher apps · Android 11+ verified",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { isGridView = !isGridView },
                                modifier = Modifier.testTag("toggle_apps_layout_button")
                            ) {
                                Icon(
                                    imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                    contentDescription = "Toggle grid or list",
                                    tint = ElectricCyan
                                )
                            }
                            IconButton(
                                onClick = { viewModel.refreshDeviceState() },
                                modifier = Modifier.testTag("refresh_apps_button")
                            ) {
                                if (scanning) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan installed apps", tint = ElectricCyan)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                        placeholder = { Text("Search installed apps or packages...", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = ObsidianDeep,
                            unfocusedContainerColor = ObsidianDeep,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    // Mode A/B/C Quick Filter Strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ModeFilterChip(
                                label = "All (${apps.size})",
                                selected = selectedMode == null,
                                accent = ElectricCyan,
                                onClick = { selectedMode = null }
                            )
                        }
                        item {
                            ModeFilterChip(
                                label = "Virtual (${modeCounts[AppOperatingMode.VIRTUAL] ?: 0})",
                                selected = selectedMode == AppOperatingMode.VIRTUAL,
                                accent = ElectricCyan,
                                onClick = {
                                    selectedMode = if (selectedMode == AppOperatingMode.VIRTUAL) null else AppOperatingMode.VIRTUAL
                                }
                            )
                        }
                        item {
                            ModeFilterChip(
                                label = "Connected (${modeCounts[AppOperatingMode.CONNECTED] ?: 0})",
                                selected = selectedMode == AppOperatingMode.CONNECTED,
                                accent = NeonEmerald,
                                onClick = {
                                    selectedMode = if (selectedMode == AppOperatingMode.CONNECTED) null else AppOperatingMode.CONNECTED
                                }
                            )
                        }
                        item {
                            ModeFilterChip(
                                label = "Native (${modeCounts[AppOperatingMode.NATIVE] ?: 0})",
                                selected = selectedMode == AppOperatingMode.NATIVE,
                                accent = AmberSignal,
                                onClick = {
                                    selectedMode = if (selectedMode == AppOperatingMode.NATIVE) null else AppOperatingMode.NATIVE
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = ElectricCyan,
                                    containerColor = CharcoalCard,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CompatibilityBanner()
                    }
                    if (filtered.isEmpty() && !scanning) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Apps,
                                title = "No matching apps found",
                                description = "Try clearing your search or mode filter."
                            )
                        }
                    }
                    items(filtered, key = { it.packageName }) { app ->
                        val isPinned = app.packageName in pinnedPackages
                        val accent = when (app.operatingMode) {
                            AppOperatingMode.VIRTUAL -> ElectricCyan
                            AppOperatingMode.CONNECTED -> NeonEmerald
                            AppOperatingMode.NATIVE -> AmberSignal
                        }
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_item_${app.packageName}"),
                            accentColor = accent.copy(alpha = 0.55f),
                            onClick = { selectedApp = app }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                AppDrawableIcon(drawable = app.icon, label = app.appName, size = 48)
                                IconButton(
                                    onClick = { viewModel.togglePinApp(app, !isPinned) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("pin_app_${app.packageName}")
                                ) {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                        contentDescription = if (isPinned) "Pinned" else "Pin app",
                                        tint = if (isPinned) NeonEmerald else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            ModeBadge(app.operatingMode)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { CompatibilityBanner() }
                    if (filtered.isEmpty() && !scanning) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Apps,
                                title = "No matching apps found",
                                description = "Try clearing your search or mode filter."
                            )
                        }
                    }
                    items(filtered, key = { it.packageName }) { app ->
                        val isPinned = app.packageName in pinnedPackages
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_item_${app.packageName}"),
                            onClick = { selectedApp = app }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppDrawableIcon(drawable = app.icon, label = app.appName)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = app.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        ModeBadge(app.operatingMode)
                                    }
                                    Text(
                                        text = "${app.packageName} · v${app.versionName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = app.category.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.togglePinApp(app, !isPinned) },
                                    modifier = Modifier.testTag("pin_app_${app.packageName}")
                                ) {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                        contentDescription = if (isPinned) "Pinned to workspace" else "Add to workspace",
                                        tint = if (isPinned) NeonEmerald else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { selectedApp = null },
            containerColor = CharcoalElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppDrawableIcon(drawable = app.icon, label = app.appName, size = 56)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(app.appName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("${app.packageName} · v${app.versionName}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        ModeBadge(app.operatingMode)
                    }
                }

                GlassCard(accentColor = ElectricCyan) {
                    Text("COMPATIBILITY ASSESSMENT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(app.compatibilityReason, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Capabilities: ${app.supportedCapabilities.joinToString(" · ")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonEmerald
                    )
                }

                if (app.webUrl != null) {
                    Button(
                        onClick = {
                            val targetUrl = app.webUrl
                            selectedApp = null
                            if ("youtube" in app.packageName.lowercase()) {
                                onOpenYouTube()
                            } else {
                                viewModel.openWindow(
                                    title = app.appName,
                                    windowType = WindowType.BROWSER,
                                    targetPackage = app.packageName,
                                    urlOrPath = targetUrl
                                )
                                onOpenWorkspace()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_in_mikasa_window_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        Icon(Icons.Rounded.Window, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (app.operatingMode == AppOperatingMode.VIRTUAL) "Launch in Isolated MIKASA Window" else "Open Connected MIKASA Workspace",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        selectedApp = null
                        viewModel.requestNativeAppLaunch(app)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("native_launch_fallback_button"),
                    border = BorderStroke(1.dp, MikasaCrimson)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MikasaCrimson)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mode C · Native Launch (With Confirmation)", color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun CompatibilityBanner() {
    GlassCard(accentColor = ElectricCyan.copy(alpha = 0.45f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = ElectricCyan)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                "Mode A (Isolated Web Runtime) · Mode B (Connected Intents/APIs) · Mode C (Native Launch Fallback). Protected APKs are never modified.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ModeFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else ObsidianDeep,
        border = BorderStroke(1.dp, if (selected) accent else GlassBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun AppDrawableIcon(drawable: Drawable?, label: String, size: Int = 46) {
    val bitmap = remember(drawable) {
        drawable?.let {
            runCatching { it.toBitmap(width = 96, height = 96).asImageBitmap() }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "$label icon",
            modifier = Modifier
                .size(size.dp)
                .clip(RoundedCornerShape(14.dp))
        )
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CharcoalCard,
            modifier = Modifier.size(size.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Apps, contentDescription = "$label icon", tint = ElectricCyan)
            }
        }
    }
}
