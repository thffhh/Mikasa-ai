import React, { useEffect, useRef, useState } from "react";
import {
  Calculator,
  ExternalLink,
  FileText,
  Globe,
  Grid2x2,
  Maximize2,
  Minimize2,
  Minus,
  PlayCircle,
  Plus,
  RefreshCw,
  Sparkles,
  X,
} from "lucide-react";
import { EmptyStateCard } from "../components/MikasaComponents";
import { useWorkspace } from "../context/WorkspaceContext";
import type { WindowType, WorkspaceWindow } from "../types/models";

export const WorkspaceScreen: React.FC = () => {
  const {
    workspaceWindows,
    openWindow,
    focusWindow,
    moveWindow,
    resizeWindow,
    toggleMinimizeWindow,
    toggleMaximizeWindow,
    updateWindowContent,
    closeWindow,
    tileVisibleWindows,
  } = useWorkspace();

  const canvasRef = useRef<HTMLDivElement | null>(null);
  const [canvasSize, setCanvasSize] = useState({ width: 960, height: 600 });

  useEffect(() => {
    const el = canvasRef.current;
    if (!el) return;
    const update = () => {
      setCanvasSize({ width: el.clientWidth, height: el.clientHeight });
    };
    update();
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const visibleWindows = [...workspaceWindows]
    .filter((w) => !w.minimized)
    .sort((a, b) => a.zIndex - b.zIndex);
  const topZ = visibleWindows.reduce((m, w) => Math.max(m, w.zIndex), 0);

  return (
    <div className="flex flex-col h-full bg-[#04070E]">
      {/* Spatial Desktop Header & Launcher */}
      <div className="shrink-0 bg-[#131D33]/96 border-b border-[#2B3B5E] px-4 py-2.5 space-y-2.5">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h1 className="font-display text-lg font-bold text-[#F8FAFC]">
              MIKASA Spatial Desktop
            </h1>
            <p className="font-mono-label text-[10px] text-[#38BDF8]">
              {visibleWindows.length} active ·{" "}
              {workspaceWindows.filter((w) => w.minimized).length} minimized · Multi-window canvas
            </p>
          </div>
          <button
            type="button"
            onClick={tileVisibleWindows}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#38BDF8]/15 border border-[#38BDF8]/60 px-3 py-1.5 font-mono-label text-xs text-[#38BDF8] hover:bg-[#38BDF8]/25 cursor-pointer"
          >
            <Grid2x2 className="w-4 h-4" />
            Tile Grid
          </button>
        </div>

        <div className="flex items-center gap-2 overflow-x-auto pb-0.5">
          <WindowLaunchChip
            label="Browser"
            icon={<Globe className="w-4 h-4" />}
            accent="#38BDF8"
            onClick={() =>
              openWindow(
                "Virtual Browser",
                "BROWSER",
                null,
                "https://en.wikipedia.org/wiki/Artificial_intelligence"
              )
            }
          />
          <WindowLaunchChip
            label="AI Panel"
            icon={<Sparkles className="w-4 h-4" />}
            accent="#F43F5E"
            onClick={() => openWindow("Companion Quick Panel", "AI_CHAT")}
          />
          <WindowLaunchChip
            label="Notes"
            icon={<FileText className="w-4 h-4" />}
            accent="#F59E0B"
            onClick={() =>
              openWindow(
                "Workspace Notes",
                "NOTES",
                null,
                null,
                "MIKASA Workspace Scratchpad\n- "
              )
            }
          />
          <WindowLaunchChip
            label="Calculator"
            icon={<Calculator className="w-4 h-4" />}
            accent="#10B981"
            onClick={() => openWindow("Calculator", "CALCULATOR")}
          />
          <WindowLaunchChip
            label="Files & Device"
            icon={<FileText className="w-4 h-4" />}
            accent="#8B5CF6"
            onClick={() => openWindow("Device & Files", "FILE_VIEWER")}
          />
          <WindowLaunchChip
            label="YouTube Mini"
            icon={<PlayCircle className="w-4 h-4" />}
            accent="#F43F5E"
            onClick={() =>
              openWindow(
                "YouTube Mini",
                "YOUTUBE",
                null,
                "https://www.youtube.com/embed?listType=search&list=lofi+coding"
              )
            }
          />
        </div>
      </div>

      {/* Spatial Coordinate-Grid Desktop Canvas */}
      <div
        ref={canvasRef}
        className="relative flex-1 overflow-hidden bg-[#04070E]"
        style={{
          backgroundImage:
            "linear-gradient(to right, rgba(43,59,94,0.22) 1px, transparent 1px), linear-gradient(to bottom, rgba(43,59,94,0.22) 1px, transparent 1px)",
          backgroundSize: "28px 28px",
        }}
      >
        <div
          className="pointer-events-none absolute inset-0"
          style={{
            background:
              "radial-gradient(circle at 50% 45%, rgba(56,189,248,0.10) 0%, transparent 55%)",
          }}
        />

        {visibleWindows.length === 0 ? (
          <div className="h-full flex items-center justify-center p-6">
            <div className="max-w-md w-full">
              <EmptyStateCard
                title={
                  workspaceWindows.length === 0
                    ? "Spatial Desktop Ready"
                    : "All Windows Minimized"
                }
                description="Launch Browser, AI Panel, Notes, Calculator, or YouTube Mini above—drag headers to move, drag corners to resize, or tap Tile Grid."
              />
            </div>
          </div>
        ) : (
          visibleWindows.map((win) => (
            <InternalFloatingWindow
              key={win.id}
              win={win}
              isFocused={win.zIndex === topZ}
              maxCanvasWidth={canvasSize.width}
              maxCanvasHeight={canvasSize.height}
              onFocus={() => focusWindow(win)}
              onMove={(x, y) => moveWindow(win.id, x, y)}
              onResize={(w, h) => resizeWindow(win.id, w, h)}
              onMinimize={() => toggleMinimizeWindow(win)}
              onMaximize={() => toggleMaximizeWindow(win)}
              onClose={() => closeWindow(win.id)}
              onUpdateContent={(updates) => updateWindowContent(win.id, updates)}
            />
          ))
        )}
      </div>

      {/* Sleek OS Pill Taskbar */}
      <div className="shrink-0 bg-[#131D33]/96 border-t border-[#2B3B5E] px-3 py-2 flex items-center gap-2 overflow-x-auto">
        {workspaceWindows.length === 0 ? (
          <span className="font-mono-label text-xs text-[#64748B]">
            Taskbar · Ready for windows
          </span>
        ) : (
          workspaceWindows.map((win) => {
            const isMin = win.minimized;
            const isFocused = !isMin && win.zIndex === topZ;
            return (
              <button
                key={win.id}
                type="button"
                onClick={() => {
                  if (isMin) focusWindow(win);
                  else toggleMinimizeWindow(win);
                }}
                className={`shrink-0 inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 font-mono-label text-[11px] transition-all cursor-pointer ${
                  isFocused
                    ? "bg-[#38BDF8]/24 border border-[#38BDF8] text-[#F8FAFC]"
                    : !isMin
                      ? "bg-[#192642] border border-[#2B3B5E] text-[#A3B3C9]"
                      : "bg-[#080D1A] border border-[#2B3B5E] text-[#64748B]"
                }`}
              >
                <span
                  className="w-2 h-2 rounded-full"
                  style={{
                    backgroundColor: isMin
                      ? "#64748B"
                      : isFocused
                        ? "#10B981"
                        : "#38BDF8",
                  }}
                />
                <span className="max-w-[140px] truncate">{win.title}</span>
              </button>
            );
          })
        )}
      </div>
    </div>
  );
};

const WindowLaunchChip: React.FC<{
  label: string;
  icon: React.ReactNode;
  accent: string;
  onClick: () => void;
}> = ({ label, icon, accent, onClick }) => (
  <button
    type="button"
    onClick={onClick}
    className="shrink-0 inline-flex items-center gap-1.5 rounded-[14px] bg-[#080D1A] px-3 py-2 text-xs font-semibold text-[#F8FAFC] hover:brightness-125 transition-all cursor-pointer"
    style={{ border: `1px solid ${accent}73` }}
  >
    <Plus className="w-3.5 h-3.5" style={{ color: accent }} />
    <span style={{ color: accent }}>{icon}</span>
    <span>{label}</span>
  </button>
);

function getWindowAccent(type: WindowType): string {
  switch (type) {
    case "AI_CHAT":
    case "YOUTUBE":
      return "#F43F5E";
    case "NOTES":
      return "#F59E0B";
    case "CALCULATOR":
      return "#10B981";
    case "FILE_VIEWER":
      return "#8B5CF6";
    default:
      return "#38BDF8";
  }
}

const InternalFloatingWindow: React.FC<{
  win: WorkspaceWindow;
  isFocused: boolean;
  maxCanvasWidth: number;
  maxCanvasHeight: number;
  onFocus: () => void;
  onMove: (x: number, y: number) => void;
  onResize: (w: number, h: number) => void;
  onMinimize: () => void;
  onMaximize: () => void;
  onClose: () => void;
  onUpdateContent: (updates: { urlOrPath?: string | null; noteContent?: string | null }) => void;
}> = ({
  win,
  isFocused,
  maxCanvasWidth,
  maxCanvasHeight,
  onFocus,
  onMove,
  onResize,
  onMinimize,
  onMaximize,
  onClose,
  onUpdateContent,
}) => {
  const [pos, setPos] = useState({ x: win.posX, y: win.posY });
  const [size, setSize] = useState({ w: win.widthDp, h: win.heightDp });

  useEffect(() => {
    setPos({ x: win.posX, y: win.posY });
  }, [win.posX, win.posY]);

  useEffect(() => {
    setSize({ w: win.widthDp, h: win.heightDp });
  }, [win.widthDp, win.heightDp]);

  const accent = getWindowAccent(win.windowType);

  const effectiveX = win.maximized
    ? 0
    : Math.min(Math.max(0, pos.x), Math.max(0, maxCanvasWidth - 180));
  const effectiveY = win.maximized
    ? 0
    : Math.min(Math.max(0, pos.y), Math.max(0, maxCanvasHeight - 100));
  const effectiveW = win.maximized
    ? maxCanvasWidth
    : Math.min(Math.max(220, size.w), Math.max(220, maxCanvasWidth));
  const effectiveH = win.maximized
    ? maxCanvasHeight
    : Math.min(Math.max(200, size.h), Math.max(200, maxCanvasHeight));

  const startDrag = (e: React.PointerEvent) => {
    if (win.maximized) return;
    e.stopPropagation();
    onFocus();
    const startX = e.clientX;
    const startY = e.clientY;
    const origX = effectiveX;
    const origY = effectiveY;
    let latestX = origX;
    let latestY = origY;

    const handleMove = (ev: PointerEvent) => {
      latestX = Math.min(
        Math.max(0, origX + (ev.clientX - startX)),
        Math.max(0, maxCanvasWidth - 180)
      );
      latestY = Math.min(
        Math.max(0, origY + (ev.clientY - startY)),
        Math.max(0, maxCanvasHeight - 100)
      );
      setPos({ x: latestX, y: latestY });
    };
    const handleUp = () => {
      window.removeEventListener("pointermove", handleMove);
      window.removeEventListener("pointerup", handleUp);
      onMove(latestX, latestY);
    };
    window.addEventListener("pointermove", handleMove);
    window.addEventListener("pointerup", handleUp);
  };

  const startResize = (e: React.PointerEvent) => {
    if (win.maximized) return;
    e.stopPropagation();
    onFocus();
    const startX = e.clientX;
    const startY = e.clientY;
    const origW = effectiveW;
    const origH = effectiveH;
    let latestW = origW;
    let latestH = origH;

    const handleMove = (ev: PointerEvent) => {
      latestW = Math.min(
        Math.max(220, origW + (ev.clientX - startX)),
        Math.max(220, maxCanvasWidth)
      );
      latestH = Math.min(
        Math.max(200, origH + (ev.clientY - startY)),
        Math.max(200, maxCanvasHeight)
      );
      setSize({ w: latestW, h: latestH });
    };
    const handleUp = () => {
      window.removeEventListener("pointermove", handleMove);
      window.removeEventListener("pointerup", handleUp);
      onResize(latestW, latestH);
    };
    window.addEventListener("pointermove", handleMove);
    window.addEventListener("pointerup", handleUp);
  };

  return (
    <div
      onPointerDown={onFocus}
      style={{
        left: effectiveX,
        top: effectiveY,
        width: effectiveW,
        height: effectiveH,
        zIndex: win.zIndex,
        border: `${isFocused ? 1.8 : 1}px solid ${isFocused ? accent : "#2B3B5E"}`,
      }}
      className={`absolute flex flex-col bg-[#131D33] shadow-2xl overflow-hidden ${
        win.maximized ? "rounded-none" : "rounded-[18px]"
      }`}
    >
      {/* Draggable Title Bar */}
      <div
        onPointerDown={startDrag}
        className={`shrink-0 flex items-center justify-between px-2.5 py-1.5 select-none ${
          win.maximized ? "cursor-default" : "cursor-grab active:cursor-grabbing"
        } ${isFocused ? "bg-[#192642]" : "bg-[#131D33]"}`}
      >
        <div className="flex items-center gap-2 min-w-0">
          <span
            className="w-2 h-2 rounded-full shrink-0"
            style={{ backgroundColor: accent }}
          />
          <span className="text-xs font-semibold text-[#F8FAFC] truncate">
            {win.title}
          </span>
        </div>
        <div
          className="flex items-center gap-0.5 shrink-0"
          onPointerDown={(e) => e.stopPropagation()}
        >
          <button
            type="button"
            onClick={onMinimize}
            title="Minimize"
            className="p-1 text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
          >
            <Minus className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={onMaximize}
            title={win.maximized ? "Restore" : "Maximize"}
            className="p-1 hover:brightness-125 cursor-pointer"
            style={{ color: accent }}
          >
            {win.maximized ? (
              <Minimize2 className="w-3.5 h-3.5" />
            ) : (
              <Maximize2 className="w-3.5 h-3.5" />
            )}
          </button>
          <button
            type="button"
            onClick={onClose}
            title="Close"
            className="p-1 text-[#F43F5E] hover:brightness-125 cursor-pointer"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* Window Body */}
      <div className="flex-1 bg-[#04070E] overflow-hidden relative">
        {(win.windowType === "BROWSER" || win.windowType === "YOUTUBE") && (
          <WindowBrowserContent
            initialUrl={
              win.urlOrPath || "https://en.wikipedia.org/wiki/Artificial_intelligence"
            }
            onUrlSave={(url) => onUpdateContent({ urlOrPath: url })}
          />
        )}
        {win.windowType === "NOTES" && (
          <WindowNotesContent
            initialText={win.noteContent || ""}
            onSave={(note) => onUpdateContent({ noteContent: note })}
          />
        )}
        {win.windowType === "CALCULATOR" && <WindowCalculatorContent />}
        {win.windowType === "AI_CHAT" && <WindowAiQuickContent />}
        {win.windowType === "FILE_VIEWER" && <WindowFileAndTelemetryContent />}
      </div>

      {/* Resize Handle */}
      {!win.maximized && (
        <div
          onPointerDown={startResize}
          title="Drag to resize"
          className="absolute right-0 bottom-0 w-6 h-6 flex items-center justify-center rounded-tl-lg cursor-nwse-resize"
          style={{ backgroundColor: `${accent}36`, color: accent }}
        >
          <span className="text-[10px] font-bold leading-none">◢</span>
        </div>
      )}
    </div>
  );
};

const WindowBrowserContent: React.FC<{
  initialUrl: string;
  onUrlSave: (url: string) => void;
}> = ({ initialUrl, onUrlSave }) => {
  const [urlInput, setUrlInput] = useState(initialUrl);
  const [activeUrl, setActiveUrl] = useState(initialUrl);

  const navigate = () => {
    const trimmed = urlInput.trim();
    if (!trimmed) return;
    const normalized =
      trimmed.startsWith("http://") || trimmed.startsWith("https://")
        ? trimmed
        : `https://${trimmed}`;
    setUrlInput(normalized);
    setActiveUrl(normalized);
    onUrlSave(normalized);
  };

  return (
    <div className="flex flex-col h-full">
      <div className="shrink-0 flex items-center gap-1.5 bg-[#131D33] p-1.5 border-b border-[#2B3B5E]">
        <input
          type="text"
          value={urlInput}
          onChange={(e) => setUrlInput(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter") navigate();
          }}
          className="flex-1 h-8 rounded-lg bg-[#080D1A] border border-[#2B3B5E] px-2.5 text-xs text-[#F8FAFC] focus:outline-none focus:border-[#38BDF8]"
        />
        <button
          type="button"
          onClick={navigate}
          title="Go"
          className="p-1.5 text-[#38BDF8] hover:bg-[#38BDF8]/15 rounded-lg cursor-pointer"
        >
          <RefreshCw className="w-4 h-4" />
        </button>
        <a
          href={activeUrl}
          target="_blank"
          rel="noopener noreferrer"
          title="Open in new tab"
          className="p-1.5 text-[#A3B3C9] hover:text-[#38BDF8] rounded-lg"
        >
          <ExternalLink className="w-4 h-4" />
        </a>
      </div>
      <iframe
        src={activeUrl}
        title="Virtual Browser"
        sandbox="allow-scripts allow-same-origin allow-forms allow-popups"
        className="flex-1 w-full bg-white"
      />
    </div>
  );
};

const WindowNotesContent: React.FC<{
  initialText: string;
  onSave: (text: string) => void;
}> = ({ initialText, onSave }) => {
  const [text, setText] = useState(initialText);
  return (
    <div className="flex flex-col h-full p-2.5 gap-2">
      <textarea
        value={text}
        onChange={(e) => setText(e.target.value)}
        placeholder="Write workspace notes..."
        className="flex-1 w-full resize-none rounded-xl bg-[#080D1A] border border-[#2B3B5E] p-2.5 text-xs text-[#F8FAFC] focus:outline-none focus:border-[#F59E0B]"
      />
      <button
        type="button"
        onClick={() => onSave(text)}
        className="h-9 rounded-xl bg-[#F59E0B] text-[#04070E] font-bold text-xs hover:brightness-110 cursor-pointer"
      >
        Save Note to Workspace
      </button>
    </div>
  );
};

const WindowCalculatorContent: React.FC = () => {
  const [display, setDisplay] = useState("0");
  const [firstOp, setFirstOp] = useState<number | null>(null);
  const [pendingOp, setPendingOp] = useState<string | null>(null);
  const [resetNext, setResetNext] = useState(false);

  const pressDigit = (d: string) => {
    if (resetNext || display === "0") {
      setDisplay(d);
      setResetNext(false);
    } else {
      setDisplay((prev) => prev + d);
    }
  };

  const applyOp = (op: string) => {
    const cur = Number.parseFloat(display) || 0;
    if (firstOp !== null && pendingOp !== null && !resetNext) {
      let res = cur;
      if (pendingOp === "+") res = firstOp + cur;
      else if (pendingOp === "-") res = firstOp - cur;
      else if (pendingOp === "×") res = firstOp * cur;
      else if (pendingOp === "÷") res = cur === 0 ? Number.NaN : firstOp / cur;

      setDisplay(
        Number.isNaN(res)
          ? "Err"
          : Number.isInteger(res)
            ? String(res)
            : Number(res.toFixed(4)).toString()
      );
      setFirstOp(Number.isNaN(res) ? null : res);
    } else {
      setFirstOp(cur);
    }
    setPendingOp(op === "=" ? null : op);
    setResetNext(true);
  };

  const rows = [
    ["7", "8", "9", "÷"],
    ["4", "5", "6", "×"],
    ["1", "2", "3", "-"],
    ["C", "0", "=", "+"],
  ];

  return (
    <div className="flex flex-col h-full p-2.5 gap-1.5">
      <div className="rounded-xl bg-[#131D33] border border-[#2B3B5E] px-3 py-2 text-right font-display text-2xl font-bold text-[#10B981] truncate">
        {display}
      </div>
      <div className="flex-1 grid grid-rows-4 gap-1.5">
        {rows.map((row, idx) => (
          <div key={idx} className="grid grid-cols-4 gap-1.5">
            {row.map((key) => {
              const isAction = ["+", "-", "×", "÷", "=", "C"].includes(key);
              return (
                <button
                  key={key}
                  type="button"
                  onClick={() => {
                    if (key === "C") {
                      setDisplay("0");
                      setFirstOp(null);
                      setPendingOp(null);
                      setResetNext(false);
                    } else if (["+", "-", "×", "÷", "="].includes(key)) {
                      applyOp(key);
                    } else {
                      pressDigit(key);
                    }
                  }}
                  className={`rounded-xl border border-[#2B3B5E] font-semibold text-sm flex items-center justify-center cursor-pointer ${
                    isAction
                      ? "bg-[#10B981]/20 text-[#10B981]"
                      : "bg-[#192642] text-[#F8FAFC]"
                  }`}
                >
                  {key}
                </button>
              );
            })}
          </div>
        ))}
      </div>
    </div>
  );
};

const WindowAiQuickContent: React.FC = () => {
  const { messages, aiStreamState, sendChatMessage } = useWorkspace();
  const [prompt, setPrompt] = useState("");
  const recent = messages.slice(-3);

  const handleAsk = () => {
    if (!prompt.trim() || aiStreamState.isStreaming) return;
    const p = prompt;
    setPrompt("");
    void sendChatMessage({ userText: p });
  };

  return (
    <div className="flex flex-col h-full p-2.5 gap-2">
      <div className="flex-1 overflow-y-auto space-y-1.5">
        {recent.map((m) => (
          <div
            key={m.id}
            className={`rounded-xl p-2 text-xs text-[#F8FAFC] ${
              m.role === "user" ? "bg-[#38BDF8]/15" : "bg-[#131D33]"
            }`}
          >
            <span className="font-mono-label text-[10px] text-[#38BDF8] uppercase">
              {m.role}:{" "}
            </span>
            {m.content}
          </div>
        ))}
        {aiStreamState.isStreaming && (
          <div className="text-xs text-[#38BDF8]">
            {aiStreamState.streamingText || "Thinking..."}
          </div>
        )}
      </div>
      <div className="flex items-center gap-1.5">
        <input
          type="text"
          value={prompt}
          onChange={(e) => setPrompt(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter") handleAsk();
          }}
          placeholder="Quick AI prompt"
          className="flex-1 h-9 rounded-xl bg-[#080D1A] border border-[#2B3B5E] px-2.5 text-xs text-[#F8FAFC] focus:outline-none focus:border-[#F43F5E]"
        />
        <button
          type="button"
          onClick={handleAsk}
          className="h-9 px-3 rounded-xl bg-[#F43F5E] text-xs font-bold text-[#F8FAFC] cursor-pointer"
        >
          Ask
        </button>
      </div>
    </div>
  );
};

const WindowFileAndTelemetryContent: React.FC = () => {
  const { deviceTelemetry } = useWorkspace();
  const [snippet, setSnippet] = useState(
    "Pick a text/JSON/code file to inspect inside this window."
  );
  const inputRef = useRef<HTMLInputElement | null>(null);

  const handleFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    try {
      const text = await file.text();
      setSnippet(text.slice(0, 8000) || "Selected file is empty.");
    } catch {
      setSnippet("Unable to read selected file as UTF-8 text.");
    }
  };

  return (
    <div className="h-full overflow-y-auto p-3 space-y-2">
      <div className="text-xs font-semibold text-[#8B5CF6]">
        Device: {deviceTelemetry.deviceModel}
      </div>
      <div className="text-xs text-[#A3B3C9]">
        Runtime: {deviceTelemetry.osVersion} · {deviceTelemetry.screenResolution}
      </div>
      <div className="text-xs text-[#10B981]">
        Battery: {deviceTelemetry.batteryPercent}% · RAM: {deviceTelemetry.availableRamMb}/
        {deviceTelemetry.totalRamMb} MB
      </div>
      <input
        ref={inputRef}
        type="file"
        accept=".txt,.json,.md,.ts,.tsx,.js,.py,.csv,.xml,.yaml,.yml"
        onChange={handleFile}
        className="hidden"
      />
      <button
        type="button"
        onClick={() => inputRef.current?.click()}
        className="h-8 px-3 rounded-xl bg-[#8B5CF6] text-xs font-semibold text-[#F8FAFC] cursor-pointer"
      >
        Inspect Document
      </button>
      <pre className="rounded-xl bg-[#131D33] border border-[#2B3B5E] p-2.5 text-[11px] text-[#F8FAFC] whitespace-pre-wrap break-words font-mono-label">
        {snippet}
      </pre>
    </div>
  );
};
