# MIKASA AI — Master Product Blueprint

Status: implementation blueprint for the Android application  
Target: Android 11+ first, with newer Android versions supported progressively  
Primary device baseline: Infinix Hot 11S class hardware (entry/mid-range Android)

This document is the single product scope for the next implementation phases. It does not claim that every item below is already implemented. Features must be delivered in tested, independently releasable phases.

## Product vision

Mikasa is a private, on-device-first personal AI companion and phone assistant. Eren is the second companion persona. The app combines conversational AI, user-authorized Android integrations, multi-step task execution, an abstract energy-circle companion visual, media, personal knowledge, routines, and optional smart-device integrations.

Core principles:
- The user remains in control. Ask before sending messages, placing calls, deleting files, making purchases, sharing location, changing security settings, or performing irreversible actions.
- No hidden camera, microphone, screen, notification, or location surveillance. Use Android permission prompts, visible indicators, foreground-service notifications, and in-app privacy controls.
- Never bypass Android sandboxing, app permissions, DRM, lock screens, or another app's security.
- Prefer local processing for private notes, reminders, device status, and cached data. Use remote AI only when configured and consented.
- Never embed private API keys in the APK, source code, public GitHub files, or downloadable assets.
- Remote 3D assets and APIs must have documented source, license, size, and integrity information.
- Every feature must have a fallback, a permission explanation, and a disable switch.

## Experience and navigation

Main destinations:
1. Home / Companion — abstract Mikasa or Eren energy circle (no portrait/avatar), conversation, quick actions, and status.
2. Chat & Live Voice — text, push-to-talk, turn-based voice, optional hands-free mode.
3. Phone Center — notification summaries, approved device actions, app shortcuts, screen understanding.
4. Agent Tasks — task plans, steps, approval queue, progress, history, cancel/pause.
5. Routines — time, charging, connectivity, location, NFC, and user-defined triggers.
6. Vision — camera Q&A, OCR, document scan, QR/barcode, image analysis.
7. Media — first-party audio/video player, background audio, PiP where supported, voice controls.
8. Personal Space — notes, journal, memory, files selected by the user, knowledge search.
9. Smart Life — expenses, travel, study, language practice, shopping comparisons, family lists.
10. Devices — Bluetooth status, supported smart-home integrations, NFC and sensors where present.
11. Companion Profiles — energy-circle color, personality, voice, language, and profile selection.
12. Admin & Settings — API providers, privacy, storage, diagnostics, feature flags, export/delete data.

## Companion personas

- Mikasa: female-presenting companion persona with configurable personality, language, voice, appearance, and behavior.
- Eren: male-presenting companion persona with independent profile and settings.
- Allow more characters through Character Studio without app updates where the profile schema supports it.
- Each profile has name, gender identity, description, personality, system prompt, voice configuration, energy color/theme, enabled state, and optional voice sample reference.
- Keep memories separated by profile unless the user explicitly shares them.
- Switching companions must not silently share private chat history or voice settings.

## Real 3D character requirements

Do not ship a static image pretending to be a 3D character. This entire 3D pipeline is deferred. Do not load GLB models, run a 3D renderer, play character animations, or expose animation/facial-rig controls in the active app. Use an abstract vector-drawn energy circle only. Never fall back to a portrait, avatar image, initials, 3D viewer, or model placeholder. Energy circle is intentionally not a character rendering.

Supported asset formats:
- GLB/glTF 2.0 as the preferred runtime format.
- VRM may be supported through a compatible renderer/import pipeline; do not assume a generic GLB viewer understands VRM expression conventions.
- Keep a 2D image fallback only for unsupported devices or explicit low-power mode.

