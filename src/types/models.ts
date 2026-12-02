export type CompanionEmotion =
  | "Neutral"
  | "Happy"
  | "Calm"
  | "Thinking"
  | "Analytical"
  | "Listening"
  | "Speaking"
  | "Excited";

export type AppOperatingMode = "VIRTUAL" | "CONNECTED" | "NATIVE";

export type AppCategory =
  | "All"
  | "Social Media"
  | "Messaging"
  | "Browser"
  | "Video"
  | "Music"
  | "Gallery"
  | "Productivity"
  | "System Tools"
  | "Other";

export type WindowType =
  | "AI_CHAT"
  | "BROWSER"
  | "NOTES"
  | "CALCULATOR"
  | "FILE_VIEWER"
  | "YOUTUBE"
  | "MEDIA3";

export type RouteId =
  | "home"
  | "chat"
  | "apps"
  | "workspace"
  | "hub"
  | "youtube"
  | "media"
  | "voice"
  | "phone"
  | "library"
  | "research"
  | "projects"
  | "tasks"
  | "memories"
  | "settings"
  | "profile"
  | "admin";

export interface AuthUser {
  uid: string;
  displayName: string;
  email: string;
  photoUrl: string | null;
  isAdmin: boolean;
}

export interface UserProfile {
  id: string;
  userId: string;
  displayName: string;
  email: string;
  photoUrl: string | null;
  activeCompanionId: string;
  preferredLanguage: string;
  lowPerformanceMode: boolean;
  floatingAssistantOptIn: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Conversation {
  id: string;
  userId: string;
  companionId: string;
  title: string;
  lastMessage: string;
  archived: boolean;
  temporary: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessage {
  id: string;
  userId: string;
  companionId: string;
  role: "user" | "model" | "system";
  content: string;
  emotion: string;
  attachmentLabel?: string | null;
  attachmentDataUrl?: string | null;
  createdAt: string;
}

export interface CompanionMemory {
  id: string;
  userId: string;
  companionId: string;
  title: string;
  content: string;
  source: string;
  createdAt: string;
  updatedAt: string;
}

export interface WorkspaceApp {
  id: string;
  userId: string;
  packageName: string;
  appName: string;
  category: string;
  operatingMode: AppOperatingMode;
  compatibilityReason: string;
  webUrl: string | null;
  pinned: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface WorkspaceWindow {
  id: string;
  userId: string;
  title: string;
  windowType: WindowType;
  targetPackage: string | null;
  urlOrPath: string | null;
  noteContent: string | null;
  minimized: boolean;
  maximized: boolean;
  posX: number;
  posY: number;
  widthDp: number;
  heightDp: number;
  zIndex: number;
  createdAt: string;
  updatedAt: string;
}

export interface UserProject {
  id: string;
  userId: string;
  title: string;
  description: string;
  status: "ACTIVE" | "PAUSED" | "COMPLETED";
  createdAt: string;
  updatedAt: string;
}

export interface UserTask {
  id: string;
  userId: string;
  projectId: string | null;
  title: string;
  notes: string;
  priority: "LOW" | "MEDIUM" | "HIGH";
  completed: boolean;
  dueLabel: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface MediaHistoryItem {
  id: string;
  userId: string;
  title: string;
  sourceType: "YOUTUBE" | "MEDIA3_LOCAL" | "MEDIA3_REMOTE";
  uriOrVideoId: string;
  positionMs: number;
  favorite: boolean;
  aiSummary: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ActionLog {
  id: string;
  userId: string;
  companionId: string;
  command: string;
  toolName: string;
  status: "EXECUTED" | "CANCELLED" | "FAILED";
  details: string;
  createdAt: string;
}

export interface LibraryItem {
  id: string;
  userId: string;
  title: string;
  mimeType: string;
  summary: string;
  contentSnippet: string;
  createdAt: string;
  updatedAt: string;
}

export interface CustomVoiceProfile {
  id: string;
  name: string;
  languageTag: string;
  browserVoiceURI: string;
  pitch: number;
  rate: number;
  samplePhrase: string;
  audioClipDataUrl?: string | null;
  audioClipName?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CharacterProfile {
  id: string;
  name: string;
  gender: string;
  tagline: string;
  personality: string;
  systemPrompt: string;
  voicePitch: number;
  voiceRate: number;
  voicePresetId?: string | null;
  voiceName?: string | null;
  customAudioClipDataUrl?: string | null;
  accentColorHex: string;
  enabled: boolean;
  version: number;
  createdAt?: string;
  updatedAt?: string;
}

export type AiProviderType = "gemini" | "openai_compatible";

export interface RegisteredAiModel {
  id: string;
  name: string;
  provider: AiProviderType;
  modelId: string;
  endpointUrl?: string;
  description: string;
  supportsVision: boolean;
  supportsTools: boolean;
  enabled: boolean;
  createdAt?: string;
  updatedAt?: string;
}

export type AgiStepActionType =
  | "create_project"
  | "create_task"
  | "create_memory"
  | "open_window"
  | "youtube_search"
  | "github_research"
  | "ai_synthesis";

export interface AgiExecutionStep {
  id: string;
  title: string;
  actionType: AgiStepActionType;
  detail: string;
  targetQuery: string;
  status: "pending" | "running" | "done" | "failed";
  output?: string;
}

export interface AgiMissionPlan {
  goal: string;
  reasoningTrace: string;
  finalBriefing: string;
  steps: AgiExecutionStep[];
}

export interface AdminConfig {
  id: string;
  defaultModel: string;
  activeModelId?: string;
  fastModel: string;
  reasoningModel: string;
  youtubeEnabled: boolean;
  virtualWebEnabled: boolean;
  floatingModeAllowed: boolean;
  voiceEnabled: boolean;
  agiAutonomyEnabled?: boolean;
  maintenanceMode: boolean;
  updatedBy: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface AuditLog {
  id: string;
  actorUid: string;
  actorEmail: string;
  action: string;
  target: string;
  createdAt: string;
}

export interface DiscoveredDeviceApp {
  packageName: string;
  appName: string;
  versionName: string;
  category: AppCategory;
  operatingMode: AppOperatingMode;
  compatibilityReason: string;
  webUrl: string | null;
  supportedCapabilities: string[];
  accentColor: string;
  shortGlyph: string;
}

export interface DeviceTelemetry {
  deviceModel: string;
  manufacturer: string;
  osVersion: string;
  runtimeLabel: string;
  cpuCores: number;
  batteryPercent: number;
  charging: boolean;
  freeStorageGb: number;
  totalStorageGb: number;
  availableRamMb: number;
  totalRamMb: number;
  online: boolean;
  screenResolution: string;
}

export interface PendingConfirmationAction {
  toolName: string;
  title: string;
  description: string;
  targetLabel: string;
  payload: Record<string, string>;
}

export interface GitHubRepoResult {
  fullName: string;
  description: string;
  stars: number;
  language: string;
  url: string;
}

export interface ParsedDeviceCommand {
  toolName: string;
  targetAppOrQuery: string;
  recipient: string;
  messageBody: string;
  companionTarget: string;
  requiresConfirmation: boolean;
  summary: string;
}

export const DEFAULT_COMPANIONS: Record<"mikasa" | "eren", CharacterProfile> = {
  mikasa: {
    id: "mikasa",
    name: "Mikasa",
    gender: "Female",
    tagline: "Calm, protective & context-aware workspace orchestrator",
    personality:
      "Intelligent, caring, calm, helpful, confident, natural, and deeply focused on keeping your device and workflows organized.",
    systemPrompt:
      "You are MIKASA, an intelligent, calm, caring, and highly capable female AI companion inside MIKASA AI—a Personal AI Workspace. You speak naturally in English, Bangla, or Banglish when asked. You help organize apps, windows, media, files, and daily tasks accurately, and you never fabricate unavailable device permissions or fake execution.",
    voicePitch: 1.12,
    voiceRate: 1.0,
    accentColorHex: "#F43F5E",
    enabled: true,
    version: 1,
  },
  eren: {
    id: "eren",
    name: "Eren",
    gender: "Male",
    tagline: "Direct, analytical & decisive technical strategist",
    personality:
      "Intelligent, confident, analytical, friendly, direct, and independent—built for deep research, coding, and decisive action.",
    systemPrompt:
      "You are EREN, an intelligent, analytical, confident, and direct male AI companion inside MIKASA AI—a Personal AI Workspace. You excel at technical research, architecture, GitHub analysis, workspace command planning, and clear explanations in English, Bangla, or Banglish. You are always honest about browser and runtime constraints.",
    voicePitch: 0.85,
    voiceRate: 1.04,
    accentColorHex: "#38BDF8",
    enabled: true,
    version: 1,
  },
};

export const APP_CATEGORIES: AppCategory[] = [
  "All",
  "Social Media",
  "Messaging",
  "Browser",
  "Video",
  "Music",
  "Gallery",
  "Productivity",
  "System Tools",
  "Other",
];

export const OPERATING_MODE_META: Record<
  AppOperatingMode,
  { label: string; badge: string; color: string }
> = {
  VIRTUAL: {
    label: "Mode A · Virtual Web Runtime",
    badge: "VIRTUAL",
    color: "#38BDF8",
  },
  CONNECTED: {
    label: "Mode B · Connected Integration",
    badge: "CONNECTED",
    color: "#10B981",
  },
  NATIVE: {
    label: "Mode C · Native Launch Fallback",
    badge: "NATIVE",
    color: "#F59E0B",
  },
};

export const DEFAULT_REGISTERED_MODELS: RegisteredAiModel[] = [
  {
    id: "model_gemini_4_hydrogen",
    name: "Gemini 4 Hydrogen (Default)",
    provider: "gemini",
    modelId: "gemini-4-hydrogen",
    description: "Balanced primary reasoning, chat, voice, AGI planning, and multimodal analysis.",
    supportsVision: true,
    supportsTools: true,
    enabled: true,
  },
  {
    id: "model_gemini_3_1_flash_lite",
    name: "Gemini 3.1 Flash Lite (Ultra Fast)",
    provider: "gemini",
    modelId: "gemini-3.1-flash-lite",
    description: "Low-latency voice commands, quick routing, and fast responses.",
    supportsVision: true,
    supportsTools: true,
    enabled: true,
  },
  {
    id: "model_gemini_4_neon",
    name: "Gemini 4 Neon (Deep Coding & STEM)",
    provider: "gemini",
    modelId: "gemini-4-neon",
    description: "Advanced coding, architecture, math, and deep AGI task decomposition.",
    supportsVision: true,
    supportsTools: true,
    enabled: true,
  },
  {
    id: "model_local_ollama_llama",
    name: "Local Ollama / OpenAI-Compatible",
    provider: "openai_compatible",
    modelId: "llama3.2",
    endpointUrl: "http://127.0.0.1:11434/v1",
    description: "Self-hosted or OpenAI-compatible server endpoint (no Gemini key required for local Ollama).",
    supportsVision: false,
    supportsTools: true,
    enabled: true,
  },
];

