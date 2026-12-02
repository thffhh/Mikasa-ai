package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.core.UiState
import com.example.data.model.CompanionEmotion
import com.example.ui.components.CompanionAvatarStage
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.companionAccentColor
import com.example.ui.viewmodel.MikasaViewModel
import java.net.URLEncoder

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeWorkspaceScreen(viewModel: MikasaViewModel) {
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val historyState by viewModel.mediaHistory.collectAsStateWithLifecycle()
    val ytHistory = (historyState as? UiState.Success)?.data.orEmpty().filter { it.sourceType == "YOUTUBE" }

    var searchQuery by remember(mediaState.youtubeQuery) { mutableStateOf(mediaState.youtubeQuery) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var aiNoteInput by remember { mutableStateOf("") }

    val quickTopics = remember { listOf("Coding Lo-Fi", "Android Jetpack Compose", "AI Systems", "Anime OST") }
    val initialUrl = remember(mediaState.youtubeQuery) {
        val q = URLEncoder.encode(mediaState.youtubeQuery.ifBlank { "lofi coding" }, "UTF-8")
        "https://m.youtube.com/results?search_query=$q"
    }

    CosmicBackdrop(accentColor = MikasaCrimson) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("YouTube Workspace", "Official Web/Embed playback · Zero stream ripping")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search videos, channels, music...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MikasaCrimson,
                            unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = ObsidianDeep,
                            unfocusedContainerColor = ObsidianDeep,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("youtube_search_input")
                    )
                    Button(
                        onClick = {
                            viewModel.setYouTubeQuery(searchQuery)
                            val encoded = URLEncoder.encode(searchQuery, "UTF-8")
                            val url = "https://m.youtube.com/results?search_query=$encoded"
                            webViewRef?.loadUrl(url)
                            viewModel.selectActiveMedia("YouTube: $searchQuery", "YOUTUBE", url)
                        },
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("youtube_search_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MikasaCrimson, contentColor = TextPrimary)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search YouTube")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickTopics) { topic ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CharcoalElevated,
                            border = BorderStroke(1.dp, MikasaCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    searchQuery = topic
                                    viewModel.setYouTubeQuery(topic)
                                    val url = "https://m.youtube.com/results?search_query=${URLEncoder.encode(topic, "UTF-8")}"
                                    webViewRef?.loadUrl(url)
                                    viewModel.selectActiveMedia("YouTube: $topic", "YOUTUBE", url)
                                }
                        ) {
                            Text(topic, style = MaterialTheme.typography.labelMedium, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(MikasaCrimson.copy(alpha = 0.7f), ElectricCyan.copy(alpha = 0.5f)))),
                    color = CharcoalElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                                }
                                loadUrl(initialUrl)
                                webViewRef = this
                            }
                        }
                    )
                }
            }

            item {
                GlassCard(accentColor = ElectricCyan) {
                    Text("AI VIDEO ASSISTANT", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = aiNoteInput,
                        onValueChange = { aiNoteInput = it },
                        placeholder = { Text("Paste video title, topic, or captions to summarize or translate...") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.summarizeMediaTopic(searchQuery.ifBlank { "YouTube Video" }, aiNoteInput.ifBlank { searchQuery })
                        },
                        enabled = !mediaState.isSummarizing,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        if (mediaState.isSummarizing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ObsidianVoid)
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Summarize / Explain", fontWeight = FontWeight.Bold)
                    }
                    if (mediaState.aiSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(mediaState.aiSummary, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }

            item { SectionHeader("YouTube History & Favorites") }

            if (ytHistory.isEmpty()) {
                item {
                    EmptyStateCard(title = "No YouTube sessions yet", description = "Search above or tap a curated topic chip to log playback history.")
                }
            } else {
                items(ytHistory, key = { it.id }) { item ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { webViewRef?.loadUrl(item.uriOrVideoId) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.toggleMediaFavorite(item.id, !item.favorite) }) {
                                Icon(
                                    if (item.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (item.favorite) MikasaCrimson else TextSecondary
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
fun Media3PlayerScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val historyState by viewModel.mediaHistory.collectAsStateWithLifecycle()
    val mediaItems = (historyState as? UiState.Success)?.data.orEmpty().filter { it.sourceType != "YOUTUBE" }

    var activeUri by remember {
        mutableStateOf(
            mediaState.activeUriOrId.ifBlank {
                "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
            }
        )
    }
    var activeTitle by remember {
        mutableStateOf(mediaState.activeTitle.ifBlank { "Sample Authorized Stream (For Bigger Blazes)" })
    }
    var customStreamUrl by remember { mutableStateOf("") }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(activeUri)))
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            activeUri = uri.toString()
            activeTitle = "Local Media (${uri.lastPathSegment ?: "Video"})"
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.play()
            viewModel.selectActiveMedia(activeTitle, "MEDIA3_LOCAL", uri.toString())
        }
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            activeUri = uri.toString()
            activeTitle = "Local Audio (${uri.lastPathSegment ?: "Audio"})"
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.play()
            viewModel.selectActiveMedia(activeTitle, "MEDIA3_LOCAL", uri.toString())
        }
    }

    CosmicBackdrop(accentColor = AmberSignal) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Universal Media3 Engine", activeTitle)
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(AmberSignal.copy(alpha = 0.7f), ElectricCyan.copy(alpha = 0.6f)))),
                    color = CharcoalElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(235.dp)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                            }
                        }
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                        FilterChip(
                            selected = playbackSpeed == spd,
                            onClick = {
                                playbackSpeed = spd
                                exoPlayer.setPlaybackSpeed(spd)
                            },
                            label = { Text("${spd}x") }
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("media3_pick_video_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Video", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("media3_pick_audio_button")
                    ) {
                        Text("Pick Audio", color = TextPrimary)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customStreamUrl,
                        onValueChange = { customStreamUrl = it },
                        placeholder = { Text("Authorized HTTPS media URL...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (customStreamUrl.startsWith("https://")) {
                                activeUri = customStreamUrl
                                activeTitle = "Remote Stream"
                                exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(customStreamUrl)))
                                exoPlayer.prepare()
                                exoPlayer.play()
                                viewModel.selectActiveMedia(activeTitle, "MEDIA3_REMOTE", customStreamUrl)
                            }
                        },
                        modifier = Modifier.height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play URL")
                    }
                }
            }

            item { SectionHeader("Playback History") }

            if (mediaItems.isEmpty()) {
                item {
                    EmptyStateCard(title = "No Media3 history yet", description = "Pick a local video/audio file or play an authorized HTTPS stream.")
                }
            } else {
                items(mediaItems, key = { it.id }) { item ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = AmberSignal.copy(alpha = 0.5f),
                        onClick = {
                            activeUri = item.uriOrVideoId
                            activeTitle = item.title
                            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(item.uriOrVideoId)))
                            exoPlayer.prepare()
                            exoPlayer.play()
                        }
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(item.sourceType, style = MaterialTheme.typography.labelSmall, color = AmberSignal)
                    }
                }
            }
        }
    }
}