Character asset requirements:
- Full-body or upper-body humanoid mesh, clean topology, UVs, PBR materials, textures, skeleton/armature, and documented animation clips.
- Humanoid rig suitable for retargeting where possible.
- Facial rig with blendshapes/morph targets for blink, eye squint, brow, smile, frown, mouth shapes/visemes, and emotion presets.
- Animation clips: idle breathing, blink, look-at, listening, thinking, talking, happy, sad, surprised, confused, wave, nod, sit, stand, walk, and sleep. Clips can be added progressively; do not fake unsupported clips.
- Lip sync should use phoneme/viseme timing from the TTS provider when available. If timing is unavailable, use a clearly identified approximate amplitude-driven mouth animation, not a claim of phoneme-accurate sync.
- Facial expression changes must not fight with visemes; blend animation layers with weights and reset them safely.
- Use camera-facing head/eye tracking only inside the companion viewport and only with explicit camera consent; default to non-camera gaze animation.
- Character Studio must preview model, skeleton/animation availability, material/texture loading, memory footprint, and fallback behavior before publishing.
- Admin can map actual clip names to semantic states. Missing animation names must fall back to a neutral idle state and show a validation warning.
- Validate remote model URLs (HTTPS, host allowlist where possible, size caps, MIME/signature checks, no local file access, no arbitrary script execution).
- Cache models with bounded storage, explicit clear-cache control, and attribution/license metadata.

Asset sourcing:
- Prefer original commissioned models, CC0 assets, or assets whose license explicitly permits the intended redistribution and commercial use.
- CC-BY assets require visible attribution and license metadata.
- Do not scrape or rehost models from sites with unclear rights, paywalled assets, ripped game/anime characters, or assets whose terms forbid redistribution.
- Do not make an external model provider, account, or paid subscription a mandatory runtime dependency.
- A bundled starter model may be used only after its license and file integrity are verified. Otherwise ship the viewer and a clear sample/empty state until an approved model is available.
- Never claim a specific realistic Mikasa/Eren likeness is included unless the actual model file is present, licensed, tested, and packaged or hosted.

3D runtime performance:
- Use a renderer suitable for Android (evaluate native Filament/SceneView or a maintained glTF/VRM-capable runtime); a WebView model-viewer is acceptable as a prototype/fallback, not the final answer for advanced facial rigging and real-time visemes.
- Load models asynchronously, release GPU resources when hidden, pause rendering in background, reduce frame rate when idle, and support low/medium/high quality presets.
- Provide low-memory mode, texture/mesh budget checks, graceful context-loss recovery, and a 2D fallback.
- Measure startup time, memory, frame pacing, thermal impact, and battery drain on Android 11 devices before enabling advanced rendering by default.


## Original character production — no downloaded anime/game models

DEFERRED: full 3D character production is not part of the current product direction. The active product uses energy-circle companion visual only. The product target is two original, studio-created character identities: Mikasa and Eren. Do not use scraped, ripped, downloaded fan models, or unlicensed anime/game assets as the shipped character models. Public tutorials and technical documentation may be consulted, but the actual character meshes, rigs, textures, materials, facial shapes, and animation clips must be authored for this project.

Production pipeline:
1. Create original character concept sheets and turnarounds for front/side/back, proportions, face, hair, clothing, color palette, and accessories. Avoid copying protected character designs or logos.
2. Build the mesh in Blender using a documented project file; create clean topology, UVs, PBR materials, hair/clothing geometry, and LOD variants.
3. Create a humanoid armature with named bones and a documented retargeting convention.
4. Create facial shape keys/morph targets for blink, squint, brows, smile, frown, jaw open, and a complete viseme set (sil, PP, FF, TH, DD, kk, CH, SS, nn, RR, aa, E, ih, oh, ou or a compatible mapping).
5. Author original animation actions: idle breathing, blink, eye/head look-at, listening, thinking, speaking, happy, sad, surprised, confused, wave, nod, sit, stand, walk, and sleep. Keep additive facial/body layers where possible.
6. Export GLB/glTF 2.0 with embedded textures, animation clips, morph targets, and metadata. Validate in Blender and the Android runtime; retain editable .blend source in the private/owner-controlled asset workspace.
7. Run automated asset checks for file signature, size, skeleton, clip names, morph targets, texture dimensions, polygon count, material count, and license/provenance metadata.
8. Integrate the model into the Android 3D runtime. The final companion view must render a full 3D scene with a perspective camera, lighting, shadows where device budget allows, and a rigged animated character—not a rounded rectangle, card, static portrait, or image pretending to be 3D.
9. Test on the actual Infinix Hot 11S / Android 11 baseline. Provide quality tiers and fallback only when the device cannot sustain the full scene.

