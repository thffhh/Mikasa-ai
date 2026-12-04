# MIKASA AI — Implementation Status

**Architecture Adaptation Note**: This AI Studio project targets native Android (Kotlin + Jetpack Compose + Gradle) backed by provisioned Firebase services (Firebase Auth with Google Sign-In, Cloud Firestore Enterprise, Firebase App Check, and Firebase AI Logic). Separate React Native / Node.js / PostgreSQL server processes were consolidated into native Kotlin modules and Firebase cloud services to deliver a standalone, installable APK without external server hosting overhead.

| Subsystem | Status | Implementation Notes |
|---|---|---|
| Google Sign-In & Zero-Trust Auth | Implemented | `AuthManager.kt`, `AuthScreen.kt`, `CredentialManager` (`GetSignInWithGoogleOption` + auto sign-in). |
| Supabase Email/Password auth client | Foundation added (not wired into app yet) | `SupabaseAuthClient.kt` supports signup, password login, encrypted token persistence, refresh and sign-out. Main navigation and data repositories still use Firebase until the migration is completed and tested. |
| App Check Protection | Implemented | `AppCheckInit.kt` invoked in `MainActivity.onCreate()` prior to UI/ViewModels. |
| Dual AI Companions (Mikasa & Eren) | Implemented | `Models.kt` (`DefaultCompanions`), `MikasaAiEngine.kt`, `CompanionAvatarStage`. |
| Streaming AI Chat & Multimodal | Implemented | `Firebase.ai` streaming (`gemini-3.8-flash`), `PickVisualMedia` photo analysis, `OpenDocument` file analysis. |
| Natural-Language Device Control | Implemented | `gemini-3.5-flash-lite` structured `Schema.obj` command planner + `ConfirmationActionDialog`. |
| Phone App Discovery Engine | Implemented | `AppDiscoveryEngine.kt` using Android 11+ `<queries>` + Modes A/B/C classification. |
| Internal Multi-Window Workspace | Implemented | `WorkspaceScreen.kt` draggable/resizable/minimizable/maximizable/tiled windows persisted in Firestore. |
| YouTube & Media3 Engine | Implemented | `YouTubeWorkspaceScreen` (official Web/Embed) + `Media3PlayerScreen` (`ExoPlayer` 1.5.1). |
| Live Voice Interaction | Implemented | `VoiceEngine.kt` wrapping Android `SpeechRecognizer` + `TextToSpeech` with runtime `RECORD_AUDIO` gate. |
| Research, Projects, Tasks, Memories | Implemented | Live GitHub REST + Gemini synthesis, plus full CRUD screens synced to Firestore. |
| Admin Control Center & Audit | Implemented | RBAC gated in `firestore.rules` + `AdminControlScreen` + `auditLogs`. |
| Android 11 APK Sandboxing Honesty | Enforced | Protected APKs cannot be re-signed or embedded without root/Play Integrity violations; reported honestly via Mode B/C. |


## Supabase migration progress

| Supabase PostgREST data layer | Initial profile/settings/conversation/message slice added (not wired into the UI yet) | `SupabaseRestClient.kt` and `SupabaseCoreRepository.kt`; uses the signed-in user's encrypted JWT and RLS, with no service-role key. Firebase-backed app repositories remain active until full migration. |
