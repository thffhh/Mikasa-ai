import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import {
  type ActionLog,
  type AdminConfig,
  type AgiExecutionStep,
  type AgiMissionPlan,
  type AuditLog,
  type AuthUser,
  type CharacterProfile,
  type ChatMessage,
  type CompanionEmotion,
  type CompanionMemory,
  type Conversation,
  type CustomVoiceProfile,
  DEFAULT_COMPANIONS,
  DEFAULT_REGISTERED_MODELS,
  type DeviceTelemetry,
  type DiscoveredDeviceApp,
  type GitHubRepoResult,
  type LibraryItem,
  type MediaHistoryItem,
  type ParsedDeviceCommand,
  type PendingConfirmationAction,
  type RegisteredAiModel,
  type RouteId,
  type UserProfile,
  type UserProject,
  type UserTask,
  type WindowType,
  type WorkspaceApp,
  type WorkspaceWindow,
} from "../types/models";
import {
  collectDeviceTelemetry,
  discoverWorkspaceApps,
  getSpeechRecognitionCtor,
  launchExternalUrl,
  openSmsComposer,
  playCustomAudioClip,
  speakText,
  stopSpeaking,
  unlockAudioTts,
  type VoiceStatus,
} from "../services/deviceEngine";
import {
  type AiServerStatus,
  analyzeDocumentText,
  analyzeImageWithPrompt,
  fetchAiServerStatus,
  generateAgiMissionPlan,
  inferEmotion,
  parseNaturalCommand,
  runLiveResearch,
  streamCompanionReply,
  summarizeMediaTopic,
  testAiModelConnection,
} from "../services/aiClient";

export interface AiStreamUiState {
  isStreaming: boolean;
  streamingText: string;
  errorMessage: string | null;
  emotion: CompanionEmotion;
}

export interface ResearchUiState {
  isLoading: boolean;
  stepLabel: string;
  repos: GitHubRepoResult[];
  briefing: string;
  error: string | null;
}

export interface MediaPlayerUiState {
  activeTitle: string;
  activeSourceType: string;
  activeUriOrId: string;
  youtubeQuery: string;
  aiSummary: string;
  isSummarizing: boolean;
}

interface PersistedUserData {
  profile: UserProfile;
  conversations: Conversation[];
  messagesByConv: Record<string, ChatMessage[]>;
  memories: CompanionMemory[];
  workspaceApps: WorkspaceApp[];
  workspaceWindows: WorkspaceWindow[];
  projects: UserProject[];
  tasks: UserTask[];
  mediaHistory: MediaHistoryItem[];
  actionLogs: ActionLog[];
  libraryItems: LibraryItem[];
}

export interface AgiMissionUiState {
  isRunning: boolean;
  plan: AgiMissionPlan | null;
  error: string | null;
}

interface PersistedGlobalData {
  characters: CharacterProfile[];
  customVoices: CustomVoiceProfile[];
  registeredModels: RegisteredAiModel[];
  adminConfig: AdminConfig;
  auditLogs: AuditLog[];
}

const AUTH_KEY = "mikasa_ai_auth_v1";
const GLOBAL_KEY = "mikasa_ai_global_v1";
const USER_PREFIX = "mikasa_ai_user_v1_";

function makeId(prefix = "id"): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return `${prefix}_${crypto.randomUUID().slice(0, 12)}`;
  }
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}

function nowIso(): string {
  return new Date().toISOString();
}

function createInitialUserData(user: AuthUser): PersistedUserData {
  const ts = nowIso();
  return {
    profile: {
      id: user.uid,
      userId: user.uid,
      displayName: user.displayName,
      email: user.email,
      photoUrl: user.photoUrl,
      activeCompanionId: "mikasa",
      preferredLanguage: "en-US",
      lowPerformanceMode: false,
      floatingAssistantOptIn: true,
      createdAt: ts,
      updatedAt: ts,
    },
    conversations: [],
    messagesByConv: {},
    memories: [],
    workspaceApps: [],
    workspaceWindows: [],
    projects: [],
    tasks: [],
    mediaHistory: [],
    actionLogs: [],
    libraryItems: [],
  };
}

function defaultCustomVoices(): CustomVoiceProfile[] {
  const ts = nowIso();
  return [
    {
      id: "voice_mikasa_soft",
      name: "Mikasa Natural Soft",
      languageTag: "en-US",
      browserVoiceURI: "",
      pitch: 1.12,
      rate: 1.0,
      samplePhrase: "Hello, I am Mikasa. Your workspace is organized and ready.",
      audioClipDataUrl: null,
      audioClipName: null,
      createdAt: ts,
      updatedAt: ts,
    },
    {
      id: "voice_eren_tactical",
      name: "Eren Deep Tactical",
      languageTag: "en-US",
      browserVoiceURI: "",
      pitch: 0.85,
      rate: 1.04,
      samplePhrase: "Eren online. Tell me the objective and let us execute.",
      audioClipDataUrl: null,
      audioClipName: null,
      createdAt: ts,
      updatedAt: ts,
    },
  ];
}

function loadGlobalData(): PersistedGlobalData {
  try {
    const raw = localStorage.getItem(GLOBAL_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as PersistedGlobalData;
      return {
        characters:
          parsed.characters && parsed.characters.length > 0
            ? parsed.characters
            : [DEFAULT_COMPANIONS.mikasa, DEFAULT_COMPANIONS.eren],
        customVoices:
          parsed.customVoices && parsed.customVoices.length > 0
            ? parsed.customVoices
            : defaultCustomVoices(),
        registeredModels:
          parsed.registeredModels && parsed.registeredModels.length > 0
            ? parsed.registeredModels
            : DEFAULT_REGISTERED_MODELS,
        adminConfig: parsed.adminConfig || {
          id: "global",
          defaultModel: "gemini-4-hydrogen",
          activeModelId: "model_gemini_4_hydrogen",
          fastModel: "gemini-3.1-flash-lite",
          reasoningModel: "gemini-4-hydrogen",
          youtubeEnabled: true,
          virtualWebEnabled: true,
          floatingModeAllowed: true,
          voiceEnabled: true,
          agiAutonomyEnabled: true,
          maintenanceMode: false,
          updatedBy: "system",
        },
        auditLogs: parsed.auditLogs || [],
      };
    }
  } catch {
    // Ignore corrupt localStorage
  }
  return {
    characters: [DEFAULT_COMPANIONS.mikasa, DEFAULT_COMPANIONS.eren],
    customVoices: defaultCustomVoices(),
    registeredModels: DEFAULT_REGISTERED_MODELS,
    adminConfig: {
      id: "global",
      defaultModel: "gemini-4-hydrogen",
      activeModelId: "model_gemini_4_hydrogen",
      fastModel: "gemini-3.1-flash-lite",
      reasoningModel: "gemini-4-hydrogen",
      youtubeEnabled: true,
      virtualWebEnabled: true,
      floatingModeAllowed: true,
      voiceEnabled: true,
      agiAutonomyEnabled: true,
      maintenanceMode: false,
      updatedBy: "system",
    },
    auditLogs: [],
  };
}

function loadUserData(user: AuthUser): PersistedUserData {
  try {
    const raw = localStorage.getItem(`${USER_PREFIX}${user.uid}`);
    if (raw) {
      const parsed = JSON.parse(raw) as PersistedUserData;
      const migratedFlagKey = `mikasa_floating_v2_${user.uid}`;
      if (!localStorage.getItem(migratedFlagKey)) {
        localStorage.setItem(migratedFlagKey, "1");
        parsed.profile = { ...parsed.profile, floatingAssistantOptIn: true };
      }
      return parsed;
    }
  } catch {
    // Ignore corrupt localStorage
  }
  localStorage.setItem(`mikasa_floating_v2_${user.uid}`, "1");
  return createInitialUserData(user);
}

interface WorkspaceContextValue {
  authUser: AuthUser | null;
  signInWithGoogle: (asAdmin?: boolean) => void;
  signOut: () => void;

  userProfile: UserProfile | null;
  characters: CharacterProfile[];
  customVoices: CustomVoiceProfile[];
  registeredModels: RegisteredAiModel[];
  activeModel: RegisteredAiModel;
  adminConfig: AdminConfig;
  aiServerStatus: AiServerStatus;
  refreshAiStatus: () => Promise<void>;
  testActiveModel: (overrideModel?: RegisteredAiModel) => Promise<{
    ok: boolean;
    latencyMs?: number;
    modelUsed?: string;
    reply?: string;
    error?: string;
  }>;
  conversations: Conversation[];
  activeConversationId: string | null;
  messages: ChatMessage[];
  memories: CompanionMemory[];
  workspaceApps: WorkspaceApp[];
  workspaceWindows: WorkspaceWindow[];
  projects: UserProject[];
  tasks: UserTask[];
  mediaHistory: MediaHistoryItem[];
  actionLogs: ActionLog[];
  libraryItems: LibraryItem[];
  auditLogs: AuditLog[];
  isAdmin: boolean;

  discoveredApps: DiscoveredDeviceApp[];
  isScanningApps: boolean;
  deviceTelemetry: DeviceTelemetry;
  aiStreamState: AiStreamUiState;
  agiState: AgiMissionUiState;
  researchState: ResearchUiState;
  mediaState: MediaPlayerUiState;
  pendingAction: PendingConfirmationAction | null;
  statusBanner: string | null;
  requestedRoute: RouteId | null;

  voiceStatus: VoiceStatus;
  handsFreeVoice: boolean;
  setHandsFreeVoice: (enabled: boolean) => void;
  autoSpeakChat: boolean;
  setAutoSpeakChat: (enabled: boolean) => void;
  lastVoiceExchange: { userText: string; replyText: string; companionId: string } | null;
  clearVoiceError: () => void;
  speakAloud: (text: string, langOverride?: string, autoResumeAfter?: boolean) => void;
  stopVoiceSpeaking: () => void;
  startVoiceListening: (langOverride?: string) => void;
  stopVoiceListening: () => void;