Original asset acceptance gates:
- Current release acceptance: the companion is an abstract energy circle only; no avatar or portrait. Avoid a model viewer, animated scene, placeholder 3D box, or decorative orbital animation.
- A model is not "animated" unless its skeleton or morph targets visibly animate in the running app.
- Facial emotion and lip sync require real facial morph targets/rig controls; audio amplitude mouth flapping is only a fallback and must be labeled approximate.
- Attention tracking must use real eye/head rig controls. Camera-based user gaze tracking is optional and off by default; normal attention behavior must work without camera access.
- Character customization must update the rendered 3D model (materials, supported mesh variants, hair/outfit/accessory assets), not only update labels or profile metadata.
- Never ship placeholder primitives as the final Mikasa/Eren characters. If original production assets are not ready, show an honest development state rather than claiming completion.
- A model creator may use Blender scripts and procedural geometry as authoring aids, but final characters need art direction, rigging, materials, facial controls, and quality review.

## Expanded character intelligence systems

### Attention System
- Eye gaze targets: user-facing camera direction, active UI element, speaking companion, and neutral idle gaze.
- Natural gaze breaks, blinking, head follow, listening posture, and attention return after interruption.
- Voice/name wake response, turn-taking cues, focus state, and "busy/do not interrupt" state.
- Attention state is driven by conversation and UI events; no camera is required for baseline operation.
- Optional camera-based gaze estimation requires explicit opt-in, visible camera state, on-device processing where feasible, and immediate disable.

### Character Customization
- Character-specific wardrobe, hairstyles, hair colors, eye colors, accessories, skin/material palettes, and environment themes.
- Body proportions and rig-safe shape variants within authored limits.
- Expression presets, gesture style, idle behavior, voice, language, personality, and animation intensity.
- Preview before applying, save multiple outfits/presets, reset to defaults, and separate Mikasa/Eren profiles.
- Customization packs must be original or appropriately licensed and pass asset validation.

### Advanced Body Language
- Full-body state machine for idle, listening, thinking, speaking, reacting, greeting, explaining, celebrating, apologizing, resting, and farewell.
- Coordinated shoulders, torso, arms, hands, head, and eye motion; natural transition blending and interruption recovery.
- Context-aware gestures (pointing at an explanation, open-palm welcome, nod for acknowledgement) with user-adjustable expressiveness.
- Avoid repetitive loops; randomize within safe authored ranges and respect reduced-motion settings.

### Facial Emotion Engine
- Emotion inference from conversation intent and explicit user-selected mood, not from covert user surveillance.
- Blendshape/morph target control for brows, eyelids, cheeks, jaw, and mouth.
- Smooth emotion transitions, blink scheduling, gaze, asymmetric micro-expressions, and neutral reset.
- Visemes take priority over conflicting mouth emotion shapes during speech; expression layers blend without breaking lip sync.
- User controls intensity, animation frequency, and whether emotion reactions are enabled.

### Real-time 3D and lip-sync acceptance
- Rigged GLB/glTF model with real skeletal clips and facial morph targets.
- TTS/ASR timing or phoneme/viseme events mapped to the model's face rig.
- Calibrate Bangla and English viseme mapping; test latency, dropped frames, interruption, and TTS cancellation.
- Keep renderer frame rate and texture quality adaptive for the target Android device.

## Voice and conversation

- Text chat and push-to-talk must work without always-on microphone access.
- Voice output supports installed Android TTS voices, provider voices, language, pitch, rate, preview, and graceful fallback.
- Turn-based speech recognition with clear listening state, cancellation, and stale callback protection.
- Optional wake-word/hands-free mode must be opt-in, use a visible foreground service notification, disclose battery cost, and have an immediate stop control.
- Do not imply that Android can guarantee uninterrupted always-on listening under battery/background restrictions.
- Voice sample upload is not voice cloning. Cloning or custom voice generation requires a lawful provider, explicit consent from the voice owner, provider terms review, secure server-side credentials, and clear disclosure.
- Real-time lip sync: prefer provider timestamps/visemes; support a documented viseme mapping layer; provide approximate fallback only when precise timing is unavailable.
- Conversation states: idle, listening, transcribing, thinking, speaking, interrupted, offline, and error. Each state maps to visual and animation behavior.
- Interruptions must stop current TTS promptly and return to listening only when the user has enabled that interaction mode.

