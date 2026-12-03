package com.example.ui.screens

import android.annotation.SuppressLint
import android.os.Build
import android.view.MotionEvent
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MediaUtils
import com.example.core.UiState
import kotlinx.coroutines.launch
import com.example.data.model.WindowType
import com.example.data.model.WorkspaceWindow
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberViolet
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

@Composable
fun WorkspaceScreen(viewModel: MikasaViewModel) {
    val windowsState by viewModel.workspaceWindows.collectAsStateWithLifecycle()
    val windows = (windowsState as? UiState.Success)?.data.orEmpty()
    val visibleWindows = remember(windows) {
        windows.filter { !it.minimized }.sortedBy { it.zIndex }
    }
    val topZ = remember(visibleWindows) { visibleWindows.maxOfOrNull { it.zIndex } ?: 0L }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Spatial Desktop Header & Launcher
        Surface(
            color = CharcoalElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("MIKASA Spatial Desktop", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            "${visibleWindows.size} active · ${windows.count { it.minimized }} minimized · No overlay permission required",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .testTag("tile_windows_button")
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.tileVisibleWindows() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.GridView, contentDescription = "Tile split layout", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Tile Grid", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        WindowLaunchChip("Browser", Icons.Rounded.Language, ElectricCyan, "launch_window_browser") {
                            viewModel.openWindow("Virtual Browser", WindowType.BROWSER, urlOrPath = "https://en.wikipedia.org/wiki/Android_(operating_system)")
                        }
                    }
                    item {
                        WindowLaunchChip("AI Panel", Icons.Rounded.AutoAwesome, MikasaCrimson, "launch_window_ai") {
                            viewModel.openWindow("Companion Quick Panel", WindowType.AI_CHAT)
                        }
                    }
                    item {
                        WindowLaunchChip("Notes", Icons.Rounded.Description, AmberSignal, "launch_window_notes") {
                            viewModel.openWindow("Workspace Notes", WindowType.NOTES, noteContent = "MIKASA Workspace Scratchpad\n- ")
                        }
                    }
                    item {
                        WindowLaunchChip("Calculator", Icons.Rounded.Calculate, NeonEmerald, "launch_window_calc") {
                            viewModel.openWindow("Calculator", WindowType.CALCULATOR)
                        }
                    }
                    item {
                        WindowLaunchChip("Files & Device", Icons.Rounded.Description, CyberViolet, "launch_window_files") {
                            viewModel.openWindow("Device & Files", WindowType.FILE_VIEWER)
                        }
                    }
                    item {
                        WindowLaunchChip("YouTube Mini", Icons.Rounded.PlayCircle, MikasaCrimson, "launch_window_youtube") {
                            viewModel.openWindow("YouTube Mini", WindowType.YOUTUBE, urlOrPath = "https://m.youtube.com")
                        }
                    }
                }
            }
        }

        // Spatial Coordinate-Grid Desktop Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(ObsidianVoid)
                .drawBehind {
                    val step = 28.dp.toPx()
                    val gridColor = GlassBorder.copy(alpha = 0.24f)
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricCyan.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.45f),
                            radius = size.maxDimension * 0.5f
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = size.maxDimension * 0.5f
                    )
                }
        ) {
            val maxW = maxWidth
            val maxH = maxHeight

            if (visibleWindows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        title = if (windows.isEmpty()) "Spatial Desktop Ready" else "All Windows Minimized",
                        description = "Launch Browser, AI Panel, Notes, Calculator, or YouTube Mini above—drag headers to move, drag corners to resize, or tap Tile Grid."
                    )
                }
            } else {
                visibleWindows.forEach { win ->
                    InternalFloatingWindow(
                        window = win,
                        isFocused = win.zIndex == topZ,
                        maxCanvasWidthDp = maxW.value,
                        maxCanvasHeightDp = maxH.value,
                        viewModel = viewModel
                    )
                }
            }
        }

        // Sleek OS Pill Taskbar
        Surface(
            color = CharcoalElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (windows.isEmpty()) {
                    item {
                        Text("Taskbar · Ready for windows", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    }
                }
                items(windows, key = { it.id }) { win ->
                    val isMin = win.minimized
                    val isFocused = !isMin && win.zIndex == topZ
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            isFocused -> ElectricCyan.copy(alpha = 0.24f)
                            !isMin -> CharcoalCard
                            else -> ObsidianDeep
                        },
                        border = BorderStroke(1.dp, if (isFocused) ElectricCyan else GlassBorder),
                        modifier = Modifier
                            .testTag("taskbar_win_${win.id}")
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (isMin) viewModel.focusWindow(win)
                                else viewModel.toggleMinimizeWindow(win)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isMin) TextMuted else if (isFocused) NeonEmerald else ElectricCyan)
                            )
                            Text(
                                text = win.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isFocused) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowLaunchChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianDeep,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .testTag(tag)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}

