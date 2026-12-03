package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.model.CharacterProfile
import com.example.data.model.DefaultCompanions
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MikasaViewModel
import org.json.JSONObject

private data class CharacterAnimationChoice(val label: String, val clip: String)

private fun safeGlbUrl(value: String): String? {
    val uri = runCatching { android.net.Uri.parse(value.trim()) }.getOrNull() ?: return null
    return value.trim().takeIf {
        it.length <= 2048 &&
            it.startsWith("https://", ignoreCase = true) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null
    }
}

private fun characterViewerHtml(modelUrl: String, name: String, animation: String): String {
    val src = JSONObject.quote(modelUrl)
    val alt = JSONObject.quote("$name original 3D companion")
    val clip = JSONObject.quote(animation)
    return """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <style>
            html,body{margin:0;width:100%;height:100%;overflow:hidden;background:#08090f}
            model-viewer{width:100%;height:100%;display:block;background:radial-gradient(ellipse at 50% 42%,#222338 0%,#0b0c15 62%,#08090f 100%);--poster-color:transparent}
          </style>
          <script type="module" src="https://ajax.googleapis.com/ajax/libs/model-viewer/4.4.0/model-viewer.min.js"></script>
        </head>
        <body>
          <model-viewer id="companion" src=${src} alt=${alt}
            camera-controls touch-action="pan-y" interaction-prompt="none"
            camera-orbit="0deg 74deg 3.2m" min-camera-orbit="auto 35deg auto"
            max-camera-orbit="auto 110deg auto" field-of-view="28deg"
            shadow-intensity="0.9" exposure="1.05" environment-image="neutral"
            autoplay auto-rotate rotation-per-second="8deg" loading="eager"></model-viewer>
          <script>
            const viewer=document.getElementById('companion');
            const clip=${clip};
            viewer.addEventListener('load',()=>{
              if(clip){viewer.animationName=clip;viewer.play();}
            });
          </script>
        </body>
        </html>
    """.trimIndent()
}

@Composable
private fun FullscreenGlbViewport(
    character: CharacterProfile,
    animationName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val url = safeGlbUrl(character.avatarModelUrl)
    if (url == null) {
        Box(
            modifier = modifier.background(Color(0xFF08090F)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Original 3D model not published yet", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Upload the generated " + character.name + " GLB from Admin → Character Studio. No portrait or fake 3D placeholder is shown here.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        return
    }

    key(url, character.name, animationName) {
        var webView by remember { mutableStateOf<WebView?>(null) }
        DisposableEffect(Unit) {
            onDispose {
                webView?.apply {
                    stopLoading()
                    onPause()
                    removeAllViews()
                    destroy()
                }
                webView = null
            }
        }
        AndroidView(
            modifier = modifier.background(Color(0xFF08090F)),
            factory = {
                WebView(context).apply {
                    setBackgroundColor(AndroidColor.rgb(8, 9, 15))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    if (android.os.Build.VERSION.SDK_INT >= 26) settings.safeBrowsingEnabled = true
                    webViewClient = WebViewClient()
                    loadDataWithBaseURL(
                        "https://modelviewer.dev/",
                        characterViewerHtml(url, character.name, animationName),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webView = this
                }
            }
        )
    }
}

@Composable
fun CharacterStudioScreen(
    viewModel: MikasaViewModel,
    onOpenAdmin: () -> Unit
) {
    val characterState by viewModel.characters.collectAsStateWithLifecycle()
    val characters = (characterState as? UiState.Success)?.data
        ?: listOf(DefaultCompanions.mikasa, DefaultCompanions.eren)
    var selectedId by remember { mutableStateOf(viewModel.activeCompanion().id) }
    val selected = characters.firstOrNull { it.id == selectedId && it.enabled }
        ?: characters.firstOrNull { it.enabled }
        ?: DefaultCompanions.mikasa

    val clips = listOfNotNull(
        selected.idleAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Idle", it) },
        selected.listeningAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Listening", it) },
        selected.thinkingAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Thinking", it) },
        selected.speakingAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Speaking", it) }
    )
    var selectedClip by remember(selected.id, selected.version) {
        mutableStateOf(clips.firstOrNull()?.clip.orEmpty())
    }

    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianVoid).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            characters.filter { it.enabled }.forEach { profile ->
                FilterChip(
                    selected = profile.id == selected.id,
                    onClick = {
                        selectedId = profile.id
                        viewModel.switchCompanion(profile.id)
                    },
                    label = { Text(profile.name) }
                )
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = onOpenAdmin) { Text("Admin Studio") }
        }

        FullscreenGlbViewport(
            character = selected,
            animationName = selectedClip,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )

        Text(
            text = if (safeGlbUrl(selected.avatarModelUrl) != null) "3D model loaded from published GLB" else "3D model setup required",
            color = if (safeGlbUrl(selected.avatarModelUrl) != null) Color(0xFF65D6A6) else Color(0xFFFFC66D),
            style = MaterialTheme.typography.labelMedium
        )

        if (clips.isNotEmpty()) {
            Text("Available rig animations", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                clips.forEach { choice ->
                    FilterChip(
                        selected = selectedClip == choice.clip,
                        onClick = { selectedClip = choice.clip },
                        label = { Text(choice.label) }
                    )
                }
            }
        } else {
            Text(
                "Animation controls appear after a rigged GLB with named clips is published. Required clips: Idle_Breathing, Listening, Thinking, Speaking, Happy, Sad, Surprised, Wave, Nod, Walk, Sleep.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(
            "Attention, facial expressions, body language and lip sync only activate when the published model contains matching eye/head rig controls, facial morph targets, visemes and animation clips. Unsupported controls are not simulated.",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