## Autonomous task agent

Agent loop:
1. Parse user goal and identify required capabilities.
2. Create a short, inspectable plan.
3. Classify each action by risk and required permission.
4. Execute reversible, low-risk actions within granted permissions.
5. Ask for confirmation before external communication, purchases, deletion, account changes, or sharing data.
6. Show progress, result, and any failure.
7. Save task history only according to user memory settings; allow delete/export.

Examples:
- Create reminders and alarms.
- Summarize selected notifications.
- Build checklists and calendar plans.
- Search user-selected files.
- Prepare a message but do not send without approval.
- Launch apps using Android intents where available.
- Execute routines using approved device APIs.
- Pause, resume, cancel, or undo supported actions.

Never promise unrestricted control of every installed app. Use official intents, supported APIs, accessibility actions with explicit opt-in, or manual handoff. Screen reading must avoid password fields and sensitive surfaces, be bounded, and only happen after the user asks.

## Phone intelligence and Android integrations

Optional modules, each with a permission explainer and switch:
- Notification listener: summarize and categorize selected notifications; never collect notification contents secretly.
- Accessibility service: read visible non-password text and perform narrowly scoped, user-confirmed actions only after explicit enablement.
- App shortcuts: launch apps and supported intents.
- Device controls: flashlight, volume, brightness, rotation, media session, and settings shortcuts only where Android permits.
- Clipboard helper: process text only after explicit paste/share/user action; do not harvest OTPs, passwords, or clipboard history in the background.
- Battery: charge state, temperature and available battery metrics; do not claim inaccessible battery-health details.
- Storage: user-selected files via Storage Access Framework; no unrestricted file scraping.
- Network: Wi-Fi/mobile connectivity and usage where Android exposes it; do not promise changing protected network settings.
- Bluetooth: discover/connect only with required Android permissions and supported device profiles; device controls and battery level are not universally available.
- NFC: optional; only on hardware that includes NFC.
- Sensors: compass, accelerometer, gyroscope, proximity, light where present.
- Usage stats: screen-time reports only after Usage Access permission.
- Location and geofencing: foreground first; background location only after separate explanation and consent.
- Camera vision: visible camera UI/indicator and runtime permission; never background camera.
- Calls/SMS: use dialer/SMS intents or default-handler roles and Android-approved APIs; never claim silent call recording or arbitrary call-audio access.
- SOS: user-selected contacts, explicit trigger, preview/confirmation, and clear location-sharing controls.

## Smart Life modules

- Daily briefing: local date/time, weather when a provider is configured, reminders, selected calendar events, and device status.
- Smart reminders: time, date, and optional geofence triggers.
- Expenses and budgets: manual entry or user-authorized imports; no bank credential scraping.
- Study mode: explain, quiz, spaced repetition, language practice, pronunciation.
- Travel: route/search integrations and user-controlled location sharing.
- Shopping: compare user-provided links/photos and current public product data; purchase remains manual.
- Document scanner: OCR, PDF export, translation, and user-selected save location.
- Journal and voice notes: explicit recording, visible recording state, transcript editing, export/delete.
- Family lists: invite-based sharing with per-list permissions.
- Offline kit: cached notes, contacts selected by user, emergency instructions, timers, and offline routines.
- Media library: search user-selected media and metadata; do not bypass DRM or download protected streams.

## Entertainment and character life simulation

- Virtual room with selectable environments, lighting, furniture, weather/time themes, and performance presets.
- Character daily routine, hobbies, sleep/wake schedule, idle activities, and user-adjustable mood/personality.
- Outfit/appearance studio only for assets with appropriate licenses.
- Mini-games and quizzes.
- Music companion visualizer and reactions; playback should respect media session ownership and background audio rules.
- In-app video player with Android Media3, background audio where permitted, and PiP where supported. External services must use official links/player integrations and respect DRM and terms.
- Character presence overlay is optional and user-controlled; use Android overlay permission only when necessary and explain it.

