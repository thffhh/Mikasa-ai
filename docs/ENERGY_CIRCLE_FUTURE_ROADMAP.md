# Mikasa AI — Energy Circle product direction and future roadmap

**Decision (2026-12-04):** Blender, 3D models, rigging, facial morphs, lip-sync animation, body-language animation, virtual wardrobe, and animated character scenes are excluded from the active product scope. Do not build or reintroduce them unless the user explicitly changes this decision.

## Companion presentation

- Show only an abstract energy circle for Mikasa and Eren. Never show a portrait, avatar, profile photo, initials, or character image.
- The energy circle is the primary companion visual, not a picture inside a circle.
- Use Mikasa's crimson/pink energy palette and Eren's blue/cyan energy palette.
- Reflect Ready, Listening, Thinking, Speaking, and error states through restrained color/intensity changes.
- Keep the floating energy circle static in low-power contexts; animate only the main visible companion orb and pause it when the screen is not visible.
- No GLB downloads, 3D renderer, Blender pipeline, character animation, or wardrobe in the active product.
- Keep the companion name, female/male persona identity, voice profile, and switcher. No voice cloning or identity impersonation.

## Product priority: build the useful assistant, not the animated character

### P0 — Core assistant reliability
1. Conversation continuity and user-editable memory.
2. Capability Manager with honest states: Available, Permission Needed, Setup Needed, Offline, Coming Soon.
3. Safe multi-step Agent Tasks: plan, preview, approve, execute, progress, cancel, recover, and audit.
4. Phone Center: permission inventory, battery/storage/network status, app shortcuts, and guided troubleshooting.
5. Privacy Center: permission explanations, pause switches, private/guest mode, data export and deletion.
6. Bangla/Banglish/English conversation, text-to-speech, voice input, explicit microphone controls, and an optional battery-aware wake word (e.g. Hey Mikasa / Hey Eren) with a visible listening state and one-tap disable.

### P1 — Everyday intelligence
7. Minimal AI-to-AI direct messaging and calling only: the owner asks their AI to message/call a known user; the recipient's AI announces the request and asks accept/reject; accepted messages can be replied to through owner-approved drafts. No social feed, public directory, groups, or public profiles. Live calls require WebRTC plus speaker, mute, hold/resume and end-call voice controls. Both accounts opt in.
8. Smart reminders with date/time and optional opt-in geofences.
9. Notification intelligence: user-selected apps, summaries, priority filters, quiet hours.
10. Daily briefing: tasks, reminders, opted-in calendar/weather, battery and device status.
11. Goal-to-Action: turn a goal into milestones, tasks, and scheduled reminders.
12. Personal Knowledge Vault: selected notes/files, OCR, tags, search, source references.
13. Learning assistant: saved explanations, flashcards, quizzes, spaced repetition.
14. Expense tracker and budget summaries with manual or explicitly authorized data entry.
15. Travel planner, packing/document checklists, translation and offline notes.
16. Shopping comparison and family/shared lists; purchases remain manual.

### P2 — Phone automation and smart life
16. App-to-app workflows using official Android intents and share sheets.
17. Accessibility screen understanding only after explicit opt-in; never read password fields or silently submit forms.
18. Notification actions and quick replies only where Android/app APIs permit and user confirms.
19. Contextual routines for time, charging, Wi-Fi, headset, NFC and manual triggers.
20. Device diagnostics and troubleshooting for battery, storage, Bluetooth, Wi-Fi and permissions.
21. Local AI mode for offline notes, reminders, cached knowledge and basic commands.
22. Smart-home integration through a user-configured Home Assistant/MQTT connection.
23. Multi-device continuity and QR pairing with explicit approval.

### P3 — Advanced personal assistant
24. Deep research with source citations and saved reading lists.
25. Meeting preparation, user-started recording where lawful, transcript and action items.
26. Email/calendar assistance through connected accounts; draft first and ask before sending or editing.
27. Live translation and pronunciation coaching.
28. Camera vision, document scan, QR/barcode and translation overlay, only when user starts the camera flow.
29. Smart SOS with user-selected trusted contacts and confirmation.
30. Offline emergency kit and secure personal document vault.
31. Media3 playback, background audio and picture-in-picture where supported.
32. Vehicle mode, headset companion and accessibility suite.

