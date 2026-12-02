import React, { useEffect, useRef, useState } from "react";
import {
  Activity,
  AlertTriangle,
  AppWindow,
  BookOpen,
  Brain,
  CheckCircle2,
  CheckSquare,
  Cpu,
  Edit3,
  FolderKanban,
  GitBranch,
  Globe,
  LogOut,
  Mic,
  Music,
  Phone,
  Play,
  Plus,
  RefreshCw,
  Settings,
  Shield,
  Sparkles,
  Square,
  Trash2,
  Upload,
  User,
  Volume2,
  Youtube,
  Zap,
} from "lucide-react";
import { useWorkspace } from "../context/WorkspaceContext";
import { useMediaPlayback } from "../context/MediaPlaybackContext";
import { GlassCard, SectionHeader, companionAvatarPath } from "../components/MikasaComponents";
import {
  listAvailableSpeechVoices,
  subscribeSpeechVoicesChanged,
  type BrowserSpeechVoiceInfo,
} from "../services/deviceEngine";
import { testAiModelConnection } from "../services/aiClient";
import type {
  AdminConfig,
  AiProviderType,
  CustomVoiceProfile,
  RegisteredAiModel,
  RouteId,
} from "../types/models";

interface HubTile {
  route: RouteId;
  title: string;
  subtitle: string;
  accent: string;
  icon: React.ReactNode;
}

export const UniverseHubScreen: React.FC<{ onNavigate: (route: RouteId) => void }> = ({
  onNavigate,
}) => {
  const { isAdmin } = useWorkspace();

  const tiles: HubTile[] = [
    {
      route: "youtube",
      title: "YouTube Workspace",
      subtitle: "Embedded player & AI Q&A",
      accent: "#F43F5E",
      icon: <Youtube className="w-5 h-5" />,
    },
    {
      route: "media",
      title: "Media Engine",
      subtitle: "Background audio & video",
      accent: "#38BDF8",
      icon: <Music className="w-5 h-5" />,
    },
    {
      route: "voice",
      title: "Live Voice Mode",
      subtitle: "Hands-free STT & TTS",
      accent: "#10B981",
      icon: <Mic className="w-5 h-5" />,
    },
    {
      route: "phone",
      title: "Phone & Device",
      subtitle: "Telemetry, dialer & logs",
      accent: "#8B5CF6",
      icon: <Phone className="w-5 h-5" />,
    },
    {
      route: "library",
      title: "Library",
      subtitle: "Image & file AI analysis",
      accent: "#38BDF8",
      icon: <BookOpen className="w-5 h-5" />,
    },
    {
      route: "research",
      title: "Deep Research",
      subtitle: "GitHub & Gemini briefing",
      accent: "#8B5CF6",
      icon: <GitBranch className="w-5 h-5" />,
    },
    {
      route: "projects",
      title: "Projects Hub",
      subtitle: "Track workspace roadmaps",
      accent: "#F59E0B",
      icon: <FolderKanban className="w-5 h-5" />,
    },
    {
      route: "tasks",
      title: "Tasks",
      subtitle: "Priority daily checklist",
      accent: "#10B981",
      icon: <CheckSquare className="w-5 h-5" />,
    },
    {
      route: "memories",
      title: "Memories",
      subtitle: "Personal Memory Engine",
      accent: "#F43F5E",
      icon: <Brain className="w-5 h-5" />,
    },
    {
      route: "settings",
      title: "Settings & Privacy",
      subtitle: "Runtime & safety controls",
      accent: "#A3B3C9",
      icon: <Settings className="w-5 h-5" />,
    },
    {
      route: "profile",
      title: "Profile",
      subtitle: "Account & identity",
      accent: "#38BDF8",
      icon: <User className="w-5 h-5" />,
    },
  ];

  if (isAdmin) {
    tiles.push({
      route: "admin",
      title: "Admin Center",
      subtitle: "Models, voices & characters",
      accent: "#F59E0B",
      icon: <Shield className="w-5 h-5" />,
    });
  }

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <SectionHeader
        title="MIKASA Universe Hub"
        subtitle="All AI modules, spatial media tools, and workspace consoles"
      />
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3">
        {tiles.map((tile) => (
          <GlassCard
            key={tile.route}
            accentColor={tile.accent}
            onClick={() => onNavigate(tile.route)}
            className="flex flex-col justify-between min-h-[116px]"
          >
            <div
              className="w-10 h-10 rounded-xl flex items-center justify-center mb-3"
              style={{
                backgroundColor: `${tile.accent}22`,
                color: tile.accent,
                border: `1px solid ${tile.accent}55`,
              }}
            >
              {tile.icon}
            </div>
            <div>
              <div className="text-sm font-bold text-[#F8FAFC]">{tile.title}</div>
              <div className="text-[11px] text-[#A3B3C9] mt-0.5">{tile.subtitle}</div>
            </div>
          </GlassCard>
        ))}
      </div>
    </div>
  );
};