## Smart devices and routines

- Home Assistant integration preferred for broad smart-home support.
- MQTT only when user supplies/configures a broker or a supported secure integration exists; do not ship open broker credentials.
- Routine triggers: time, charging, headset/Bluetooth connection, Wi-Fi network, NFC tag, location/geofence, and app action where permitted.
- Routine actions: reminders, companion mode, media, approved device controls, and smart-home scenes.
- Every routine has enable/disable, test, execution history, and failure feedback.
- Do not run location, microphone, or sensor polling continuously when event-driven APIs can be used.

## AI providers and APIs

- Provider abstraction: Gemini and other compatible providers can be added through an admin provider registry.
- Keep secrets in Android Keystore for local-only keys or, preferably, in a trusted backend secret manager when shared across users.
- Never put a server secret in the Android APK or public GitHub Actions variables.
- Use a backend AI gateway for shared provider credentials, quotas, abuse controls, model routing, and usage metering.
- Users can add their own API key if they choose, but the app must also have a useful no-key mode for local features.
- Do not automatically scrape the internet for API keys or use someone else's credentials.
- Admin UI must show provider, model, endpoint, enabled state, health check, quota/error state, and safe key rotation. Never display stored secrets after saving.
- Use provider-specific terms and privacy settings. Avoid sending contacts, notification contents, location, or personal files to an AI provider unless necessary and explicitly approved.
- Add retry/backoff, request timeout, cancellation, rate limits, response-size limits, and offline fallback.

## Backend and data architecture

- Keep Android app native Kotlin/Jetpack Compose for Android-specific permissions, foreground services, accessibility, Media3, and device integrations.
- Repository/data layer separates local data, Firebase services, and optional backend APIs.
- Use Firebase Auth/Firestore/Storage/FCM only where configured; app must explain missing project setup rather than crash.
- For multi-user production, use a trusted backend for role claims, asset authorization, AI proxy, task audit, and rate limits.
- Storage authorization must not rely on client-side email checks as the only production security boundary.
- Encrypt local sensitive data; exclude secrets from Android backup; support data export and deletion.
- Add database migrations, schema versioning, offline cache, and sync conflict handling.
- Admin roles: owner, admin, moderator, user. Enforce roles on the backend/security rules, not only in UI.
- Audit admin actions and asset publication.

## Admin Character Studio

- Create/edit/disable character profiles.
- Upload model, thumbnail, voice sample, and optional animation preview.
- Show model license, author, source URL, checksum, file size, format, skeleton, animation clips, morph targets, and validation result.
- Preview each mapped animation and expression.
- Configure voice provider/installed voice, language, pitch, rate, and viseme mapping.
- Publish only after all required assets pass validation.
- Keep voice sample storage separate from voice generation.
- Provide rollback to previous published profile.

## Privacy and security

- Privacy dashboard shows every granted permission, why it is used, last access where available, and a one-tap disable/revoke guide.
- No stealth behavior, hidden recording, hidden location tracking, password field reading, OTP harvesting, or covert camera use.
- App lock and private-space options must use Android-supported authentication.
- Encrypt API keys and sensitive local records.
- Validate all external URLs and downloaded files; protect against SSRF on backend, path traversal, malicious archives, oversized assets, and unsafe WebView settings.
- Do not execute remote JavaScript from character asset hosts.
- Keep user-visible logs free of secrets and personal content.
- Add abuse controls, account deletion, and data retention settings.

## Performance and accessibility

- Target Android 11+ and test lower-memory devices.
- Use lazy loading, pagination, image/model compression, bounded caches, background work scheduling, and cancellation.
- Provide battery saver and low-data modes.
- Avoid continuous high-frame-rate 3D rendering when the character is off-screen.
- Support Bangla and English UI, text scaling, TalkBack labels, contrast, and reduced motion.
- Keep app startup and core chat usable even when 3D assets, cloud services, or AI providers are unavailable.

## Delivery phases and acceptance gates

