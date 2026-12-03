# MIKASA AI — Full Upgrade Plan

This plan tracks the integrated product upgrade. It is intentionally test-gated: all work belongs to one product direction, but each subsystem must build and pass its checks before it is merged.

## Product goals

- Android 11+ first, with graceful capability detection on newer Android versions.
- Mikasa (female-presenting companion profile) and Eren (male-presenting companion profile), with selectable language, pitch and rate.
- Bangla, Banglish and English interaction; other languages only when the device speech/TTS provider supports them.
- Voice and text chat, optional floating bubble, in-app workspace, background media playback and user-authorized screen assistance.
- Admin-managed model routing, companion profiles, feature flags and future voice/avatar asset providers.
- User data scoped to the signed-in account; API secrets never published to shared Firestore documents.
- No covert microphone/camera capture, no hidden access to other apps, and no bypass of Android permission or platform controls.

## Phase status

| Phase | Scope | Acceptance criteria | Status |
|---|---|---|---|
| 1. Foundation & security | Build stability, Android compatibility, auth/data boundaries, secret handling | CI build passes; permissions are opt-in; provider API keys are encrypted with Android Keystore AES-GCM, excluded from backups and sent in an API header rather than URL query | Secure local key storage and legacy plaintext migration implemented; full security audit and device validation remain |
| 2. Screen & phone assistant | Accessibility screen context, confirmation-gated visible actions | User enables Accessibility; screen context is temporary; password fields excluded; every action requires confirmation | Merged to main |
| 3. Voice intelligence | Language selection, speech recognition, TTS voice discovery/selection, companion voice profiles and lifecycle handling | Voice permission is explicit; installed TTS voices can be selected per companion; recognizer cancellation prevents late results after leaving Live Voice; unsupported voices fall back with a message | Core controls implemented; custom provider, wake-word and continuous conversation remain planned |
| 4. Internal workspace | In-app browser/windows, Media3 playback, background audio, navigation and session continuity | Media continues only through the media service; WebViews disable file/content access, popups and mixed content; Safe Browsing is enabled where supported | Existing workspace plus WebView hardening; device validation remains |
| 5. 3D companion | Optional HTTPS GLB viewer, 2D fallback and admin-mapped idle/speaking/listening/thinking animations | GLB renders through Google model-viewer in a restricted WebView; portrait fallback remains visible if the 3D asset fails; no model download is bundled | Optional GLB viewer, image fallback and state-to-animation mapping implemented; real-time lip-sync, facial blendshape control and on-device performance tests remain |
| 6. Admin control center | Model/API configuration, editable companion profiles, installed TTS voice selection, avatar/GLB/voice-sample uploads, feature flags and audit | Admin-only writes; secrets remain local or server-side; Storage rules cap avatar at 5 MB, GLB at 20 MB and audio sample at 15 MB; profile changes are versioned | Upload UI, Firebase Storage SDK and rules added; Storage uploads currently owner-only because Storage rules cannot read this app's named Firestore RBAC database; custom voice playback remains planned |
| 7. Release hardening | Tests, security review, Android 11 device checks, APK and release notes | Debug APK CI succeeds; install/launch tested on target device; permissions and failure states documented | Planned |

## Immediate implementation sequence

1. Keep Phase 2 merged and treat its latest green CI run as the baseline.
2. Expand Phase 3: installed TTS voice discovery/selection, per-companion pitch/rate, preview, safe recognition cancellation, interruption and language fallback.
3. Audit Phase 4 WebView and media lifecycle; add safe navigation and session restoration tests.
4. Add optional 3D GLB viewing with a built-in 2D portrait fallback; complete lip-sync, animation mapping and low-memory device validation before marking Phase 5 done.
5. Add a secure direct asset-upload pipeline only after Firebase Storage is enabled and its per-admin size/type rules are deployed; current admin asset configuration accepts HTTPS URLs.
6. Run the Android CI workflow after each coherent change set; merge only green, reviewable pull requests.

## Device and platform constraints

- Android 11 (API 30) is the baseline target device class. Newer Android versions may impose additional foreground-service, notification and media restrictions.
- Speech recognition and TTS voices are supplied by the installed Android speech/TTS engine. A pitch slider cannot guarantee a female or male voice; a genuinely custom voice requires a supported provider and explicit configuration.
- Accessibility is opt-in and can only act on controls exposed by the other app's accessibility tree. Ambiguous actions must fail closed.
- A floating overlay is optional and requires the Android overlay permission. The internal workspace must remain usable without it.
- Camera and microphone use must be visible, permission-gated and user initiated. Background media playback is separate from microphone capture.
- 3D rendering and model downloads must be optional because memory, GPU and storage capabilities vary widely across Android phones.

## Definition of done

A phase is not complete merely because its screen or settings exist. It must have working runtime behavior, graceful permission/error handling, tests or a documented device-validation checklist, and a successful CI build on the exact PR head.

- Custom Gemini API keys are now stored as AES-GCM ciphertext in the app's private preferences with the key held by Android Keystore. A legacy plaintext key is migrated and removed after successful encryption. The encrypted preference file is excluded from cloud backup and device transfer. Text chat uses the saved key in the `x-goog-api-key` request header; image analysis still uses the Firebase AI path.

## Firebase deployment requirements

- Enable Cloud Storage for Firebase in the same Firebase project before using the new upload buttons.
- Deploy the repository's updated `firestore.rules` to the app's named Firestore database. The added companion fields must be allowed by its `hasOnly` checks.
- Deploy `storage.rules` to the Firebase Storage bucket. Storage upload authorization is intentionally restricted to the verified owner email until trusted admin custom claims are provisioned: Cloud Storage Rules can only consult the default Firestore database, while this app stores its RBAC collection in a named database.
- Avatar uploads are limited to 5 MB, GLB uploads to 20 MB and voice samples to 15 MB. Uploaded voice samples are stored as assets only; they are not automatically a custom TTS voice.
- If Firebase Storage is not enabled or rules are not deployed, uploads will fail safely; HTTPS URL configuration remains available.
