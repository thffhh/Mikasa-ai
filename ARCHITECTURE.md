# MIKASA AI — System Architecture

## 1. High-Level Layers
1. **Presentation Layer (`com.example.ui.*`)**
   - `MainActivity`: Initializes `enableEdgeToEdge()` and `configureAppCheck()`, gates navigation behind `Firebase.auth.authStateFlow()`, binds `MikasaViewModel` keyed by `user.uid`, and switches adaptively between bottom `NavigationBar` (`< 600.dp`) and side `NavigationRail` (`>= 600.dp`).
   - **17 NavHost Destinations**: `home`, `chat`, `apps`, `workspace`, `hub`, `youtube`, `media`, `voice`, `phone`, `library`, `research`, `projects`, `tasks`, `memories`, `settings`, `profile`, `admin`.
2. **State & Orchestration Layer (`com.example.ui.viewmodel.MikasaViewModel`)**
   - Exposes `StateFlow<UiState<T>>` streams across user profile, conversations, messages, memories, workspace apps, windows, projects, tasks, media history, library items, and admin audit logs.
   - Coordinates tool routing (`parseNaturalCommand`) and enforces user confirmation via `PendingConfirmationAction` before launching external packages, dialing, SMS composing, or alarms.
3. **Domain / Device Layer (`com.example.device.*` & `com.example.data.ai.*`)**
   - `AppDiscoveryEngine`: Queries installed launcher apps via `PackageManager`, collects real device hardware telemetry (`BatteryManager`, `StatFs`, `ActivityManager`), classifies categories, and evaluates compatibility modes.
   - `VoiceEngine`: Manages `SpeechRecognizer` live transcription and `TextToSpeech` pitch/rate voice synthesis tailored to Mikasa vs Eren.
   - `MikasaAiEngine`: Wraps Firebase AI Logic (`Firebase.ai`) for streaming chat, multimodal vision/document Q&A, JSON command planning, and live OkHttp GitHub repository discovery.
4. **Cloud Persistence & Security Layer (`com.example.data.repository.*` & `firestore.rules`)**
   - `WorkspaceRepository`: Explicit named Firestore instance (`R.string.firestore_database_id`) with zero-trust user isolation under `/users/{uid}/**`, shared readable companion/config collections, and admin-only mutations logged to `/auditLogs`.
