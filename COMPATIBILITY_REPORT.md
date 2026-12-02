# MIKASA AI — Device & App Compatibility Report

## Target Platform Constraints
- **Configured `minSdk`**: `24` (`targetSdk = 36`), engineered specifically around Android 11 (API 30+) package visibility (`<queries>`) and scoped media access (`PickVisualMedia` / `OpenDocument`).
- **Primary Target ABI**: Tested and telemetry-aware for ARM64 (`arm64-v8a`) handhelds and tablets/foldables (`BoxWithConstraints` adaptive rail at `600.dp`).

## Honest App Integration Architecture
Android sandboxes third-party APKs with signature isolation and Play Integrity checks. MIKASA AI classifies every discovered launcher app honestly into three transparent modes:

1. **Mode A — Virtual Web Runtime (`VIRTUAL`)**
   - Apps with rich web runtimes (Chrome/Browsers, Telegram Web, GitHub, Facebook/Instagram Web) open inside an isolated in-app `WebView` window managed by MIKASA's multi-window canvas.
2. **Mode B — Connected Integration (`CONNECTED`)**
   - Apps with official embeds or documented Android Intent protocols (YouTube, WhatsApp Share/Deep Link, Messenger Share/Web, Gmail `mailto`) integrate via verified Intents or official WebView embeds—never DRM bypassing or private inbox scraping.
3. **Mode C — Native Launch Fallback (`NATIVE`)**
   - Financial/banking apps (`bKash`, `Nagad`, wallets), DRM-protected apps, and standalone native games/utilities cannot be embedded into another app's process without violating Play Integrity. MIKASA displays an honest explanation and offers a confirmation-gated native launch fallback.

## Overlay Policy Compliance
- Internal multi-window management runs entirely inside MIKASA's Compose `BoxWithConstraints` desktop canvas and **never requires `SYSTEM_ALERT_WINDOW`**.
- An optional settings link allows users to inspect Android's overlay permission (`Settings.ACTION_MANAGE_OVERLAY_PERMISSION`) if desired.
