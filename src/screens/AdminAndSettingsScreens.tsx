import React, { useState } from "react";
import {
  Activity,
  AppWindow,
  BookOpen,
  Brain,
  CheckSquare,
  FolderKanban,
  GitBranch,
  LogOut,
  Mic,
  Music,
  Phone,
  Settings,
  Shield,
  Sparkles,
  User,
  Youtube,
} from "lucide-react";
import { useWorkspace } from "../context/WorkspaceContext";
import { useMediaPlayback } from "../context/MediaPlaybackContext";
import { GlassCard, SectionHeader, companionAvatarPath } from "../components/MikasaComponents";
import type { AdminConfig, RouteId } from "../types/models";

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
      subtitle: "Models, flags & characters",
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
                Optional Floating Companion
              </div>
              <div className="text-xs text-[#A3B3C9]">
                Opt-in quick companion trigger while working across workspace modules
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

const AVAILABLE_MODELS = ["gemini-4-hydrogen", "gemini-3.1-flash-lite"];

export const AdminControlScreen: React.FC = () => {
  const { isAdmin, adminConfig, characters, auditLogs, adminSaveConfig, adminSaveCharacter } =
    useWorkspace();

  const [draftConfig, setDraftConfig] = useState<AdminConfig>(adminConfig);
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

  if (!isAdmin) {
    return (
      <div className="h-full p-6 flex items-center justify-center">
        <GlassCard accentColor="#EF4444" className="max-w-md text-center space-y-2">
          <Shield className="w-8 h-8 text-[#EF4444] mx-auto" />
          <h2 className="font-display text-lg font-bold text-[#F8FAFC]">Restricted Access</h2>
          <p className="text-xs text-[#A3B3C9]">
            Sign in with Workspace Commander (Admin) on the login screen to configure models,
            feature flags, and character studio profiles.
          </p>
        </GlassCard>
      </div>
    );
  }

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor="#F59E0B" className="space-y-4">
        <SectionHeader
          title="Model Routing & Feature Flags"
          subtitle="Configure active Gemini models and workspace capabilities"
        />

        <div className="space-y-2">
          <div className="font-mono-label text-[11px] text-[#A3B3C9]">DEFAULT CHAT MODEL</div>
          <div className="flex flex-wrap gap-2">
            {AVAILABLE_MODELS.map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => setDraftConfig((prev) => ({ ...prev, defaultModel: m }))}
                className={`rounded-xl px-3 py-1.5 font-mono-label text-xs border cursor-pointer ${
                  draftConfig.defaultModel === m
                    ? "bg-[#38BDF8]/25 border-[#38BDF8] text-[#F8FAFC]"
                    : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                {m}
              </button>
            ))}
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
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

      <GlassCard accentColor="#8B5CF6" className="space-y-3">
        <SectionHeader
          title="Character Studio"
          subtitle="Create or update a companion persona in real time"
        />
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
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
          onClick={() =>
            adminSaveCharacter({
              id: charId,
              name: charName,
              gender: charGender,
              tagline: charTagline,
              personality: charPersonality,
              systemPrompt: charPrompt,
              voicePitch: 1.05,
              voiceRate: 1.0,
              accentColorHex: "#8B5CF6",
              enabled: true,
              version: 1,
            })
          }
          className="inline-flex items-center gap-2 rounded-xl bg-[#8B5CF6] px-4 py-2 text-xs font-bold text-white hover:brightness-110 cursor-pointer"
        >
          <Sparkles className="w-4 h-4" />
          Publish Character Remotely
        </button>
      </GlassCard>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="space-y-2.5">
          <SectionHeader title="Active Companions" subtitle={`${characters.length} registered`} />
          {characters.map((ch) => (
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
            </GlassCard>
          ))}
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
