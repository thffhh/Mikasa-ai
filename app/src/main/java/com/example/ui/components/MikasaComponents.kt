package com.example.ui.components

import android.os.Build
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import org.json.JSONObject

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppOperatingMode
import com.example.data.model.CharacterProfile
import com.example.data.model.CompanionEmotion
import com.example.data.model.PendingConfirmationAction
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ErenAzure
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.MikasaCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CosmicBackdrop(
    accentColor: Color = ElectricCyan,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(550),
        label = "cosmicBackdropAccent"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                // Top atmospheric companion nebula
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedAccent.copy(alpha = 0.14f),
                            CyberViolet.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.09f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.78f, size.height * 0.09f)
                )
                // Bottom-left deep cyan aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.85f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.12f, size.height * 0.85f)
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = GlassBorder,
    containerColor: Color = CharcoalElevated.copy(alpha = 0.90f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.65f),
            GlassHighlight.copy(alpha = 0.25f),
            accentColor.copy(alpha = 0.20f)
        )
    )
    val baseModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Card(
        modifier = baseModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderBrush),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

private fun escapeHtmlAttribute(value: String): String = value
    .replace("&", "&amp;")
    .replace("\"", "&quot;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")

private fun buildModelViewerHtml(modelUrl: String, modelName: String, animationName: String): String {
    val escapedUrl = escapeHtmlAttribute(modelUrl)
    val escapedName = escapeHtmlAttribute(modelName)
    val animationAttribute = animationName.takeIf { it.isNotBlank() }
        ?.let { "animation-name=\"${escapeHtmlAttribute(it)}\"" }
        .orEmpty()
    return """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <style>
            html,body{margin:0;width:100%;height:100%;overflow:hidden;background:transparent}
            model-viewer{display:block;width:100%;height:100%;background:transparent;--poster-color:transparent}
          </style>
          <script type="module" src="https://ajax.googleapis.com/ajax/libs/model-viewer/4.4.0/model-viewer.min.js"></script>
        </head>
        <body>
          <model-viewer src="$escapedUrl" alt="$escapedName 3D companion"
            $animationAttribute camera-controls auto-rotate rotation-per-second="18deg"
            interaction-prompt="none" shadow-intensity="0.8" autoplay loading="eager"></model-viewer>
        </body>
        </html>
    """.trimIndent()
}

@Composable
private fun CompanionModelViewer(
    modelUrl: String,
    modelName: String,
    animationName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val assetLoader = remember(context) {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }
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

    val safeModelUrl = modelUrl.trim().takeIf {
        it.startsWith("https://", ignoreCase = true) &&
            android.net.Uri.parse(it).host?.isNotBlank() == true &&
            android.net.Uri.parse(it).userInfo == null
    }

    if (safeModelUrl != null) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        settings.safeBrowsingEnabled = true
                    }
                    webViewClient = object : WebViewClientCompat() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest
                        ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)
                    }
                    tag = "$safeModelUrl|$modelName"
                    setTag(android.R.id.content, animationName)
                    loadDataWithBaseURL(
                        "https://appassets.androidplatform.net/",
                        buildModelViewerHtml(safeModelUrl, modelName, animationName),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            },
            update = { view ->
                val modelKey = "$safeModelUrl|$modelName"
                if (view.tag != modelKey) {
                    view.tag = modelKey
                    view.setTag(android.R.id.content, animationName)
                    view.loadDataWithBaseURL(
                        "https://appassets.androidplatform.net/",
                        buildModelViewerHtml(safeModelUrl, modelName, animationName),
                        "text/html",
                        "UTF-8",
                        null
                    )
                } else if (view.getTag(android.R.id.content) != animationName) {
                    view.setTag(android.R.id.content, animationName)
                    val quotedAnimation = JSONObject.quote(animationName)
                    view.evaluateJavascript(
                        "(function(){const m=document.querySelector('model-viewer');if(m){if($quotedAnimation){m.setAttribute('animation-name',$quotedAnimation);}else{m.removeAttribute('animation-name');}m.play();}})();",
                        null
                    )
                }
            }
        )
    }
}