  activeCompanion: CharacterProfile;
  consumeRequestedRoute: () => void;
  reportBanner: (msg: string) => void;
  clearBanner: () => void;
  refreshDeviceState: () => Promise<void>;

  switchCompanion: (companionId: string) => void;
  updateLanguage: (langTag: string) => void;
  updatePerformanceMode: (lowPerf: boolean) => void;
  updateFloatingOptIn: (optIn: boolean) => void;

  selectConversation: (convId: string | null) => void;
  startNewConversation: (temporary?: boolean) => void;
  deleteConversation: (convId: string) => void;
  sendChatMessage: (params: {
    userText: string;
    attachmentDataUrl?: string | null;
    attachmentBase64?: string | null;
    attachmentMimeType?: string | null;
    attachmentLabel?: string | null;
    speakAloud?: boolean;
    voiceMode?: boolean;
  }) => Promise<void>;

  confirmPendingAction: () => void;
  dismissPendingAction: () => void;
  requestNativeAppLaunch: (app: DiscoveredDeviceApp) => void;

  togglePinApp: (app: DiscoveredDeviceApp, pin: boolean) => void;
  openWindow: (
    title: string,
    windowType: WindowType,
    targetPackage?: string | null,
    urlOrPath?: string | null,
    noteContent?: string | null
  ) => void;
  focusWindow: (win: WorkspaceWindow) => void;
  moveWindow: (windowId: string, posX: number, posY: number) => void;
  resizeWindow: (windowId: string, widthDp: number, heightDp: number) => void;
  toggleMinimizeWindow: (win: WorkspaceWindow) => void;
  toggleMaximizeWindow: (win: WorkspaceWindow) => void;
  updateWindowContent: (
    windowId: string,
    updates: { urlOrPath?: string | null; noteContent?: string | null }
  ) => void;
  closeWindow: (windowId: string) => void;
  tileVisibleWindows: () => void;

  addMemory: (companionId: string, title: string, content: string, source?: string) => void;
  deleteMemory: (memoryId: string) => void;
  createProject: (title: string, description: string) => void;
  updateProjectStatus: (projectId: string, status: "ACTIVE" | "PAUSED" | "COMPLETED") => void;
  deleteProject: (projectId: string) => void;
  addTask: (
    title: string,
    notes: string,
    priority?: "LOW" | "MEDIUM" | "HIGH",
    projectId?: string | null
  ) => void;
  toggleTask: (taskId: string, completed: boolean) => void;
  deleteTask: (taskId: string) => void;

  analyzeAndSaveImage: (
    title: string,
    base64Data: string,
    mimeType: string,
    prompt: string
  ) => Promise<void>;
  analyzeAndSaveDocument: (
    title: string,
    mimeType: string,
    content: string,
    prompt: string
  ) => Promise<void>;
  deleteLibraryItem: (itemId: string) => void;

  runResearchBriefing: (topic: string) => Promise<void>;
  setYouTubeQuery: (query: string) => void;
  selectActiveMedia: (
    title: string,
    sourceType: "YOUTUBE" | "MEDIA3_LOCAL" | "MEDIA3_REMOTE",
    uriOrId: string
  ) => void;
  toggleMediaFavorite: (mediaId: string, favorite: boolean) => void;
  summarizeMediaTopic: (title: string, contextNotes: string) => Promise<void>;

  runAgiGoal: (goalText: string, speakSummary?: boolean) => Promise<void>;
  clearAgiGoal: () => void;

  previewCustomVoice: (voice: {
    phrase: string;
    languageTag: string;
    pitch: number;
    rate: number;
    browserVoiceURI?: string | null;
    audioClipDataUrl?: string | null;
  }) => Promise<void>;
  adminSaveCharacter: (char: Omit<CharacterProfile, "id"> & { id?: string }) => void;
  adminSaveCustomVoice: (
    voice: Omit<CustomVoiceProfile, "id" | "createdAt" | "updatedAt"> & { id?: string }
  ) => CustomVoiceProfile | null;
  adminDeleteCustomVoice: (voiceId: string) => void;
  adminAssignVoiceToCharacter: (voiceId: string, characterId: string) => void;
  adminSaveModel: (
    model: Omit<RegisteredAiModel, "id" | "createdAt" | "updatedAt"> & { id?: string }
  ) => RegisteredAiModel | null;
  adminDeleteModel: (modelId: string) => void;
  adminSelectActiveModel: (modelId: string) => void;
  adminSaveConfig: (config: AdminConfig) => void;
}

const WorkspaceContext = createContext<WorkspaceContextValue | null>(null);