export const SettingsScreen: React.FC = () => {
  const { userProfile, updatePerformanceMode, updateFloatingOptIn } = useWorkspace();
  const { status, stopPlayback } = useMediaPlayback();

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4 max-w-3xl">
      <GlassCard accentColor="#38BDF8" className="space-y-2">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h2 className="font-display text-base font-bold text-[#F8FAFC]">
              Background Media Status
            </h2>
            <p className="text-xs text-[#A3B3C9]">
              {status.active ? `Active: ${status.title}` : "No background media currently playing."}
            </p>
          </div>
          {status.active && (
            <button
              type="button"
              onClick={stopPlayback}
              className="rounded-xl bg-[#EF4444]/20 border border-[#EF4444] px-3 py-1.5 text-xs font-semibold text-[#FCA5A5] cursor-pointer"
            >
              Stop Media
            </button>
          )}
        </div>
      </GlassCard>

      <GlassCard accentColor="#8B5CF6" className="space-y-4">
        <SectionHeader
          title="Workspace Preferences"
          subtitle="Adjust rendering intensity & floating overlay behavior"
        />
        <label className="flex items-center justify-between gap-4 cursor-pointer">
          <div>
            <div className="text-sm font-semibold text-[#F8FAFC]">Low-Performance Mode</div>
            <div className="text-xs text-[#A3B3C9]">
              Reduces backdrop blur and subtle animations for older devices
            </div>
          </div>
          <input
            type="checkbox"
            checked={Boolean(userProfile?.lowPerformanceMode)}
            onChange={(e) => updatePerformanceMode(e.target.checked)}
            className="w-5 h-5 accent-[#38BDF8] cursor-pointer"
          />
        </label>

        <div className="border-t border-[#2B3B5E] pt-3">
          <label className="flex items-center justify-between gap-4 cursor-pointer">
            <div>
              <div className="text-sm font-semibold text-[#F8FAFC]">
                Always-On Floating Companion
              </div>
              <div className="text-xs text-[#A3B3C9]">
                Keep draggable voice orb active while working across all modules
              </div>
            </div>
            <input
              type="checkbox"
              checked={Boolean(userProfile?.floatingAssistantOptIn)}
              onChange={(e) => updateFloatingOptIn(e.target.checked)}
              className="w-5 h-5 accent-[#8B5CF6] cursor-pointer"
            />
          </label>
        </div>
      </GlassCard>

      <GlassCard accentColor="#10B981" className="space-y-2">
        <div className="flex items-center gap-2 text-sm font-bold text-[#10B981]">
          <Shield className="w-4 h-4" />
          Security &amp; Privacy Guarantee
        </div>
        <ul className="text-xs text-[#A3B3C9] space-y-1.5 list-disc pl-4">
          <li>Gemini API requests execute exclusively on the Express backend (`/api/ai/*`).</li>
          <li>Personal conversations, memories, tasks, and notes stay isolated in your browser profile.</li>
          <li>External URLs, dialer calls, and SMS drafts require explicit user initiation or confirmation.</li>
        </ul>
      </GlassCard>
    </div>
  );
};

export const ProfileScreen: React.FC<{ onNavigate: (route: RouteId) => void }> = ({
  onNavigate,
}) => {
  const { authUser, activeCompanion, isAdmin, signOut } = useWorkspace();

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4 max-w-2xl">
      <GlassCard accentColor="#38BDF8" className="space-y-4">
        <div className="flex items-center gap-4">
          <img
            src={companionAvatarPath(activeCompanion.id)}
            alt={activeCompanion.name}
            className="w-16 h-16 rounded-full object-cover border-2 border-[#38BDF8]"
          />
          <div className="min-w-0">
            <h2 className="font-display text-lg font-bold text-[#F8FAFC] truncate">
              {authUser?.displayName || "Explorer"}
            </h2>
            <p className="text-xs text-[#A3B3C9] truncate">{authUser?.email}</p>
            <p className="font-mono-label text-[10px] text-[#64748B] mt-1">
              UID: {authUser?.uid} · Active Companion: {activeCompanion.name}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap gap-2 pt-2">
          {isAdmin && (
            <button
              type="button"
              onClick={() => onNavigate("admin")}
              className="inline-flex items-center gap-2 rounded-xl bg-[#F59E0B]/20 border border-[#F59E0B] px-4 py-2 text-xs font-bold text-[#F59E0B] hover:bg-[#F59E0B]/30 cursor-pointer"
            >
              <Shield className="w-4 h-4" />
              Open Admin Control Center
            </button>
          )}
          <button
            type="button"
            onClick={signOut}
            className="inline-flex items-center gap-2 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/60 px-4 py-2 text-xs font-semibold text-[#FCA5A5] hover:bg-[#EF4444]/25 cursor-pointer"
          >
            <LogOut className="w-4 h-4" />
            Sign Out
          </button>
        </div>
      </GlassCard>
    </div>
  );
};

const VOICE_LANG_OPTIONS = [
  { label: "English (US)", tag: "en-US" },
  { label: "Bangla (BD)", tag: "bn-BD" },
  { label: "Japanese", tag: "ja-JP" },
  { label: "Hindi", tag: "hi-IN" },
  { label: "Arabic", tag: "ar-SA" },
];

