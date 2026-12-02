import type { DeviceTelemetry, DiscoveredDeviceApp } from "../types/models";

interface NavigatorExtended extends Navigator {
  deviceMemory?: number;
  getBattery?: () => Promise<{
    level: number;
    charging: boolean;
  }>;
}

export async function collectDeviceTelemetry(): Promise<DeviceTelemetry> {
  const nav = navigator as NavigatorExtended;
  let batteryPercent = 100;
  let charging = true;

  try {
    if (typeof nav.getBattery === "function") {
      const bat = await nav.getBattery();
      batteryPercent = Math.round((bat.level ?? 1) * 100);
      charging = Boolean(bat.charging);
    }
  } catch {
    // Graceful fallback when Battery Status API is restricted
  }

  let freeStorageGb = 32.0;
  let totalStorageGb = 64.0;
  try {
    if (navigator.storage && typeof navigator.storage.estimate === "function") {
      const est = await navigator.storage.estimate();
      if (est.quota && est.quota > 0) {
        const total = est.quota / (1024 * 1024 * 1024);
        const used = (est.usage || 0) / (1024 * 1024 * 1024);
        totalStorageGb = Number(total.toFixed(1));
        freeStorageGb = Number(Math.max(0, total - used).toFixed(1));
      }
    }
  } catch {
    // Fallback
  }

  const totalRamGb = nav.deviceMemory ?? 8;
  const totalRamMb = totalRamGb * 1024;
  const availableRamMb = Math.round(totalRamMb * 0.62);
  const cpuCores = navigator.hardwareConcurrency || 4;
  const ua = navigator.userAgent || "Web Browser";
  const platform = navigator.platform || "Web";

  let osVersion = "Web Runtime";
  if (/Windows/i.test(ua)) osVersion = "Windows";
  else if (/Mac OS X/i.test(ua)) osVersion = "macOS";
  else if (/Android/i.test(ua)) osVersion = "Android Web";
  else if (/Linux/i.test(ua)) osVersion = "Linux";
  else if (/iPhone|iPad/i.test(ua)) osVersion = "iOS Web";

  return {
    deviceModel: `${platform} (${cpuCores} cores)`,
    manufacturer: "Web",
    osVersion,
    runtimeLabel: `Web · ${cpuCores} Cores`,
    cpuCores,
    batteryPercent,
    charging,
    freeStorageGb,
    totalStorageGb,
    availableRamMb,
    totalRamMb,
    online: navigator.onLine,
    screenResolution: `${window.screen.width}×${window.screen.height}`,
  };
}