### Phase 0 — Repository and baseline
- Audit current source, dependencies, Firebase configuration, permissions, navigation, tests, and workflows.
- Record build reproducibility and current APK artifact.
- Do not overwrite working features without tests.

### Phase 1 — Core stability and privacy
- Fix startup, auth, local storage, secret handling, permission UX, crash handling, offline behavior.
- Unit tests for repositories, settings, and secret migration.
- Build debug APK on GitHub Actions.

### Phase 2 — Companion conversation and voice
- Reliable chat, push-to-talk, TTS selection, interruption, lifecycle cleanup, Bangla/English.
- Test offline, missing voice, denied permission, app background/foreground.

### Deferred historical scope — Real 3D character runtime (not part of the active product)
- Select licensed rigged GLB/VRM model; validate skeleton, clips, blendshapes, size and license.
- Integrate a runtime that supports skeletal animation and morph targets.
- Add idle/listening/thinking/talking/emotion transitions and performance fallback.
- Test on actual Android 11 target hardware.

### Phase 4 — Lip sync and expressions
- Provider timestamp/viseme integration, phoneme mapping, mouth animation blending, blink and eye behavior.
- Test Bangla and English speech; measure sync drift.
- Do not label approximate animation as precise lip sync.

### Phase 5 — Phone Center
- Notification summaries, app intents, accessibility screen reader, clipboard share actions, device status.
- Permission-by-permission tests; password and sensitive screens must be excluded.

### Phase 6 — Task Agent and routines
- Task planning, approval queue, cancel/undo, routine triggers, execution history.
- Test duplicate triggers, interrupted tasks, denied permissions, offline state.

### Phase 7 — Vision, files, documents and media
- Camera Q&A, OCR, QR, Storage Access Framework, PDF, Media3, background audio, PiP where supported.
- Respect DRM and Android background policies.

### Phase 8 — Smart Life and connected devices
- Calendar/weather integrations where configured, expenses, study, travel, Home Assistant, Bluetooth/NFC/sensors.
- Optional hardware features must degrade gracefully.

### Phase 9 — Admin and multi-user backend
- Provider registry, model/character publishing, RBAC, secure asset upload, audit logs, quotas.
- Move authorization to trusted backend/custom claims.

### Phase 10 — Hardening and release
- Android 11 device tests, performance/thermal/battery tests, accessibility, security review, dependency/license review.
- Signed release build only with owner-controlled signing credentials.
- Produce release notes, checksum, privacy disclosure, and rollback plan.

## Definition of done

A feature is complete only when:
- Code is implemented and integrated into navigation.
- Permission and privacy flows are clear.
- Loading, empty, error, offline, and denied-permission states work.
- Unit/integration tests or documented manual tests pass.
- GitHub Actions builds the exact commit.
- The APK is installed and tested on the target Android device for device-dependent behavior.
- Third-party API, model, and asset licenses are recorded.
- The UI does not advertise capabilities that are not implemented.

## External setup that cannot be safely automated away

Some items require owner-controlled action and cannot be invented or fetched from the public internet:
- Firebase project configuration, Google services file, Firestore/Storage deployment and billing choice.
- Production backend hosting and secret-manager credentials.
- Provider API keys or paid service subscriptions.
- Android app signing key for a production release.
- Consent and license rights for any custom voice or proprietary 3D character model.

The app should still build and run useful local features without these items. Add setup diagnostics and clear optional setup screens; never block the entire app on a missing cloud key.


## Implementation checkpoint — original 3D prototype

The first original Mikasa and Eren procedural GLB prototypes are generated by the repository's Blender source and bundled under `app/src/main/assets/characters/`. The CI structural validator checks for a glTF skin, weighted mesh primitives, independent head/eye bones, facial morph targets, and the authored animation set. The first validated prototypes each contain one skin, 44 mesh primitives, eight facial morph targets, and eleven animation clips.

The Android Character Studio uses a full-scene Three.js renderer for skeletal clips, eye-bone gaze, facial expression morphs, material palette changes, and viseme controls. Android TTS range callbacks can drive approximate visemes; exact phoneme-timed lip sync still requires provider phoneme/viseme timing. These procedural models are original stylized prototypes and still require visual polish and real Android 11 device validation before release.
