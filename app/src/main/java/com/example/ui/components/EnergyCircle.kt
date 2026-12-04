package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CompanionEmotion
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErenAzure
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import kotlin.math.min

@Composable
fun EnergyCircle(
    companionId: String,
    emotion: CompanionEmotion,
    isSpeaking: Boolean,
    isListening: Boolean,
    size: Dp,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    val accent = if (companionId.equals("eren", true)) ErenAzure else MikasaCrimson
    val energy = when {
        isSpeaking -> NeonEmerald
        isListening -> ElectricCyan
        emotion == CompanionEmotion.THINKING || emotion == CompanionEmotion.ANALYTICAL -> Color(0xFFB58CFF)
        emotion == CompanionEmotion.EXCITED -> Color(0xFFFFB454)
        else -> accent
    }
    val pulse = if (animate) {
        val transition = rememberInfiniteTransition(label = "energyCircle")
        transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isSpeaking) 650 else 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "energyPulse"
        ).value
    } else 1f
    val rotation = if (animate) {
        val transition = rememberInfiniteTransition(label = "energyRotation")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isListening) 2400 else 6500, easing = androidx.compose.animation.core.LinearEasing)
            ),
            label = "energyRotationValue"
        ).value
    } else 0f
    Canvas(modifier = modifier.size(size).testTag("companion_energy_circle")) {
        val radius = min(this.size.width, this.size.height) / 2f
        val center = this.center
        val scale = pulse
        drawCircle(
            brush = Brush.radialGradient(
                listOf(energy.copy(alpha = 0.34f), energy.copy(alpha = 0.10f), Color.Transparent),
                center = center,
                radius = radius * 0.98f
            ),
            radius = radius * 0.98f
        )
        drawCircle(
            color = energy.copy(alpha = 0.24f),
            radius = radius * 0.72f * scale,
            style = Stroke(width = radius * 0.12f)
        )
        drawArc(
            color = energy.copy(alpha = 0.95f),
            startAngle = if (animate) rotation else -90f,
            sweepAngle = 248f,
            useCenter = false,
            style = Stroke(width = radius * 0.075f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - radius * 0.77f, center.y - radius * 0.77f),
            size = androidx.compose.ui.geometry.Size(radius * 1.54f, radius * 1.54f)
        )
        drawArc(
            color = accent.copy(alpha = 0.78f),
            startAngle = if (animate) -rotation * 0.55f else 145f,
            sweepAngle = 118f,
            useCenter = false,
            style = Stroke(width = radius * 0.045f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            topLeft = androidx.compose.ui.geometry.Offset(center.x - radius * 0.57f, center.y - radius * 0.57f),
            size = androidx.compose.ui.geometry.Size(radius * 1.14f, radius * 1.14f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.92f), energy.copy(alpha = 0.88f), energy.copy(alpha = 0.22f)),
                center = androidx.compose.ui.geometry.Offset(center.x - radius * 0.12f, center.y - radius * 0.16f),
                radius = radius * 0.48f
            ),
            radius = radius * 0.38f * scale,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = radius * 0.055f,
            center = androidx.compose.ui.geometry.Offset(center.x - radius * 0.16f, center.y - radius * 0.18f)
        )
    }
}