export function discoverWorkspaceApps(): DiscoveredDeviceApp[] {
  return [
    {
      packageName: "com.google.android.youtube",
      appName: "YouTube",
      versionName: "19.45",
      category: "Video",
      operatingMode: "CONNECTED",
      compatibilityReason:
        "Supported via MIKASA YouTube Workspace & official embedded player. Protected stream ripping is disabled.",
      webUrl: "https://m.youtube.com",
      supportedCapabilities: ["In-App Playback", "Search", "AI Q&A"],
      accentColor: "#F43F5E",
      shortGlyph: "YT",
    },
    {
      packageName: "com.android.chrome",
      appName: "Web Browser",
      versionName: "131.0",
      category: "Browser",
      operatingMode: "VIRTUAL",
      compatibilityReason:
        "Mode A Virtual Web Runtime: isolated in-app browser session inside MIKASA multi-window workspace.",
      webUrl: "https://en.wikipedia.org/wiki/Artificial_intelligence",
      supportedCapabilities: ["Multi-Window", "Isolated Session", "AI Summary"],
      accentColor: "#38BDF8",
      shortGlyph: "WB",
    },
    {
      packageName: "com.github.android",
      appName: "GitHub",
      versionName: "1.170",
      category: "Productivity",
      operatingMode: "VIRTUAL",
      compatibilityReason:
        "Full GitHub REST search integration + isolated Web workspace inside MIKASA.",
      webUrl: "https://github.com",
      supportedCapabilities: ["REST Research", "Web Runtime", "AI Analysis"],
      accentColor: "#8B5CF6",
      shortGlyph: "GH",
    },
    {
      packageName: "org.telegram.messenger",
      appName: "Telegram",
      versionName: "11.2",
      category: "Messaging",
      operatingMode: "VIRTUAL",
      compatibilityReason:
        "Supports isolated Telegram Web session inside MIKASA Workspace plus Share routing.",
      webUrl: "https://web.telegram.org",
      supportedCapabilities: ["Isolated Web Session", "Share Intent", "Multi-Window"],
      accentColor: "#38BDF8",
      shortGlyph: "TG",
    },
    {
      packageName: "com.facebook.orca",
      appName: "Messenger",
      versionName: "480.0",
      category: "Messaging",
      operatingMode: "CONNECTED",
      compatibilityReason:
        "Personal Messenger private inbox APIs are restricted by Meta. Supported via web session or Share confirmation.",
      webUrl: "https://www.messenger.com",
      supportedCapabilities: ["Web Session", "Share Intent", "Draft & Confirm"],
      accentColor: "#3B82F6",
      shortGlyph: "MS",
    },
    {
      packageName: "com.whatsapp",
      appName: "WhatsApp",
      versionName: "2.24",
      category: "Messaging",
      operatingMode: "CONNECTED",
      compatibilityReason:
        "WhatsApp is signature-protected; supported via verified deep-link & Share confirmation.",
      webUrl: "https://web.whatsapp.com",
      supportedCapabilities: ["Draft & Confirm", "Share Intent", "External Launch"],
      accentColor: "#10B981",
      shortGlyph: "WA",
    },
    {
      packageName: "com.google.android.gm",
      appName: "Gmail",
      versionName: "2024.11",
      category: "Productivity",
      operatingMode: "CONNECTED",
      compatibilityReason:
        "Supported via mailto compose intents and web workspace with user confirmation.",
      webUrl: "https://mail.google.com",
      supportedCapabilities: ["Compose Intent", "Web Runtime", "AI Drafting"],
      accentColor: "#F43F5E",
      shortGlyph: "GM",
    },
    {
      packageName: "com.instagram.android",
      appName: "Instagram",
      versionName: "358.0",
      category: "Social Media",
      operatingMode: "VIRTUAL",
      compatibilityReason:
        "Protected native package cannot be embedded directly; web session & confirmed external launch supported.",
      webUrl: "https://www.instagram.com",
      supportedCapabilities: ["Web Session", "Share Intent"],
      accentColor: "#FB7185",
      shortGlyph: "IG",
    },
    {
      packageName: "com.facebook.katana",
      appName: "Facebook",
      versionName: "490.0",
      category: "Social Media",
      operatingMode: "VIRTUAL",
      compatibilityReason:
        "Supported via external web runtime with explicit confirmation.",
      webUrl: "https://m.facebook.com",
      supportedCapabilities: ["Web Session", "Share Intent"],
      accentColor: "#3B82F6",
      shortGlyph: "FB",
    },
    {
      packageName: "com.spotify.music",
      appName: "Spotify",
      versionName: "8.9",
      category: "Music",
      operatingMode: "CONNECTED",
      compatibilityReason:
        "Audio streaming integration & Media3 playback workspace companion.",
      webUrl: "https://open.spotify.com",
      supportedCapabilities: ["Web Player", "Media Workspace"],
      accentColor: "#10B981",
      shortGlyph: "SP",
    },
    {
      packageName: "notion.id",
      appName: "Notion",
      versionName: "0.6",
      category: "Productivity",
      operatingMode: "VIRTUAL",
      compatibilityReason:
        "Productivity workspace notes & roadmap sync inside MIKASA.",
      webUrl: "https://www.notion.so",
      supportedCapabilities: ["Projects Sync", "Web Runtime"],
      accentColor: "#A3B3C9",
      shortGlyph: "NT",
    },
    {
      packageName: "com.google.android.apps.photos",
      appName: "Photos & Gallery",
      versionName: "7.0",
      category: "Gallery",
      operatingMode: "CONNECTED",
      compatibilityReason:
        "Connected via Multimodal Library photo picker for Gemini Vision Q&A.",
      webUrl: null,
      supportedCapabilities: ["Multimodal Vision", "Image Analysis"],
      accentColor: "#F59E0B",
      shortGlyph: "PH",
    },
    {
      packageName: "com.android.settings",
      appName: "System Settings",
      versionName: "1.0",
      category: "System Tools",
      operatingMode: "NATIVE",
      compatibilityReason:
        "System configuration and privacy controls managed inside MIKASA Settings.",
      webUrl: null,
      supportedCapabilities: ["Telemetry", "Privacy Controls"],
      accentColor: "#64748B",
      shortGlyph: "ST",
    },
    {
      packageName: "com.google.android.apps.walletnfcrel",
      appName: "Wallet & Pay",
      versionName: "2.4",
      category: "Other",
      operatingMode: "NATIVE",
      compatibilityReason:
        "Financial & DRM-protected apps cannot be virtualized for security. Native launch only.",
      webUrl: null,
      supportedCapabilities: ["Native Launch Only"],
      accentColor: "#F59E0B",
      shortGlyph: "WL",
    },
  ];
}