export const WorkspaceProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [authUser, setAuthUser] = useState<AuthUser | null>(() => {
    try {
      const raw = localStorage.getItem(AUTH_KEY);
      return raw ? (JSON.parse(raw) as AuthUser) : null;
    } catch {
      return null;
    }
  });

  const [globalData, setGlobalData] = useState<PersistedGlobalData>(() => loadGlobalData());
  const [userData, setUserData] = useState<PersistedUserData | null>(() =>
    authUser ? loadUserData(authUser) : null
  );

  const [activeConversationId, setActiveConversationId] = useState<string | null>(null);
  const [discoveredApps, setDiscoveredApps] = useState<DiscoveredDeviceApp[]>(() =>
    discoverWorkspaceApps()
  );
  const [isScanningApps, setIsScanningApps] = useState(false);
  const [deviceTelemetry, setDeviceTelemetry] = useState<DeviceTelemetry>({
    deviceModel: "Web Workspace",
    manufacturer: "Web",
    osVersion: "Web Runtime",
    runtimeLabel: "Web · 4 Cores",
    cpuCores: 4,
    batteryPercent: 100,
    charging: true,
    freeStorageGb: 32,
    totalStorageGb: 64,
    availableRamMb: 4096,
    totalRamMb: 8192,
    online: true,
    screenResolution: "1920×1080",
  });

  const [aiStreamState, setAiStreamState] = useState<AiStreamUiState>({
    isStreaming: false,
    streamingText: "",
    errorMessage: null,
    emotion: "Calm",
  });
  const [agiState, setAgiState] = useState<AgiMissionUiState>({
    isRunning: false,
    plan: null,
    error: null,
  });
  const [aiServerStatus, setAiServerStatus] = useState<AiServerStatus>({
    checked: false,
    geminiConfigured: false,
    customLlmKeyConfigured: false,
    defaultGeminiModel: "gemini-4-hydrogen",
  });
  const [researchState, setResearchState] = useState<ResearchUiState>({
    isLoading: false,
    stepLabel: "",
    repos: [],
    briefing: "",
    error: null,
  });
  const [mediaState, setMediaState] = useState<MediaPlayerUiState>({
    activeTitle: "",
    activeSourceType: "MEDIA3_REMOTE",
    activeUriOrId: "",
    youtubeQuery: "lofi coding focus",
    aiSummary: "",
    isSummarizing: false,
  });
  const [pendingAction, setPendingAction] = useState<PendingConfirmationAction | null>(null);
  const [statusBanner, setStatusBanner] = useState<string | null>(null);
  const [requestedRoute, setRequestedRoute] = useState<RouteId | null>(null);

  const recognitionRef = useRef<{ stop: () => void; abort: () => void } | null>(null);
  const startListeningRef = useRef<((langOverride?: string) => void) | null>(null);
  const manualStopRef = useRef(false);
  const [handsFreeVoice, setHandsFreeVoice] = useState(true);
  const [autoSpeakChat, setAutoSpeakChat] = useState(false);
  const [lastVoiceExchange, setLastVoiceExchange] = useState<{
    userText: string;
    replyText: string;
    companionId: string;
  } | null>(null);
  const handsFreeRef = useRef(handsFreeVoice);
  useEffect(() => {
    handsFreeRef.current = handsFreeVoice;
  }, [handsFreeVoice]);

  const [voiceStatus, setVoiceStatus] = useState<VoiceStatus>(() => ({
    listening: false,
    speaking: false,
    partialTranscript: "",
    ttsReady: typeof window !== "undefined" && "speechSynthesis" in window,
    recognitionAvailable: typeof window !== "undefined" && getSpeechRecognitionCtor() !== null,
    error: null,
  }));

  const clearVoiceError = useCallback(() => {
    setVoiceStatus((prev) => ({ ...prev, error: null }));
  }, []);

  useEffect(() => {
    try {
      localStorage.setItem(GLOBAL_KEY, JSON.stringify(globalData));
    } catch {
      // Ignore storage quota errors
    }
  }, [globalData]);

  useEffect(() => {
    if (authUser && userData) {
      try {
        localStorage.setItem(`${USER_PREFIX}${authUser.uid}`, JSON.stringify(userData));
      } catch {
        // Ignore storage quota errors
      }
    }
  }, [authUser, userData]);

  const refreshDeviceState = useCallback(async () => {
    setIsScanningApps(true);
    const t = await collectDeviceTelemetry();
    setDeviceTelemetry(t);
    setDiscoveredApps(discoverWorkspaceApps());
    setIsScanningApps(false);
  }, []);

  const refreshAiStatus = useCallback(async () => {
    const status = await fetchAiServerStatus();
    setAiServerStatus(status);
  }, []);

  useEffect(() => {
    void refreshDeviceState();
    void refreshAiStatus();
  }, [refreshAiStatus, refreshDeviceState]);

  const activeModel = useMemo(() => {
    const models = globalData.registeredModels.length
      ? globalData.registeredModels
      : DEFAULT_REGISTERED_MODELS;
    const byId = globalData.adminConfig.activeModelId
      ? models.find((m) => m.id === globalData.adminConfig.activeModelId && m.enabled)
      : undefined;
    if (byId) return byId;
    const byModelId = models.find(
      (m) => m.modelId === globalData.adminConfig.defaultModel && m.enabled
    );
    return byModelId || models.find((m) => m.enabled) || models[0];
  }, [
    globalData.adminConfig.activeModelId,
    globalData.adminConfig.defaultModel,
    globalData.registeredModels,
  ]);

  const testActiveModel = useCallback(
    async (overrideModel?: RegisteredAiModel) => {
      const target = overrideModel || activeModel;
      return testAiModelConnection(target.modelId, target);
    },
    [activeModel]
  );

  const signInWithGoogle = useCallback((asAdmin = true) => {
    const user: AuthUser = {
      uid: asAdmin ? "mikasa_admin_uid" : "mikasa_explorer_uid",
      displayName: asAdmin ? "Workspace Commander" : "MIKASA Explorer",
      email: asAdmin ? "devineitachi6@gmail.com" : "explorer@mikasa.workspace",
      photoUrl: null,
      isAdmin: asAdmin,
    };
    localStorage.setItem(AUTH_KEY, JSON.stringify(user));
    setAuthUser(user);
    setUserData(loadUserData(user));
    setActiveConversationId(null);
  }, []);

  const signOut = useCallback(() => {
    stopSpeaking();
    localStorage.removeItem(AUTH_KEY);
    setAuthUser(null);
    setUserData(null);
    setActiveConversationId(null);
  }, []);

  const activeCompanion = useMemo(() => {
    const prefId = userData?.profile.activeCompanionId || "mikasa";
    const list = globalData.characters.length
      ? globalData.characters
      : [DEFAULT_COMPANIONS.mikasa, DEFAULT_COMPANIONS.eren];
    return (
      list.find((c) => c.id === prefId && c.enabled) ||
      list.find((c) => c.enabled) ||
      DEFAULT_COMPANIONS.mikasa
    );
  }, [userData?.profile.activeCompanionId, globalData.characters]);

  const reportBanner = useCallback((msg: string) => {
    if (msg.trim()) setStatusBanner(msg);
  }, []);

  const clearBanner = useCallback(() => setStatusBanner(null), []);
  const consumeRequestedRoute = useCallback(() => setRequestedRoute(null), []);

  const logDeviceAction = useCallback(
    (
      companionId: string,
      command: string,
      toolName: string,
      status: "EXECUTED" | "CANCELLED" | "FAILED",
      details: string
    ) => {
      if (!authUser) return;
      const entry: ActionLog = {
        id: makeId("act"),
        userId: authUser.uid,
        companionId,
        command,
        toolName,
        status,
        details,
        createdAt: nowIso(),
      };
      setUserData((prev) =>
        prev ? { ...prev, actionLogs: [entry, ...prev.actionLogs].slice(0, 50) } : prev
      );
    },
    [authUser]
  );

  const switchCompanion = useCallback((companionId: string) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            profile: { ...prev.profile, activeCompanionId: companionId, updatedAt: nowIso() },
          }
        : prev
    );
    setAiStreamState((prev) => ({
      ...prev,
      emotion: companionId === "eren" ? "Analytical" : "Calm",
    }));
  }, []);

  const updateLanguage = useCallback((langTag: string) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            profile: { ...prev.profile, preferredLanguage: langTag, updatedAt: nowIso() },
          }
        : prev
    );
  }, []);

  const updatePerformanceMode = useCallback((lowPerf: boolean) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            profile: { ...prev.profile, lowPerformanceMode: lowPerf, updatedAt: nowIso() },
          }
        : prev
    );
  }, []);

  const updateFloatingOptIn = useCallback((optIn: boolean) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            profile: { ...prev.profile, floatingAssistantOptIn: optIn, updatedAt: nowIso() },
          }
        : prev
    );
  }, []);

  const selectConversation = useCallback((convId: string | null) => {
    setActiveConversationId(convId);
  }, []);

  const startNewConversation = useCallback(
    (temporary = false) => {
      if (!authUser) return;
      const ts = nowIso();
      const convId = makeId("conv");
      const conv: Conversation = {
        id: convId,
        userId: authUser.uid,
        companionId: activeCompanion.id,
        title: temporary ? `Temp · ${activeCompanion.name}` : `${activeCompanion.name} Session`,
        lastMessage: "",
        archived: false,
        temporary,
        createdAt: ts,
        updatedAt: ts,
      };
      setUserData((prev) =>
        prev
          ? {
              ...prev,
              conversations: [conv, ...prev.conversations],
              messagesByConv: { ...prev.messagesByConv, [convId]: [] },
            }
          : prev
      );
      setActiveConversationId(convId);
    },
    [authUser, activeCompanion]
  );

  const deleteConversation = useCallback(
    (convId: string) => {
      if (activeConversationId === convId) {
        setActiveConversationId(null);
      }
      setUserData((prev) => {
        if (!prev) return prev;
        const nextMsgs = { ...prev.messagesByConv };
        delete nextMsgs[convId];
        return {
          ...prev,
          conversations: prev.conversations.filter((c) => c.id !== convId),
          messagesByConv: nextMsgs,
        };
      });
    },
    [activeConversationId]
  );

  const openWindow = useCallback(
    (
      title: string,
      windowType: WindowType,
      targetPackage: string | null = null,
      urlOrPath: string | null = null,
      noteContent: string | null = null
    ) => {
      if (!authUser) return;
      const ts = nowIso();
      setUserData((prev) => {
        if (!prev) return prev;
        const maxZ = prev.workspaceWindows.reduce((m, w) => Math.max(m, w.zIndex), 0) + 1;
        const offset = (prev.workspaceWindows.length % 5) * 20;
        const win: WorkspaceWindow = {
          id: makeId("win"),
          userId: authUser.uid,
          title: title || "Window",
          windowType,
          targetPackage,
          urlOrPath,
          noteContent,
          minimized: false,
          maximized: false,
          posX: 16 + offset,
          posY: 20 + offset,
          widthDp: 340,
          heightDp: 390,
          zIndex: maxZ,
          createdAt: ts,
          updatedAt: ts,
        };
        return { ...prev, workspaceWindows: [...prev.workspaceWindows, win] };
      });
    },
    [authUser]
  );

  const focusWindow = useCallback((win: WorkspaceWindow) => {
    setUserData((prev) => {
      if (!prev) return prev;
      const maxZ = prev.workspaceWindows.reduce((m, w) => Math.max(m, w.zIndex), 0) + 1;
      return {
        ...prev,
        workspaceWindows: prev.workspaceWindows.map((w) =>
          w.id === win.id ? { ...w, minimized: false, zIndex: maxZ, updatedAt: nowIso() } : w
        ),
      };
    });
  }, []);

  const moveWindow = useCallback((windowId: string, posX: number, posY: number) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            workspaceWindows: prev.workspaceWindows.map((w) =>
              w.id === windowId ? { ...w, posX, posY, updatedAt: nowIso() } : w
            ),
          }
        : prev
    );
  }, []);

  const resizeWindow = useCallback((windowId: string, widthDp: number, heightDp: number) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            workspaceWindows: prev.workspaceWindows.map((w) =>
              w.id === windowId ? { ...w, widthDp, heightDp, updatedAt: nowIso() } : w
            ),
          }
        : prev
    );
  }, []);

  const toggleMinimizeWindow = useCallback((win: WorkspaceWindow) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            workspaceWindows: prev.workspaceWindows.map((w) =>
              w.id === win.id ? { ...w, minimized: !w.minimized, updatedAt: nowIso() } : w
            ),
          }
        : prev
    );
  }, []);

  const toggleMaximizeWindow = useCallback((win: WorkspaceWindow) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            workspaceWindows: prev.workspaceWindows.map((w) =>
              w.id === win.id
                ? { ...w, maximized: !w.maximized, minimized: false, updatedAt: nowIso() }
                : w
            ),
          }
        : prev
    );
  }, []);

  const updateWindowContent = useCallback(
    (windowId: string, updates: { urlOrPath?: string | null; noteContent?: string | null }) => {
      setUserData((prev) =>
        prev
          ? {
              ...prev,
              workspaceWindows: prev.workspaceWindows.map((w) =>
                w.id === windowId ? { ...w, ...updates, updatedAt: nowIso() } : w
              ),
            }
          : prev
      );
      setStatusBanner("Saved window state to workspace.");
    },
    []
  );

  const closeWindow = useCallback((windowId: string) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            workspaceWindows: prev.workspaceWindows.filter((w) => w.id !== windowId),
          }
        : prev
    );
  }, []);

  const tileVisibleWindows = useCallback(() => {
    setUserData((prev) => {
      if (!prev) return prev;
      let visibleIndex = 0;
      return {
        ...prev,
        workspaceWindows: prev.workspaceWindows.map((w) => {
          if (w.minimized) return w;
          const idx = visibleIndex++;
          return {
            ...w,
            maximized: false,
            posX: idx % 2 === 0 ? 12 : 340,
            posY: Math.floor(idx / 2) * 300 + 12,
            widthDp: 310,
            heightDp: 280,
            updatedAt: nowIso(),
          };
        }),
      };
    });
  }, []);

  const addTask = useCallback(
    (
      title: string,
      notes: string,
      priority: "LOW" | "MEDIUM" | "HIGH" = "MEDIUM",
      projectId: string | null = null
    ) => {
      if (!authUser || !title.trim()) return;
      const ts = nowIso();
      const task: UserTask = {
        id: makeId("task"),
        userId: authUser.uid,
        projectId,
        title: title.trim(),
        notes,
        priority,
        completed: false,
        dueLabel: null,
        createdAt: ts,
        updatedAt: ts,
      };
      setUserData((prev) => (prev ? { ...prev, tasks: [task, ...prev.tasks] } : prev));
    },
    [authUser]
  );

  const toggleTask = useCallback((taskId: string, completed: boolean) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            tasks: prev.tasks.map((t) =>
              t.id === taskId ? { ...t, completed, updatedAt: nowIso() } : t
            ),
          }
        : prev
    );
  }, []);

  const deleteTask = useCallback((taskId: string) => {
    setUserData((prev) =>
      prev ? { ...prev, tasks: prev.tasks.filter((t) => t.id !== taskId) } : prev
    );
  }, []);

  const runResearchBriefing = useCallback(
    async (topic: string) => {
      if (!topic.trim()) return;
      setResearchState({
        isLoading: true,
        stepLabel: `Step 1/2 · Querying live GitHub repositories with ${activeModel.name}...`,
        repos: [],
        briefing: "",
        error: null,
      });
      try {
        const result = await runLiveResearch({
          companion: activeCompanion,
          topic,
          modelName: activeModel.modelId,
          modelConfig: activeModel,
        });
        setResearchState({
          isLoading: false,
          stepLabel: "Completed",
          repos: result.repos,
          briefing: result.briefing,
          error: null,
        });
      } catch (err) {
        setResearchState((prev) => ({
          ...prev,
          isLoading: false,
          error: err instanceof Error ? err.message : "Research briefing failed.",
        }));
      }
    },
    [activeCompanion, activeModel]
  );

  const speakAloud = useCallback(
    (text: string, langOverride?: string, autoResumeAfter = false) => {
      const preset = activeCompanion.voicePresetId
        ? globalData.customVoices.find((v) => v.id === activeCompanion.voicePresetId)
        : undefined;
      const lang = langOverride || preset?.languageTag || userData?.profile.preferredLanguage || "en-US";
      const pitch = preset?.pitch ?? activeCompanion.voicePitch;
      const rate = preset?.rate ?? activeCompanion.voiceRate;
      const preferredURI = preset?.browserVoiceURI || activeCompanion.voiceName || null;

      manualStopRef.current = false;
      speakText(
        text,
        lang,
        pitch,
        rate,
        () => setVoiceStatus((prev) => ({ ...prev, speaking: true, error: null })),
        () => {
          setVoiceStatus((prev) => ({ ...prev, speaking: false }));
          if (autoResumeAfter && handsFreeRef.current && !manualStopRef.current) {
            window.setTimeout(() => {
              if (handsFreeRef.current && !manualStopRef.current) {
                startListeningRef.current?.(lang);
              }
            }, 350);
          }
        },
        (err) => setVoiceStatus((prev) => ({ ...prev, speaking: false, error: err })),
        activeCompanion.gender,
        preferredURI
      );
    },
    [
      activeCompanion.gender,
      activeCompanion.voiceName,
      activeCompanion.voicePitch,
      activeCompanion.voicePresetId,
      activeCompanion.voiceRate,
      globalData.customVoices,
      userData?.profile.preferredLanguage,
    ]
  );

  const stopVoiceSpeaking = useCallback(() => {
    manualStopRef.current = true;
    stopSpeaking();
    setVoiceStatus((prev) => ({ ...prev, speaking: false }));
  }, []);

  const handleParsedToolCommand = useCallback(
    async (
      cmd: ParsedDeviceCommand,
      rawInput: string,
      companion: CharacterProfile
    ): Promise<string | null> => {
      switch (cmd.toolName) {
        case "navigate_route": {
          const allowed: RouteId[] = [
            "home",
            "chat",
            "apps",
            "workspace",
            "hub",
            "youtube",
            "media",
            "voice",
            "phone",
            "library",
            "research",
            "projects",
            "tasks",
            "memories",
            "settings",
            "profile",
            "admin",
          ];
          const rawRoute = (cmd.targetAppOrQuery || "").trim().toLowerCase() as RouteId;
          if (allowed.includes(rawRoute)) {
            setRequestedRoute(rawRoute);
            logDeviceAction(
              companion.id,
              rawInput,
              "navigate_route",
              "EXECUTED",
              `Navigated to ${rawRoute}`
            );
            return `Navigated to ${rawRoute} inside MIKASA AI.`;
          }
          return null;
        }
        case "switch_companion": {
          const target = cmd.companionTarget.toLowerCase().includes("eren") ? "eren" : "mikasa";
          switchCompanion(target);
          logDeviceAction(
            companion.id,
            rawInput,
            "switch_companion",
            "EXECUTED",
            `Switched active companion to ${target}`
          );
          return `Switched active companion to ${target}.`;
        }
        case "device_telemetry": {
          const t = await collectDeviceTelemetry();
          setDeviceTelemetry(t);
          const info = `Battery ${t.batteryPercent}% (${t.charging ? "Charging" : "On battery"}), Free storage ${t.freeStorageGb.toFixed(1)}/${t.totalStorageGb.toFixed(1)} GB, RAM ${t.availableRamMb}/${t.totalRamMb} MB, ${t.osVersion} (${t.cpuCores} cores)`;
          logDeviceAction(companion.id, rawInput, "device_telemetry", "EXECUTED", info);
          return info;
        }
        case "open_window": {
          const q = cmd.targetAppOrQuery.toLowerCase();
          let winType: WindowType = "BROWSER";
          let label = "Virtual Browser";
          let url: string | null = "https://en.wikipedia.org/wiki/Artificial_intelligence";
          if (q.includes("note")) {
            winType = "NOTES";
            label = "Workspace Notes";
            url = null;
          } else if (q.includes("calc")) {
            winType = "CALCULATOR";
            label = "Calculator";
            url = null;
          } else if (q.includes("ai") || q.includes("chat")) {
            winType = "AI_CHAT";
            label = "Companion Quick Panel";
            url = null;
          } else if (q.includes("file")) {
            winType = "FILE_VIEWER";
            label = "Device & Files";
            url = null;
          } else if (q.includes("youtube")) {
            winType = "YOUTUBE";
            label = "YouTube Mini";
            url = "https://www.youtube.com/embed?listType=search&list=lofi+coding";
          }
          openWindow(label, winType, null, url);
          setRequestedRoute("workspace");
          logDeviceAction(
            companion.id,
            rawInput,
            "open_window",
            "EXECUTED",
            `Opened ${label} window inside MIKASA Workspace`
          );
          return `Opened ${label} window inside MIKASA Workspace.`;
        }
        case "create_task": {
          const title = (cmd.targetAppOrQuery || rawInput).slice(0, 140);
          addTask(title, `Created by ${companion.name}`, "MEDIUM");
          logDeviceAction(companion.id, rawInput, "create_task", "EXECUTED", `Task created: ${title}`);
          return `Task created in Workspace: ${title}`;
        }
        case "create_project": {
          if (!authUser) return null;
          const title = (cmd.targetAppOrQuery || rawInput).slice(0, 120);
          const desc = (cmd.messageBody || `Created via voice with ${companion.name}`).slice(0, 300);
          const ts = nowIso();
          const proj: UserProject = {
            id: makeId("proj"),
            userId: authUser.uid,
            title,
            description: desc,
            status: "ACTIVE",
            createdAt: ts,
            updatedAt: ts,
          };
          setUserData((prev) => (prev ? { ...prev, projects: [proj, ...prev.projects] } : prev));
          logDeviceAction(companion.id, rawInput, "create_project", "EXECUTED", `Project created: ${title}`);
          return `Created active project: ${title}`;
        }
        case "create_memory": {
          if (!authUser) return null;
          const title = (cmd.targetAppOrQuery || "Voice Memory").slice(0, 80);
          const content = (cmd.messageBody || rawInput).slice(0, 500);
          const ts = nowIso();
          const mem: CompanionMemory = {
            id: makeId("mem"),
            userId: authUser.uid,
            companionId: companion.id,
            title,
            content,
            source: "Voice",
            createdAt: ts,
            updatedAt: ts,
          };
          setUserData((prev) => (prev ? { ...prev, memories: [mem, ...prev.memories] } : prev));
          logDeviceAction(companion.id, rawInput, "create_memory", "EXECUTED", `Saved memory: ${title}`);
          return `Saved personal memory '${title}'.`;
        }
        case "youtube_search": {
          const q = cmd.targetAppOrQuery || "tech briefing";
          setMediaState((prev) => ({ ...prev, youtubeQuery: q }));
          setRequestedRoute("youtube");
          logDeviceAction(
            companion.id,
            rawInput,
            "youtube_search",
            "EXECUTED",
            `Opened YouTube workspace searching '${q}'`
          );
          return `Opened YouTube workspace with query '${q}'.`;
        }
        case "github_research": {
          const q = cmd.targetAppOrQuery || rawInput;
          void runResearchBriefing(q);
          setRequestedRoute("research");
          return `Started live GitHub & AI research briefing for '${q}'.`;
        }
        case "open_app": {
          const query = cmd.targetAppOrQuery.toLowerCase();
          const match = discoveredApps.find(
            (a) =>
              a.appName.toLowerCase().includes(query) ||
              a.packageName.toLowerCase().includes(query)
          );
          if (match && match.webUrl && match.operatingMode === "VIRTUAL") {
            openWindow(match.appName, "BROWSER", match.packageName, match.webUrl);
            setRequestedRoute("workspace");
            logDeviceAction(
              companion.id,
              rawInput,
              "open_app_virtual",
              "EXECUTED",
              `Opened ${match.appName} in isolated MIKASA Web window`
            );
            return `Opened ${match.appName} inside MIKASA's isolated Web runtime window.`;
          } else if (match) {
            setPendingAction({
              toolName: "launch_native_app",
              title: `Launch ${match.appName}?`,
              description: match.compatibilityReason,
              targetLabel: match.packageName,
              payload: {
                packageName: match.packageName,
                appName: match.appName,
                webUrl: match.webUrl || "",
                rawCommand: rawInput,
              },
            });
            return `Prepared launch confirmation for ${match.appName} (${match.packageName}). Waiting for user confirmation.`;
          }
          return `No workspace app matching '${cmd.targetAppOrQuery}' was found.`;
        }
        case "draft_sms": {
          setPendingAction({
            toolName: "send_sms_intent",
            title: "Confirm SMS Draft",
            description: `Recipient: ${cmd.recipient || "Select in SMS app"}\nMessage: ${cmd.messageBody}`,
            targetLabel: cmd.recipient || "SMS Composer",
            payload: {
              recipient: cmd.recipient,
              body: cmd.messageBody,
              rawCommand: rawInput,
            },
          });
          return "Drafted SMS message and requested user confirmation before opening SMS composer.";
        }
        case "set_alarm": {
          setPendingAction({
            toolName: "set_alarm_intent",
            title: "Confirm Alarm",
            description: `Set workspace alarm (${cmd.messageBody || "07:00"}) — ${cmd.targetAppOrQuery || "MIKASA Alarm"}`,
            targetLabel: cmd.messageBody || "07:00",
            payload: {
              time: cmd.messageBody || "07:00",
              label: cmd.targetAppOrQuery || "MIKASA Alarm",
              rawCommand: rawInput,
            },
          });
          return "Prepared alarm setup and awaiting user confirmation.";
        }
        default:
          return null;
      }
    },
    [
      addTask,
      authUser,
      discoveredApps,
      logDeviceAction,
      openWindow,
      runResearchBriefing,
      switchCompanion,
    ]
  );

  const sendChatMessage = useCallback(
    async ({
      userText,
      attachmentDataUrl = null,
      attachmentBase64 = null,
      attachmentMimeType = null,
      attachmentLabel = null,
      speakAloud: shouldSpeak = false,
      voiceMode = false,
    }: {
      userText: string;
      attachmentDataUrl?: string | null;
      attachmentBase64?: string | null;
      attachmentMimeType?: string | null;
      attachmentLabel?: string | null;
      speakAloud?: boolean;
      voiceMode?: boolean;
    }) => {
      if (!authUser || !userData) return;
      const trimmed = userText.trim();
      if (!trimmed && !attachmentBase64) return;

      const companion = activeCompanion;
      const ts = nowIso();

      let convId = activeConversationId;
      if (!convId) {
        convId = makeId("conv");
        const newConv: Conversation = {
          id: convId,
          userId: authUser.uid,
          companionId: companion.id,
          title: trimmed.slice(0, 42) || "Visual Analysis",
          lastMessage: "",
          archived: false,
          temporary: false,
          createdAt: ts,
          updatedAt: ts,
        };
        setUserData((prev) =>
          prev
            ? {
                ...prev,
                conversations: [newConv, ...prev.conversations],
                messagesByConv: { ...prev.messagesByConv, [convId!]: [] },
              }
            : prev
        );
        setActiveConversationId(convId);
      }

      const userMsg: ChatMessage = {
        id: makeId("msg"),
        userId: authUser.uid,
        companionId: companion.id,
        role: "user",
        content: trimmed || "[Image attached]",
        emotion: "Listening",
        attachmentLabel,
        attachmentDataUrl,
        createdAt: nowIso(),
      };

      const targetConvId = convId;
      const existingMsgs = userData.messagesByConv[targetConvId] || [];

      setUserData((prev) => {
        if (!prev) return prev;
        const prevList = prev.messagesByConv[targetConvId] || [];
        return {
          ...prev,
          messagesByConv: { ...prev.messagesByConv, [targetConvId]: [...prevList, userMsg] },
          conversations: prev.conversations.map((c) =>
            c.id === targetConvId
              ? {
                  ...c,
                  companionId: companion.id,
                  lastMessage: userMsg.content.slice(0, 480),
                  updatedAt: nowIso(),
                }
              : c
          ),
        };
      });

      setAiStreamState({
        isStreaming: true,
        streamingText: "",
        errorMessage: null,
        emotion: "Thinking",
      });

      try {
        if (attachmentBase64) {
          const reply = await analyzeImageWithPrompt({
            companion,
            base64Data: attachmentBase64,
            mimeType: attachmentMimeType || "image/jpeg",
            promptText: trimmed,
            modelName: activeModel.modelId,
            modelConfig: activeModel,
          });
          const emotion = inferEmotion(reply, companion);
          const aiMsg: ChatMessage = {
            id: makeId("msg"),
            userId: authUser.uid,
            companionId: companion.id,
            role: "model",
            content: reply,
            emotion,
            createdAt: nowIso(),
          };
          setUserData((prev) => {
            if (!prev) return prev;
            const prevList = prev.messagesByConv[targetConvId] || [];
            return {
              ...prev,
              messagesByConv: { ...prev.messagesByConv, [targetConvId]: [...prevList, aiMsg] },
              conversations: prev.conversations.map((c) =>
                c.id === targetConvId
                  ? { ...c, lastMessage: reply.slice(0, 480), updatedAt: nowIso() }
                  : c
              ),
            };
          });
          setAiStreamState({ isStreaming: false, streamingText: "", errorMessage: null, emotion });
          if (shouldSpeak) speakAloud(reply);
          return;
        }

        const parsed = await parseNaturalCommand(trimmed, activeModel);
        const toolSummaryNote = await handleParsedToolCommand(parsed, trimmed, companion);

        const t = await collectDeviceTelemetry();
        setDeviceTelemetry(t);
        const deviceDesc = `${t.osVersion} (${t.cpuCores} cores), Battery ${t.batteryPercent}%${
          t.charging ? " charging" : ""
        }, Free Storage ${t.freeStorageGb.toFixed(1)}/${t.totalStorageGb.toFixed(1)} GB, RAM ${
          t.availableRamMb
        }/${t.totalRamMb} MB`;

        const augmentedPrompt = toolSummaryNote
          ? `${trimmed}\n\n[MIKASA Execution Context: ${toolSummaryNote}]`
          : trimmed;

        const historyPairs = existingMsgs.map((m) => ({
          role: m.role,
          text: m.content,
        }));

        const finalReply = await streamCompanionReply({
          companion,
          userPrompt: augmentedPrompt,
          historyPairs,
          memories: userData.memories,
          deviceSummary: deviceDesc,
          modelName: activeModel.modelId,
          modelConfig: activeModel,
          voiceMode: voiceMode || shouldSpeak,
          onChunk: (accumulated) => {
            setAiStreamState({
              isStreaming: true,
              streamingText: accumulated,
              errorMessage: null,
              emotion: "Speaking",
            });
          },
        });

        const finalEmotion = inferEmotion(finalReply, companion);
        const aiMsg: ChatMessage = {
          id: makeId("msg"),
          userId: authUser.uid,
          companionId: companion.id,
          role: "model",
          content: finalReply,
          emotion: finalEmotion,
          createdAt: nowIso(),
        };

        setUserData((prev) => {
          if (!prev) return prev;
          const prevList = prev.messagesByConv[targetConvId] || [];
          return {
            ...prev,
            messagesByConv: { ...prev.messagesByConv, [targetConvId]: [...prevList, aiMsg] },
            conversations: prev.conversations.map((c) =>
              c.id === targetConvId
                ? { ...c, lastMessage: finalReply.slice(0, 480), updatedAt: nowIso() }
                : c
            ),
          };
        });
        setAiStreamState({
          isStreaming: false,
          streamingText: "",
          errorMessage: null,
          emotion: finalEmotion,
        });

        setLastVoiceExchange({
          userText: trimmed,
          replyText: finalReply,
          companionId: companion.id,
        });

        if (shouldSpeak && finalReply.trim()) {
          speakAloud(finalReply, undefined, voiceMode);
        }
      } catch (err) {
        setAiStreamState({
          isStreaming: false,
          streamingText: "",
          errorMessage: err instanceof Error ? err.message : "AI generation failed.",
          emotion: "Analytical",
        });
      }
    },
    [
      activeCompanion,
      activeConversationId,
      activeModel,
      authUser,
      handleParsedToolCommand,
      speakAloud,
      userData,
    ]
  );

  const startVoiceListening = useCallback(
    (langOverride?: string) => {
      unlockAudioTts();
      const Ctor = getSpeechRecognitionCtor();
      if (!Ctor) {
        setVoiceStatus((prev) => ({
          ...prev,
          listening: false,
          error:
            "Speech recognition is not supported in this browser (try Chrome/Edge), or type a spoken prompt below — voice reply will still speak aloud!",
        }));
        return;
      }
      manualStopRef.current = false;
      stopSpeaking();
      setVoiceStatus((prev) => ({ ...prev, speaking: false }));
      try {
        if (recognitionRef.current) {
          try {
            recognitionRef.current.abort();
          } catch {
            // ignore
          }
        }
        const rec = new Ctor();
        recognitionRef.current = rec;
        rec.lang = langOverride || userData?.profile.preferredLanguage || "en-US";
        rec.interimResults = true;
        rec.continuous = false;

        rec.onstart = () => {
          setVoiceStatus((prev) => ({
            ...prev,
            listening: true,
            error: null,
            partialTranscript: "",
          }));
        };

        rec.onresult = (event) => {
          let transcript = "";
          let isFinal = false;
          for (let i = 0; i < event.results.length; i++) {
            const res = event.results[i];
            transcript += res[0]?.transcript || "";
            if (res.isFinal) isFinal = true;
          }
          const clean = transcript.trim();
          setVoiceStatus((prev) => ({ ...prev, partialTranscript: clean }));
          if (isFinal && clean) {
            setVoiceStatus((prev) => ({ ...prev, listening: false }));
            void sendChatMessage({ userText: clean, speakAloud: true, voiceMode: true });
          }
        };

        rec.onerror = (event) => {
          const msg =
            event.error === "not-allowed"
              ? "Microphone permission blocked. Allow mic access in browser settings."
              : event.error === "no-speech"
                ? "No speech detected. Tap mic and speak clearly."
                : `Speech recognition error: ${event.error}`;
          setVoiceStatus((prev) => ({
            ...prev,
            listening: false,
            error: msg,
          }));
        };

        rec.onend = () => {
          setVoiceStatus((prev) => ({ ...prev, listening: false }));
        };

        rec.start();
      } catch (err) {
        setVoiceStatus((prev) => ({
          ...prev,
          listening: false,
          error: err instanceof Error ? err.message : "Failed to start voice recognition.",
        }));
      }
    },
    [sendChatMessage, userData?.profile.preferredLanguage]
  );

  useEffect(() => {
    startListeningRef.current = startVoiceListening;
  }, [startVoiceListening]);

  const stopVoiceListening = useCallback(() => {
    manualStopRef.current = true;
    try {
      recognitionRef.current?.stop();
    } catch {
      // ignore
    }
    setVoiceStatus((prev) => ({ ...prev, listening: false }));
  }, []);

  const confirmPendingAction = useCallback(() => {
    const action = pendingAction;
    if (!action) return;
    setPendingAction(null);
    const companion = activeCompanion;
    const raw = action.payload.rawCommand || action.title;

    if (action.toolName === "launch_native_app") {
      const url = action.payload.webUrl;
      const appName = action.payload.appName || action.payload.packageName;
      if (url) {
        const ok = launchExternalUrl(url);
        const msg = ok ? `Opened ${appName} in external tab.` : `Could not launch ${appName}.`;
        logDeviceAction(companion.id, raw, action.toolName, ok ? "EXECUTED" : "FAILED", msg);
        setStatusBanner(msg);
      } else {
        const msg = `${appName} requires native Android runtime; recorded verified check.`;
        logDeviceAction(companion.id, raw, action.toolName, "EXECUTED", msg);
        setStatusBanner(msg);
      }
    } else if (action.toolName === "send_sms_intent") {
      const ok = openSmsComposer(action.payload.recipient || "", action.payload.body || "");
      const msg = ok
        ? "Opened system SMS composer with draft."
        : "No SMS handler available in this browser.";
      logDeviceAction(companion.id, raw, action.toolName, ok ? "EXECUTED" : "FAILED", msg);
      setStatusBanner(msg);
    } else if (action.toolName === "set_alarm_intent") {
      const time = action.payload.time || "07:00";
      const label = action.payload.label || "MIKASA Alarm";
      const msg = `Scheduled workspace alarm for ${time} (${label}).`;
      logDeviceAction(companion.id, raw, action.toolName, "EXECUTED", msg);
      setStatusBanner(msg);
    }
  }, [activeCompanion, logDeviceAction, pendingAction]);

  const dismissPendingAction = useCallback(() => {
    if (!pendingAction) return;
    logDeviceAction(
      activeCompanion.id,
      pendingAction.title,
      pendingAction.toolName,
      "CANCELLED",
      "Cancelled by user."
    );
    setPendingAction(null);
  }, [activeCompanion.id, logDeviceAction, pendingAction]);

  const requestNativeAppLaunch = useCallback((app: DiscoveredDeviceApp) => {
    const metaLabel =
      app.operatingMode === "VIRTUAL"
        ? "Mode A · Virtual Web Runtime"
        : app.operatingMode === "CONNECTED"
          ? "Mode B · Connected Integration"
          : "Mode C · Native Launch Fallback";
    setPendingAction({
      toolName: "launch_native_app",
      title: `Launch ${app.appName}?`,
      description: `Mode: ${metaLabel}\n${app.compatibilityReason}`,
      targetLabel: app.packageName,
      payload: {
        packageName: app.packageName,
        appName: app.appName,
        webUrl: app.webUrl || "",
        rawCommand: `Launch ${app.appName}`,
      },
    });
  }, []);

  const togglePinApp = useCallback(
    (app: DiscoveredDeviceApp, pin: boolean) => {
      if (!authUser) return;
      const ts = nowIso();
      setUserData((prev) => {
        if (!prev) return prev;
        const exists = prev.workspaceApps.find((a) => a.packageName === app.packageName);
        if (exists) {
          return {
            ...prev,
            workspaceApps: prev.workspaceApps.map((a) =>
              a.packageName === app.packageName ? { ...a, pinned: pin, updatedAt: ts } : a
            ),
          };
        }
        const entry: WorkspaceApp = {
          id: makeId("app"),
          userId: authUser.uid,
          packageName: app.packageName,
          appName: app.appName,
          category: app.category,
          operatingMode: app.operatingMode,
          compatibilityReason: app.compatibilityReason,
          webUrl: app.webUrl,
          pinned: pin,
          createdAt: ts,
          updatedAt: ts,
        };
        return { ...prev, workspaceApps: [entry, ...prev.workspaceApps] };
      });
      setStatusBanner(
        pin ? `Added ${app.appName} to MIKASA Workspace` : `Removed ${app.appName} from Workspace`
      );
    },
    [authUser]
  );

  const addMemory = useCallback(
    (companionId: string, title: string, content: string, source = "Manual") => {
      if (!authUser || !title.trim() || !content.trim()) return;
      const ts = nowIso();
      const item: CompanionMemory = {
        id: makeId("mem"),
        userId: authUser.uid,
        companionId,
        title: title.trim(),
        content: content.trim(),
        source,
        createdAt: ts,
        updatedAt: ts,
      };
      setUserData((prev) => (prev ? { ...prev, memories: [item, ...prev.memories] } : prev));
      setStatusBanner("Saved memory to Personal Memory Engine.");
    },
    [authUser]
  );

  const deleteMemory = useCallback((memoryId: string) => {
    setUserData((prev) =>
      prev ? { ...prev, memories: prev.memories.filter((m) => m.id !== memoryId) } : prev
    );
  }, []);

  const createProject = useCallback(
    (title: string, description: string) => {
      if (!authUser || !title.trim()) return;
      const ts = nowIso();
      const proj: UserProject = {
        id: makeId("proj"),
        userId: authUser.uid,
        title: title.trim(),
        description: description.trim(),
        status: "ACTIVE",
        createdAt: ts,
        updatedAt: ts,
      };
      setUserData((prev) => (prev ? { ...prev, projects: [proj, ...prev.projects] } : prev));
    },
    [authUser]
  );

  const updateProjectStatus = useCallback(
    (projectId: string, status: "ACTIVE" | "PAUSED" | "COMPLETED") => {
      setUserData((prev) =>
        prev
          ? {
              ...prev,
              projects: prev.projects.map((p) =>
                p.id === projectId ? { ...p, status, updatedAt: nowIso() } : p
              ),
            }
          : prev
      );
    },
    []
  );

  const deleteProject = useCallback((projectId: string) => {
    setUserData((prev) =>
      prev ? { ...prev, projects: prev.projects.filter((p) => p.id !== projectId) } : prev
    );
  }, []);

  const analyzeAndSaveImage = useCallback(
    async (title: string, base64Data: string, mimeType: string, prompt: string) => {
      if (!authUser) return;
      const companion = activeCompanion;
      setStatusBanner(`Analyzing image with ${companion.name}...`);
      try {
        const summary = await analyzeImageWithPrompt({
          companion,
          base64Data,
          mimeType,
          promptText: prompt,
          modelName: activeModel.modelId,
          modelConfig: activeModel,
        });
        const ts = nowIso();
        const item: LibraryItem = {
          id: makeId("lib"),
          userId: authUser.uid,
          title,
          mimeType,
          summary,
          contentSnippet: prompt || "Image visual analysis",
          createdAt: ts,
          updatedAt: ts,
        };
        setUserData((prev) =>
          prev ? { ...prev, libraryItems: [item, ...prev.libraryItems] } : prev
        );
        setStatusBanner("Saved visual analysis to Library.");
      } catch (err) {
        setStatusBanner(err instanceof Error ? err.message : "Image analysis failed.");
      }
    },
    [activeCompanion, activeModel, authUser]
  );

  const analyzeAndSaveDocument = useCallback(
    async (title: string, mimeType: string, content: string, prompt: string) => {
      if (!authUser) return;
      const companion = activeCompanion;
      setStatusBanner(`Analyzing document with ${companion.name}...`);
      try {
        const summary = await analyzeDocumentText({
          companion,
          fileName: title,
          fileContent: content,
          taskPrompt: prompt,
          modelName: activeModel.modelId,
          modelConfig: activeModel,
        });
        const ts = nowIso();
        const item: LibraryItem = {
          id: makeId("lib"),
          userId: authUser.uid,
          title,
          mimeType,
          summary,
          contentSnippet: content.slice(0, 4000),
          createdAt: ts,
          updatedAt: ts,
        };
        setUserData((prev) =>
          prev ? { ...prev, libraryItems: [item, ...prev.libraryItems] } : prev
        );
        setStatusBanner("Saved document analysis to Library.");
      } catch (err) {
        setStatusBanner(err instanceof Error ? err.message : "Document analysis failed.");
      }
    },
    [activeCompanion, activeModel, authUser]
  );

  const deleteLibraryItem = useCallback((itemId: string) => {
    setUserData((prev) =>
      prev ? { ...prev, libraryItems: prev.libraryItems.filter((i) => i.id !== itemId) } : prev
    );
  }, []);

  const setYouTubeQuery = useCallback((query: string) => {
    setMediaState((prev) => ({ ...prev, youtubeQuery: query }));
  }, []);

  const selectActiveMedia = useCallback(
    (
      title: string,
      sourceType: "YOUTUBE" | "MEDIA3_LOCAL" | "MEDIA3_REMOTE",
      uriOrId: string
    ) => {
      setMediaState((prev) => ({
        ...prev,
        activeTitle: title,
        activeSourceType: sourceType,
        activeUriOrId: uriOrId,
      }));
      if (!authUser) return;
      const ts = nowIso();
      const item: MediaHistoryItem = {
        id: makeId("med"),
        userId: authUser.uid,
        title: title || "Untitled Media",
        sourceType,
        uriOrVideoId: uriOrId,
        positionMs: 0,
        favorite: false,
        aiSummary: null,
        createdAt: ts,
        updatedAt: ts,
      };
      setUserData((prev) =>
        prev ? { ...prev, mediaHistory: [item, ...prev.mediaHistory].slice(0, 40) } : prev
      );
    },
    [authUser]
  );

  const toggleMediaFavorite = useCallback((mediaId: string, favorite: boolean) => {
    setUserData((prev) =>
      prev
        ? {
            ...prev,
            mediaHistory: prev.mediaHistory.map((m) =>
              m.id === mediaId ? { ...m, favorite, updatedAt: nowIso() } : m
            ),
          }
        : prev
    );
  }, []);

  const summarizeMediaTopicAction = useCallback(
    async (title: string, contextNotes: string) => {
      setMediaState((prev) => ({ ...prev, isSummarizing: true }));
      try {
        const summary = await summarizeMediaTopic({
          companion: activeCompanion,
          title,
          contextNotes,
          modelName: activeModel.modelId,
          modelConfig: activeModel,
        });
        setMediaState((prev) => ({ ...prev, isSummarizing: false, aiSummary: summary }));
      } catch (err) {
        setMediaState((prev) => ({
          ...prev,
          isSummarizing: false,
          aiSummary: err instanceof Error ? err.message : "Summary failed.",
        }));
      }
    },
    [activeCompanion, activeModel]
  );

  const clearAgiGoal = useCallback(() => {
    setAgiState({ isRunning: false, plan: null, error: null });
  }, []);

  const runAgiGoal = useCallback(
    async (goalText: string, speakSummary = false) => {
      const clean = goalText.trim();
      if (!clean || !authUser) return;

      setAgiState({ isRunning: true, plan: null, error: null });
      setAiStreamState((prev) => ({ ...prev, emotion: "Thinking" }));

      try {
        const t = await collectDeviceTelemetry();
        setDeviceTelemetry(t);
        const deviceDesc = `${t.osVersion} (${t.cpuCores} cores), Battery ${t.batteryPercent}%, RAM ${t.availableRamMb}/${t.totalRamMb} MB`;

        const plan = await generateAgiMissionPlan({
          companion: activeCompanion,
          goal: clean,
          deviceSummary: deviceDesc,
          modelName: activeModel.modelId,
          modelConfig: activeModel,
        });

        setAgiState({ isRunning: true, plan, error: null });

        const executedSteps: AgiExecutionStep[] = [...plan.steps];
        for (let i = 0; i < executedSteps.length; i++) {
          executedSteps[i] = { ...executedSteps[i], status: "running" };
          setAgiState({
            isRunning: true,
            plan: { ...plan, steps: [...executedSteps] },
            error: null,
          });

          const step = executedSteps[i];
          try {
            let output = "";
            if (step.actionType === "create_project") {
              createProject(step.targetQuery || step.title, step.detail || clean);
              output = `Created project "${step.targetQuery || step.title}"`;
            } else if (step.actionType === "create_task") {
              addTask(step.targetQuery || step.title, step.detail || `AGI step for: ${clean}`, "HIGH");
              output = `Added task "${step.targetQuery || step.title}"`;
            } else if (step.actionType === "create_memory") {
              addMemory(
                activeCompanion.id,
                step.targetQuery || step.title,
                step.detail || clean,
                "AGI Engine"
              );
              output = `Stored memory "${step.targetQuery || step.title}"`;
            } else if (step.actionType === "open_window") {
              const rawWin = step.targetQuery.toUpperCase();
              const winType: WindowType =
                rawWin === "NOTES" ||
                rawWin === "CALCULATOR" ||
                rawWin === "AI_CHAT" ||
                rawWin === "FILE_VIEWER" ||
                rawWin === "YOUTUBE"
                  ? (rawWin as WindowType)
                  : "BROWSER";
              openWindow(
                step.title,
                winType,
                null,
                winType === "BROWSER" ? "https://en.wikipedia.org/wiki/Artificial_general_intelligence" : null,
                winType === "NOTES" ? `${clean}\n\n${step.detail}` : null
              );
              output = `Opened ${winType} window in Spatial Workspace`;
            } else if (step.actionType === "youtube_search") {
              setYouTubeQuery(step.targetQuery || clean);
              output = `Prepared YouTube search "${step.targetQuery || clean}"`;
            } else if (step.actionType === "github_research") {
              void runResearchBriefing(step.targetQuery || clean);
              output = `Started live GitHub + AI research for "${step.targetQuery || clean}"`;
            } else {
              output = step.detail || `Synthesized insight for ${step.title}`;
            }

            logDeviceAction(
              activeCompanion.id,
              clean,
              `agi_${step.actionType}`,
              "EXECUTED",
              output
            );
            executedSteps[i] = { ...step, status: "done", output };
          } catch (stepErr) {
            executedSteps[i] = {
              ...step,
              status: "failed",
              output: stepErr instanceof Error ? stepErr.message : "Step execution error",
            };
          }

          setAgiState({
            isRunning: i < executedSteps.length - 1,
            plan: { ...plan, steps: [...executedSteps] },
            error: null,
          });
        }

        setAiStreamState((prev) => ({ ...prev, emotion: "Happy" }));
        setStatusBanner(`AGI Mission complete: ${executedSteps.length} autonomous steps executed.`);
        if (speakSummary && plan.finalBriefing) {
          speakAloud(plan.finalBriefing);
        }
      } catch (err) {
        const msg = err instanceof Error ? err.message : "AGI Mission failed.";
        setAgiState({ isRunning: false, plan: null, error: msg });
        setAiStreamState((prev) => ({ ...prev, emotion: "Analytical" }));
      }
    },
    [
      activeCompanion,
      activeModel,
      addMemory,
      addTask,
      authUser,
      createProject,
      logDeviceAction,
      openWindow,
      runResearchBriefing,
      setYouTubeQuery,
      speakAloud,
    ]
  );

  const adminSaveCharacter = useCallback(
    (char: Omit<CharacterProfile, "id"> & { id?: string }) => {
      if (!authUser?.isAdmin) return;
      const docId =
        char.id?.trim() || char.name.toLowerCase().replace(/[^a-z0-9_]/g, "_").slice(0, 64);
      const ts = nowIso();
      setGlobalData((prev) => {
        const existing = prev.characters.find((c) => c.id === docId);
        const nextChars = existing
          ? prev.characters.map((c) =>
              c.id === docId
                ? { ...char, id: docId, version: c.version + 1, updatedAt: ts }
                : c
            )
          : [
              ...prev.characters,
              { ...char, id: docId, version: 1, createdAt: ts, updatedAt: ts },
            ];
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "SAVE_CHARACTER",
          target: docId,
          createdAt: ts,
        };
        return {
          ...prev,
          characters: nextChars,
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner(`Character '${char.name}' published.`);
    },
    [authUser]
  );

  const previewCustomVoice = useCallback(
    async ({
      phrase,
      languageTag,
      pitch,
      rate,
      browserVoiceURI,
      audioClipDataUrl,
    }: {
      phrase: string;
      languageTag: string;
      pitch: number;
      rate: number;
      browserVoiceURI?: string | null;
      audioClipDataUrl?: string | null;
    }) => {
      unlockAudioTts();
      if (audioClipDataUrl) {
        await playCustomAudioClip(audioClipDataUrl);
      }
      if (phrase.trim()) {
        speakText(
          phrase,
          languageTag,
          pitch,
          rate,
          () => setVoiceStatus((prev) => ({ ...prev, speaking: true, error: null })),
          () => setVoiceStatus((prev) => ({ ...prev, speaking: false })),
          (err) => setVoiceStatus((prev) => ({ ...prev, speaking: false, error: err })),
          activeCompanion.gender,
          browserVoiceURI
        );
      }
    },
    [activeCompanion.gender]
  );

  const adminSaveCustomVoice = useCallback(
    (
      voice: Omit<CustomVoiceProfile, "id" | "createdAt" | "updatedAt"> & { id?: string }
    ): CustomVoiceProfile | null => {
      if (!authUser?.isAdmin || !voice.name.trim()) return null;
      const ts = nowIso();
      const docId =
        voice.id?.trim() ||
        `voice_${voice.name.toLowerCase().replace(/[^a-z0-9_]/g, "_").slice(0, 48)}_${Date.now()
          .toString()
          .slice(-4)}`;
      let savedProfile: CustomVoiceProfile | null = null;
      setGlobalData((prev) => {
        const existing = prev.customVoices.find((v) => v.id === docId);
        savedProfile = {
          ...voice,
          id: docId,
          name: voice.name.trim(),
          createdAt: existing?.createdAt || ts,
          updatedAt: ts,
        };
        const nextVoices = existing
          ? prev.customVoices.map((v) => (v.id === docId ? savedProfile! : v))
          : [savedProfile, ...prev.customVoices];
        const nextChars = prev.characters.map((ch) =>
          ch.voicePresetId === docId
            ? {
                ...ch,
                voicePitch: savedProfile!.pitch,
                voiceRate: savedProfile!.rate,
                voiceName: savedProfile!.browserVoiceURI || null,
                customAudioClipDataUrl: savedProfile!.audioClipDataUrl || null,
                updatedAt: ts,
              }
            : ch
        );
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "SAVE_CUSTOM_VOICE",
          target: savedProfile.name,
          createdAt: ts,
        };
        return {
          ...prev,
          customVoices: nextVoices,
          characters: nextChars,
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner(`Custom voice '${voice.name.trim()}' saved.`);
      return savedProfile;
    },
    [authUser]
  );

  const adminDeleteCustomVoice = useCallback(
    (voiceId: string) => {
      if (!authUser?.isAdmin) return;
      const ts = nowIso();
      setGlobalData((prev) => {
        const target = prev.customVoices.find((v) => v.id === voiceId);
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "DELETE_CUSTOM_VOICE",
          target: target?.name || voiceId,
          createdAt: ts,
        };
        return {
          ...prev,
          customVoices: prev.customVoices.filter((v) => v.id !== voiceId),
          characters: prev.characters.map((c) =>
            c.voicePresetId === voiceId ? { ...c, voicePresetId: null } : c
          ),
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner("Custom voice removed.");
    },
    [authUser]
  );

  const adminAssignVoiceToCharacter = useCallback(
    (voiceId: string, characterId: string) => {
      if (!authUser?.isAdmin) return;
      const ts = nowIso();
      let voiceNameLabel = voiceId;
      let charNameLabel = characterId;
      setGlobalData((prev) => {
        const voice = prev.customVoices.find((v) => v.id === voiceId);
        const char = prev.characters.find((c) => c.id === characterId);
        if (!voice || !char) return prev;
        voiceNameLabel = voice.name;
        charNameLabel = char.name;
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "ASSIGN_CUSTOM_VOICE",
          target: `${voice.name} -> ${char.name}`,
          createdAt: ts,
        };
        return {
          ...prev,
          characters: prev.characters.map((c) =>
            c.id === characterId
              ? {
                  ...c,
                  voicePresetId: voice.id,
                  voicePitch: voice.pitch,
                  voiceRate: voice.rate,
                  voiceName: voice.browserVoiceURI || null,
                  customAudioClipDataUrl: voice.audioClipDataUrl || null,
                  updatedAt: ts,
                }
              : c
          ),
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner(`Assigned '${voiceNameLabel}' to ${charNameLabel}.`);
    },
    [authUser]
  );

  const adminSaveModel = useCallback(
    (
      model: Omit<RegisteredAiModel, "id" | "createdAt" | "updatedAt"> & { id?: string }
    ): RegisteredAiModel | null => {
      if (!authUser?.isAdmin || !model.name.trim() || !model.modelId.trim()) return null;
      const ts = nowIso();
      const docId =
        model.id?.trim() ||
        `model_${model.modelId.toLowerCase().replace(/[^a-z0-9_]/g, "_").slice(0, 48)}_${Date.now()
          .toString()
          .slice(-4)}`;
      const existing = globalData.registeredModels.find((m) => m.id === docId);
      const savedModel: RegisteredAiModel = {
        ...model,
        id: docId,
        name: model.name.trim(),
        modelId: model.modelId.trim(),
        endpointUrl: model.endpointUrl?.trim() || undefined,
        createdAt: existing?.createdAt || ts,
        updatedAt: ts,
      };
      setGlobalData((prev) => {
        const prevExisting = prev.registeredModels.some((m) => m.id === docId);
        const nextModels = prevExisting
          ? prev.registeredModels.map((m) => (m.id === docId ? savedModel : m))
          : [savedModel, ...prev.registeredModels];
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "SAVE_AI_MODEL",
          target: `${savedModel.name} (${savedModel.modelId})`,
          createdAt: ts,
        };
        return {
          ...prev,
          registeredModels: nextModels,
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner(`AI model '${model.name.trim()}' saved to Model Studio.`);
      return savedModel;
    },
    [authUser, globalData.registeredModels]
  );

  const adminDeleteModel = useCallback(
    (modelId: string) => {
      if (!authUser?.isAdmin) return;
      const ts = nowIso();
      setGlobalData((prev) => {
        if (prev.registeredModels.length <= 1) return prev;
        const target = prev.registeredModels.find((m) => m.id === modelId);
        const remaining = prev.registeredModels.filter((m) => m.id !== modelId);
        const nextActive =
          prev.adminConfig.activeModelId === modelId ? remaining[0] : undefined;
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "DELETE_AI_MODEL",
          target: target?.name || modelId,
          createdAt: ts,
        };
        return {
          ...prev,
          registeredModels: remaining,
          adminConfig: nextActive
            ? {
                ...prev.adminConfig,
                activeModelId: nextActive.id,
                defaultModel: nextActive.modelId,
                updatedAt: ts,
              }
            : prev.adminConfig,
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner("Removed AI model from registry.");
    },
    [authUser]
  );

  const adminSelectActiveModel = useCallback(
    (modelId: string) => {
      if (!authUser?.isAdmin) return;
      const ts = nowIso();
      let label = modelId;
      setGlobalData((prev) => {
        const target = prev.registeredModels.find((m) => m.id === modelId);
        if (!target) return prev;
        label = target.name;
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "SET_ACTIVE_AI_MODEL",
          target: `${target.name} (${target.modelId})`,
          createdAt: ts,
        };
        return {
          ...prev,
          adminConfig: {
            ...prev.adminConfig,
            activeModelId: target.id,
            defaultModel: target.modelId,
            updatedBy: authUser.uid,
            updatedAt: ts,
          },
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner(`Activated '${label}' across Chat, Voice, AGI, Research & Media.`);
    },
    [authUser]
  );

  const adminSaveConfig = useCallback(
    (config: AdminConfig) => {
      if (!authUser?.isAdmin) return;
      const ts = nowIso();
      setGlobalData((prev) => {
        const audit: AuditLog = {
          id: makeId("aud"),
          actorUid: authUser.uid,
          actorEmail: authUser.email,
          action: "UPDATE_ADMIN_CONFIG",
          target: "global",
          createdAt: ts,
        };
        return {
          ...prev,
          adminConfig: { ...config, updatedBy: authUser.uid, updatedAt: ts },
          auditLogs: [audit, ...prev.auditLogs].slice(0, 50),
        };
      });
      setStatusBanner("Global Admin Config saved.");
    },
    [authUser]
  );

  const messages = useMemo(() => {
    if (!userData || !activeConversationId) return [];
    return userData.messagesByConv[activeConversationId] || [];
  }, [userData, activeConversationId]);

  const value: WorkspaceContextValue = {
    authUser,
    signInWithGoogle,
    signOut,
    userProfile: userData?.profile || null,
    characters: globalData.characters,
    customVoices: globalData.customVoices,
    registeredModels: globalData.registeredModels,
    activeModel,
    adminConfig: globalData.adminConfig,
    aiServerStatus,
    refreshAiStatus,
    testActiveModel,
    conversations: userData?.conversations || [],
    activeConversationId,
    messages,
    memories: userData?.memories || [],
    workspaceApps: userData?.workspaceApps || [],
    workspaceWindows: userData?.workspaceWindows || [],
    projects: userData?.projects || [],
    tasks: userData?.tasks || [],
    mediaHistory: userData?.mediaHistory || [],
    actionLogs: userData?.actionLogs || [],
    libraryItems: userData?.libraryItems || [],
    auditLogs: globalData.auditLogs,
    isAdmin: Boolean(authUser?.isAdmin),
    discoveredApps,
    isScanningApps,
    deviceTelemetry,
    aiStreamState,
    agiState,
    researchState,
    mediaState,
    pendingAction,
    statusBanner,
    requestedRoute,
    voiceStatus,
    handsFreeVoice,
    setHandsFreeVoice,
    autoSpeakChat,
    setAutoSpeakChat,
    lastVoiceExchange,
    clearVoiceError,
    speakAloud,
    stopVoiceSpeaking,
    startVoiceListening,
    stopVoiceListening,
    activeCompanion,
    consumeRequestedRoute,
    reportBanner,
    clearBanner,
    refreshDeviceState,
    switchCompanion,
    updateLanguage,
    updatePerformanceMode,
    updateFloatingOptIn,
    selectConversation,
    startNewConversation,
    deleteConversation,
    sendChatMessage,
    confirmPendingAction,
    dismissPendingAction,
    requestNativeAppLaunch,
    togglePinApp,
    openWindow,
    focusWindow,
    moveWindow,
    resizeWindow,
    toggleMinimizeWindow,
    toggleMaximizeWindow,
    updateWindowContent,
    closeWindow,
    tileVisibleWindows,
    addMemory,
    deleteMemory,
    createProject,
    updateProjectStatus,
    deleteProject,
    addTask,
    toggleTask,
    deleteTask,
    analyzeAndSaveImage,
    analyzeAndSaveDocument,
    deleteLibraryItem,
    runResearchBriefing,
    setYouTubeQuery,
    selectActiveMedia,
    toggleMediaFavorite,
    summarizeMediaTopic: summarizeMediaTopicAction,
    runAgiGoal,
    clearAgiGoal,
    previewCustomVoice,
    adminSaveCharacter,
    adminSaveCustomVoice,
    adminDeleteCustomVoice,
    adminAssignVoiceToCharacter,
    adminSaveModel,
    adminDeleteModel,
    adminSelectActiveModel,
    adminSaveConfig,
  };

  return <WorkspaceContext.Provider value={value}>{children}</WorkspaceContext.Provider>;
};

export function useWorkspace(): WorkspaceContextValue {
  const ctx = useContext(WorkspaceContext);
  if (!ctx) throw new Error("useWorkspace must be used inside WorkspaceProvider");
  return ctx;
}
