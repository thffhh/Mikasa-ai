package com.example.ui.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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

private fun bundledGlbUrl(context: Context, characterId: String): String? = runCatching {
    context.assets.open("characters/$characterId.glb").use { }
    "https://appassets.androidplatform.net/assets/characters/$characterId.glb"
}.getOrNull()

private fun bundledWardrobeUrl(context: Context, assetName: String): String? = runCatching {
    require(assetName.matches(Regex("[a-z0-9_]+\\.glb")))
    context.assets.open("wardrobe/$assetName").use { }
    "https://appassets.androidplatform.net/assets/wardrobe/$assetName"
}.getOrNull()

private fun characterViewerHtml(modelUrl: String): String {
    val modelUrlJson = JSONObject.quote(modelUrl)
    val html = """
        <!doctype html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <style>
            html,body,#stage{margin:0;width:100%;height:100%;overflow:hidden;background:#08090f}
            #stage{position:relative}
            #scene{display:block;width:100%;height:100%}
            #load{position:absolute;inset:0;display:grid;place-items:center;color:#dbe4ff;font:14px sans-serif;background:radial-gradient(ellipse at 50% 42%,#222338 0%,#0b0c15 62%,#08090f 100%)}
            #load.error{color:#ffbd9d}
          </style>
          <script type="importmap">
            {"imports":{"three":"https://cdn.jsdelivr.net/npm/three@0.170.0/build/three.module.js"}}
          </script>
        </head>
        <body>
          <div id="stage"><div id="load">Loading original 3D character…</div><canvas id="scene"></canvas></div>
          <script type="module">
            import * as THREE from 'three';
            import { GLTFLoader } from 'https://cdn.jsdelivr.net/npm/three@0.170.0/examples/jsm/loaders/GLTFLoader.js';
            import { OrbitControls } from 'https://cdn.jsdelivr.net/npm/three@0.170.0/examples/jsm/controls/OrbitControls.js';

            const MODEL_URL = __MODEL_URL__;
            const canvas = document.getElementById('scene');
            const status = document.getElementById('load');
            const scene = new THREE.Scene();
            scene.background = new THREE.Color(0x08090f);
            const camera = new THREE.PerspectiveCamera(32, 1, 0.05, 100);
            camera.position.set(0, 1.35, 3.55);
            const renderer = new THREE.WebGLRenderer({canvas, antialias:true, alpha:false, powerPreference:'low-power'});
            renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
            renderer.outputColorSpace = THREE.SRGBColorSpace;
            renderer.toneMapping = THREE.ACESFilmicToneMapping;
            renderer.toneMappingExposure = 1.05;
            renderer.shadowMap.enabled = true;
            renderer.shadowMap.type = THREE.PCFSoftShadowMap;
            scene.add(new THREE.HemisphereLight(0xcbdcff, 0x171522, 2.0));
            const keyLight = new THREE.DirectionalLight(0xffe5d0, 3.0);
            keyLight.position.set(3, 5, 4);
            keyLight.castShadow = true;
            scene.add(keyLight);
            const rimLight = new THREE.DirectionalLight(0x7a8cff, 1.8);
            rimLight.position.set(-3, 2, -3);
            scene.add(rimLight);

            const floor = new THREE.Mesh(
              new THREE.CircleGeometry(2.8, 48),
              new THREE.MeshStandardMaterial({color:0x151725, roughness:0.92, metalness:0.02})
            );
            floor.rotation.x = -Math.PI/2;
            floor.position.y = -0.015;
            floor.receiveShadow = true;
            scene.add(floor);

            const controls = new OrbitControls(camera, renderer.domElement);
            controls.target.set(0, 0.95, 0);
            controls.enableDamping = true;
            controls.dampingFactor = 0.06;
            controls.minDistance = 1.8;
            controls.maxDistance = 5.5;
            controls.maxPolarAngle = Math.PI * 0.49;
            controls.minPolarAngle = Math.PI * 0.18;

            let companion = null, mixer = null, clips = [], activeAction = null;
            let outfitRoot = null;
            let eyeLeft = null, eyeRight = null, headBone = null;
            let gazeX = 0, gazeY = 0;
            const clock = new THREE.Clock();

            function resize() {
              const w = Math.max(1, canvas.clientWidth), h = Math.max(1, canvas.clientHeight);
              camera.aspect = w / h;
              camera.updateProjectionMatrix();
              renderer.setSize(w, h, false);
            }
            window.addEventListener('resize', resize);

            function morphMeshes() {
              const list = [];
              if (companion) companion.traverse(node => {
                if (node.isMesh && node.morphTargetDictionary && node.morphTargetInfluences) list.push(node);
              });
              return list;
            }
            function setMorph(name, value) {
              morphMeshes().forEach(mesh => {
                const index = mesh.morphTargetDictionary[name];
                if (index !== undefined) mesh.morphTargetInfluences[index] = value;
              });
            }
            function clearFace() {
              morphMeshes().forEach(mesh => mesh.morphTargetInfluences.fill(0));
            }

            window.playClip = name => {
              if (!mixer) return false;
              const clip = clips.find(item => item.name.toLowerCase() === String(name).toLowerCase());
              if (!clip) return false;
              if (activeAction) activeAction.fadeOut(0.16);
              activeAction = mixer.clipAction(clip);
              activeAction.reset().fadeIn(0.16).play();
              return true;
            };
            window.setExpression = name => {
              clearFace();
              const value = String(name).toLowerCase();
              if (value === 'happy') setMorph('Smile', 0.92);
              if (value === 'sad') setMorph('Frown', 0.90);
              if (value === 'surprised') setMorph('JawOpen', 0.78);
              if (value === 'blink') { setMorph('Blink_L', 0.95); setMorph('Blink_R', 0.95); }
              return true;
            };
            window.setViseme = name => {
              ['JawOpen','Viseme_A','Viseme_O','Viseme_E'].forEach(key => setMorph(key, 0));
              const value = String(name);
              if (value === 'A') { setMorph('Viseme_A', 1); setMorph('JawOpen', 0.35); }
              if (value === 'O') setMorph('Viseme_O', 1);
              if (value === 'E') setMorph('Viseme_E', 1);
              return true;
            };
            window.setGaze = (x, y) => {
              gazeX = Math.max(-1, Math.min(1, Number(x) || 0));
              gazeY = Math.max(-1, Math.min(1, Number(y) || 0));
              if (eyeLeft) { eyeLeft.rotation.y = gazeX * 0.34; eyeLeft.rotation.x = -gazeY * 0.20; }
              if (eyeRight) { eyeRight.rotation.y = gazeX * 0.34; eyeRight.rotation.x = -gazeY * 0.20; }
              return true;
            };
            window.setPalette = (kind, color) => {
              if (!companion) return false;
              companion.traverse(node => {
                if (!node.isMesh || !node.material) return;
                const materials = Array.isArray(node.material) ? node.material : [node.material];
                materials.forEach(mat => {
                  if (mat.name.toLowerCase().includes(String(kind).toLowerCase()) && mat.color) {
                    mat.color.set(color);
                    mat.needsUpdate = true;
                  }
                });
              });
              return true;
            };

            window.clearOutfit = () => {
              if (!outfitRoot) return true;
              outfitRoot.traverse(node => {
                if (node.isMesh) {
                  node.geometry?.dispose();
                  const materials = Array.isArray(node.material) ? node.material : [node.material];
                  materials.forEach(material => material?.dispose());
                }
              });
              companion?.remove(outfitRoot);
              outfitRoot = null;
              return true;
            };

            window.attachOutfit = url => {
              if (!companion || !url || !String(url).startsWith('https://appassets.androidplatform.net/assets/wardrobe/')) return false;
              window.clearOutfit();
              loader.load(String(url), gltf => {
                if (!companion) return;
                const boneMap = new Map();
                companion.traverse(node => { if (node.isBone) boneMap.set(node.name, node); });
                const outfitMeshes = [];
                gltf.scene.traverse(node => { if (node.isSkinnedMesh) outfitMeshes.push(node); });
                if (!outfitMeshes.length) {
                  console.warn('Wardrobe asset has no skinned meshes');
                  return;
                }
                gltf.scene.updateMatrixWorld(true);
                companion.updateMatrixWorld(true);
                const inverseCompanion = companion.matrixWorld.clone().invert();
                const root = new THREE.Group();
                root.name = 'ActiveWardrobe';
                for (const mesh of outfitMeshes) {
                  const sourceBones = mesh.skeleton.bones;
                  const mappedBones = sourceBones.map(bone => boneMap.get(bone.name));
                  if (mappedBones.some(bone => !bone)) {
                    console.warn('Wardrobe rig does not match active character skeleton');
                    root.traverse(node => { if (node.isMesh) node.geometry?.dispose(); });
                    return;
                  }
                  const world = mesh.matrixWorld.clone();
                  mesh.removeFromParent();
                  const local = inverseCompanion.clone().multiply(world);
                  local.decompose(mesh.position, mesh.quaternion, mesh.scale);
                  mesh.updateMatrix();
                  const sharedSkeleton = new THREE.Skeleton(mappedBones, mesh.skeleton.boneInverses);
                  mesh.bind(sharedSkeleton, mesh.bindMatrix);
                  mesh.frustumCulled = false;
                  root.add(mesh);
                }
                companion.add(root);
                outfitRoot = root;
              }, undefined, error => console.error('Wardrobe load failed', error));
              return true;
            };

            const loader = new GLTFLoader();
            loader.load(MODEL_URL, gltf => {
              companion = gltf.scene;
              const bounds = new THREE.Box3().setFromObject(companion);
              const center = bounds.getCenter(new THREE.Vector3());
              const height = Math.max(0.1, bounds.max.y - bounds.min.y);
              const scale = 1.9 / height;
              companion.scale.setScalar(scale);
              companion.position.set(-center.x * scale, -bounds.min.y * scale, -center.z * scale);
              companion.traverse(node => {
                if (node.isMesh) {
                  node.castShadow = true;
                  node.receiveShadow = true;
                  if (node.material) {
                    const materials = Array.isArray(node.material) ? node.material : [node.material];
                    materials.forEach(mat => { mat.metalness = Math.min(mat.metalness || 0, 0.22); });
                  }
                }
                if (node.isBone) {
                  const name = node.name.toLowerCase();
                  if (name === 'head') headBone = node;
                  if (name === 'eye.l') eyeLeft = node;
                  if (name === 'eye.r') eyeRight = node;
                }
              });
              scene.add(companion);
              clips = gltf.animations || [];
              mixer = new THREE.AnimationMixer(companion);
              const idle = clips.find(item => item.name.toLowerCase() === 'idle_breathing') || clips[0];
              if (idle) window.playClip(idle.name);
              status.style.display = 'none';
              resize();
            }, undefined, error => {
              status.classList.add('error');
              status.textContent = 'Could not load this GLB. Check URL, CORS access and model integrity.';
              console.error(error);
            });

            function render() {
              requestAnimationFrame(render);
              if (mixer) mixer.update(Math.min(clock.getDelta(), 0.05));
              if (eyeLeft) { eyeLeft.rotation.y = gazeX * 0.34; eyeLeft.rotation.x = -gazeY * 0.20; }
              if (eyeRight) { eyeRight.rotation.y = gazeX * 0.34; eyeRight.rotation.x = -gazeY * 0.20; }
              controls.update();
              renderer.render(scene, camera);
            }
            resize();
            render();
          </script>
        </body>
        </html>
    """.trimIndent()
    return html.replace("__MODEL_URL__", modelUrlJson)
}