export const AdminControlScreen: React.FC = () => {
  const {
    isAdmin,
    adminConfig,
    characters,
    customVoices,
    registeredModels,
    activeModel,
    aiServerStatus,
    refreshAiStatus,
    testActiveModel,
    auditLogs,
    adminSaveConfig,
    adminSaveCharacter,
    adminSaveCustomVoice,
    adminDeleteCustomVoice,
    adminAssignVoiceToCharacter,
    adminSaveModel,
    adminDeleteModel,
    adminSelectActiveModel,
    previewCustomVoice,
    reportBanner,
  } = useWorkspace();

  const [draftConfig, setDraftConfig] = useState<AdminConfig>(adminConfig);

  useEffect(() => {
    setDraftConfig(adminConfig);
  }, [adminConfig]);

  // AI Engine Diagnostics & Model Studio State
  const [testingModelId, setTestingModelId] = useState<string | null>(null);
  const [modelTestResult, setModelTestResult] = useState<{
    modelName: string;
    ok: boolean;
    latencyMs?: number;
    reply?: string;
    error?: string;
  } | null>(null);

  const [editingModelId, setEditingModelId] = useState<string | undefined>(undefined);
  const [modelDisplayName, setModelDisplayName] = useState("");
  const [modelProvider, setModelProvider] = useState<AiProviderType>("gemini");
  const [modelSlug, setModelSlug] = useState("gemini-4-hydrogen");
  const [modelEndpointUrl, setModelEndpointUrl] = useState("http://127.0.0.1:11434/v1");
  const [modelDescription, setModelDescription] = useState("");
  const [modelSupportsVision, setModelSupportsVision] = useState(true);
  const [modelSupportsTools, setModelSupportsTools] = useState(true);
  const [activateAfterSave, setActivateAfterSave] = useState(true);

  // Custom Voice Studio State
  const [systemVoices, setSystemVoices] = useState<BrowserSpeechVoiceInfo[]>(() =>
    listAvailableSpeechVoices()
  );
  const [editingVoiceId, setEditingVoiceId] = useState<string | undefined>(undefined);
  const [voiceName, setVoiceName] = useState("Mikasa Studio Bangla");
  const [voiceLang, setVoiceLang] = useState("bn-BD");
  const [browserVoiceURI, setBrowserVoiceURI] = useState("");
  const [voicePitch, setVoicePitch] = useState(1.12);
  const [voiceRate, setVoiceRate] = useState(1.0);
  const [samplePhrase, setSamplePhrase] = useState(
    "হ্যালো! আমি মিকাসা, আপনার ব্যক্তিগত এআই ওয়ার্কস্পেসে কথা বলতে প্রস্তুত।"
  );
  const [audioClipDataUrl, setAudioClipDataUrl] = useState<string | null>(null);
  const [audioClipName, setAudioClipName] = useState<string | null>(null);
  const [isRecordingClip, setIsRecordingClip] = useState(false);

  const audioFileInputRef = useRef<HTMLInputElement | null>(null);
  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const recordedChunksRef = useRef<Blob[]>([]);

  // Character Studio State
  const [charId, setCharId] = useState("nova");
  const [charName, setCharName] = useState("Nova");
  const [charGender, setCharGender] = useState("Female");
  const [charTagline, setCharTagline] = useState("Focused research & spatial ops specialist");
  const [charPersonality, setCharPersonality] = useState(
    "Structured, concise, and proactive workspace assistant."
  );
  const [charPrompt, setCharPrompt] = useState(
    "You are NOVA, a calm and hyper-organized AI companion inside MIKASA AI."
  );
  const [charVoicePresetId, setCharVoicePresetId] = useState<string>("");

  useEffect(() => {
    setSystemVoices(listAvailableSpeechVoices());
    return subscribeSpeechVoicesChanged(() => {
      setSystemVoices(listAvailableSpeechVoices());
    });
  }, []);

  if (!isAdmin) {
    return (
      <div className="h-full p-6 flex items-center justify-center">
        <GlassCard accentColor="#EF4444" className="max-w-md text-center space-y-2">
          <Shield className="w-8 h-8 text-[#EF4444] mx-auto" />
          <h2 className="font-display text-lg font-bold text-[#F8FAFC]">Restricted Access</h2>
          <p className="text-xs text-[#A3B3C9]">
            Sign in with Workspace Commander (Admin) on the login screen to configure models,
            custom voices, feature flags, and character studio profiles.
          </p>
        </GlassCard>
      </div>
    );
  }

  const handleUploadAudioClip = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    if (file.size > 1_200_000) {
      reportBanner("Audio sample must be under 1.2 MB for persistent browser storage.");
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const result = typeof reader.result === "string" ? reader.result : null;
      if (result) {
        setAudioClipDataUrl(result);
        setAudioClipName(file.name);
        reportBanner(`Loaded custom voice clip: ${file.name}`);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleToggleRecordClip = async () => {
    if (isRecordingClip) {
      mediaRecorderRef.current?.stop();
      setIsRecordingClip(false);
      return;
    }
    if (typeof navigator === "undefined" || !navigator.mediaDevices?.getUserMedia) {
      reportBanner("Microphone recording is not supported in this browser.");
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      recordedChunksRef.current = [];
      const recorder = new MediaRecorder(stream);
      mediaRecorderRef.current = recorder;

      recorder.ondataavailable = (ev) => {
        if (ev.data.size > 0) recordedChunksRef.current.push(ev.data);
      };
      recorder.onstop = () => {
        stream.getTracks().forEach((t) => t.stop());
        const blob = new Blob(recordedChunksRef.current, { type: "audio/webm" });
        if (blob.size > 1_200_000) {
          reportBanner("Recorded clip exceeded 1.2 MB limit; please record a shorter sample.");
          return;
        }
        const reader = new FileReader();
        reader.onload = () => {
          const dataUrl = typeof reader.result === "string" ? reader.result : null;
          if (dataUrl) {
            setAudioClipDataUrl(dataUrl);
            setAudioClipName(`mic-voice-${new Date().toLocaleTimeString()}.webm`);
            reportBanner("Captured custom microphone voice sample!");
          }
        };
        reader.readAsDataURL(blob);
      };
      recorder.start();
      setIsRecordingClip(true);
    } catch {
      reportBanner("Microphone permission denied or unavailable.");
    }
  };

  const handleEditVoice = (v: CustomVoiceProfile) => {
    setEditingVoiceId(v.id);
    setVoiceName(v.name);
    setVoiceLang(v.languageTag);
    setBrowserVoiceURI(v.browserVoiceURI);
    setVoicePitch(v.pitch);
    setVoiceRate(v.rate);
    setSamplePhrase(v.samplePhrase);
    setAudioClipDataUrl(v.audioClipDataUrl || null);
    setAudioClipName(v.audioClipName || null);
  };

  const handleResetVoiceForm = () => {
    setEditingVoiceId(undefined);
    setVoiceName("");
    setBrowserVoiceURI("");
    setVoicePitch(1.05);
    setVoiceRate(1.0);
    setAudioClipDataUrl(null);
    setAudioClipName(null);
  };

  const handleSaveCustomVoice = (e: React.FormEvent) => {
    e.preventDefault();
    if (!voiceName.trim()) {
      reportBanner("Please enter a custom voice name.");
      return;
    }
    adminSaveCustomVoice({
      id: editingVoiceId,
      name: voiceName,
      languageTag: voiceLang,
      browserVoiceURI,
      pitch: voicePitch,
      rate: voiceRate,
      samplePhrase:
        samplePhrase.trim() || "Hello! Custom voice calibration test inside MIKASA AI.",
      audioClipDataUrl,
      audioClipName,
    });
    setEditingVoiceId(undefined);
  };

  const handleResetModelForm = () => {
    setEditingModelId(undefined);
    setModelDisplayName("");
    setModelProvider("gemini");
    setModelSlug("gemini-4-hydrogen");
    setModelEndpointUrl("http://127.0.0.1:11434/v1");
    setModelDescription("");
    setModelSupportsVision(true);
    setModelSupportsTools(true);
    setActivateAfterSave(true);
  };

  const handleEditModel = (m: RegisteredAiModel) => {
    setEditingModelId(m.id);
    setModelDisplayName(m.name);
    setModelProvider(m.provider);
    setModelSlug(m.modelId);
    setModelEndpointUrl(m.endpointUrl || "http://127.0.0.1:11434/v1");
    setModelDescription(m.description);
    setModelSupportsVision(m.supportsVision);
    setModelSupportsTools(m.supportsTools);
    setActivateAfterSave(false);
  };

  const handleSaveModelForm = (e: React.FormEvent) => {
    e.preventDefault();
    if (!modelDisplayName.trim() || !modelSlug.trim()) {
      reportBanner("Please enter both a model display name and a Model ID.");
      return;
    }
    if (modelProvider === "openai_compatible" && !modelEndpointUrl.trim()) {
      reportBanner("Please enter the OpenAI-compatible or local Ollama base URL.");
      return;
    }
    const saved = adminSaveModel({
      id: editingModelId,
      name: modelDisplayName.trim(),
      provider: modelProvider,
      modelId: modelSlug.trim(),
      endpointUrl: modelProvider === "openai_compatible" ? modelEndpointUrl.trim() : undefined,
      description:
        modelDescription.trim() ||
        (modelProvider === "gemini"
          ? `Google Gemini model (${modelSlug.trim()})`
          : `Custom endpoint model (${modelSlug.trim()})`),
      supportsVision: modelSupportsVision,
      supportsTools: modelSupportsTools,
      enabled: true,
    });
    if (saved && activateAfterSave) {
      adminSelectActiveModel(saved.id);
    }
    handleResetModelForm();
  };

  const handleTestSpecificModel = async (m: RegisteredAiModel) => {
    setTestingModelId(m.id);
    const res =
      m.id === activeModel.id
        ? await testActiveModel()
        : await testAiModelConnection(m.modelId, m);
    setModelTestResult({
      modelName: `${m.name} (${m.modelId})`,
      ok: res.ok,
      latencyMs: res.latencyMs,
      reply: res.reply,
      error: res.error,
    });
    setTestingModelId(null);
  };

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      {/* AI Engine & API Readiness Panel */}
      <GlassCard
        accentColor={aiServerStatus.geminiConfigured ? "#10B981" : "#F59E0B"}
        className="space-y-3"
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <div className="flex items-center gap-2">
              {aiServerStatus.geminiConfigured ? (
                <CheckCircle2 className="w-4 h-4 text-[#10B981]" />
              ) : (
                <AlertTriangle className="w-4 h-4 text-[#F59E0B]" />
              )}
              <h2 className="font-display text-base font-bold text-[#F8FAFC]">
                AI Engine & Server API Status
              </h2>
            </div>
            <p className="text-xs text-[#A3B3C9]">
              Active Global Model:{" "}
              <span className="font-semibold text-[#38BDF8]">
                {activeModel.name} ({activeModel.modelId})
              </span>{" "}
              · Provider:{" "}
              <span className="font-mono-label text-[11px] text-[#F8FAFC]">
                {activeModel.provider === "gemini" ? "Google Gemini" : "Custom / Local Endpoint"}
              </span>
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => void refreshAiStatus()}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3 py-1.5 text-xs font-semibold text-[#F8FAFC] hover:border-[#38BDF8] cursor-pointer"
            >
              <RefreshCw className="w-3.5 h-3.5 text-[#38BDF8]" />
              Refresh Status
            </button>
            <button
              type="button"
              disabled={testingModelId !== null}
              onClick={() => void handleTestSpecificModel(activeModel)}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#38BDF8] px-3.5 py-1.5 text-xs font-bold text-[#04070E] hover:brightness-110 disabled:opacity-60 cursor-pointer"
            >
              <Zap className="w-3.5 h-3.5" />
              {testingModelId === activeModel.id ? "Testing..." : "Test Active Model"}
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
          <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 flex items-center justify-between gap-2">
            <div>
              <div className="font-mono-label text-[10px] text-[#A3B3C9]">GEMINI_API_KEY (SERVER)</div>
              <div className="text-xs text-[#F8FAFC] mt-0.5">
                {aiServerStatus.geminiConfigured
                  ? "Configured in server environment & ready for text, voice, vision, and AGI."
                  : "Not set on server. Open Settings > Secrets in AI Studio and add GEMINI_API_KEY."}
              </div>
            </div>
            <span
              className={`shrink-0 rounded-lg px-2 py-1 font-mono-label text-[10px] font-bold ${
                aiServerStatus.geminiConfigured
                  ? "bg-[#10B981]/20 text-[#10B981]"
                  : "bg-[#EF4444]/20 text-[#FCA5A5]"
              }`}
            >
              {aiServerStatus.geminiConfigured ? "READY" : "MISSING"}
            </span>
          </div>

          <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 flex items-center justify-between gap-2">
            <div>
              <div className="font-mono-label text-[10px] text-[#A3B3C9]">
                CUSTOM_LLM_API_KEY (OPTIONAL)
              </div>
              <div className="text-xs text-[#F8FAFC] mt-0.5">
                {aiServerStatus.customLlmKeyConfigured
                  ? "Bearer key loaded from server Secrets for OpenAI-compatible endpoints."
                  : "Not set (not needed for local Ollama / LM Studio; add in Settings > Secrets for cloud OpenAI/OpenRouter)."}
              </div>
            </div>
            <span
              className={`shrink-0 rounded-lg px-2 py-1 font-mono-label text-[10px] font-bold ${
                aiServerStatus.customLlmKeyConfigured
                  ? "bg-[#10B981]/20 text-[#10B981]"
                  : "bg-[#38BDF8]/15 text-[#38BDF8]"
              }`}
            >
              {aiServerStatus.customLlmKeyConfigured ? "SET" : "LOCAL / NO-KEY"}
            </span>
          </div>
        </div>

        {modelTestResult && (
          <div
            className={`rounded-xl border p-3 text-xs space-y-1 ${
              modelTestResult.ok
                ? "bg-[#10B981]/10 border-[#10B981]/50 text-[#D1FAE5]"
                : "bg-[#EF4444]/10 border-[#EF4444]/50 text-[#FCA5A5]"
            }`}
          >
            <div className="flex items-center justify-between font-semibold">
              <span>
                {modelTestResult.ok ? "Live Connection Passed:" : "Connection Failed:"}{" "}
                {modelTestResult.modelName}
              </span>
              {typeof modelTestResult.latencyMs === "number" && (
                <span className="font-mono-label text-[10px]">{modelTestResult.latencyMs} ms</span>
              )}
            </div>
            <div>{modelTestResult.ok ? modelTestResult.reply : modelTestResult.error}</div>
          </div>
        )}
      </GlassCard>

      {/* Admin Model Studio — Add, Test & Globally Activate Models */}
      <GlassCard accentColor="#38BDF8" className="space-y-4">
        <SectionHeader
          title="Model Studio (Global AI Brain)"
          subtitle="Add Gemini or Custom/Local (Ollama/vLLM) models. The active model powers Chat, Live Voice, AGI Missions, Research & Media."
          actionLabel={editingModelId ? "Cancel Edit" : undefined}
          onAction={editingModelId ? handleResetModelForm : undefined}
        />

        <form onSubmit={handleSaveModelForm} className="space-y-3">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
            <input
              type="text"
              value={modelDisplayName}
              onChange={(e) => setModelDisplayName(e.target.value)}
              placeholder="Display Name (e.g. Gemini 4 Neon / Local Llama 3.2)"
              className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />

            <select
              value={modelProvider}
              onChange={(e) => setModelProvider(e.target.value as AiProviderType)}
              aria-label="AI Provider Type"
              className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] focus:outline-none focus:border-[#38BDF8]"
            >
              <option value="gemini">Google Gemini (Server GEMINI_API_KEY)</option>
              <option value="openai_compatible">Custom / Local Endpoint (Ollama / OpenAI API)</option>
            </select>

            <input
              type="text"
              value={modelSlug}
              onChange={(e) => setModelSlug(e.target.value)}
              placeholder="Model ID (e.g. gemini-4-hydrogen, llama3.2)"
              className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />
          </div>

          {modelProvider === "openai_compatible" && (
            <div className="flex items-center gap-2 rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2">
              <Globe className="w-4 h-4 text-[#38BDF8] shrink-0" />
              <input
                type="url"
                value={modelEndpointUrl}
                onChange={(e) => setModelEndpointUrl(e.target.value)}
                placeholder="OpenAI-compatible Base URL (e.g. http://127.0.0.1:11434/v1)"
                className="flex-1 bg-transparent text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none"
              />
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <input
              type="text"
              value={modelDescription}
              onChange={(e) => setModelDescription(e.target.value)}
              placeholder="Short description / capability notes..."
              className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />

            <div className="flex flex-wrap items-center gap-3 rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-xs text-[#F8FAFC]">
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={modelSupportsVision}
                  onChange={(e) => setModelSupportsVision(e.target.checked)}
                  className="accent-[#38BDF8]"
                />
                Vision
              </label>
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={modelSupportsTools}
                  onChange={(e) => setModelSupportsTools(e.target.checked)}
                  className="accent-[#38BDF8]"
                />
                Tools / AGI
              </label>
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={activateAfterSave}
                  onChange={(e) => setActivateAfterSave(e.target.checked)}
                  className="accent-[#10B981]"
                />
                Activate immediately
              </label>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="submit"
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#38BDF8] px-4 py-2 text-xs font-bold text-[#04070E] hover:brightness-110 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              {editingModelId ? "Update Model" : "Add & Register Model"}
            </button>
          </div>
        </form>

        {/* Registered Models Grid */}
        <div className="space-y-2 pt-1">
          <div className="font-mono-label text-[11px] text-[#A3B3C9]">
            REGISTERED MODELS ({registeredModels.length})
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
            {registeredModels.map((m) => {
              const isActive = activeModel.id === m.id;
              return (
                <div
                  key={m.id}
                  className={`rounded-2xl p-3 border space-y-2 ${
                    isActive
                      ? "bg-[#38BDF8]/12 border-[#38BDF8]"
                      : "bg-[#04070E] border-[#2B3B5E]"
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <Cpu className="w-4 h-4 text-[#38BDF8] shrink-0" />
                        <span className="text-sm font-bold text-[#F8FAFC] truncate">{m.name}</span>
                        {isActive && (
                          <span className="rounded-md bg-[#10B981]/20 px-1.5 py-0.5 font-mono-label text-[9px] font-bold text-[#10B981]">
                            ACTIVE
                          </span>
                        )}
                      </div>
                      <div className="font-mono-label text-[10px] text-[#38BDF8] mt-0.5 truncate">
                        {m.provider === "gemini" ? "GEMINI" : "CUSTOM"} · {m.modelId}
                      </div>
                      {m.endpointUrl && (
                        <div className="font-mono-label text-[10px] text-[#64748B] truncate">
                          {m.endpointUrl}
                        </div>
                      )}
                    </div>

                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        disabled={testingModelId !== null}
                        onClick={() => void handleTestSpecificModel(m)}
                        title="Test connection"
                        className="px-2 py-1 rounded-lg bg-[#131D33] text-[10px] font-mono-label text-[#38BDF8] hover:brightness-125 cursor-pointer"
                      >
                        {testingModelId === m.id ? "..." : "TEST"}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleEditModel(m)}
                        title="Edit model"
                        className="p-1.5 rounded-lg bg-[#131D33] text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                      </button>
                      {registeredModels.length > 1 && (
                        <button
                          type="button"
                          onClick={() => adminDeleteModel(m.id)}
                          title="Delete model"
                          className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] cursor-pointer"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>
                  </div>

                  <p className="text-xs text-[#A3B3C9] line-clamp-2">{m.description}</p>

                  <div className="flex items-center justify-between gap-2 pt-1">
                    <div className="flex items-center gap-1.5 font-mono-label text-[10px] text-[#64748B]">
                      <span>{m.supportsVision ? "VISION" : "TEXT"}</span>
                      <span>·</span>
                      <span>{m.supportsTools ? "AGI TOOLS" : "CHAT"}</span>
                    </div>

                    {!isActive ? (
                      <button
                        type="button"
                        onClick={() => adminSelectActiveModel(m.id)}
                        className="rounded-xl bg-[#38BDF8]/20 border border-[#38BDF8]/60 px-3 py-1 text-[11px] font-bold text-[#38BDF8] hover:bg-[#38BDF8]/30 cursor-pointer"
                      >
                        Set Active Globally
                      </button>
                    ) : (
                      <span className="font-mono-label text-[10px] text-[#10B981]">
                        Powering All Features
                      </span>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </GlassCard>

      {/* Global Feature Flags */}
      <GlassCard accentColor="#F59E0B" className="space-y-4">
        <SectionHeader
          title="Global Feature Flags"
          subtitle="Toggle autonomous AGI planning, Live Voice, YouTube Workspace, and Virtual Web across all sessions"
        />

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <label className="flex items-center justify-between rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 cursor-pointer">
            <span className="text-xs font-semibold text-[#F8FAFC]">AGI Mission Engine</span>
            <input
              type="checkbox"
              checked={draftConfig.agiAutonomyEnabled}
              onChange={(e) =>
                setDraftConfig((prev) => ({ ...prev, agiAutonomyEnabled: e.target.checked }))
              }
              className="accent-[#10B981]"
            />
          </label>
          <label className="flex items-center justify-between rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 cursor-pointer">
            <span className="text-xs font-semibold text-[#F8FAFC]">YouTube Workspace</span>
            <input
              type="checkbox"
              checked={draftConfig.youtubeEnabled}
              onChange={(e) =>
                setDraftConfig((prev) => ({ ...prev, youtubeEnabled: e.target.checked }))
              }
              className="accent-[#38BDF8]"
            />
          </label>
          <label className="flex items-center justify-between rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 cursor-pointer">
            <span className="text-xs font-semibold text-[#F8FAFC]">Live Voice Engine</span>
            <input
              type="checkbox"
              checked={draftConfig.voiceEnabled}
              onChange={(e) =>
                setDraftConfig((prev) => ({ ...prev, voiceEnabled: e.target.checked }))
              }
              className="accent-[#38BDF8]"
            />
          </label>
          <label className="flex items-center justify-between rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 cursor-pointer">
            <span className="text-xs font-semibold text-[#F8FAFC]">Mode A Virtual Web</span>
            <input
              type="checkbox"
              checked={draftConfig.virtualWebEnabled}
              onChange={(e) =>
                setDraftConfig((prev) => ({ ...prev, virtualWebEnabled: e.target.checked }))
              }
              className="accent-[#38BDF8]"
            />
          </label>
        </div>

        <button
          type="button"
          onClick={() => adminSaveConfig(draftConfig)}
          className="inline-flex items-center gap-2 rounded-xl bg-[#F59E0B] px-4 py-2 text-xs font-bold text-[#04070E] hover:brightness-110 cursor-pointer"
        >
          <AppWindow className="w-4 h-4" />
          Publish Global Config
        </button>
      </GlassCard>

      {/* Custom Voice Studio */}
      <GlassCard accentColor="#10B981" className="space-y-4">
        <SectionHeader
          title="Custom Voice Studio"
          subtitle="Create custom voices (pitch, speed, OS/browser voice, or recorded/uploaded audio sample) & assign to Mikasa or Eren"
          actionLabel={editingVoiceId ? "New Voice" : undefined}
          onAction={editingVoiceId ? handleResetVoiceForm : undefined}
        />

        <form onSubmit={handleSaveCustomVoice} className="space-y-3">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <input
              type="text"
              value={voiceName}
              onChange={(e) => setVoiceName(e.target.value)}
              placeholder="Custom voice name (e.g. Mikasa Bangla Warm)"
              className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#10B981]"
            />
            <select
              value={browserVoiceURI}
              onChange={(e) => setBrowserVoiceURI(e.target.value)}
              className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] focus:outline-none focus:border-[#10B981]"
              aria-label="System speech voice"
            >
              <option value="">Auto-Match Best Browser Voice</option>
              {systemVoices.map((sv) => (
                <option key={sv.voiceURI} value={sv.voiceURI}>
                  {sv.name} ({sv.lang})
                </option>
              ))}
            </select>
          </div>

          <div className="flex flex-wrap gap-1.5">
            {VOICE_LANG_OPTIONS.map((opt) => (
              <button
                key={opt.tag}
                type="button"
                onClick={() => setVoiceLang(opt.tag)}
                className={`rounded-xl px-2.5 py-1 text-xs font-semibold border cursor-pointer ${
                  voiceLang === opt.tag
                    ? "bg-[#10B981]/25 border-[#10B981] text-[#10B981]"
                    : "bg-[#04070E] border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 space-y-1.5">
              <div className="flex items-center justify-between text-xs">
                <span className="text-[#A3B3C9]">Voice Pitch</span>
                <span className="font-mono-label text-[#38BDF8]">{voicePitch.toFixed(2)}</span>
              </div>
              <input
                type="range"
                min="0.5"
                max="2.0"
                step="0.02"
                value={voicePitch}
                onChange={(e) => setVoicePitch(Number(e.target.value))}
                className="w-full accent-[#10B981] cursor-pointer"
              />
            </div>

            <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 space-y-1.5">
              <div className="flex items-center justify-between text-xs">
                <span className="text-[#A3B3C9]">Speaking Speed (Rate)</span>
                <span className="font-mono-label text-[#38BDF8]">{voiceRate.toFixed(2)}x</span>
              </div>
              <input
                type="range"
                min="0.5"
                max="2.0"
                step="0.02"
                value={voiceRate}
                onChange={(e) => setVoiceRate(Number(e.target.value))}
                className="w-full accent-[#10B981] cursor-pointer"
              />
            </div>
          </div>

          {/* Custom Voice Clip Recording / File Upload */}
          <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <div className="text-xs font-semibold text-[#F8FAFC]">
                  Custom Audio Sample / Greeting Clip (Optional)
                </div>
                <div className="text-[11px] text-[#64748B]">
                  Record with mic or upload an MP3/WAV/OGG clip (max 1.2 MB)
                </div>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <input
                  ref={audioFileInputRef}
                  type="file"
                  accept="audio/*"
                  className="hidden"
                  onChange={handleUploadAudioClip}
                />
                <button
                  type="button"
                  onClick={() => audioFileInputRef.current?.click()}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-[#131D33] border border-[#2B3B5E] px-3 py-1.5 text-xs font-semibold text-[#F8FAFC] hover:border-[#38BDF8] cursor-pointer"
                >
                  <Upload className="w-3.5 h-3.5 text-[#38BDF8]" />
                  Upload Audio
                </button>
                <button
                  type="button"
                  onClick={() => void handleToggleRecordClip()}
                  className={`inline-flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-semibold border cursor-pointer ${
                    isRecordingClip
                      ? "bg-[#F43F5E] border-[#F43F5E] text-white animate-pulse"
                      : "bg-[#131D33] border-[#2B3B5E] text-[#F8FAFC] hover:border-[#10B981]"
                  }`}
                >
                  {isRecordingClip ? (
                    <>
                      <Square className="w-3.5 h-3.5" />
                      Stop Recording
                    </>
                  ) : (
                    <>
                      <Mic className="w-3.5 h-3.5 text-[#10B981]" />
                      Record Mic Sample
                    </>
                  )}
                </button>
              </div>
            </div>

            {audioClipDataUrl && (
              <div className="flex flex-wrap items-center justify-between gap-2 pt-1 border-t border-[#2B3B5E]">
                <span className="font-mono-label text-[10px] text-[#10B981] truncate max-w-[200px]">
                  {audioClipName || "custom-voice-sample"}
                </span>
                <audio controls src={audioClipDataUrl} className="h-8 max-w-[240px]" />
                <button
                  type="button"
                  onClick={() => {
                    setAudioClipDataUrl(null);
                    setAudioClipName(null);
                  }}
                  className="text-xs text-[#FCA5A5] hover:underline cursor-pointer"
                >
                  Remove Clip
                </button>
              </div>
            )}
          </div>

          <input
            type="text"
            value={samplePhrase}
            onChange={(e) => setSamplePhrase(e.target.value)}
            placeholder="Sample test phrase..."
            className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B]"
          />

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() =>
                void previewCustomVoice({
                  phrase: samplePhrase,
                  languageTag: voiceLang,
                  pitch: voicePitch,
                  rate: voiceRate,
                  browserVoiceURI,
                  audioClipDataUrl,
                })
              }
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#0D1424] border border-[#38BDF8] px-4 py-2 text-xs font-bold text-[#38BDF8] hover:bg-[#38BDF8]/15 cursor-pointer"
            >
              <Volume2 className="w-4 h-4" />
              Preview / Test Voice
            </button>

            <button
              type="submit"
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#10B981] px-4 py-2 text-xs font-bold text-[#04070E] hover:brightness-110 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              {editingVoiceId ? "Update Custom Voice" : "Save Custom Voice"}
            </button>
          </div>
        </form>

        {/* Saved Custom Voices List */}
        <div className="pt-2 space-y-2">
          <div className="font-mono-label text-[11px] text-[#A3B3C9]">
            SAVED CUSTOM VOICES ({customVoices.length})
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
            {customVoices.map((v) => {
              const assignedChars = characters.filter((c) => c.voicePresetId === v.id);
              return (
                <div
                  key={v.id}
                  className="rounded-2xl bg-[#04070E] border border-[#2B3B5E] p-3 space-y-2"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="text-sm font-bold text-[#F8FAFC] truncate">{v.name}</div>
                      <div className="font-mono-label text-[10px] text-[#38BDF8]">
                        {v.languageTag} · Pitch {v.pitch.toFixed(2)} · {v.rate.toFixed(2)}x
                        {v.audioClipDataUrl ? " · Audio Clip" : ""}
                      </div>
                    </div>
                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        onClick={() =>
                          void previewCustomVoice({
                            phrase: v.samplePhrase,
                            languageTag: v.languageTag,
                            pitch: v.pitch,
                            rate: v.rate,
                            browserVoiceURI: v.browserVoiceURI,
                            audioClipDataUrl: v.audioClipDataUrl,
                          })
                        }
                        title="Play voice preview"
                        className="p-1.5 rounded-lg bg-[#131D33] text-[#10B981] hover:brightness-125 cursor-pointer"
                      >
                        <Play className="w-3.5 h-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleEditVoice(v)}
                        className="px-2 py-1 rounded-lg bg-[#131D33] text-[10px] font-mono-label text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
                      >
                        EDIT
                      </button>
                      <button
                        type="button"
                        onClick={() => adminDeleteCustomVoice(v.id)}
                        title="Delete custom voice"
                        className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] cursor-pointer"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>

                  <div className="flex flex-wrap items-center gap-1.5">
                    {characters.map((ch) => {
                      const active = ch.voicePresetId === v.id;
                      return (
                        <button
                          key={ch.id}
                          type="button"
                          onClick={() => adminAssignVoiceToCharacter(v.id, ch.id)}
                          className={`rounded-lg px-2 py-1 font-mono-label text-[10px] border cursor-pointer ${
                            active
                              ? "bg-[#10B981]/20 border-[#10B981] text-[#10B981]"
                              : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
                          }`}
                        >
                          {active ? `Active: ${ch.name}` : `Use on ${ch.name}`}
                        </button>
                      );
                    })}
                  </div>

                  {assignedChars.length > 0 && (
                    <div className="font-mono-label text-[10px] text-[#10B981]">
                      Assigned to: {assignedChars.map((c) => c.name).join(", ")}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      </GlassCard>

      {/* Character Studio */}
      <GlassCard accentColor="#8B5CF6" className="space-y-3">
        <SectionHeader
          title="Character Studio"
          subtitle="Create or update a companion persona with an assigned custom voice in real time"
        />
        <div className="grid grid-cols-1 sm:grid-cols-4 gap-2.5">
          <input
            type="text"
            value={charId}
            onChange={(e) => setCharId(e.target.value)}
            placeholder="Character ID"
            className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC]"
          />
          <input
            type="text"
            value={charName}
            onChange={(e) => setCharName(e.target.value)}
            placeholder="Display Name"
            className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC]"
          />
          <input
            type="text"
            value={charGender}
            onChange={(e) => setCharGender(e.target.value)}
            placeholder="Gender"
            className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC]"
          />
          <select
            value={charVoicePresetId}
            onChange={(e) => setCharVoicePresetId(e.target.value)}
            className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC]"
            aria-label="Character voice preset"
          >
            <option value="">Default Companion Voice</option>
            {customVoices.map((v) => (
              <option key={v.id} value={v.id}>
                {v.name}
              </option>
            ))}
          </select>
        </div>
        <input
          type="text"
          value={charTagline}
          onChange={(e) => setCharTagline(e.target.value)}
          placeholder="Tagline"
          className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC]"
        />
        <input
          type="text"
          value={charPersonality}
          onChange={(e) => setCharPersonality(e.target.value)}
          placeholder="Personality traits"
          className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC]"
        />
        <textarea
          rows={2}
          value={charPrompt}
          onChange={(e) => setCharPrompt(e.target.value)}
          placeholder="System prompt"
          className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC]"
        />
        <button
          type="button"
          onClick={() => {
            const preset = customVoices.find((v) => v.id === charVoicePresetId);
            adminSaveCharacter({
              id: charId,
              name: charName,
              gender: charGender,
              tagline: charTagline,
              personality: charPersonality,
              systemPrompt: charPrompt,
              voicePitch: preset?.pitch ?? 1.05,
              voiceRate: preset?.rate ?? 1.0,
              voicePresetId: preset?.id || null,
              voiceName: preset?.browserVoiceURI || null,
              customAudioClipDataUrl: preset?.audioClipDataUrl || null,
              accentColorHex: "#8B5CF6",
              enabled: true,
              version: 1,
            });
          }}
          className="inline-flex items-center gap-2 rounded-xl bg-[#8B5CF6] px-4 py-2 text-xs font-bold text-white hover:brightness-110 cursor-pointer"
        >
          <Sparkles className="w-4 h-4" />
          Publish Character Remotely
        </button>
      </GlassCard>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="space-y-2.5">
          <SectionHeader title="Active Companions" subtitle={`${characters.length} registered`} />
          {characters.map((ch) => {
            const linkedVoice = customVoices.find((v) => v.id === ch.voicePresetId);
            return (
              <GlassCard key={ch.id} accentColor={ch.accentColorHex} className="!p-3">
                <div className="flex items-center justify-between">
                  <div className="font-bold text-sm text-[#F8FAFC]">
                    {ch.name}{" "}
                    <span className="font-mono-label text-[10px] text-[#64748B]">v{ch.version}</span>
                  </div>
                  <span className="font-mono-label text-[10px] text-[#10B981]">
                    {ch.enabled ? "ENABLED" : "DISABLED"}
                  </span>
                </div>
                <div className="text-xs text-[#A3B3C9] mt-0.5">{ch.tagline}</div>
                <div className="font-mono-label text-[10px] text-[#38BDF8] mt-1">
                  Voice: {linkedVoice ? linkedVoice.name : `Default (Pitch ${ch.voicePitch.toFixed(2)}, ${ch.voiceRate.toFixed(2)}x)`}
                </div>
              </GlassCard>
            );
          })}
        </div>

        <div className="space-y-2.5">
          <SectionHeader title="Immutable Audit Logs" subtitle={`${auditLogs.length} events`} />
          {auditLogs.length === 0 ? (
            <GlassCard accentColor="#2B3B5E">
              <div className="flex items-center gap-2 text-xs text-[#A3B3C9]">
                <Activity className="w-4 h-4 text-[#38BDF8]" />
                No admin changes logged yet.
              </div>
            </GlassCard>
          ) : (
            auditLogs.map((log) => (
              <GlassCard key={log.id} accentColor="#2B3B5E" className="!p-3">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-mono-label text-[#F59E0B]">{log.action}</span>
                  <span className="text-[#64748B]">{new Date(log.createdAt).toLocaleString()}</span>
                </div>
                <div className="text-xs text-[#A3B3C9] mt-1">
                  Target: {log.target} · By: {log.actorEmail}
                </div>
              </GlassCard>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
