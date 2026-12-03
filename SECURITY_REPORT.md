# MIKASA AI — Security & Privacy Report

## 1. Authentication & Zero-Trust Access Control
- **Google Sign-In Only**: Uses Jetpack `CredentialManager` (`GetSignInWithGoogleOption`). Anonymous auth (`signInAnonymously`) and weak email/password shortcuts are strictly disabled.
- **Firestore Security Rules (`firestore.rules`)**:
  - Default deny-all rule at root.
  - All user data (`/users/{uid}/**`) enforces `isOwner(userId)` (`request.auth != null && request.auth.uid == userId`), type checks, string length bounds, and immutable `createdAt`/`userId` invariants.
  - Shared `characters` and `adminConfig` allow authenticated reads while restricting writes to verified admins (`isAdmin()`) backed by `/admins` / verified admin claim.
  - Verified against the Firestore Emulator (5/5 security unit tests passing) and deployed to live Firestore.

## 2. AI & Secret Hygiene
- **Zero Hardcoded Secrets**: No API keys exist in source files, `.env.example`, or `BuildConfig`. Gemini requests route through Firebase AI Logic (`Firebase.ai`) protected by Firebase App Check.
- The locally stored optional Gemini key in `mikasa_prefs.xml` is excluded from Android cloud backup and device-to-device transfer rules.
- **Explicit User Confirmation Gate**: External actions (`launch_native_app`, `send_sms_intent`, `set_alarm_intent`) always display `ConfirmationActionDialog` before executing any Android `Intent`, and every execution/cancellation is recorded in `/actionLogs`.

## 3. Google Play Policy & Least-Privilege Permissions
- Declared permissions are limited to features currently used: network access, runtime-requested `RECORD_AUDIO` (only after the user taps Live Voice), overlay access (special OS approval), foreground playback/overlay services, notifications, wake lock, and alarm intents.
- The microphone hardware feature is optional so devices without a microphone are not excluded from installation.
- `FOREGROUND_SERVICE_MICROPHONE` is not requested because no microphone foreground service is implemented; live speech recognition is initiated from the visible app UI after runtime permission.
- Prohibited permissions (`QUERY_ALL_PACKAGES`, `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `REQUEST_INSTALL_PACKAGES`) are absent.
- The floating overlay foreground service declares the Android 14+ special-use subtype and remains user-opt-in; it does not start covertly.
- Media and document selection exclusively uses Android's zero-permission Photo Picker (`PickVisualMedia`) and Storage Access Framework (`OpenDocument`).

## 4. Screen Context & Accessibility
- Accessibility access is optional and must be enabled manually in Android Settings by the device owner.
- Only visible, non-password UI text is retained in bounded in-memory state; the service does not take screenshots, persist captured text, or record microphone audio.
- Screen context is attached to an AI request only when the user explicitly asks about the current screen. Actions that tap controls or enter text require a separate confirmation and fail closed when the target is ambiguous.
- Text entry does not activate Send/Submit. The user remains responsible for reviewing and submitting content.
