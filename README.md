# MIKASA AI — Personal AI Workspace (Web Edition)

Rewritten from the original Android (Jetpack Compose) repository into a full-stack **React + TypeScript + Vite + Tailwind CSS v4 + Express** web application powered by server-side Gemini AI (`@google/genai`).

## Core Features

- **Dual AI Companions (Mikasa & Eren)**: Real-time persona & accent theming (`#F43F5E` / `#38BDF8`), animated SVG avatar telemetry stage, emotion states, conversation management, and image attachment analysis.
- **Natural-Language Tool & Command Routing**: Parses intents in chat (`open_window`, `open_app`, `switch_companion`, `device_telemetry`, `create_task`, `youtube_search`, `github_research`, `draft_sms`, `set_alarm`) with explicit confirmation dialogs for external actions.
- **Multi-Window Spatial Workspace**: Draggable, resizable, minimizable, maximizable, and tileable internal windows (`AI Chat`, `Virtual Browser`, `Notes`, `Calculator`, `Device & Files`, `YouTube Mini`, `Media Engine`).
- **Apps Discovery (Mode A / B / C)**: Categorized directory of Virtual Web Runtime, Connected Integration, and Native Fallback apps with pinning to workspace.
- **YouTube Workspace & Persistent Media Engine**: Embedded YouTube search player with AI video topic synthesis plus a persistent HTML5 audio/video player with speed controls and a mini-bar that continues playing across routes.
- **Live Voice Mode**: Web Speech Recognition (`SpeechRecognition` / `webkitSpeechRecognition`) and companion-tuned Speech Synthesis (`window.speechSynthesis`) supporting English, Bangla, Japanese, Hindi, and Arabic.
- **Productivity & Intelligence Modules**: Live Hardware Telemetry & Phone Composer (`tel:` / `sms:`), Multimodal Library (image & code/text document AI analysis), Deep GitHub Research & Briefing, Projects Hub, Priority Tasks, Personal Memory Engine, Settings & Privacy, and Admin Control Center.

## Architecture & Scripts

- `server.ts`: Express server on `0.0.0.0:3000` handling server-side `/api/ai/*` routes (`parse-command`, `chat-stream` SSE, `analyze-image`, `analyze-document`, `research`, `summarize-media`) and serving Vite middleware in dev or `dist/` in production.
- `src/`: React 19 SPA with `WorkspaceContext`, `MediaPlaybackContext`, and 17 routes.

```bash
npm install
npm run dev      # Starts Express + Vite on http://0.0.0.0:3000
npm run build    # Builds Vite client bundle into dist/
npm run start    # Runs production server via Node.js
npm run lint     # Runs ESLint across TypeScript/TSX sources
```

## Browser Adaptations & Limitations

- **Device & App Discovery**: Browser runtimes cannot enumerate native installed Android APK packages or capture OS-level overlays, so app discovery uses a curated Mode A/B/C web-capable catalog and telemetry uses Web APIs (`navigator.getBattery()`, `navigator.storage.estimate()`, `deviceMemory`, `hardwareConcurrency`) with safe fallbacks when restricted.
- **Dialer / SMS / Alarms**: Triggered via user-initiated `tel:` / `sms:` protocol handlers or saved as task reminders rather than native Android intents.
- **Persistence**: User profiles, chats, memories, tasks, projects, library summaries, and admin studio state persist in browser `localStorage`.