@Composable
private fun InternalFloatingWindow(
    window: WorkspaceWindow,
    isFocused: Boolean,
    maxCanvasWidthDp: Float,
    maxCanvasHeightDp: Float,
    viewModel: MikasaViewModel
) {
    val density = LocalDensity.current
    var localX by remember(window.id, window.posX) { mutableFloatStateOf(window.posX.toFloat()) }
    var localY by remember(window.id, window.posY) { mutableFloatStateOf(window.posY.toFloat()) }
    var localW by remember(window.id, window.widthDp) { mutableFloatStateOf(window.widthDp.toFloat()) }
    var localH by remember(window.id, window.heightDp) { mutableFloatStateOf(window.heightDp.toFloat()) }

    val effectiveX = if (window.maximized) 0f else localX.coerceIn(0f, (maxCanvasWidthDp - 120f).coerceAtLeast(0f))
    val effectiveY = if (window.maximized) 0f else localY.coerceIn(0f, (maxCanvasHeightDp - 80f).coerceAtLeast(0f))
    val effectiveW = if (window.maximized) maxCanvasWidthDp else localW.coerceIn(180f, maxCanvasWidthDp)
    val effectiveH = if (window.maximized) maxCanvasHeightDp else localH.coerceIn(180f, maxCanvasHeightDp)

    val windowAccent = when (window.windowType) {
        WindowType.AI_CHAT.name -> MikasaCrimson
        WindowType.NOTES.name -> AmberSignal
        WindowType.CALCULATOR.name -> NeonEmerald
        WindowType.FILE_VIEWER.name -> CyberViolet
        WindowType.YOUTUBE.name -> MikasaCrimson
        else -> ElectricCyan
    }

    Surface(
        modifier = Modifier
            .offset {
                with(density) {
                    IntOffset(effectiveX.dp.roundToPx(), effectiveY.dp.roundToPx())
                }
            }
            .width(effectiveW.dp)
            .height(effectiveH.dp)
            .zIndex(window.zIndex.toFloat())
            .clickable { viewModel.focusWindow(window) },
        shape = RoundedCornerShape(if (window.maximized) 0.dp else 18.dp),
        color = CharcoalElevated,
        border = BorderStroke(if (isFocused) 1.8.dp else 1.dp, if (isFocused) windowAccent else GlassBorder),
        shadowElevation = if (isFocused) 14.dp else 6.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Draggable Title Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isFocused) CharcoalCard else CharcoalElevated)
                        .pointerInput(window.id, window.maximized) {
                            if (!window.maximized) {
                                detectDragGestures(
                                    onDragStart = { viewModel.focusWindow(window) },
                                    onDragEnd = { viewModel.moveWindow(window.id, localX.toDouble(), localY.toDouble()) }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    localX = (localX + dxDp).coerceIn(0f, (maxCanvasWidthDp - 120f).coerceAtLeast(0f))
                                    localY = (localY + dyDp).coerceIn(0f, (maxCanvasHeightDp - 80f).coerceAtLeast(0f))
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(windowAccent)
                        )
                        Text(
                            text = window.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { viewModel.toggleMinimizeWindow(window) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.Minimize, contentDescription = "Minimize", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { viewModel.toggleMaximizeWindow(window) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                if (window.maximized) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                contentDescription = "Maximize or Restore",
                                tint = windowAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.closeWindow(window.id) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close window", tint = MikasaCrimson, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Window Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ObsidianVoid)
                ) {
                    when (window.windowType) {
                        WindowType.BROWSER.name, WindowType.YOUTUBE.name -> {
                            WindowBrowserContent(
                                initialUrl = window.urlOrPath ?: "https://en.wikipedia.org",
                                onUrlSave = { viewModel.updateWindowContent(window.id, urlOrPath = it) }
                            )
                        }
                        WindowType.NOTES.name -> {
                            WindowNotesContent(
                                initialText = window.noteContent.orEmpty(),
                                onSave = { viewModel.updateWindowContent(window.id, noteContent = it) }
                            )
                        }
                        WindowType.CALCULATOR.name -> {
                            WindowCalculatorContent()
                        }
                        WindowType.AI_CHAT.name -> {
                            WindowAiQuickContent(viewModel)
                        }
                        else -> {
                            WindowFileAndTelemetryContent(viewModel)
                        }
                    }
                }
            }

            // Bottom-Right Resize Grip Handle
            if (!window.maximized) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .background(windowAccent.copy(alpha = 0.22f), RoundedCornerShape(topStart = 10.dp))
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragEnd = { viewModel.resizeWindow(window.id, localW.toDouble(), localH.toDouble()) }
                            ) { change, dragAmount ->
                                change.consume()
                                val dxDp = dragAmount.x / density.density
                                val dyDp = dragAmount.y / density.density
                                localW = (localW + dxDp).coerceIn(180f, maxCanvasWidthDp)
                                localH = (localH + dyDp).coerceIn(180f, maxCanvasHeightDp)
                            }
                        }
                ) {
                    Icon(Icons.Rounded.DragHandle, contentDescription = "Resize window", tint = windowAccent, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun WindowBrowserContent(
    initialUrl: String,
    onUrlSave: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var activeUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                onPause()
                destroy()
            }
            webViewRef = null
        }
    }

    fun navigateUrl() {
        focusManager.clearFocus()
        val trimmed = urlInput.trim()
        if (trimmed.isBlank()) return
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        activeUrl = normalized
        urlInput = normalized
        onUrlSave(normalized)
        webViewRef?.loadUrl(normalized)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalElevated)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigateUrl() }),
                textStyle = MaterialTheme.typography.bodySmall,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { navigateUrl() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Go", tint = ElectricCyan, modifier = Modifier.size(18.dp))
            }
        }
        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        settings.safeBrowsingEnabled = true
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    setOnTouchListener { v, event ->
                        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val target = request?.url?.toString()
                            return !MediaUtils.isHttpOrHttpsUrl(target)
                        }
                    }
                    loadUrl(activeUrl)
                    webViewRef = this
                }
            }
        )
    }
}

