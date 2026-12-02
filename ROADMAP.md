# MIKASA AI — Product & Engineering Roadmap

## Phase 1: Foundation & Cloud Security (Completed)
- Unique Android identity (`com.aistudio.mikasaai.qzvtxm`), custom adaptive launcher icon, bundled typography (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), and dark cosmic Material 3 theme (`ObsidianVoid`, `ElectricCyan`, `MikasaCrimson`, `ErenAzure`).
- Firebase Auth (Google Sign-In via Credential Manager), Cloud Firestore Enterprise (`ai-studio-android-mikasaai-...`), zero-trust `firestore.rules`, and Firebase App Check (Debug + Play/reCAPTCHA).

## Phase 2: Dual AI Companions & Tool Routing (Completed)
- **Mikasa** (Female, calm/caring orchestrator, pitch `1.12`) and **Eren** (Male, analytical/direct strategist, pitch `0.85`).
- Streaming chat via Firebase AI Logic (`gemini-3.8-flash`), fast structured command classification (`gemini-3.5-flash-lite` + `Schema.obj`), multimodal photo/document Q&A, and user-scoped personal memory persistence.

## Phase 3: Device Discovery & Internal Multi-Window Workspace (Completed)
- `AppDiscoveryEngine` using Android 11+ `<queries>` without `QUERY_ALL_PACKAGES` or storage-broad permissions.
- Honest 3-mode compatibility assessment (`Mode A: Virtual Web Runtime`, `Mode B: Connected Integration`, `Mode C: Native Launch Fallback`).
- Internal desktop canvas with draggable, resizable, minimizable, maximizable, z-indexed, tiled windows persisted to Firestore (`Browser`, `AI Panel`, `Notes`, `Calculator`, `Files & Telemetry`, `YouTube Mini`).

## Phase 4: Media, Voice, Research & Admin Control Center (Completed)
- Official YouTube Web/Embed workspace with history/favorites and AI Q&A.
- Media3 (`ExoPlayer`) local & authorized HTTPS playback with speed controls (`0.75x`–`2.0x`).
- Consent-gated `SpeechRecognizer` + `TextToSpeech` multi-language voice engine (`en-US`, `bn-BD`, `ja-JP`, `hi-IN`, `ar-SA`).
- Live GitHub REST repository search + Gemini engineering briefing generator.
- RBAC-enforced Admin Control Center for publishing AI model configs, feature toggles, and remote companions with immutable audit logs.

## Phase 5: Future Enhancements (Planned)
- Expanded interactive 3D avatar WebGL/Filament shader bridge with lip-sync phonemes (currently implemented as animated Canvas orbital aura + portrait stage).
- WorkManager offline command queue replay when reconnecting from offline periods.
- Optional user-managed Companion Widget (`GlanceAppWidget`) summarizing open tasks and active companion status.