## Delivery rules

- Do not mark a feature Available until its implementation, permission/setup path, tests and runtime behavior are verified.
- Use Android 11 as the minimum baseline and optimize for entry/mid-range devices: low memory, no background rendering, bounded caches, battery-aware services.
- Keep sensitive actions behind explicit confirmation: sending messages, calling, deleting, purchases, sharing location, changing security settings, or controlling external devices.
- No hidden microphone, camera, screen, notification, or location collection.
- Do not claim full-phone control or bypass another app's sandbox, permissions, DRM or security.
- Build in small independently testable phases. The roadmap is a backlog, not a claim that every feature already exists.


## Delivery status — 2026-12-04

The following items have initial implementation in the active feature branches; they are not yet merged into main:

- **Local reminders:** Reminder Center UI, on-device persistence, AlarmManager delivery, reboot rescheduling, delete action, and explicit date/time voice-command routing. Delivery is best-effort under Android Doze/battery rules, not exact alarms.
- **Notification intelligence:** explicit Android Notification Access, per-app allowlist, and a capped in-memory digest. No notification content is sent to cloud AI or Firebase.

The following roadmap items remain incomplete and must not be presented as available:

- **AI-to-AI live calls:** WebRTC media/signaling, TURN relay configuration, foreground call service, and real speaker/mute/hold/resume/end controls.
- **AI-to-AI background alerts (source implemented):** FCM Android token registration, user-owned token rules, Android incoming-request notifications, and Firebase Functions v2 triggers for message/call invitations. Cloud Functions are not deployed; Firebase config, project billing/permissions and physical-device delivery tests remain.
- **Wake phrase (initial implementation):** opt-in foreground microphone listener, persistent notification with Stop action, on-device recognizer first, explicit opt-in for system/cloud fallback, and tap-to-open companion voice screen. Dedicated low-power DSP keyword spotting and Android 11 device testing remain incomplete.
- **Notification intelligence:** quiet hours, priority rules, background push announcements, and user-triggered AI summaries.
- **Goal-to-Action (initial implementation):** AI-generated 3–7 step plan preview and explicit approval to create tasks. Autonomous multi-step execution, cancellation/recovery and audit UI remain incomplete.
- **Privacy Center (initial implementation):** permission inventory and Android settings shortcuts. Full data export/deletion and cloud account erasure remain incomplete.
- **Production hardening:** deploy Firestore rules and Cloud Functions, backend rate limits/blocking, Android 11 physical-device validation, and signed release APK.

Do not infer that creating a PR or passing CI means the user's Firebase project has been configured or the app has been tested on their phone.


## Delivery status — wake phrase, privacy and mission planner

Initial implementation is on the next feature branch, pending Android CI:

- Wake phrase listener: visible microphone foreground service, Stop action, on-device-first recognition, explicit system speech fallback opt-in, English/Bangla phrases, and wake notification routing to the selected companion voice screen.
- Privacy Center: microphone, notification, overlay, accessibility and notification-listener status plus Android settings shortcuts.
- Goal-to-Action: AI-generated task plan preview with explicit approval before creating tasks.

Important limitations: Android 11 often lacks the modern on-device speech recognizer API, so wake phrase stays off unless the user explicitly enables system speech fallback. This is not a dedicated low-power DSP hotword engine. Mission Planner creates tasks but does not autonomously execute external actions.


## Delivery status — AI request push notifications

Source code added in this branch:

- FCM token registration after sign-in and token removal before sign-out.
- Android notification service for incoming AI message and call requests.
- Notification payloads contain only request type and ID, not private message text.
- Cloud Functions v2 triggers for the named Firestore database.
- User-only Firestore rules for device token documents.

Not deployed: Cloud Functions and Firestore rules. The project owner must deploy from the correct Firebase project with required billing/permissions and verify FCM on two real devices.