@Composable
private fun WindowNotesContent(
    initialText: String,
    onSave: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AmberSignal,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = { onSave(text) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = AmberSignal, contentColor = ObsidianVoid)
        ) {
            Text("Save Note to Cloud", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WindowCalculatorContent() {
    var display by remember { mutableStateOf("0") }
    var firstOp by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun pressDigit(d: String) {
        if (resetNext || display == "0") {
            display = d
            resetNext = false
        } else {
            display += d
        }
    }

    fun applyOp(op: String) {
        val cur = display.toDoubleOrNull() ?: 0.0
        if (firstOp != null && pendingOp != null && !resetNext) {
            val res = when (pendingOp) {
                "+" -> firstOp!! + cur
                "-" -> firstOp!! - cur
                "×" -> firstOp!! * cur
                "÷" -> if (cur == 0.0) Double.NaN else firstOp!! / cur
                else -> cur
            }
            display = if (res.isNaN()) "Err" else if (res % 1.0 == 0.0) res.toLong().toString() else "%.4f".format(res).trimEnd('0').trimEnd('.')
            firstOp = if (res.isNaN()) null else res
        } else {
            firstOp = cur
        }
        pendingOp = if (op == "=") null else op
        resetNext = true
    }

    val rows = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("C", "0", "=", "+")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CharcoalElevated,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Text(
                text = display,
                style = MaterialTheme.typography.headlineMedium,
                color = NeonEmerald,
                modifier = Modifier.padding(12.dp)
            )
        }
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val isAction = key in listOf("+", "-", "×", "÷", "=", "C")
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable {
                                when (key) {
                                    "C" -> {
                                        display = "0"; firstOp = null; pendingOp = null; resetNext = false
                                    }
                                    "+", "-", "×", "÷", "=" -> applyOp(key)
                                    else -> pressDigit(key)
                                }
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isAction) NeonEmerald.copy(alpha = 0.2f) else CharcoalCard,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(key, style = MaterialTheme.typography.titleMedium, color = if (isAction) NeonEmerald else TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowAiQuickContent(viewModel: MikasaViewModel) {
    val aiStream by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messages.collectAsStateWithLifecycle()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty().takeLast(3)
    var prompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            messages.forEach { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (msg.role == "user") ElectricCyan.copy(alpha = 0.16f) else CharcoalElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${msg.role.uppercase()}: ${msg.content}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            if (aiStream.isStreaming) {
                Text(
                    aiStream.streamingText.ifBlank { "Thinking..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Quick AI prompt", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (prompt.isNotBlank()) {
                        viewModel.sendChatMessage(prompt)
                        prompt = ""
                    }
                }),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (prompt.isNotBlank()) {
                        viewModel.sendChatMessage(prompt)
                        prompt = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MikasaCrimson, contentColor = TextPrimary)
            ) {
                Text("Ask")
            }
        }
    }
}

@Composable
private fun WindowFileAndTelemetryContent(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val telemetry by viewModel.deviceTelemetry.collectAsStateWithLifecycle()
    var fileSnippet by remember { mutableStateOf("Pick a text/JSON/code file to inspect inside this window.") }

    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = MediaUtils.readBoundedTextFromUri(context, uri, maxChars = 8000)
                fileSnippet = res.getOrElse { "Unable to read selected file as UTF-8 text." }
                    .ifBlank { "Selected file is empty." }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Device: ${telemetry.manufacturer} ${telemetry.deviceModel}", style = MaterialTheme.typography.labelLarge, color = CyberViolet)
        Text("OS: Android ${telemetry.androidVersion} (API ${telemetry.apiLevel}, ${telemetry.primaryAbi})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text("Battery: ${telemetry.batteryPercent}% · RAM: ${telemetry.availableRamMb}/${telemetry.totalRamMb} MB", style = MaterialTheme.typography.bodySmall, color = NeonEmerald)
        Button(
            onClick = { docLauncher.launch(arrayOf("text/*", "application/json")) },
            colors = ButtonDefaults.buttonColors(containerColor = CyberViolet, contentColor = TextPrimary)
        ) {
            Text("Inspect Document")
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(fileSnippet, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(10.dp))
        }
    }
}
