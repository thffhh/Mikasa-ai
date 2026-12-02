import React, { useMemo, useState } from "react";
import {
  AppWindow,
  BookmarkCheck,
  BookmarkPlus,
  ExternalLink,
  Info,
  LayoutGrid,
  List,
  RefreshCw,
  Search,
  X,
} from "lucide-react";
import {
  CosmicBackdrop,
  EmptyStateCard,
  GlassCard,
  ModeBadge,
} from "../components/MikasaComponents";
import { useWorkspace } from "../context/WorkspaceContext";
import {
  APP_CATEGORIES,
  type AppCategory,
  type AppOperatingMode,
  type DiscoveredDeviceApp,
} from "../types/models";

export const AppsDiscoveryScreen: React.FC<{
  onOpenWorkspace: () => void;
  onOpenYouTube: () => void;
}> = ({ onOpenWorkspace, onOpenYouTube }) => {
  const {
    discoveredApps,
    isScanningApps,
    workspaceApps,
    refreshDeviceState,
    togglePinApp,
    openWindow,
    requestNativeAppLaunch,
  } = useWorkspace();

  const [searchQuery, setSearchQuery] = useState("");
  const [selectedCategory, setSelectedCategory] = useState<AppCategory>("All");
  const [selectedMode, setSelectedMode] = useState<AppOperatingMode | null>(null);
  const [isGridView, setIsGridView] = useState(true);
  const [selectedApp, setSelectedApp] = useState<DiscoveredDeviceApp | null>(null);

  const pinnedPackages = useMemo(
    () => new Set(workspaceApps.filter((a) => a.pinned).map((a) => a.packageName)),
    [workspaceApps]
  );

  const modeCounts = useMemo(
    () => ({
      VIRTUAL: discoveredApps.filter((a) => a.operatingMode === "VIRTUAL").length,
      CONNECTED: discoveredApps.filter((a) => a.operatingMode === "CONNECTED").length,
      NATIVE: discoveredApps.filter((a) => a.operatingMode === "NATIVE").length,
    }),
    [discoveredApps]
  );

  const filtered = useMemo(() => {
    const q = searchQuery.toLowerCase();
    return discoveredApps.filter((app) => {
      const matchesCat = selectedCategory === "All" || app.category === selectedCategory;
      const matchesMode = selectedMode === null || app.operatingMode === selectedMode;
      const matchesQuery =
        !q ||
        app.appName.toLowerCase().includes(q) ||
        app.packageName.toLowerCase().includes(q);
      return matchesCat && matchesMode && matchesQuery;
    });
  }, [discoveredApps, searchQuery, selectedCategory, selectedMode]);

  const modeAccent = (mode: AppOperatingMode) =>
    mode === "VIRTUAL" ? "#38BDF8" : mode === "CONNECTED" ? "#10B981" : "#F59E0B";

  return (
    <CosmicBackdrop accentColor="#38BDF8" className="flex flex-col h-full">
      {/* Header & Filters */}
      <div className="shrink-0 bg-[#131D33]/94 border-b border-[#2B3B5E] p-4 space-y-2.5">
        <div className="mx-auto max-w-5xl space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h1 className="font-display text-xl font-bold text-[#F8FAFC]">
                My Workspace Apps
              </h1>
              <p className="text-xs text-[#A3B3C9]">
                {discoveredApps.length} integrated apps · Web &amp; Sandbox verified
              </p>
            </div>
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={() => setIsGridView((v) => !v)}
                aria-label="Toggle grid or list"
                className="p-2 rounded-xl text-[#38BDF8] hover:bg-[#38BDF8]/15 cursor-pointer"
              >
                {isGridView ? <List className="w-5 h-5" /> : <LayoutGrid className="w-5 h-5" />}
              </button>
              <button
                type="button"
                onClick={() => void refreshDeviceState()}
                aria-label="Rescan apps"
                className="p-2 rounded-xl text-[#38BDF8] hover:bg-[#38BDF8]/15 cursor-pointer"
              >
                <RefreshCw className={`w-5 h-5 ${isScanningApps ? "animate-spin" : ""}`} />
              </button>
            </div>
          </div>

          <div className="relative">
            <Search className="w-4 h-4 text-[#A3B3C9] absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search apps or packages..."
              className="w-full h-11 rounded-2xl bg-[#080D1A] border border-[#2B3B5E] pl-10 pr-4 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />
          </div>

          {/* Mode A/B/C Filter Strip */}
          <div className="flex items-center gap-2 overflow-x-auto pb-0.5">
            <ModeFilterChip
              label={`All (${discoveredApps.length})`}
              selected={selectedMode === null}
              accent="#38BDF8"
              onClick={() => setSelectedMode(null)}
            />
            <ModeFilterChip
              label={`Virtual (${modeCounts.VIRTUAL})`}
              selected={selectedMode === "VIRTUAL"}
              accent="#38BDF8"
              onClick={() =>
                setSelectedMode((m) => (m === "VIRTUAL" ? null : "VIRTUAL"))
              }
            />
            <ModeFilterChip
              label={`Connected (${modeCounts.CONNECTED})`}
              selected={selectedMode === "CONNECTED"}
              accent="#10B981"
              onClick={() =>
                setSelectedMode((m) => (m === "CONNECTED" ? null : "CONNECTED"))
              }
            />
            <ModeFilterChip
              label={`Native (${modeCounts.NATIVE})`}
              selected={selectedMode === "NATIVE"}
              accent="#F59E0B"
              onClick={() =>
                setSelectedMode((m) => (m === "NATIVE" ? null : "NATIVE"))
              }
            />
          </div>

          {/* Category Strip */}
          <div className="flex items-center gap-1.5 overflow-x-auto pb-0.5">
            {APP_CATEGORIES.map((cat) => {
              const selected = selectedCategory === cat;
              return (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setSelectedCategory(cat)}
                  className={`shrink-0 rounded-xl px-3 py-1.5 text-xs font-medium transition-colors cursor-pointer ${
                    selected
                      ? "bg-[#38BDF8]/22 text-[#38BDF8] border border-[#38BDF8]/50"
                      : "bg-[#192642] text-[#A3B3C9] border border-transparent hover:text-[#F8FAFC]"
                  }`}
                >
                  {cat}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Main Content */}
      <div className="flex-1 overflow-y-auto p-4">
        <div className="mx-auto max-w-5xl space-y-3">
          <GlassCard accentColor="#38BDF8">
            <div className="flex items-center gap-2.5">
              <Info className="w-5 h-5 text-[#38BDF8] shrink-0" />
              <p className="text-xs text-[#A3B3C9]">
                Mode A (Isolated Web Runtime) · Mode B (Connected Intents/APIs) · Mode C (Native Launch Fallback). Protected apps are never modified.
              </p>
            </div>
          </GlassCard>

          {filtered.length === 0 ? (
            <EmptyStateCard
              icon={<LayoutGrid className="w-5 h-5" />}
              title="No matching apps found"
              description="Try clearing your search or mode filter."
            />
          ) : isGridView ? (
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-2.5">
              {filtered.map((app) => {
                const isPinned = pinnedPackages.has(app.packageName);
                const accent = modeAccent(app.operatingMode);
                return (
                  <GlassCard
                    key={app.packageName}
                    accentColor={accent}
                    onClick={() => setSelectedApp(app)}
                    className="flex flex-col"
                  >
                    <div className="flex items-start justify-between">
                      <AppGlyphIcon glyph={app.shortGlyph} accent={app.accentColor} />
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          togglePinApp(app, !isPinned);
                        }}
                        aria-label={isPinned ? "Pinned" : "Pin app"}
                        className="p-1 text-[#64748B] hover:text-[#10B981] cursor-pointer"
                      >
                        {isPinned ? (
                          <BookmarkCheck className="w-4 h-4 text-[#10B981]" />
                        ) : (
                          <BookmarkPlus className="w-4 h-4" />
                        )}
                      </button>
                    </div>
                    <div className="mt-2.5 text-sm font-semibold text-[#F8FAFC] truncate">
                      {app.appName}
                    </div>
                    <div className="font-mono-label text-[10px] text-[#A3B3C9] truncate">
                      {app.category}
                    </div>
                    <div className="mt-2">
                      <ModeBadge mode={app.operatingMode} />
                    </div>
                  </GlassCard>
                );
              })}
            </div>
          ) : (
            <div className="space-y-2.5">
              {filtered.map((app) => {
                const isPinned = pinnedPackages.has(app.packageName);
                return (
                  <GlassCard
                    key={app.packageName}
                    onClick={() => setSelectedApp(app)}
                    className="w-full"
                  >
                    <div className="flex items-center gap-3">
                      <AppGlyphIcon glyph={app.shortGlyph} accent={app.accentColor} />
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-2">
                          <span className="text-sm font-semibold text-[#F8FAFC] truncate">
                            {app.appName}
                          </span>
                          <ModeBadge mode={app.operatingMode} />
                        </div>
                        <div className="font-mono-label text-[10px] text-[#64748B] truncate">
                          {app.packageName} · v{app.versionName}
                        </div>
                        <div className="text-xs text-[#A3B3C9]">{app.category}</div>
                      </div>
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          togglePinApp(app, !isPinned);
                        }}
                        aria-label={isPinned ? "Pinned" : "Pin app"}
                        className="p-2 text-[#A3B3C9] hover:text-[#10B981] cursor-pointer"
                      >
                        {isPinned ? (
                          <BookmarkCheck className="w-5 h-5 text-[#10B981]" />
                        ) : (
                          <BookmarkPlus className="w-5 h-5" />
                        )}
                      </button>
                    </div>
                  </GlassCard>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* App Detail Modal Sheet */}
      {selectedApp && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/70 backdrop-blur-sm p-0 sm:p-4"
          onClick={() => setSelectedApp(null)}
        >
          <div
            className="w-full sm:max-w-lg rounded-t-3xl sm:rounded-3xl bg-[#131D33] border border-[#2B3B5E] p-6 space-y-4 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <AppGlyphIcon
                  glyph={selectedApp.shortGlyph}
                  accent={selectedApp.accentColor}
                  size="lg"
                />
                <div>
                  <h3 className="font-display text-xl font-bold text-[#F8FAFC]">
                    {selectedApp.appName}
                  </h3>
                  <div className="font-mono-label text-[11px] text-[#64748B]">
                    {selectedApp.packageName} · v{selectedApp.versionName}
                  </div>
                  <div className="mt-1">
                    <ModeBadge mode={selectedApp.operatingMode} />
                  </div>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSelectedApp(null)}
                className="p-1.5 text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <GlassCard accentColor="#38BDF8">
              <div className="font-mono-label text-[10px] text-[#38BDF8]">
                COMPATIBILITY ASSESSMENT
              </div>
              <p className="mt-1.5 text-sm text-[#F8FAFC]">
                {selectedApp.compatibilityReason}
              </p>
              <div className="mt-2 font-mono-label text-[11px] text-[#10B981]">
                Capabilities: {selectedApp.supportedCapabilities.join(" · ")}
              </div>
            </GlassCard>

            <div className="space-y-2.5">
              {selectedApp.webUrl && (
                <button
                  type="button"
                  onClick={() => {
                    const app = selectedApp;
                    setSelectedApp(null);
                    if (app.packageName.toLowerCase().includes("youtube")) {
                      onOpenYouTube();
                    } else {
                      openWindow(
                        app.appName,
                        "BROWSER",
                        app.packageName,
                        app.webUrl
                      );
                      onOpenWorkspace();
                    }
                  }}
                  className="w-full h-12 rounded-2xl bg-[#38BDF8] text-[#04070E] font-bold text-sm flex items-center justify-center gap-2 hover:brightness-110 cursor-pointer"
                >
                  <AppWindow className="w-4 h-4" />
                  {selectedApp.operatingMode === "VIRTUAL"
                    ? "Launch in Isolated MIKASA Window"
                    : "Open Connected MIKASA Workspace"}
                </button>
              )}

              <button
                type="button"
                onClick={() => {
                  const app = selectedApp;
                  setSelectedApp(null);
                  requestNativeAppLaunch(app);
                }}
                className="w-full h-12 rounded-2xl border border-[#F43F5E] text-[#F8FAFC] font-medium text-sm flex items-center justify-center gap-2 hover:bg-[#F43F5E]/15 cursor-pointer"
              >
                <ExternalLink className="w-4 h-4 text-[#F43F5E]" />
                Mode C · Native / External Launch (With Confirmation)
              </button>
            </div>
          </div>
        </div>
      )}
    </CosmicBackdrop>
  );
};

const ModeFilterChip: React.FC<{
  label: string;
  selected: boolean;
  accent: string;
  onClick: () => void;
}> = ({ label, selected, accent, onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className="shrink-0 rounded-[10px] px-2.5 py-1.5 font-mono-label text-[11px] transition-all cursor-pointer"
    style={{
      backgroundColor: selected ? `${accent}36` : "#080D1A",
      border: `1px solid ${selected ? accent : "#2B3B5E"}`,
      color: selected ? accent : "#A3B3C9",
    }}
  >
    {label}
  </button>
);

const AppGlyphIcon: React.FC<{
  glyph: string;
  accent: string;
  size?: "md" | "lg";
}> = ({ glyph, accent, size = "md" }) => (
  <div
    className={`${
      size === "lg" ? "w-14 h-14 text-base" : "w-11 h-11 text-xs"
    } rounded-[14px] flex items-center justify-center font-display font-bold shrink-0`}
    style={{
      backgroundColor: `${accent}24`,
      border: `1px solid ${accent}66`,
      color: accent,
    }}
  >
    {glyph}
  </div>
);
