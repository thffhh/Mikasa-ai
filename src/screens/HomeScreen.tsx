import React, { useState } from "react";
import {
  AlertTriangle,
  AppWindow,
  Bot,
  CheckCircle2,
  Circle,
  Film,
  FlaskConical,
  FolderOpen,
  Layers,
  LayoutGrid,
  ListTodo,
  Mic,
  PlayCircle,
  Brain,
  RefreshCw,
  Send,
  Settings,
  ShieldAlert,
  Smartphone,
} from "lucide-react";
import {
  CompanionAvatarStage,
  CosmicBackdrop,
  EmptyStateCard,
  GlassCard,
  SectionHeader,
  TelemetryGaugeRing,
  companionAccentColor,
} from "../components/MikasaComponents";
import { useWorkspace } from "../context/WorkspaceContext";
import type { RouteId } from "../types/models";

interface BentoTile {
  label: string;
  subtitle: string;
  route: RouteId;
  icon: React.ReactNode;
  accent: string;
}

export const HomeScreen: React.FC<{ onNavigate: (route: RouteId) => void }> = ({
  onNavigate,
}) => {
  const {
    userProfile,
    activeCompanion,
    activeModel,
    aiServerStatus,
    aiStreamState,
    agiState,
    voiceStatus,
    deviceTelemetry,
    workspaceApps,
    workspaceWindows,
    conversations,
    tasks,
    projects,
    isAdmin,
    switchCompanion,
    sendChatMessage,
    runAgiGoal,
    clearAgiGoal,
    selectConversation,
    focusWindow,
    toggleTask,
    updateFloatingOptIn,
  } = useWorkspace();

  const [quickCommand, setQuickCommand] = useState("");
  const [agiGoalInput, setAgiGoalInput] = useState("");
  const compAccent = companionAccentColor(activeCompanion.id);

  const pinnedApps = workspaceApps.filter((a) => a.pinned);
  const recentConvs = conversations.slice(0, 3);
  const openTasks = tasks.filter((t) => !t.completed);

  const quickPrompts = [
    "Check battery & RAM",
    "Open Browser window",
    "Search Lo-Fi on YouTube",
    "Research React TypeScript",
  ];

  const bentoModules: BentoTile[] = [
    {
      label: "Workspace",
      subtitle: `${workspaceWindows.length} windows`,
      route: "workspace",
      icon: <AppWindow className="w-5 h-5" />,
      accent: "#38BDF8",
    },
    {
      label: "My Apps",
      subtitle: "Modes A/B/C",
      route: "apps",
      icon: <LayoutGrid className="w-5 h-5" />,
      accent: "#10B981",
    },
    {
      label: "YouTube",
      subtitle: "Embed & AI Q&A",
      route: "youtube",
      icon: <PlayCircle className="w-5 h-5" />,
      accent: "#F43F5E",
    },
    {
      label: "Live Voice",
      subtitle: "Speech + TTS",
      route: "voice",
      icon: <Mic className="w-5 h-5" />,
      accent: "#8B5CF6",
    },
    {
      label: "Media3",
      subtitle: "Audio & Video",
      route: "media",
      icon: <Film className="w-5 h-5" />,
      accent: "#F59E0B",
    },
    {
      label: "Research",
      subtitle: "GitHub + Gemini",
      route: "research",
      icon: <FlaskConical className="w-5 h-5" />,
      accent: "#38BDF8",
    },
    {
      label: "Library",
      subtitle: "Photo & Docs AI",
      route: "library",
      icon: <FolderOpen className="w-5 h-5" />,
      accent: "#38BDF8",
    },
    {
      label: "Phone Tools",
      subtitle: "Intents & Logs",
      route: "phone",
      icon: <Smartphone className="w-5 h-5" />,
      accent: "#10B981",
    },
    {
      label: "Projects",
      subtitle: "Roadmaps",
      route: "projects",
      icon: <Layers className="w-5 h-5" />,
      accent: "#8B5CF6",
    },
    {
      label: "Tasks",
      subtitle: "Reminders",
      route: "tasks",
      icon: <ListTodo className="w-5 h-5" />,
      accent: "#F59E0B",
    },
    {
      label: "Memories",
      subtitle: "Context Graph",
      route: "memories",
      icon: <Brain className="w-5 h-5" />,
      accent: "#F43F5E",
    },
    {
      label: "Settings",
      subtitle: "System Prefs",
      route: "settings",
      icon: <Settings className="w-5 h-5" />,
      accent: "#A3B3C9",
    },
  ];

  const handleQuickSend = () => {
    const trimmed = quickCommand.trim();
    if (!trimmed) return;
    setQuickCommand("");
    void sendChatMessage({ userText: trimmed });
    onNavigate("chat");
  };

  const diskRatio =
    deviceTelemetry.totalStorageGb > 0
      ? deviceTelemetry.freeStorageGb / deviceTelemetry.totalStorageGb
      : 0.5;
  const ramRatio =
    deviceTelemetry.totalRamMb > 0
      ? deviceTelemetry.availableRamMb / deviceTelemetry.totalRamMb
      : 0.5;

  const pairedColumns: BentoTile[][] = [];
  for (let i = 0; i < bentoModules.length; i += 2) {
    pairedColumns.push(bentoModules.slice(i, i + 2));
  }

  return (
    <CosmicBackdrop accentColor={compAccent} className="overflow-y-auto">
      <div className="mx-auto max-w-5xl p-4 sm:p-5 space-y-5 pb-10">
        {/* Holographic Companion Command Deck */}
        <div
          className="relative rounded-[26px] overflow-hidden bg-[#131D33]/90 shadow-2xl"
          style={{ border: `1px solid ${compAccent}88` }}
        >
          <img
            src="/assets/img_workspace_banner.jpg"
            alt=""
            className="absolute inset-0 w-full h-full object-cover opacity-25 pointer-events-none"
          />
          <div
            className="absolute inset-0 pointer-events-none"
            style={{
              background: `linear-gradient(to bottom, ${compAccent}18 0%, rgba(4,7,14,0.94) 100%)`,
            }}
          />

          <div className="relative z-10 p-5 flex flex-col items-center">
            <div className="w-full flex items-center justify-between gap-3">
              <div>
                <div className="flex items-center gap-1.5">
                  <span className="w-2 h-2 rounded-full bg-[#10B981]" />
                  <span
                    className="font-mono-label text-[11px] tracking-wider"
                    style={{ color: compAccent }}
                  >
                    ONLINE · {(userProfile?.displayName || "EXPLORER").toUpperCase()}
                  </span>
                </div>
                <h1 className="font-display text-2xl font-bold text-[#F8FAFC] mt-0.5">
                  MIKASA Command Deck
                </h1>
              </div>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => updateFloatingOptIn(!userProfile?.floatingAssistantOptIn)}
                  className={`inline-flex items-center gap-1 rounded-xl border px-2.5 py-1.5 text-[11px] font-mono-label transition-colors cursor-pointer ${
                    userProfile?.floatingAssistantOptIn
                      ? "bg-[#10B981]/20 border-[#10B981]/70 text-[#10B981]"
                      : "bg-[#080D1A]/85 border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
                  }`}
                  title="Keep companion floating while working across all screens"
                >
                  <Mic className="w-3.5 h-3.5" />
                  {userProfile?.floatingAssistantOptIn ? "FLOAT ON" : "FLOAT OFF"}
                </button>
                {isAdmin && (
                  <button
                    type="button"
                    onClick={() => onNavigate("admin")}
                    className="inline-flex items-center gap-1.5 rounded-xl bg-[#F43F5E]/20 border border-[#F43F5E]/70 px-3 py-1.5 text-xs font-mono-label text-[#F43F5E] hover:bg-[#F43F5E]/30 transition-colors cursor-pointer"
                  >
                    <ShieldAlert className="w-4 h-4" />
                    ADMIN
                  </button>
                )}
              </div>
            </div>

            <div className="mt-4">
              <CompanionAvatarStage
                companion={activeCompanion}
                emotion={aiStreamState.emotion}
                isSpeaking={voiceStatus.speaking}
                isListening={voiceStatus.listening}
                size={108}
                onSwitchCompanion={switchCompanion}
              />
            </div>

            <p className="mt-2.5 text-xs text-[#A3B3C9] text-center">
              {activeCompanion.tagline}
            </p>

            {/* Quick Command Input */}
            <div className="mt-4 w-full flex items-center gap-2">
              <input
                type="text"
                value={quickCommand}
                onChange={(e) => setQuickCommand(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter") handleQuickSend();
                }}
                placeholder={`Ask ${activeCompanion.name} or run a command...`}
                className="flex-1 h-12 rounded-2xl bg-[#04070E]/85 border border-[#2B3B5E] px-4 text-sm text-[#F8FAFC] placeholder-[#A3B3C9] focus:outline-none focus:border-[#38BDF8]"
              />
              <button
                type="button"
                onClick={handleQuickSend}
                aria-label="Send command"
                className="w-12 h-12 rounded-2xl bg-[#38BDF8] text-[#04070E] flex items-center justify-center hover:brightness-110 transition-all cursor-pointer shrink-0"
              >
                <Send className="w-5 h-5" />
              </button>
              <button
                type="button"
                onClick={() => onNavigate("voice")}
                aria-label="Live Voice"
                className="w-12 h-12 rounded-2xl flex items-center justify-center transition-all cursor-pointer shrink-0"
                style={{
                  backgroundColor: `${compAccent}33`,
                  border: `1px solid ${compAccent}CC`,
                  color: compAccent,
                }}
              >
                <Mic className="w-5 h-5" />
              </button>
            </div>

            {/* Quick Suggestion Chips */}
            <div className="mt-3 w-full flex items-center gap-2 overflow-x-auto pb-1">
              {quickPrompts.map((suggestion) => (
                <button
                  key={suggestion}
                  type="button"
                  onClick={() => {
                    void sendChatMessage({ userText: suggestion });
                    onNavigate("chat");
                  }}
                  className="shrink-0 rounded-full bg-[#080D1A]/85 border border-[#2B3B5E] px-3 py-1.5 font-mono-label text-[11px] text-[#38BDF8] hover:border-[#38BDF8]/70 transition-colors cursor-pointer"
                >
                  {suggestion}
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* AGI Autonomous Mission System */}
        <GlassCard accentColor="#8B5CF6" className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <div className="w-9 h-9 rounded-xl bg-[#8B5CF6]/20 border border-[#8B5CF6]/60 flex items-center justify-center text-[#C4B5FD]">
                <Bot className="w-5 h-5" />
              </div>
              <div>
                <h2 className="font-display text-base font-bold text-[#F8FAFC]">
                  AGI Autonomous Mission Engine
                </h2>
                <p className="text-xs text-[#A3B3C9]">
                  Decomposes goals into projects, tasks, memories, research &amp; workspace actions using{" "}
                  <span className="text-[#38BDF8] font-mono-label">{activeModel.name}</span>
                </p>
              </div>
            </div>
            {agiState.plan && (
              <button
                type="button"
                onClick={clearAgiGoal}
                className="rounded-lg px-2.5 py-1 bg-[#04070E] border border-[#2B3B5E] text-[11px] text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
              >
                Reset
              </button>
            )}
          </div>

          {aiServerStatus.checked &&
            !aiServerStatus.geminiConfigured &&
            activeModel.provider === "gemini" && (
              <div className="flex items-center justify-between gap-2 rounded-xl bg-[#F59E0B]/12 border border-[#F59E0B]/50 px-3 py-2 text-xs text-[#FCD34D]">
                <div className="flex items-center gap-2">
                  <AlertTriangle className="w-4 h-4 shrink-0" />
                  <span>
                    Server <code>GEMINI_API_KEY</code> is not configured in{" "}
                    <strong>Settings &gt; Secrets</strong> yet. Add it or switch to a custom local model in Admin.
                  </span>
                </div>
                {isAdmin && (
                  <button
                    type="button"
                    onClick={() => onNavigate("admin")}
                    className="shrink-0 rounded-lg bg-[#F59E0B] px-2.5 py-1 text-[11px] font-bold text-[#04070E] cursor-pointer"
                  >
                    Open Admin
                  </button>
                )}
              </div>
            )}

          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!agiGoalInput.trim() || agiState.isRunning) return;
              const g = agiGoalInput;
              setAgiGoalInput("");
              void runAgiGoal(g, true);
            }}
            className="flex flex-col sm:flex-row gap-2"
          >
            <input
              type="text"
              value={agiGoalInput}
              onChange={(e) => setAgiGoalInput(e.target.value)}
              placeholder="Give AGI a mission (e.g. Plan a full-stack TypeScript SaaS launch with research & tasks)..."
              className="flex-1 rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3.5 py-2.5 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#8B5CF6]"
            />
            <button
              type="submit"
              disabled={!agiGoalInput.trim() || agiState.isRunning}
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#8B5CF6] px-4 py-2.5 text-xs font-bold text-white hover:brightness-110 disabled:opacity-50 cursor-pointer shrink-0"
            >
              {agiState.isRunning ? (
                <RefreshCw className="w-4 h-4 animate-spin" />
              ) : (
                <Bot className="w-4 h-4" />
              )}
              {agiState.isRunning ? "Running AGI..." : "Run AGI Mission"}
            </button>
          </form>

          {agiState.error && (
            <div className="rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/45 px-3 py-2 text-xs text-[#FCA5A5]">
              {agiState.error}
            </div>
          )}

          {agiState.plan && (
            <div className="space-y-2 pt-1">
              <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-3 text-xs text-[#A3B3C9]">
                <span className="font-mono-label text-[10px] text-[#C4B5FD]">REASONING TRACE · </span>
                {agiState.plan.reasoningTrace}
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                {agiState.plan.steps.map((st) => (
                  <div
                    key={st.id}
                    className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-2.5 space-y-1 text-xs"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-[#F8FAFC] truncate">{st.title}</span>
                      <span
                        className={`font-mono-label text-[10px] shrink-0 ${
                          st.status === "done"
                            ? "text-[#10B981]"
                            : st.status === "running"
                              ? "text-[#38BDF8]"
                              : st.status === "failed"
                                ? "text-[#EF4444]"
                                : "text-[#64748B]"
                        }`}
                      >
                        {st.status.toUpperCase()}
                      </span>
                    </div>
                    <div className="text-[11px] text-[#A3B3C9] line-clamp-2">
                      {st.output || st.detail}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </GlassCard>

        {/* Live Circular Telemetry Gauges */}
        <div className="flex items-stretch gap-2.5 overflow-x-auto pb-1">
          <TelemetryGaugeRing
            label={deviceTelemetry.charging ? "Charging" : "Battery"}
            valueText={`${deviceTelemetry.batteryPercent}%`}
            progress={deviceTelemetry.batteryPercent / 100}
            accent="#10B981"
          />
          <TelemetryGaugeRing
            label="Disk Free"
            valueText={`${deviceTelemetry.freeStorageGb.toFixed(1)} GB`}
            progress={diskRatio}
            accent="#38BDF8"
          />
          <TelemetryGaugeRing
            label="RAM Free"
            valueText={`${deviceTelemetry.availableRamMb} MB`}
            progress={ramRatio}
            accent="#8B5CF6"
          />
          <GlassCard accentColor={compAccent} className="bg-[#080D1A]/90 min-w-[165px] shrink-0 !p-3 flex flex-col justify-center">
            <div className="font-mono-label text-[10px] text-[#A3B3C9]">RUNTIME ENV</div>
            <div className="text-xs font-bold text-[#F8FAFC] mt-0.5">
              {deviceTelemetry.osVersion} · {deviceTelemetry.cpuCores} Cores
            </div>
          </GlassCard>
        </div>

        {/* Bento Subsystem Matrix */}
        <div className="space-y-2.5">
          <SectionHeader
            title="Subsystem Matrix"
            subtitle="Tap any workspace engine"
            actionLabel="View All"
            onAction={() => onNavigate("hub")}
          />
          <div className="flex gap-2.5 overflow-x-auto pb-2">
            {pairedColumns.map((col, idx) => (
              <div key={idx} className="flex flex-col gap-2.5 shrink-0 w-[142px]">
                {col.map((tile) => (
                  <GlassCard
                    key={tile.route}
                    accentColor={tile.accent}
                    onClick={() => onNavigate(tile.route)}
                    className="bg-[#192642]/88 !p-3.5"
                  >
                    <div
                      className="w-9 h-9 rounded-xl flex items-center justify-center"
                      style={{
                        backgroundColor: `${tile.accent}2B`,
                        border: `1px solid ${tile.accent}70`,
                        color: tile.accent,
                      }}
                    >
                      {tile.icon}
                    </div>
                    <div className="mt-2.5 text-sm font-semibold text-[#F8FAFC] truncate">
                      {tile.label}
                    </div>
                    <div
                      className="font-mono-label text-[10px] truncate"
                      style={{ color: tile.accent }}
                    >
                      {tile.subtitle}
                    </div>
                  </GlassCard>
                ))}
              </div>
            ))}
          </div>
        </div>

        {/* Pinned Apps & Active Windows */}
        <div className="space-y-2.5">
          <SectionHeader
            title="Pinned Apps & Windows"
            subtitle={`${pinnedApps.length} pinned · ${workspaceWindows.length} open windows`}
            actionLabel="Workspace"
            onAction={() => onNavigate("workspace")}
          />
          {pinnedApps.length === 0 && workspaceWindows.length === 0 ? (
            <EmptyStateCard
              icon={<LayoutGrid className="w-5 h-5" />}
              title="Workspace canvas ready"
              description="Pin apps in My Apps or launch spatial Browser, Notes & AI panels in Workspace."
            />
          ) : (
            <div className="flex gap-2.5 overflow-x-auto pb-1">
              {workspaceWindows.map((win) => (
                <GlassCard
                  key={win.id}
                  accentColor="#38BDF8"
                  onClick={() => {
                    focusWindow(win);
                    onNavigate("workspace");
                  }}
                  className="min-w-[180px] shrink-0"
                >
                  <div className="font-mono-label text-[10px] text-[#38BDF8]">WINDOW</div>
                  <div className="mt-1 text-sm font-semibold text-[#F8FAFC] truncate">
                    {win.title}
                  </div>
                  <div className="text-xs text-[#A3B3C9]">
                    {win.minimized ? "Minimized" : `Active · Z${win.zIndex}`}
                  </div>
                </GlassCard>
              ))}
              {pinnedApps.map((app) => (
                <GlassCard
                  key={app.id}
                  accentColor="#10B981"
                  onClick={() => onNavigate("apps")}
                  className="min-w-[180px] shrink-0"
                >
                  <div className="font-mono-label text-[10px] text-[#10B981]">
                    {app.operatingMode}
                  </div>
                  <div className="mt-1 text-sm font-semibold text-[#F8FAFC] truncate">
                    {app.appName}
                  </div>
                  <div className="text-xs text-[#A3B3C9]">{app.category}</div>
                </GlassCard>
              ))}
            </div>
          )}
        </div>

        {/* Recent Conversations */}
        <div className="space-y-2.5">
          <SectionHeader
            title="Recent Conversations"
            actionLabel="Open Chat"
            onAction={() => onNavigate("chat")}
          />
          {recentConvs.length === 0 ? (
            <EmptyStateCard
              title="Start talking with Mikasa or Eren"
              description="Tap any quick command chip above or open AI Chat for streaming multimodal conversations."
            />
          ) : (
            <div className="space-y-2">
              {recentConvs.map((conv) => {
                const cAccent = companionAccentColor(conv.companionId);
                return (
                  <GlassCard
                    key={conv.id}
                    accentColor={cAccent}
                    onClick={() => {
                      selectConversation(conv.id);
                      onNavigate("chat");
                    }}
                    className="w-full"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-semibold text-[#F8FAFC] truncate">
                        {conv.title}
                      </span>
                      <span
                        className="rounded-lg px-2 py-0.5 font-mono-label text-[10px] shrink-0"
                        style={{
                          backgroundColor: `${cAccent}28`,
                          color: cAccent,
                        }}
                      >
                        {conv.companionId.toUpperCase()}
                      </span>
                    </div>
                    {conv.lastMessage && (
                      <p className="mt-1 text-xs text-[#A3B3C9] line-clamp-2">
                        {conv.lastMessage}
                      </p>
                    )}
                  </GlassCard>
                );
              })}
            </div>
          )}
        </div>

        {/* Active Tasks & Projects Summary */}
        <div className="space-y-2.5">
          <SectionHeader
            title="Tasks & Projects"
            subtitle={`${openTasks.length} open tasks · ${projects.length} projects`}
            actionLabel="Manage"
            onAction={() => onNavigate("tasks")}
          />
          {openTasks.length === 0 ? (
            <EmptyStateCard
              icon={<CheckCircle2 className="w-5 h-5" />}
              title="All caught up"
              description={`Ask ${activeCompanion.name} to add a task or open Tasks to organize milestones.`}
            />
          ) : (
            <div className="space-y-2">
              {openTasks.slice(0, 3).map((task) => (
                <GlassCard
                  key={task.id}
                  accentColor="#F59E0B"
                  onClick={() => toggleTask(task.id, true)}
                  className="w-full"
                >
                  <div className="flex items-center gap-2.5">
                    <Circle className="w-4 h-4 text-[#38BDF8] shrink-0" />
                    <span className="text-sm text-[#F8FAFC] flex-1 truncate">
                      {task.title}
                    </span>
                    <span className="rounded-lg bg-[#F43F5E]/15 px-2 py-0.5 font-mono-label text-[10px] text-[#F43F5E]">
                      {task.priority}
                    </span>
                  </div>
                </GlassCard>
              ))}
            </div>
          )}
        </div>
      </div>
    </CosmicBackdrop>
  );
};
