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
| 1. Foundation & security | Build stability, Android compatibility, auth/data boundaries, secret handling | CI build passes; permissions are opt-in; secrets are not stored in public/shared config | Existing foundation; continue auditing |
| 2. Screen & phone assistant | Accessibility screen context, confirmation-gated visible actions | User enables Accessibility; screen context is temporary; password fields excluded; every action requires confirmation | Merged to main |
| 3. Voice intelligence | Language selection, speech recognition, TTS, companion voice profiles, interruption and lifecycle handling | Voice permission is explicit; listening/speaking state is accurate; unsupported language/voice reports a useful error; no covert always-on capture | In progress |
| 4. Internal workspace | In-app browser/windows, Media3 playback, background audio, navigation and session continuity | Media continues only through the media service; WebView navigation is restricted/safe; workspace state survives navigation appropriately | Existing partial implementation; audit and improve |
| 5. 3D companion | 3D avatar rendering, expression states, lip-sync and asset lifecycle | Low-performance fallback works on Android 11 devices; model assets are size/version checked; no mandatory large download at install | Planned |
| 6. Admin control center | Model/API configuration, companion profiles, voice/avatar asset management, feature flags and audit | Admin-only writes; secrets remain local or server-side; uploads validate type/size; changes are versioned | Existing partial implementation; expand |
| 7. Release hardening | Tests, security review, Android 11 device checks, APK and release notes | Debug APK CI succeeds; install/launch tested on target device; permissions and failure states documented | Planned |

## Immediate implementation sequence

1. Keep Phase 2 merged and treat its latest green CI run as the baseline.
2. Expand Phase 3: per-companion voice pitch/rate controls, preview, speech lifecycle safety, interruption and language fallback.
3. Audit Phase 4 WebView and media lifecycle; add safe navigation and session restoration tests.
4. Add a low-memory 2D fallback before introducing optional 3D model rendering.
5. Add secure asset upload/configuration to Admin only after storage rules and size/type validation are in place.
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