@Composable
fun LiveVoiceScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val charactersState by viewModel.characters.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceEngine.status.collectAsStateWithLifecycle()
    val aiStream by viewModel.aiStreamState.collectAsStateWithLifecycle()

    val companion = remember(profileState, charactersState) { viewModel.activeCompanion() }
    val compAccent = companionAccentColor(companion.id)
    val langTag = (profileState as? UiState.Success)?.data?.preferredLanguage ?: "en-US"

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        if (granted) {
            viewModel.voiceEngine.startListening(langTag) { spoken ->
                viewModel.sendChatMessage(spoken, speakAloud = true)
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val micRing by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "micRingVal"
    )

    val languages = listOf(
        "en-US" to "English",
        "bn-BD" to "Bangla",
        "ja-JP" to "Japanese",
        "hi-IN" to "Hindi",
        "ar-SA" to "Arabic"
    )

    CosmicBackdrop(accentColor = if (voiceStatus.listening) ElectricCyan else CyberViolet) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("LIVE VOICE ENGINE", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(languages) { (tag, label) ->
                        FilterChip(
                            selected = langTag == tag,
                            onClick = { viewModel.updateLanguage(tag) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            CompanionAvatarStage(
                companion = companion,
                emotion = when {
                    voiceStatus.listening -> CompanionEmotion.LISTENING
                    voiceStatus.speaking -> CompanionEmotion.SPEAKING
                    else -> aiStream.emotion
                },
                isSpeaking = voiceStatus.speaking,
                isListening = voiceStatus.listening,
                size = 152.dp,
                onSwitchCompanion = { viewModel.switchCompanion(it) }
            )

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (voiceStatus.listening) ElectricCyan else compAccent
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = if (voiceStatus.listening) ElectricCyan else compAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            voiceStatus.listening -> "Listening ($langTag)..."
                            voiceStatus.speaking -> "${companion.name} is speaking..."
                            aiStream.isStreaming -> "${companion.name} is composing reply..."
                            else -> "Tap the orb below to speak with ${companion.name}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                if (voiceStatus.partialTranscript.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("You: \"${voiceStatus.partialTranscript}\"", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                }
                if (aiStream.streamingText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(aiStream.streamingText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                if (!voiceStatus.error.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(voiceStatus.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MikasaCrimson)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (voiceStatus.listening || voiceStatus.speaking) {
                        val ringColor = if (voiceStatus.listening) MikasaCrimson else NeonEmerald
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = ringColor.copy(alpha = 0.28f),
                                radius = (size.minDimension / 2.2f) * micRing
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (voiceStatus.listening) MikasaCrimson else ElectricCyan,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(74.dp)
                            .testTag("voice_mic_toggle_button")
                            .clickable {
                                if (voiceStatus.listening) {
                                    viewModel.voiceEngine.stopListening()
                                } else if (micGranted) {
                                    viewModel.voiceEngine.startListening(langTag) { spoken ->
                                        viewModel.sendChatMessage(spoken, speakAloud = true)
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceStatus.listening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (voiceStatus.listening) "Stop listening" else "Start voice",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                if (voiceStatus.speaking) {
                    OutlinedButton(
                        onClick = { viewModel.voiceEngine.stopSpeaking() },
                        modifier = Modifier.testTag("voice_stop_tts_button")
                    ) {
                        Text("Stop Voice", color = MikasaCrimson)
                    }
                }
            }
        }
    }
}