export function launchExternalUrl(url: string): boolean {
  try {
    const a = document.createElement("a");
    a.href = url;
    a.target = "_blank";
    a.rel = "noopener noreferrer";
    a.click();
    return true;
  } catch {
    return false;
  }
}

export function openSmsComposer(recipient: string, message: string): boolean {
  try {
    const clean = recipient.trim();
    const body = encodeURIComponent(message);
    const href = clean ? `sms:${encodeURIComponent(clean)}?body=${body}` : `sms:?body=${body}`;
    window.location.href = href;
    return true;
  } catch {
    return false;
  }
}

export function openDialer(phoneNumber: string): boolean {
  try {
    const clean = phoneNumber.trim();
    window.location.href = clean ? `tel:${encodeURIComponent(clean)}` : "tel:";
    return true;
  } catch {
    return false;
  }
}

export interface VoiceStatus {
  listening: boolean;
  speaking: boolean;
  partialTranscript: string;
  ttsReady: boolean;
  recognitionAvailable: boolean;
  error: string | null;
}

interface SpeechRecognitionAlternativeLike {
  transcript: string;
}

interface SpeechRecognitionResultLike {
  isFinal: boolean;
  0: SpeechRecognitionAlternativeLike;
}

interface SpeechRecognitionEventLike {
  results: ArrayLike<SpeechRecognitionResultLike>;
}

interface SpeechRecognitionErrorEventLike {
  error: string;
}