@Composable
fun CompanionAvatarStage(
    companion: CharacterProfile,
    emotion: CompanionEmotion,
    isSpeaking: Boolean,
    isListening: Boolean,
    size: Dp = 112.dp,
    onSwitchCompanion: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEren = companion.id.equals("eren", ignoreCase = true)
    val bundledModelUrl = remember(context, companion.id) {
        runCatching {
            context.assets.open("characters/${companion.id}.glb").use { }
            "https://appassets.androidplatform.net/assets/characters/${companion.id}.glb"
        }.getOrNull()
    }
    val stageModelUrl = companion.avatarModelUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
        ?: bundledModelUrl
    val activeAnimationName = when {
        isSpeaking -> companion.speakingAnimationName.ifBlank { companion.idleAnimationName }
        isListening -> companion.listeningAnimationName.ifBlank { companion.idleAnimationName }
        emotion == CompanionEmotion.THINKING || emotion == CompanionEmotion.ANALYTICAL ->
            companion.thinkingAnimationName.ifBlank { companion.idleAnimationName }
        else -> companion.idleAnimationName
    }
    val baseAccent by animateColorAsState(
        targetValue = when {
            isSpeaking -> NeonEmerald
            isListening -> ElectricCyan
            emotion == CompanionEmotion.EXCITED -> MikasaCrimson
            emotion == CompanionEmotion.THINKING || emotion == CompanionEmotion.ANALYTICAL -> ErenAzure
            isEren -> ErenAzure
            else -> MikasaCrimson
        },
        animationSpec = tween(350),
        label = "avatarAccent"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "avatarPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSpeaking || isListening) 750 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseVal"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(size + 36.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerRadius = (this.size.minDimension / 2f) - 4f
                val innerRadius = outerRadius * 0.84f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(baseAccent.copy(alpha = 0.34f + 0.16f * pulse), Color.Transparent),
                        center = center,
                        radius = outerRadius
                    ),
                    radius = outerRadius,
                    center = center
                )

                // Outer orbital HUD ring
                drawArc(
                    color = baseAccent.copy(alpha = 0.9f),
                    startAngle = orbitAngle,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ElectricCyan.copy(alpha = 0.65f),
                    startAngle = orbitAngle + 180f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                )

                // Counter-rotating inner precision arc
                drawArc(
                    color = CyberViolet.copy(alpha = 0.55f),
                    startAngle = -orbitAngle * 1.4f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = Size(innerRadius * 2f, innerRadius * 2f),
                    style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                )

                // Calibration HUD ticks
                for (i in 0 until 12) {
                    val deg = i * 30f + (orbitAngle * 0.25f)
                    val rad = deg * (PI / 180.0)
                    val p1 = Offset(
                        center.x + (outerRadius - 5f) * cos(rad).toFloat(),
                        center.y + (outerRadius - 5f) * sin(rad).toFloat()
                    )
                    val p2 = Offset(
                        center.x + (outerRadius - 1f) * cos(rad).toFloat(),
                        center.y + (outerRadius - 1f) * sin(rad).toFloat()
                    )
                    drawLine(
                        color = baseAccent.copy(alpha = if (i % 3 == 0) 0.7f else 0.25f),
                        start = p1,
                        end = p2,
                        strokeWidth = 1.8f
                    )
                }
            }

            Box(
                modifier = Modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                if (stageModelUrl != null) {
                    CompanionModelViewer(
                        modelUrl = stageModelUrl,
                        modelName = companion.name,
                        animationName = activeAnimationName,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "3D model pending",
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
                shape = RoundedCornerShape(50),
                color = ObsidianVoid.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, baseAccent.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isSpeaking || isListening) {
                        AudioWaveBars(color = baseAccent, phase = pulse)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(baseAccent)
                        )
                    }
                    Text(
                        text = when {
                            isSpeaking -> "Speaking"
                            isListening -> "Listening"
                            else -> emotion.label
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = baseAccent
                    )
                }
            }
        }

        if (onSwitchCompanion != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = CharcoalSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompanionPill(
                        name = "Mikasa",
                        avatarRes = R.drawable.img_mikasa_avatar,
                        selected = !isEren,
                        accent = MikasaCrimson,
                        tag = "switch_mikasa_button",
                        onClick = { onSwitchCompanion("mikasa") }
                    )
                    CompanionPill(
                        name = "Eren",
                        avatarRes = R.drawable.img_eren_avatar,
                        selected = isEren,
                        accent = ErenAzure,
                        tag = "switch_eren_button",
                        onClick = { onSwitchCompanion("eren") }
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioWaveBars(color: Color, phase: Float) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val heights = listOf(
            4.dp + (8.dp * phase),
            12.dp - (6.dp * phase),
            6.dp + (6.dp * (1f - phase))
        )
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun CompanionPill(
    name: String,
    avatarRes: Int,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .testTag(tag)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) accent.copy(alpha = 0.24f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.85f)) else null
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(id = avatarRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}

@Composable
fun TelemetryGaugeRing(
    label: String,
    valueText: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f),
        label = "gaugeRing"
    )
    GlassCard(
        modifier = modifier.width(126.dp),
        accentColor = accent.copy(alpha = 0.65f),
        containerColor = ObsidianDeep.copy(alpha = 0.88f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 4.dp.toPx()
                    drawArc(
                        color = accent.copy(alpha = 0.16f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                Text(
                    valueText,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ModeBadge(mode: AppOperatingMode) {
    val color = when (mode) {
        AppOperatingMode.VIRTUAL -> ElectricCyan
        AppOperatingMode.CONNECTED -> NeonEmerald
        AppOperatingMode.NATIVE -> AmberSignal
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = mode.badge,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ElectricCyan.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector = Icons.Rounded.AutoAwesome,
    title: String,
    description: String
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = ElectricCyan.copy(alpha = 0.45f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = ElectricCyan.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = ElectricCyan)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun ConfirmationActionDialog(
    action: PendingConfirmationAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalElevated,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Security confirmation",
                tint = AmberSignal
            )
        },
        title = {
            Text(action.title, color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Text(
                        text = "Target: ${action.targetLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = action.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = "MIKASA never performs external launches or sends messages without your explicit confirmation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_pending_action_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
            ) {
                Text("Confirm & Execute", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_pending_action_button")
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