@Composable
private fun FullscreenGlbViewport(
    character: CharacterProfile,
    modifier: Modifier = Modifier,
    onWebViewReady: (WebView?) -> Unit
) {
    val context = LocalContext.current
    val bundledModelUrl = remember(context, character.id) { bundledGlbUrl(context, character.id) }
    val url = safeGlbUrl(character.avatarModelUrl) ?: bundledModelUrl
    val assetLoader = remember(context) {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }
    if (url == null) {
        SideEffect { onWebViewReady(null) }
        Box(modifier = modifier.background(Color(0xFF08090F)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Original 3D model not published yet", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Text(
                    "The original " + character.name + " GLB is generated by the repository workflow. You can also upload a custom GLB in Admin → Character Studio.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        return
    }

    key(url, character.name) {
        var localWebView by remember { mutableStateOf<WebView?>(null) }
        DisposableEffect(Unit) {
            onDispose {
                localWebView?.apply {
                    stopLoading()
                    onPause()
                    removeAllViews()
                    destroy()
                }
                localWebView = null
                onWebViewReady(null)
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
                    webViewClient = object : WebViewClientCompat() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest
                        ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)
                    }
                    loadDataWithBaseURL(
                        "https://appassets.androidplatform.net/",
                        characterViewerHtml(url),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    localWebView = this
                    onWebViewReady(this)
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
    val context = LocalContext.current
    val characterState by viewModel.characters.collectAsStateWithLifecycle()
    val characters = (characterState as? UiState.Success)?.data
        ?: listOf(DefaultCompanions.mikasa, DefaultCompanions.eren)
    var selectedId by remember { mutableStateOf(viewModel.activeCompanion().id) }
    val selected = characters.firstOrNull { it.id == selectedId && it.enabled }
        ?: characters.firstOrNull { it.enabled }
        ?: DefaultCompanions.mikasa
    var modelWebView by remember(selected.id) { mutableStateOf<WebView?>(null) }
    val ttsStatus by viewModel.voiceEngine.status.collectAsStateWithLifecycle()
    val speechProgress by viewModel.voiceEngine.speechProgress.collectAsStateWithLifecycle()

    val clips = listOfNotNull(
        selected.idleAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Idle", it) },
        selected.listeningAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Listening", it) },
        selected.thinkingAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Thinking", it) },
        selected.speakingAnimationName.takeIf { it.isNotBlank() }?.let { CharacterAnimationChoice("Speaking", it) }
    )
    var selectedClip by remember(selected.id, selected.version) { mutableStateOf(clips.firstOrNull()?.clip.orEmpty()) }
    var expression by remember(selected.id) { mutableStateOf("Neutral") }
    var attention by remember(selected.id) { mutableStateOf(0f) }
    var selectedOutfit by remember(selected.id) { mutableStateOf("none") }

    fun runJs(source: String) {
        modelWebView?.post { modelWebView?.evaluateJavascript(source, null) }
    }
    fun playClip(name: String) {
        selectedClip = name
        runJs("window.playClip && window.playClip(" + JSONObject.quote(name) + ");")
    }

    LaunchedEffect(ttsStatus.speaking, modelWebView, selected.id) {
        val clip = if (ttsStatus.speaking) selected.speakingAnimationName else selected.idleAnimationName
        if (clip.isNotBlank()) {
            modelWebView?.evaluateJavascript("window.playClip && window.playClip(" + JSONObject.quote(clip) + ");", null)
        }
    }
    LaunchedEffect(speechProgress.sequence, modelWebView) {
        modelWebView?.evaluateJavascript(
            "window.setViseme && window.setViseme(" + JSONObject.quote(speechProgress.viseme) + ");",
            null
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianVoid).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
            modifier = Modifier.fillMaxWidth().weight(1f),
            onWebViewReady = { modelWebView = it }
        )

        val modelAvailable = safeGlbUrl(selected.avatarModelUrl) != null || bundledGlbUrl(context, selected.id) != null
        Text(
            text = if (modelAvailable) "REAL 3D SCENE · GLB" else "3D MODEL SETUP REQUIRED",
            color = if (modelAvailable) Color(0xFF65D6A6) else Color(0xFFFFC66D),
            style = MaterialTheme.typography.labelMedium
        )

        Text("Rig animation", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            clips.forEach { choice ->
                FilterChip(selected = selectedClip == choice.clip, onClick = { playClip(choice.clip) }, label = { Text(choice.label) })
            }
            listOf("Wave", "Nod", "Walk", "Sleep").forEach { name ->
                if (clips.none { it.clip.equals(name, ignoreCase = true) }) {
                    FilterChip(selected = selectedClip.equals(name, ignoreCase = true), onClick = { playClip(name) }, label = { Text(name) })
                }
            }
        }

        Text("Virtual wardrobe", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = selectedOutfit == "none",
                onClick = {
                    selectedOutfit = "none"
                    runJs("window.clearOutfit && window.clearOutfit();")
                },
                label = { Text("Original outfit") }
            )
            listOf("scout_uniform.glb" to "Scout Uniform", "night_casual.glb" to "Night Casual").forEach { (asset, label) ->
                val available = bundledWardrobeUrl(context, asset) != null
                if (available) {
                    FilterChip(
                        selected = selectedOutfit == asset,
                        onClick = {
                            selectedOutfit = asset
                            val url = bundledWardrobeUrl(context, asset) ?: return@FilterChip
                            runJs("window.attachOutfit && window.attachOutfit(" + JSONObject.quote(url) + ");")
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        Text("Facial emotion", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Neutral", "Happy", "Sad", "Surprised", "Blink").forEach { name ->
                FilterChip(
                    selected = expression == name,
                    onClick = {
                        expression = name
                        runJs("window.setExpression && window.setExpression(" + JSONObject.quote(name) + ");")
                    },
                    label = { Text(name) }
                )
            }
        }

        Text("Attention / eye gaze", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
        Slider(
            value = attention,
            onValueChange = {
                attention = it
                runJs("window.setGaze && window.setGaze(" + it + ",0);")
            },
            valueRange = -1f..1f
        )

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("A", "O", "E").forEach { viseme ->
                FilterChip(
                    selected = false,
                    onClick = { runJs("window.setViseme && window.setViseme(" + JSONObject.quote(viseme) + ");") },
                    label = { Text("Viseme " + viseme) }
                )
            }
            FilterChip(
                selected = false,
                onClick = { runJs("window.setPalette && window.setPalette('Hair','#6f243d');window.setPalette('Outfit','#252b43');") },
                label = { Text("Mikasa palette") }
            )
            FilterChip(
                selected = false,
                onClick = { runJs("window.setPalette && window.setPalette('Hair','#4b3021');window.setPalette('Outfit','#303b32');") },
                label = { Text("Eren palette") }
            )
        }

        Text(
            "TTS range callbacks can drive approximate Bangla/English visemes while Mikasa/Eren speaks. Exact phoneme timing depends on the installed TTS engine; the viseme buttons remain available for rig testing.",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