interface SpeechRecognitionLike {
  lang: string;
  interimResults: boolean;
  continuous: boolean;
  onstart: (() => void) | null;
  onresult: ((event: SpeechRecognitionEventLike) => void) | null;
  onerror: ((event: SpeechRecognitionErrorEventLike) => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
  abort: () => void;
}

type SpeechRecognitionCtor = new () => SpeechRecognitionLike;

export function getSpeechRecognitionCtor(): SpeechRecognitionCtor | null {
  const win = window as unknown as {
    SpeechRecognition?: SpeechRecognitionCtor;
    webkitSpeechRecognition?: SpeechRecognitionCtor;
  };
  return win.SpeechRecognition || win.webkitSpeechRecognition || null;
}

let activeSpeechToken = 0;

function stripMarkdownForSpeech(raw: string): string {
  return raw
    .replace(/```[\s\S]*?```/g, " code snippet ")
    .replace(/`([^`]+)`/g, "$1")
    .replace(/https?:\/\/\S+/g, "link")
    .replace(/[*#_~>|]/g, " ")
    .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
    .replace(/\s+/g, " ")
    .trim();
}

function splitSpeechChunks(cleanText: string, maxLen = 200): string[] {
  const sentences = cleanText
    .split(/(?<=[.!?।])\s+/)
    .map((s) => s.trim())
    .filter(Boolean);
  const chunks: string[] = [];
  let current = "";
  for (const s of sentences) {
    if ((current + " " + s).trim().length <= maxLen) {
      current = (current + " " + s).trim();
    } else {
      if (current) chunks.push(current);
      if (s.length <= maxLen) {
        current = s;
      } else {
        for (let i = 0; i < s.length; i += maxLen) {
          chunks.push(s.slice(i, i + maxLen));
        }
        current = "";
      }
    }
  }
  if (current) chunks.push(current);
  return chunks.length ? chunks : [cleanText];
}

export interface BrowserSpeechVoiceInfo {
  voiceURI: string;
  name: string;
  lang: string;
  localService: boolean;
}

export function listAvailableSpeechVoices(): BrowserSpeechVoiceInfo[] {
  if (typeof window === "undefined" || !("speechSynthesis" in window)) return [];
  return window.speechSynthesis.getVoices().map((v) => ({
    voiceURI: v.voiceURI,
    name: v.name,
    lang: v.lang,
    localService: v.localService,
  }));
}

export function subscribeSpeechVoicesChanged(cb: () => void): () => void {
  if (typeof window === "undefined" || !("speechSynthesis" in window)) return () => {};
  const synth = window.speechSynthesis;
  synth.addEventListener?.("voiceschanged", cb);
  return () => {
    synth.removeEventListener?.("voiceschanged", cb);
  };
}

export function playCustomAudioClip(dataUrl: string): Promise<void> {
  return new Promise((resolve) => {
    try {
      const audio = new Audio(dataUrl);
      audio.onended = () => resolve();
      audio.onerror = () => resolve();
      audio.play().catch(() => resolve());
    } catch {
      resolve();
    }
  });
}

function selectPreferredVoice(
  voices: SpeechSynthesisVoice[],
  languageTag: string,
  companionGender: string,
  preferredVoiceURI?: string | null
): SpeechSynthesisVoice | null {
  if (!voices.length) return null;
  if (preferredVoiceURI && preferredVoiceURI.trim()) {
    const exact = voices.find(
      (v) => v.voiceURI === preferredVoiceURI || v.name === preferredVoiceURI
    );
    if (exact) return exact;
  }

  const langPrefix = (languageTag || "en-US").split("-")[0].toLowerCase();
  const isFemale = companionGender.toLowerCase() !== "male";

  const matchingLang = voices.filter(
    (v) =>
      v.lang.toLowerCase() === languageTag.toLowerCase() ||
      v.lang.toLowerCase().startsWith(langPrefix)
  );
  const pool = matchingLang.length ? matchingLang : voices;

  const femaleHints = ["female", "zira", "samantha", "victoria", "aria", "jenny", "natural", "google", "tanisha", "kalpana", "lekha"];
  const maleHints = ["male", "david", "mark", "guy", "daniel", "alex", "ryan", "prabhat", "hemant"];
  const hints = isFemale ? femaleHints : maleHints;

  const matchedGender = pool.find((v) =>
    hints.some((h) => v.name.toLowerCase().includes(h))
  );
  return matchedGender || pool[0] || null;
}

export function unlockAudioTts(): void {
  if (typeof window === "undefined" || !("speechSynthesis" in window)) return;
  try {
    window.speechSynthesis.getVoices();
    const warm = new SpeechSynthesisUtterance(" ");
    warm.volume = 0;
    window.speechSynthesis.speak(warm);
  } catch {
    // ignore
  }
}

export function speakText(
  text: string,
  languageTag: string,
  pitch: number,
  rate: number,
  onStart?: () => void,
  onEnd?: () => void,
  onError?: (msg: string) => void,
  companionGender = "Female",
  preferredVoiceURI?: string | null
): void {
  const cleaned = stripMarkdownForSpeech(text);
  if (!cleaned) {
    onEnd?.();
    return;
  }
  if (typeof window === "undefined" || !("speechSynthesis" in window)) {
    onError?.("Text-to-Speech is not supported in this browser.");
    return;
  }
  try {
    const token = ++activeSpeechToken;
    window.speechSynthesis.cancel();

    const chunks = splitSpeechChunks(cleaned.slice(0, 3600));
    const voices = window.speechSynthesis.getVoices();
    const detectedLang = /[\u0980-\u09FF]/.test(cleaned)
      ? "bn-BD"
      : /[\u3040-\u30FF\u4E00-\u9FAF]/.test(cleaned)
        ? "ja-JP"
        : /[\u0900-\u097F]/.test(cleaned)
          ? "hi-IN"
          : /[\u0600-\u06FF]/.test(cleaned)
            ? "ar-SA"
            : languageTag || "en-US";

    const chosenVoice = selectPreferredVoice(
      voices,
      detectedLang,
      companionGender,
      preferredVoiceURI
    );
    let idx = 0;
    let started = false;

    const speakNext = () => {
      if (token !== activeSpeechToken) return;
      if (idx >= chunks.length) {
        onEnd?.();
        return;
      }
      const utterance = new SpeechSynthesisUtterance(chunks[idx++]);
      utterance.lang = chosenVoice?.lang || detectedLang;
      if (chosenVoice) utterance.voice = chosenVoice;
      utterance.pitch = Math.min(2, Math.max(0.5, pitch));
      utterance.rate = Math.min(2, Math.max(0.5, rate));
      utterance.onstart = () => {
        if (token !== activeSpeechToken) return;
        if (!started) {
          started = true;
          onStart?.();
        }
      };
      utterance.onend = () => {
        if (token !== activeSpeechToken) return;
        speakNext();
      };
      utterance.onerror = () => {
        if (token !== activeSpeechToken) return;
        onEnd?.();
      };
      window.speechSynthesis.speak(utterance);
    };

    speakNext();
  } catch (err) {
    onError?.(err instanceof Error ? err.message : "Unable to speak text aloud.");
  }
}

export function stopSpeaking(): void {
  activeSpeechToken++;
  if (typeof window !== "undefined" && "speechSynthesis" in window) {
    window.speechSynthesis.cancel();
  }
}
