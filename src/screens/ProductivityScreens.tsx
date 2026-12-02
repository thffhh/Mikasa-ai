import React, { useRef, useState } from "react";
import {
  AlarmClock,
  Brain,
  CheckCircle2,
  Circle,
  ExternalLink,
  FileText,
  FolderKanban,
  GitBranch,
  ImagePlus,
  MessageSquare,
  Phone,
  Plus,
  RefreshCw,
  Search,
  Sparkles,
  Star,
  Trash2,
} from "lucide-react";
import { useWorkspace } from "../context/WorkspaceContext";
import {
  EmptyStateCard,
  GlassCard,
  SectionHeader,
  TelemetryGaugeRing,
} from "../components/MikasaComponents";
import { openDialer, openSmsComposer } from "../services/deviceEngine";

export const PhoneAssistantScreen: React.FC = () => {
  const { deviceTelemetry, actionLogs, refreshDeviceState, reportBanner, addTask } = useWorkspace();
  const [phoneInput, setPhoneInput] = useState("");
  const [smsBody, setSmsBody] = useState("");
  const [alarmHour, setAlarmHour] = useState("07");
  const [alarmMin, setAlarmMin] = useState("00");

  const storageUsedPct =
    deviceTelemetry.totalStorageGb > 0
      ? Math.max(0, 1 - deviceTelemetry.freeStorageGb / deviceTelemetry.totalStorageGb)
      : 0.4;
  const ramFreePct =
    deviceTelemetry.totalRamMb > 0
      ? deviceTelemetry.availableRamMb / deviceTelemetry.totalRamMb
      : 0.6;

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <div className="flex gap-3 overflow-x-auto pb-1">
        <TelemetryGaugeRing
          label="BATTERY"
          valueText={`${deviceTelemetry.batteryPercent}%${deviceTelemetry.charging ? " ⚡" : ""}`}
          progress={deviceTelemetry.batteryPercent / 100}
          accent="#10B981"
        />
        <TelemetryGaugeRing
          label="DISK FREE"
          valueText={`${deviceTelemetry.freeStorageGb.toFixed(1)} GB`}
          progress={Math.max(0.05, 1 - storageUsedPct)}
          accent="#38BDF8"
        />
        <TelemetryGaugeRing
          label="RAM FREE"
          valueText={`${deviceTelemetry.availableRamMb} MB`}
          progress={ramFreePct}
          accent="#8B5CF6"
        />
      </div>

      <GlassCard accentColor="#38BDF8" className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h2 className="font-display text-base font-bold text-[#F8FAFC]">
              Runtime Hardware Profile
            </h2>
            <p className="text-xs text-[#A3B3C9]">
              {deviceTelemetry.osVersion} · {deviceTelemetry.deviceModel}
            </p>
          </div>
          <button
            type="button"
            onClick={() => void refreshDeviceState()}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3 py-1.5 text-xs font-semibold text-[#38BDF8] hover:border-[#38BDF8] cursor-pointer"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            Refresh Stats
          </button>
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-2 text-xs">
          <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-2.5">
            <div className="font-mono-label text-[10px] text-[#64748B]">NETWORK</div>
            <div className="font-semibold text-[#F8FAFC] mt-0.5">
              {deviceTelemetry.online ? "Online" : "Offline"}
            </div>
          </div>
          <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-2.5">
            <div className="font-mono-label text-[10px] text-[#64748B]">CPU CORES</div>
            <div className="font-semibold text-[#F8FAFC] mt-0.5">{deviceTelemetry.cpuCores} Logical</div>
          </div>
          <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-2.5 col-span-2 sm:col-span-1">
            <div className="font-mono-label text-[10px] text-[#64748B]">DISPLAY</div>
            <div className="font-semibold text-[#F8FAFC] mt-0.5">{deviceTelemetry.screenResolution}</div>
          </div>
        </div>
      </GlassCard>

      <GlassCard accentColor="#8B5CF6" className="space-y-3">
        <SectionHeader
          title="Communication & Alarm Composer"
          subtitle="User-initiated protocol triggers with transparent verification"
        />
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          <input
            type="tel"
            value={phoneInput}
            onChange={(e) => setPhoneInput(e.target.value)}
            placeholder="Phone number (e.g. +1 555 0199)"
            className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
          />
          <input
            type="text"
            value={smsBody}
            onChange={(e) => setSmsBody(e.target.value)}
            placeholder="SMS draft message..."
            className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
          />
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => {
              const ok = openDialer(phoneInput);
              reportBanner(ok ? "Opened system dialer handler." : "Dialer unavailable in browser.");
            }}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#10B981]/20 border border-[#10B981]/70 px-3.5 py-2 text-xs font-semibold text-[#10B981] hover:bg-[#10B981]/30 cursor-pointer"
          >
            <Phone className="w-3.5 h-3.5" />
            Open Dialer
          </button>
          <button
            type="button"
            onClick={() => {
              const ok = openSmsComposer(phoneInput, smsBody);
              reportBanner(
                ok ? "Opened SMS composer with draft." : "SMS protocol handler unavailable."
              );
            }}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#38BDF8]/20 border border-[#38BDF8]/70 px-3.5 py-2 text-xs font-semibold text-[#38BDF8] hover:bg-[#38BDF8]/30 cursor-pointer"
          >
            <MessageSquare className="w-3.5 h-3.5" />
            SMS Draft
          </button>
        </div>

        <div className="border-t border-[#2B3B5E] pt-3 flex flex-wrap items-center gap-2">
          <input
            type="number"
            min={0}
            max={23}
            value={alarmHour}
            onChange={(e) => setAlarmHour(e.target.value)}
            className="w-20 rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-1.5 text-sm text-[#F8FAFC] text-center"
            aria-label="Alarm Hour"
          />
          <span className="text-[#64748B] font-bold">:</span>
          <input
            type="number"
            min={0}
            max={59}
            value={alarmMin}
            onChange={(e) => setAlarmMin(e.target.value)}
            className="w-20 rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-1.5 text-sm text-[#F8FAFC] text-center"
            aria-label="Alarm Minute"
          />
          <button
            type="button"
            onClick={() => {
              const hh = alarmHour.padStart(2, "0");
              const mm = alarmMin.padStart(2, "0");
              addTask(`Alarm Reminder · ${hh}:${mm}`, "Scheduled from Phone & Device Assistant", "HIGH");
              reportBanner(`Alarm reminder saved for ${hh}:${mm} in Tasks.`);
            }}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#F59E0B]/20 border border-[#F59E0B]/70 px-3.5 py-1.5 text-xs font-semibold text-[#F59E0B] hover:bg-[#F59E0B]/30 cursor-pointer"
          >
            <AlarmClock className="w-3.5 h-3.5" />
            Set Alarm
          </button>
        </div>
      </GlassCard>

      <div className="space-y-2.5">
        <SectionHeader
          title="Command Execution Logs"
          subtitle={`${actionLogs.length} recorded actions`}
        />
        {actionLogs.length === 0 ? (
          <EmptyStateCard
            title="No device actions executed yet"
            description="Commands you confirm from Chat or Phone Assistant are logged transparently here."
          />
        ) : (
          <div className="space-y-2">
            {actionLogs.map((log) => (
              <GlassCard key={log.id} accentColor="#2B3B5E" className="!p-3">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono-label text-[11px] text-[#38BDF8]">{log.toolName}</span>
                  <span
                    className={`font-mono-label text-[10px] px-2 py-0.5 rounded-md ${
                      log.status === "EXECUTED"
                        ? "bg-[#10B981]/20 text-[#10B981]"
                        : log.status === "CANCELLED"
                          ? "bg-[#F59E0B]/20 text-[#F59E0B]"
                          : "bg-[#EF4444]/20 text-[#EF4444]"
                    }`}
                  >
                    {log.status}
                  </span>
                </div>
                <div className="text-xs font-medium text-[#F8FAFC] mt-1">{log.command}</div>
                <div className="text-xs text-[#A3B3C9] mt-0.5">{log.details}</div>
              </GlassCard>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

export const LibraryScreen: React.FC = () => {
  const {
    activeCompanion,
    libraryItems,
    analyzeAndSaveImage,
    analyzeAndSaveDocument,
    deleteLibraryItem,
  } = useWorkspace();

  const [instruction, setInstruction] = useState(
    "Summarize key takeaways, structure, and actionable insights."
  );
  const imageInputRef = useRef<HTMLInputElement | null>(null);
  const docInputRef = useRef<HTMLInputElement | null>(null);

  const handleImagePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = typeof reader.result === "string" ? reader.result : "";
      const base64 = dataUrl.includes(",") ? dataUrl.split(",")[1] : dataUrl;
      if (base64) {
        void analyzeAndSaveImage(file.name, base64, file.type || "image/jpeg", instruction);
      }
    };
    reader.readAsDataURL(file);
    e.target.value = "";
  };

  const handleDocPick = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    void analyzeAndSaveDocument(file.name, file.type || "text/plain", text, instruction);
    e.target.value = "";
  };

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor="#38BDF8" className="space-y-3">
        <div>
          <h2 className="font-display text-lg font-bold text-[#F8FAFC]">
            Multimodal Library &amp; Knowledge Base
          </h2>
          <p className="text-xs text-[#A3B3C9]">
            Upload screenshots, photos, code, or text documents for {activeCompanion.name} to analyze and index
          </p>
        </div>

        <input
          type="text"
          value={instruction}
          onChange={(e) => setInstruction(e.target.value)}
          placeholder="Analysis instruction..."
          className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
        />

        <div className="flex flex-wrap gap-2">
          <input
            ref={imageInputRef}
            type="file"
            accept="image/*"
            className="hidden"
            onChange={handleImagePick}
          />
          <input
            ref={docInputRef}
            type="file"
            accept=".txt,.md,.json,.ts,.tsx,.js,.py,.csv,.xml,.html,.css"
            className="hidden"
            onChange={(e) => void handleDocPick(e)}
          />
          <button
            type="button"
            onClick={() => imageInputRef.current?.click()}
            className="inline-flex items-center gap-2 rounded-xl bg-[#38BDF8] px-4 py-2 text-xs font-bold text-[#04070E] hover:brightness-110 cursor-pointer"
          >
            <ImagePlus className="w-4 h-4" />
            Analyze Image
          </button>
          <button
            type="button"
            onClick={() => docInputRef.current?.click()}
            className="inline-flex items-center gap-2 rounded-xl bg-[#8B5CF6] px-4 py-2 text-xs font-bold text-white hover:brightness-110 cursor-pointer"
          >
            <FileText className="w-4 h-4" />
            Analyze File
          </button>
        </div>
      </GlassCard>

      <div className="space-y-2.5">
        <SectionHeader
          title="Indexed Library Items"
          subtitle={`${libraryItems.length} analyzed artifacts`}
        />
        {libraryItems.length === 0 ? (
          <EmptyStateCard
            title="Your Library is empty"
            description="Upload an image or text/code document above to generate an AI summary and save it here."
          />
        ) : (
          <div className="space-y-2.5">
            {libraryItems.map((item) => (
              <GlassCard key={item.id} accentColor="#2B3B5E" className="space-y-2">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <h3 className="text-sm font-bold text-[#F8FAFC] truncate">{item.title}</h3>
                    <span className="font-mono-label text-[10px] text-[#38BDF8]">
                      {item.mimeType} · {new Date(item.createdAt).toLocaleString()}
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => deleteLibraryItem(item.id)}
                    className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] cursor-pointer"
                    title="Delete item"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
                <div className="text-xs text-[#F8FAFC] whitespace-pre-wrap leading-relaxed bg-[#04070E] border border-[#2B3B5E] rounded-xl p-3">
                  {item.summary}
                </div>
              </GlassCard>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

const RESEARCH_PRESETS = [
  "AI agents TypeScript",
  "WebGPU neural inference",
  "React spatial workspace",
  "Vite Node SSE streaming",
];

export const ResearchScreen: React.FC = () => {
  const { activeCompanion, researchState, runResearchBriefing } = useWorkspace();
  const [topic, setTopic] = useState("AI agents TypeScript");

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor="#38BDF8" className="space-y-3">
        <div>
          <h2 className="font-display text-lg font-bold text-[#F8FAFC]">
            Deep Research &amp; GitHub Intelligence
          </h2>
          <p className="text-xs text-[#A3B3C9]">
            Live GitHub repository discovery combined with {activeCompanion.name}&apos;s engineering synthesis
          </p>
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            void runResearchBriefing(topic);
          }}
          className="flex flex-col sm:flex-row gap-2"
        >
          <div className="relative flex-1">
            <Search className="w-4 h-4 text-[#64748B] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={topic}
              onChange={(e) => setTopic(e.target.value)}
              placeholder="Enter technology, architecture, or library topic..."
              className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] pl-9 pr-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />
          </div>
          <button
            type="submit"
            disabled={researchState.isLoading || !topic.trim()}
            className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#38BDF8] px-4 py-2 text-xs font-bold text-[#04070E] disabled:opacity-50 hover:brightness-110 cursor-pointer"
          >
            <Sparkles className="w-3.5 h-3.5" />
            {researchState.isLoading ? "Researching..." : "Run Briefing"}
          </button>
        </form>

        <div className="flex flex-wrap gap-2">
          {RESEARCH_PRESETS.map((preset) => (
            <button
              key={preset}
              type="button"
              onClick={() => {
                setTopic(preset);
                void runResearchBriefing(preset);
              }}
              className="rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3 py-1 text-xs text-[#A3B3C9] hover:text-[#F8FAFC] hover:border-[#38BDF8] cursor-pointer"
            >
              {preset}
            </button>
          ))}
        </div>

        {researchState.stepLabel && (
          <div className="font-mono-label text-[11px] text-[#38BDF8]">{researchState.stepLabel}</div>
        )}
        {researchState.error && (
          <div className="rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/50 p-3 text-xs text-[#FCA5A5]">
            {researchState.error}
          </div>
        )}
      </GlassCard>

      {researchState.briefing && (
        <GlassCard accentColor="#8B5CF6" className="space-y-2">
          <SectionHeader
            title={`${activeCompanion.name}'s Engineering Briefing`}
            subtitle="Synthesized from live GitHub repository signals"
          />
          <div className="text-sm text-[#F8FAFC] whitespace-pre-wrap leading-relaxed">
            {researchState.briefing}
          </div>
        </GlassCard>
      )}

      <div className="space-y-2.5">
        <SectionHeader
          title="Discovered GitHub Repositories"
          subtitle={`${researchState.repos.length} top matching repositories`}
        />
        {researchState.repos.length === 0 ? (
          <EmptyStateCard
            icon={<GitBranch className="w-5 h-5" />}
            title="No research query executed yet"
            description="Enter a topic above and click Run Briefing to inspect top repositories."
          />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {researchState.repos.map((repo) => (
              <GlassCard
                key={repo.fullName}
                accentColor="#2B3B5E"
                onClick={() => window.open(repo.url, "_blank", "noopener,noreferrer")}
                className="space-y-2"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="text-sm font-bold text-[#38BDF8] break-all">{repo.fullName}</div>
                  <ExternalLink className="w-3.5 h-3.5 text-[#64748B] shrink-0 mt-0.5" />
                </div>
                <p className="text-xs text-[#A3B3C9] line-clamp-2">{repo.description}</p>
                <div className="flex items-center gap-3 font-mono-label text-[10px] text-[#F59E0B]">
                  <span className="inline-flex items-center gap-1">
                    <Star className="w-3 h-3" />
                    {repo.stars.toLocaleString()}
                  </span>
                  <span className="text-[#8B5CF6]">{repo.language}</span>
                </div>
              </GlassCard>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

export const ProjectsScreen: React.FC = () => {
  const { projects, createProject, updateProjectStatus, deleteProject } = useWorkspace();
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");

  const statuses: Array<"ACTIVE" | "PAUSED" | "COMPLETED"> = ["ACTIVE", "PAUSED", "COMPLETED"];

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor="#38BDF8" className="space-y-3">
        <SectionHeader
          title="Projects Hub"
          subtitle="Organize multi-step initiatives inside your personal workspace"
        />
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!title.trim()) return;
            createProject(title, description);
            setTitle("");
            setDescription("");
          }}
          className="space-y-2.5"
        >
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Project title..."
            className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
          />
          <textarea
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            rows={2}
            placeholder="Project goals, scope, or architecture notes..."
            className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
          />
          <button
            type="submit"
            disabled={!title.trim()}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#38BDF8] px-4 py-2 text-xs font-bold text-[#04070E] disabled:opacity-45 cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            Create Project
          </button>
        </form>
      </GlassCard>

      {projects.length === 0 ? (
        <EmptyStateCard
          icon={<FolderKanban className="w-5 h-5" />}
          title="No active projects"
          description="Create a project above to track milestones and status transitions."
        />
      ) : (
        <div className="space-y-2.5">
          {projects.map((proj) => (
            <GlassCard key={proj.id} accentColor="#2B3B5E" className="space-y-2.5">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h3 className="text-sm font-bold text-[#F8FAFC]">{proj.title}</h3>
                  {proj.description && (
                    <p className="text-xs text-[#A3B3C9] mt-0.5">{proj.description}</p>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => deleteProject(proj.id)}
                  className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] cursor-pointer"
                  title="Delete project"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
              <div className="flex flex-wrap gap-1.5">
                {statuses.map((st) => (
                  <button
                    key={st}
                    type="button"
                    onClick={() => updateProjectStatus(proj.id, st)}
                    className={`rounded-lg px-2.5 py-1 font-mono-label text-[10px] border cursor-pointer ${
                      proj.status === st
                        ? st === "COMPLETED"
                          ? "bg-[#10B981]/20 border-[#10B981] text-[#10B981]"
                          : st === "PAUSED"
                            ? "bg-[#F59E0B]/20 border-[#F59E0B] text-[#F59E0B]"
                            : "bg-[#38BDF8]/20 border-[#38BDF8] text-[#38BDF8]"
                        : "bg-[#0D1424] border-[#2B3B5E] text-[#64748B] hover:text-[#F8FAFC]"
                    }`}
                  >
                    {st}
                  </button>
                ))}
              </div>
            </GlassCard>
          ))}
        </div>
      )}
    </div>
  );
};

export const TasksScreen: React.FC = () => {
  const { tasks, addTask, toggleTask, deleteTask } = useWorkspace();
  const [title, setTitle] = useState("");
  const [notes, setNotes] = useState("");
  const [priority, setPriority] = useState<"LOW" | "MEDIUM" | "HIGH">("MEDIUM");

  const priorities: Array<"LOW" | "MEDIUM" | "HIGH"> = ["LOW", "MEDIUM", "HIGH"];

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor="#10B981" className="space-y-3">
        <SectionHeader
          title="Tasks & Daily Execution"
          subtitle="Create priority tasks or ask your companion in Chat to add one automatically"
        />
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!title.trim()) return;
            addTask(title, notes, priority);
            setTitle("");
            setNotes("");
          }}
          className="space-y-2.5"
        >
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="New task title..."
            className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#10B981]"
          />
          <input
            type="text"
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="Optional details or checklist notes..."
            className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#10B981]"
          />
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-1.5">
              {priorities.map((p) => (
                <button
                  key={p}
                  type="button"
                  onClick={() => setPriority(p)}
                  className={`rounded-lg px-2.5 py-1 font-mono-label text-[10px] border cursor-pointer ${
                    priority === p
                      ? p === "HIGH"
                        ? "bg-[#F43F5E]/20 border-[#F43F5E] text-[#F43F5E]"
                        : p === "MEDIUM"
                          ? "bg-[#F59E0B]/20 border-[#F59E0B] text-[#F59E0B]"
                          : "bg-[#38BDF8]/20 border-[#38BDF8] text-[#38BDF8]"
                      : "bg-[#0D1424] border-[#2B3B5E] text-[#64748B]"
                  }`}
                >
                  {p}
                </button>
              ))}
            </div>
            <button
              type="submit"
              disabled={!title.trim()}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#10B981] px-4 py-2 text-xs font-bold text-[#04070E] disabled:opacity-45 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              Add Task
            </button>
          </div>
        </form>
      </GlassCard>

      {tasks.length === 0 ? (
        <EmptyStateCard
          title="No tasks on your list"
          description="Add a task above or say 'Remind me to review PR tomorrow' in AI Chat."
        />
      ) : (
        <div className="space-y-2">
          {tasks.map((task) => (
            <GlassCard key={task.id} accentColor="#2B3B5E" className="!p-3">
              <div className="flex items-start gap-3">
                <button
                  type="button"
                  onClick={() => toggleTask(task.id, !task.completed)}
                  className="mt-0.5 text-[#38BDF8] cursor-pointer"
                  aria-label="Toggle task"
                >
                  {task.completed ? (
                    <CheckCircle2 className="w-5 h-5 text-[#10B981]" />
                  ) : (
                    <Circle className="w-5 h-5 text-[#64748B]" />
                  )}
                </button>
                <div className="flex-1 min-w-0">
                  <div
                    className={`text-sm font-semibold ${
                      task.completed ? "line-through text-[#64748B]" : "text-[#F8FAFC]"
                    }`}
                  >
                    {task.title}
                  </div>
                  {task.notes && <div className="text-xs text-[#A3B3C9] mt-0.5">{task.notes}</div>}
                  <div className="font-mono-label text-[10px] text-[#64748B] mt-1">
                    PRIORITY: {task.priority}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => deleteTask(task.id)}
                  className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] cursor-pointer"
                  title="Delete task"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </GlassCard>
          ))}
        </div>
      )}
    </div>
  );
};

export const MemoriesScreen: React.FC = () => {
  const { activeCompanion, memories, addMemory, deleteMemory } = useWorkspace();
  const [search, setSearch] = useState("");
  const [scope, setScope] = useState<"mikasa" | "eren" | "shared">(
    activeCompanion.id === "eren" ? "eren" : "mikasa"
  );
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");

  const filtered = memories.filter((m) => {
    const q = search.trim().toLowerCase();
    if (!q) return true;
    return (
      m.title.toLowerCase().includes(q) ||
      m.content.toLowerCase().includes(q) ||
      m.companionId.toLowerCase().includes(q)
    );
  });

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor="#F43F5E" className="space-y-3">
        <SectionHeader
          title="Personal Memory Engine"
          subtitle="Persistent facts, preferences & context injected into companion prompts"
        />

        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!title.trim() || !content.trim()) return;
            addMemory(scope, title, content, "Manual");
            setTitle("");
            setContent("");
          }}
          className="space-y-2.5"
        >
          <div className="flex flex-wrap gap-1.5">
            {(["mikasa", "eren", "shared"] as const).map((sc) => (
              <button
                key={sc}
                type="button"
                onClick={() => setScope(sc)}
                className={`rounded-lg px-3 py-1 font-mono-label text-[11px] uppercase border cursor-pointer ${
                  scope === sc
                    ? sc === "eren"
                      ? "bg-[#38BDF8]/20 border-[#38BDF8] text-[#38BDF8]"
                      : sc === "mikasa"
                        ? "bg-[#F43F5E]/20 border-[#F43F5E] text-[#F43F5E]"
                        : "bg-[#8B5CF6]/20 border-[#8B5CF6] text-[#8B5CF6]"
                    : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                {sc}
              </button>
            ))}
          </div>
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Memory title (e.g. Preferred Tech Stack)"
            className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#F43F5E]"
          />
          <textarea
            value={content}
            onChange={(e) => setContent(e.target.value)}
            rows={2}
            placeholder="Details you want your companions to remember..."
            className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#F43F5E]"
          />
          <button
            type="submit"
            disabled={!title.trim() || !content.trim()}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#F43F5E] px-4 py-2 text-xs font-bold text-white disabled:opacity-45 cursor-pointer"
          >
            <Brain className="w-4 h-4" />
            Save Memory
          </button>
        </form>
      </GlassCard>

      <div className="relative">
        <Search className="w-4 h-4 text-[#64748B] absolute left-3 top-1/2 -translate-y-1/2" />
        <input
          type="text"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search memories..."
          className="w-full rounded-xl bg-[#131D33] border border-[#2B3B5E] pl-9 pr-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
        />
      </div>

      {filtered.length === 0 ? (
        <EmptyStateCard
          icon={<Brain className="w-5 h-5" />}
          title="No matching memories"
          description="Save facts above so Mikasa and Eren can tailor answers to your workflow."
        />
      ) : (
        <div className="space-y-2">
          {filtered.map((mem) => (
            <GlassCard key={mem.id} accentColor="#2B3B5E" className="!p-3.5">
              <div className="flex items-start justify-between gap-2">
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="font-mono-label text-[10px] uppercase rounded px-2 py-0.5 bg-[#04070E] border border-[#2B3B5E] text-[#38BDF8]">
                      {mem.companionId}
                    </span>
                    <h3 className="text-sm font-bold text-[#F8FAFC] truncate">{mem.title}</h3>
                  </div>
                  <p className="text-xs text-[#A3B3C9] mt-1.5 whitespace-pre-wrap">{mem.content}</p>
                </div>
                <button
                  type="button"
                  onClick={() => deleteMemory(mem.id)}
                  className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] cursor-pointer"
                  title="Delete memory"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </GlassCard>
          ))}
        </div>
      )}
    </div>
  );
};
