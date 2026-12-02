# MIKASA AI — Dependencies & License Audit

All unused template libraries (`Room`, `Retrofit`, `Moshi`, `CameraX`, `Accompanist Permissions`, `Play Services Location`, `KSP` codegen) are commented out in `app/build.gradle.kts` to minimize APK size and build time.

| Library | Version | Purpose | License |
|---|---|---|---|
| Jetpack Compose BOM + Material 3 | `2024.09.00` | Declarative UI, adaptive layouts, M3 components | Apache 2.0 |
| AndroidX Navigation Compose | `2.8.9` | 17-route navigation graph | Apache 2.0 |
| AndroidX Lifecycle (`runtime-compose`, `viewmodel-compose`) | `2.8.7` | Lifecycle-aware `StateFlow` collection | Apache 2.0 |
| Firebase BoM | `35.1.0` | Aligned Firebase SDK versions | Apache 2.0 |
| Firebase AI Logic (`firebase-ai`) | BoM `35.1.0` | Gemini 3.8 Flash / 3.5 Flash Lite / 4 Argon | Apache 2.0 |
| Firebase Auth & Firestore | BoM `35.1.0` | Google Sign-In identity & named database persistence | Apache 2.0 |
| Firebase App Check (`debug`, `recaptcha`) | BoM `35.1.0` | Backend & Gemini API attestation | Apache 2.0 |
| Jetpack Credentials + Google ID | `1.5.0` / `1.1.1` | `GetSignInWithGoogleOption` & auto sign-in | Apache 2.0 |
| AndroidX Media3 (`exoplayer`, `ui`) | `1.5.1` | Local & HTTPS audio/video playback | Apache 2.0 |
| OkHttp | `4.10.0` | Live GitHub REST repository discovery | Apache 2.0 |
| Coil Compose | `2.7.0` | Asynchronous image rendering | Apache 2.0 |
| AndroidX DataStore Preferences | `1.1.7` | Local preference storage support | Apache 2.0 |
| Robolectric / JUnit / Coroutines Test | `4.16.1` / `4.13.2` / `1.10.2` | Local JVM Android unit tests | MIT / EPL / Apache 2.0 |
