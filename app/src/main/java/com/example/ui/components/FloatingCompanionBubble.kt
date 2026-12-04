package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.companionAccentColor
import com.example.ui.viewmodel.MikasaViewModel
import kotlin.math.roundToInt

@Composable
fun FloatingCompanionBubble(
    viewModel: MikasaViewModel,
    onOpenChat: () -> Unit
) {
    val density = LocalDensity.current
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val charactersState by viewModel.characters.collectAsStateWithLifecycle()
    val aiStream by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceEngine.status.collectAsStateWithLifecycle()
    val companion = remember(profileState, charactersState) { viewModel.activeCompanion() }
    val compAccent = companionAccentColor(companion.id)

    var offsetX by remember { mutableFloatStateOf(280f) }
    var offsetY by remember { mutableFloatStateOf(520f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            shape = CircleShape,
            color = ObsidianVoid,
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(compAccent, compAccent.copy(alpha = 0.24f)))),
            shadowElevation = 12.dp,
            modifier = Modifier
                .offset {
                    with(density) { IntOffset(offsetX.dp.roundToPx(), offsetY.dp.roundToPx()) }
                }
                .size(62.dp)
                .testTag("in_app_floating_companion_bubble")
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x / density.density).coerceIn(12f, 360f)
                        offsetY = (offsetY + dragAmount.y / density.density).coerceIn(60f, 680f)
                    }
                }
                .clickable { onOpenChat() }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                EnergyCircle(
                    companionId = companion.id,
                    emotion = aiStream.emotion,
                    isSpeaking = voiceStatus.speaking,
                    isListening = voiceStatus.listening,
                    size = 54.dp,
                    animate = false
                )
            }
        }
    }
}
