package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.MediaUtils
import com.example.core.UiState
import kotlinx.coroutines.launch
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErenAzure
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.companionAccentColor
import com.example.ui.viewmodel.MikasaViewModel

@Composable
fun ChatScreen(viewModel: MikasaViewModel) {
    val context = LocalContext.current
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val charactersState by viewModel.characters.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messagesState by viewModel.messages.collectAsStateWithLifecycle()
    val aiStream by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceEngine.status.collectAsStateWithLifecycle()

    val companion = remember(profileState, charactersState) { viewModel.activeCompanion() }
    val activeAccent = companionAccentColor(companion.id)
    val langTag = (profileState as? UiState.Success)?.data?.preferredLanguage ?: "en-US"
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val listState = rememberLazyListState()

    val starterPrompts = remember(companion.id) {
        listOf(
            "Check my battery, RAM & storage",
            "Open a Virtual Browser window",
            "Create task: Review Android 11 architecture",
            "Search Jetpack Compose tutorials on YouTube"
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.decodeSampledSoftwareBitmap(context, uri, maxDimPx = 1280)
                    .onSuccess { bmp -> selectedBitmap = bmp }
                    .onFailure { err ->
                        viewModel.reportBanner(err.localizedMessage ?: "Failed to load selected photo.")
                    }
            }
        }
    }

    LaunchedEffect(messages.size, aiStream.streamingText.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    CosmicBackdrop(accentColor = activeAccent) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Companion Header + Switcher
            Surface(
                color = CharcoalElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            com.example.ui.components.EnergyCircle(
                                companionId = companion.id,
                                emotion = aiStream.emotion,
                                isSpeaking = voiceStatus.speaking,
                                isListening = voiceStatus.listening,
                                size = 44.dp,
                                animate = false
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(companion.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(NeonEmerald)
                                    )
                                    Text(
                                        "${aiStream.emotion.label} · ${companion.gender}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activeAccent
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier
                                    .testTag("chat_switch_mikasa")
                                    .clip(RoundedCornerShape(50))
                                    .clickable { viewModel.switchCompanion("mikasa") },
                                color = if (companion.id != "eren") MikasaCrimson.copy(alpha = 0.25f) else CharcoalCard,
                                border = BorderStroke(1.dp, if (companion.id != "eren") MikasaCrimson else GlassBorder)
                            ) {
                                Text("Mikasa", style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Surface(
                                modifier = Modifier
                                    .testTag("chat_switch_eren")
                                    .clip(RoundedCornerShape(50))
                                    .clickable { viewModel.switchCompanion("eren") },
                                color = if (companion.id == "eren") ErenAzure.copy(alpha = 0.25f) else CharcoalCard,
                                border = BorderStroke(1.dp, if (companion.id == "eren") ErenAzure else GlassBorder)
                            ) {
                                Text("Eren", style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            IconButton(
                                onClick = { viewModel.startNewConversation() },
                                modifier = Modifier.testTag("new_chat_button")
                            ) {
                                Icon(Icons.Rounded.AddComment, contentDescription = "New chat", tint = ElectricCyan)
                            }
                        }
                    }

                    if (conversations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(conversations) { conv ->
                                val selected = conv.id == activeConvId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ElectricCyan.copy(alpha = 0.2f) else ObsidianDeep,
                                    border = BorderStroke(1.dp, if (selected) ElectricCyan else GlassBorder),
                                    modifier = Modifier.clickable { viewModel.selectConversation(conv.id) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp)
                                    ) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) ElectricCyan else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 140.dp)
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteConversation(conv.id) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete thread",
                                                tint = TextMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = ObsidianVoid.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Privacy notice: text, recent chat context and selected companion memories are sent securely to OpenAI to generate replies. Avoid sharing passwords or highly sensitive information.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            // Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && !aiStream.isStreaming) {
                    item {
                        EmptyStateCard(
                            title = "Connected to ${companion.name}",
                            description = "Ask anything, attach photos for visual Q&A, or trigger device & workspace tools naturally."
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("TRY A COMMAND", style = MaterialTheme.typography.labelSmall, color = activeAccent)
                            starterPrompts.forEach { prompt ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CharcoalElevated.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { viewModel.sendChatMessage(prompt) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = activeAccent, modifier = Modifier.size(18.dp))
                                        Text(prompt, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    val accent = companionAccentColor(msg.companionId)
                    val bubbleShape = if (isUser) {
                        RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                    } else {
                        RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            shape = bubbleShape,
                            color = if (isUser) ElectricCyan.copy(alpha = 0.16f) else CharcoalElevated.copy(alpha = 0.94f),
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    if (isUser) listOf(ElectricCyan.copy(alpha = 0.7f), GlassBorder)
                                    else listOf(accent.copy(alpha = 0.7f), GlassBorder)
                                )
                            ),
                            modifier = Modifier.widthIn(max = 330.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!isUser) {
                                            com.example.ui.components.EnergyCircle(
                                                companionId = msg.companionId,
                                                emotion = com.example.data.model.CompanionEmotion.NEUTRAL,
                                                isSpeaking = false,
                                                isListening = false,
                                                size = 18.dp,
                                                animate = false
                                            )
                                        }
                                        Text(
                                            text = if (isUser) "You" else msg.companionId.replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isUser) ElectricCyan else accent
                                        )
                                    }
                                    if (!isUser) {
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    viewModel.voiceEngine.speak(
                                                        msg.content,
                                                        langTag,
                                                        companion.voicePitch.toFloat(),
                                                        companion.voiceRate.toFloat()
                                                    )
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = "Read aloud",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    viewModel.addMemory(
                                                        companionId = msg.companionId,
                                                        title = msg.content.take(40),
                                                        content = msg.content,
                                                        source = "Chat Highlight"
                                                    )
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.BookmarkAdd,
                                                    contentDescription = "Save to memory",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (!msg.attachmentLabel.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "[Attached: ${msg.attachmentLabel}]",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                if (aiStream.isStreaming) {
                    item {
                        GlassCard(
                            modifier = Modifier.widthIn(max = 330.dp),
                            accentColor = activeAccent
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = activeAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${companion.name} is composing...", style = MaterialTheme.typography.labelSmall, color = activeAccent)
                            }
                            if (aiStream.streamingText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(aiStream.streamingText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }
                    }
                }

                if (!aiStream.errorMessage.isNullOrBlank()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = MikasaCrimson) {
                            Text("AI Error", style = MaterialTheme.typography.labelMedium, color = MikasaCrimson)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(aiStream.errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }

            // Floating Composer Dock
            Surface(
                color = CharcoalElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, GlassBorder),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    selectedBitmap?.let { bmp ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected image",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Image ready for Gemini analysis", style = MaterialTheme.typography.bodySmall, color = ElectricCyan, modifier = Modifier.weight(1f))
                            IconButton(onClick = { selectedBitmap = null }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove image", tint = TextSecondary)
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CharcoalCard,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.testTag("chat_attach_photo_button")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = "Pick photo", tint = ElectricCyan)
                            }
                        }
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Message ${companion.name}...", color = TextMuted) },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (!aiStream.isStreaming && (inputText.isNotBlank() || selectedBitmap != null)) {
                                    val textToSend = inputText
                                    val bmpToSend = selectedBitmap
                                    inputText = ""
                                    selectedBitmap = null
                                    viewModel.sendChatMessage(
                                        userText = textToSend,
                                        attachmentBitmap = bmpToSend,
                                        attachmentLabel = if (bmpToSend != null) "Photo" else null
                                    )
                                }
                            }),
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = activeAccent,
                                unfocusedBorderColor = GlassBorder,
                                focusedContainerColor = ObsidianDeep,
                                unfocusedContainerColor = ObsidianDeep,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )
                        Surface(
                            shape = CircleShape,
                            color = activeAccent,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("chat_send_button")
                                .clickable(enabled = !aiStream.isStreaming) {
                                    val textToSend = inputText
                                    val bmpToSend = selectedBitmap
                                    inputText = ""
                                    selectedBitmap = null
                                    viewModel.sendChatMessage(
                                        userText = textToSend,
                                        attachmentBitmap = bmpToSend,
                                        attachmentLabel = if (bmpToSend != null) "Photo" else null
                                    )
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = ObsidianVoid)
                            }
                        }
                    }
                }
            }
        }
    }
}
