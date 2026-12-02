import React, { useEffect, useRef, useState } from "react";
import {
  Bot,
  Maximize2,
  Mic,
  MicOff,
  Minimize2,
  Radio,
  Send,
  Volume2,
  VolumeX,
  X,
} from "lucide-react";
import { useWorkspace } from "../context/WorkspaceContext";
import { AnimatedCharacterFace } from "./AnimatedCharacterFace";
import { companionAccentColor } from "./MikasaComponents";
import type { RouteId } from "../types/models";

const LANG_PILLS = [
  { label: "EN", tag: "en-US" },
  { label: "বাংলা", tag: "bn-BD" },
  { label: "JP", tag: "ja-JP" },
  { label: "HI", tag: "hi-IN" },
  { label: "AR", tag: "ar-SA" },
];

export const FloatingCompanion: React.FC<{ onNavigate: (route: RouteId) => void }> = ({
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
    handsFreeVoice,
    setHandsFreeVoice,
    lastVoiceExchange,
    clearVoiceError,
    switchCompanion,
    updateLanguage,
    updateFloatingOptIn,
    startVoiceListening,
    stopVoiceListening,
    stopVoiceSpeaking,
    speakAloud,
    sendChatMessage,
    runAgiGoal,
  } = useWorkspace();

  const [expanded, setExpanded] = useState(false);
  const [quickPrompt, setQuickPrompt] = useState("");
  const [quickAgiMode, setQuickAgiMode] = useState(false);
  const [pos, setPos] = useState<{ x: number; y: number }>(() => {
    if (typeof window === "undefined") return { x: 24, y: 24 };
    return {
      x: Math.max(16, window.innerWidth - 92),
      y: Math.max(24, window.innerHeight - 168),
    };
  });

  const dragStateRef = useRef<{
    dragging: boolean;
    moved: boolean;
    startX: number;
    startY: number;
    origX: number;
    origY: number;
  }>({
    dragging: false,
    moved: false,
    startX: 0,
    startY: 0,
    origX: 0,
    origY: 0,
  });

  useEffect(() => {
    const onResize = () => {
      setPos((prev) => ({
        x: Math.min(Math.max(12, prev.x), Math.max(12, window.innerWidth - 80)),
        y: Math.min(Math.max(12, prev.y), Math.max(12, window.innerHeight - 96)),
      }));
    };
    window.addEventListener("resize", onResize);
    return () => window.removeEventListener("resize", onResize);
  }, []);

  if (!userProfile?.floatingAssistantOptIn) {
    return null;
  }

  const accent = voiceStatus.speaking
    ? "#10B981"
    : voiceStatus.listening
      ? "#38BDF8"
      : companionAccentColor(activeCompanion.id);
  const currentLang = userProfile.preferredLanguage || "en-US";
  const needsGeminiKey =
    aiServerStatus.checked &&
    !aiServerStatus.geminiConfigured &&
    activeModel.provider === "gemini";

  const handleOrbPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if ((e.target as HTMLElement).closest("button[data-no-drag='true']")) return;
    e.currentTarget.setPointerCapture(e.pointerId);
    dragStateRef.current = {
      dragging: true,
      moved: false,
      startX: e.clientX,
      startY: e.clientY,
      origX: pos.x,
      origY: pos.y,
    };
  };

  const handleOrbPointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragStateRef.current.dragging) return;
    const dx = e.clientX - dragStateRef.current.startX;
    const dy = e.clientY - dragStateRef.current.startY;
    if (Math.abs(dx) > 5 || Math.abs(dy) > 5) {
      dragStateRef.current.moved = true;
    }
    const maxX = Math.max(12, window.innerWidth - 78);
    const maxY = Math.max(12, window.innerHeight - 92);
    setPos({
      x: Math.min(maxX, Math.max(12, dragStateRef.current.origX + dx)),
      y: Math.min(maxY, Math.max(12, dragStateRef.current.origY + dy)),
    });
  };

  const handleOrbPointerUp = () => {
    const wasMoved = dragStateRef.current.moved;
    dragStateRef.current.dragging = false;
    if (!wasMoved) {
      setExpanded((prev) => !prev);
    }
  };

  const panelLeft =
    typeof window !== "undefined" && pos.x > window.innerWidth / 2
      ? Math.max(12, pos.x - 270)
      : Math.min(
          typeof window !== "undefined" ? Math.max(12, window.innerWidth - 342) : pos.x,
          pos.x
        );
  const panelTop =
    typeof window !== "undefined" && pos.y > window.innerHeight / 2
      ? Math.max(12, pos.y - 380)
      : Math.min(
          typeof window !== "undefined" ? Math.max(12, window.innerHeight - 400) : pos.y,
          pos.y + 72
        );

  const handleQuickVoiceSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const clean = quickPrompt.trim();
    if (!clean || aiStreamState.isStreaming || agiState.isRunning) return;
    setQuickPrompt("");
    if (quickAgiMode) {
      void runAgiGoal(clean, true);
    } else {
      void sendChatMessage({ userText: clean, speakAloud: true, voiceMode: true });
    }
  };

  return (
    <>
      {/* Expanded Floating Glass Voice HUD */}
      {expanded && (
        <div
          style={{ left: panelLeft, top: panelTop }}
          className="fixed z-40 w-[336px] max-w-[calc(100vw-24px)] rounded-3xl bg-[#0D1424]/95 backdrop-blur-xl border border-[#2B3B5E] shadow-2xl overflow-hidden"
        >
          {/* HUD Header */}
          <div
            className="px-3.5 py-2.5 bg-[#131D33]/95 flex items-center justify-between gap-2"
            style={{ borderBottom: `1px solid ${accent}55` }}
          >
            <div className="flex items-center gap-2 min-w-0">
              <AnimatedCharacterFace
                companion={activeCompanion}
                emotion={aiStreamState.emotion}
                isSpeaking={voiceStatus.speaking}
                isListening={voiceStatus.listening}
                size={36}
                interactive={false}
                className="shrink-0"
              />
              <div className="min-w-0">
                <div className="text-xs font-bold text-[#F8FAFC] truncate">
                  {activeCompanion.name} · {activeModel.name}
                </div>
                <div className="font-mono-label text-[10px]" style={{ color: accent }}>
                  {voiceStatus.listening
                    ? "LISTENING..."
                    : voiceStatus.speaking
                      ? "SPEAKING..."
                      : agiState.isRunning
                        ? "AGI EXECUTING..."
                        : aiStreamState.isStreaming
                          ? "THINKING..."
                          : handsFreeVoice
                            ? "HANDS-FREE READY"
                            : "STANDBY"}
                </div>
              </div>
            </div>

            <div className="flex items-center gap-1 shrink-0">
              <button
                type="button"
                onClick={() => onNavigate("voice")}
                title="Open full Live Voice screen"
                className="p-1.5 rounded-lg text-[#A3B3C9] hover:text-[#38BDF8] hover:bg-[#192642] cursor-pointer"
              >
                <Maximize2 className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => setExpanded(false)}
                title="Minimize to floating orb"
                className="p-1.5 rounded-lg text-[#A3B3C9] hover:text-[#F8FAFC] hover:bg-[#192642] cursor-pointer"
              >
                <Minimize2 className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => {
                  stopVoiceListening();
                  stopVoiceSpeaking();
                  updateFloatingOptIn(false);
                }}
                title="Hide floating assistant"
                className="p-1.5 rounded-lg text-[#A3B3C9] hover:text-[#F43F5E] hover:bg-[#192642] cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>

          <div className="p-3.5 space-y-2.5">
            {/* Companion & Continuous Controls */}
            <div className="flex items-center justify-between gap-2">
              <div className="inline-flex rounded-xl bg-[#04070E] border border-[#2B3B5E] p-0.5">
                <button
                  type="button"
                  onClick={() => switchCompanion("mikasa")}
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold cursor-pointer ${
                    activeCompanion.id !== "eren"
                      ? "bg-[#F43F5E]/25 text-[#F43F5E]"
                      : "text-[#A3B3C9]"
                  }`}
                >
                  Mikasa
                </button>
                <button
                  type="button"
                  onClick={() => switchCompanion("eren")}
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-semibold cursor-pointer ${
                    activeCompanion.id === "eren"
                      ? "bg-[#38BDF8]/25 text-[#38BDF8]"
                      : "text-[#A3B3C9]"
                  }`}
                >
                  Eren
                </button>
              </div>

              <button
                type="button"
                onClick={() => setHandsFreeVoice(!handsFreeVoice)}
                className={`inline-flex items-center gap-1 rounded-xl px-2.5 py-1 text-[11px] font-semibold border cursor-pointer ${
                  handsFreeVoice
                    ? "bg-[#10B981]/20 border-[#10B981]/70 text-[#10B981]"
                    : "bg-[#04070E] border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                <Radio className="w-3 h-3" />
                {handsFreeVoice ? "Continuous" : "Single Turn"}
              </button>
            </div>

            {/* Language Selector */}
            <div className="flex items-center gap-1 overflow-x-auto">
              {LANG_PILLS.map((l) => (
                <button
                  key={l.tag}
                  type="button"
                  onClick={() => updateLanguage(l.tag)}
                  className={`rounded-lg px-2 py-0.5 font-mono-label text-[10px] border cursor-pointer shrink-0 ${
                    currentLang === l.tag
                      ? "bg-[#38BDF8]/25 border-[#38BDF8] text-[#F8FAFC]"
                      : "bg-[#04070E] border-[#2B3B5E] text-[#A3B3C9]"
                  }`}
                >
                  {l.label}
                </button>
              ))}
            </div>

            {/* Live Transcript / Reply / Errors */}
            <div className="rounded-2xl bg-[#04070E]/90 border border-[#2B3B5E] p-2.5 space-y-1.5 max-h-36 overflow-y-auto text-xs">
              {needsGeminiKey && (
                <div className="rounded-lg bg-[#F59E0B]/15 border border-[#F59E0B]/50 px-2 py-1.5 text-[11px] text-[#FCD34D]">
                  Server GEMINI_API_KEY missing — add it in <strong>Settings &gt; Secrets</strong> or switch to a local endpoint model in Admin Panel.
                </div>
              )}

              {voiceStatus.partialTranscript && (
                <div className="text-[#38BDF8]">
                  <span className="font-semibold">You: </span>
                  {voiceStatus.partialTranscript}
                </div>
              )}

              {aiStreamState.isStreaming && aiStreamState.streamingText && (
                <div className="text-[#F8FAFC] leading-relaxed">
                  <span className="font-semibold" style={{ color: accent }}>
                    {activeCompanion.name}:{" "}
                  </span>
                  {aiStreamState.streamingText}
                </div>
              )}

              {!aiStreamState.isStreaming && lastVoiceExchange && (
                <>
                  {!voiceStatus.partialTranscript && (
                    <div className="text-[#A3B3C9]">
                      <span className="font-semibold text-[#38BDF8]">You: </span>
                      {lastVoiceExchange.userText}
                    </div>
                  )}
                  <div className="text-[#F8FAFC] leading-relaxed">
                    <span className="font-semibold" style={{ color: accent }}>
                      {activeCompanion.name}:{" "}
                    </span>
                    {lastVoiceExchange.replyText}
                  </div>
                </>
              )}

              {agiState.plan && !aiStreamState.isStreaming && (
                <div className="text-[#10B981] pt-1 border-t border-[#2B3B5E]">
                  AGI: {agiState.plan.finalBriefing}
                </div>
              )}

              {!voiceStatus.partialTranscript &&
                !aiStreamState.streamingText &&
                !lastVoiceExchange &&
                !needsGeminiKey && (
                  <div className="text-[#A3B3C9]">
                    Tap Speak Now or type in Bangla, Banglish, or English anywhere in MIKASA AI.
                  </div>
                )}

              {(aiStreamState.errorMessage || agiState.error) && (
                <div className="rounded-lg bg-[#EF4444]/15 border border-[#EF4444]/40 px-2 py-1 text-[11px] text-[#FCA5A5]">
                  {aiStreamState.errorMessage || agiState.error}
                </div>
              )}

              {voiceStatus.error && (
                <div className="flex items-center justify-between gap-2 text-[#FCA5A5] pt-1">
                  <span>{voiceStatus.error}</span>
                  <button
                    type="button"
                    onClick={clearVoiceError}
                    className="underline text-[10px] shrink-0 cursor-pointer"
                  >
                    Dismiss
                  </button>
                </div>
              )}
            </div>

            {/* Mic + Stop Voice Controls */}
            <div className="flex items-center justify-center gap-2.5">
              <button
                type="button"
                onClick={() =>
                  voiceStatus.listening ? stopVoiceListening() : startVoiceListening(currentLang)
                }
                className={`flex-1 flex items-center justify-center gap-2 rounded-2xl py-2.5 text-xs font-bold transition-all cursor-pointer ${
                  voiceStatus.listening
                    ? "bg-[#F43F5E] text-white shadow-lg ring-2 ring-[#F43F5E]/40"
                    : "bg-[#38BDF8] text-[#04070E] hover:brightness-110"
                }`}
              >
                {voiceStatus.listening ? (
                  <>
                    <MicOff className="w-4 h-4" />
                    Stop Listening
                  </>
                ) : (
                  <>
                    <Mic className="w-4 h-4" />
                    Speak Now
                  </>
                )}
              </button>

              {voiceStatus.speaking ? (
                <button
                  type="button"
                  onClick={stopVoiceSpeaking}
                  className="rounded-2xl bg-[#EF4444]/20 border border-[#EF4444] px-3 py-2.5 text-xs font-semibold text-[#FCA5A5] inline-flex items-center gap-1 cursor-pointer"
                >
                  <VolumeX className="w-4 h-4" />
                  Mute
                </button>
              ) : (
                lastVoiceExchange?.replyText && (
                  <button
                    type="button"
                    onClick={() => speakAloud(lastVoiceExchange.replyText)}
                    title="Replay last reply aloud"
                    className="rounded-2xl bg-[#131D33] border border-[#2B3B5E] px-3 py-2.5 text-xs font-semibold text-[#38BDF8] inline-flex items-center gap-1 cursor-pointer"
                  >
                    <Volume2 className="w-4 h-4" />
                  </button>
                )
              )}
            </div>

            {/* Text or AGI Goal Composer */}
            <form onSubmit={handleQuickVoiceSubmit} className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => setQuickAgiMode((v) => !v)}
                title="Switch between Chat Voice Reply & Autonomous AGI Goal Execution"
                className={`px-2 py-1.5 rounded-xl border text-[10px] font-mono-label cursor-pointer shrink-0 inline-flex items-center gap-1 ${
                  quickAgiMode
                    ? "bg-[#8B5CF6]/25 border-[#8B5CF6] text-[#C4B5FD]"
                    : "bg-[#04070E] border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                <Bot className="w-3 h-3" />
                {quickAgiMode ? "AGI" : "Talk"}
              </button>
              <input
                type="text"
                value={quickPrompt}
                onChange={(e) => setQuickPrompt(e.target.value)}
                placeholder={
                  quickAgiMode
                    ? `Give ${activeCompanion.name} an AGI goal...`
                    : `Ask ${activeCompanion.name}...`
                }
                className="flex-1 min-w-0 rounded-xl bg-[#04070E] border border-[#2B3B5E] px-2.5 py-1.5 text-xs text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
              />
              <button
                type="submit"
                disabled={!quickPrompt.trim() || aiStreamState.isStreaming || agiState.isRunning}
                className="p-2 rounded-xl bg-[#192642] border border-[#2B3B5E] text-[#38BDF8] disabled:opacity-45 cursor-pointer"
                aria-label="Send"
              >
                <Send className="w-3.5 h-3.5" />
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Draggable Always-On Floating Animated Character Face Orb */}
      <div
        onPointerDown={handleOrbPointerDown}
        onPointerMove={handleOrbPointerMove}
        onPointerUp={handleOrbPointerUp}
        style={{ left: pos.x, top: pos.y, touchAction: "none" }}
        className="fixed z-40 select-none cursor-grab active:cursor-grabbing group"
        title="Drag to move · Tap face to open Floating HUD · Tap mic badge to talk"
      >
        <div className="relative w-16 h-16 flex items-center justify-center">
          {(voiceStatus.listening || voiceStatus.speaking || aiStreamState.isStreaming || agiState.isRunning) && (
            <span
              className="absolute inset-0 rounded-full animate-ping opacity-45"
              style={{ backgroundColor: accent }}
            />
          )}

          <div
            className="relative rounded-full shadow-2xl"
            style={{ boxShadow: `0 0 24px ${accent}55` }}
          >
            <AnimatedCharacterFace
              companion={activeCompanion}
              emotion={aiStreamState.emotion}
              isSpeaking={voiceStatus.speaking}
              isListening={voiceStatus.listening}
              size={58}
              interactive={false}
            />
          </div>

          <button
            type="button"
            data-no-drag="true"
            onClick={(e) => {
              e.stopPropagation();
              if (voiceStatus.speaking) {
                stopVoiceSpeaking();
              } else if (voiceStatus.listening) {
                stopVoiceListening();
              } else {
                startVoiceListening(currentLang);
                setExpanded(true);
              }
            }}
            aria-label={voiceStatus.listening ? "Stop voice listening" : "Start voice listening"}
            className="absolute -bottom-1 -right-1 w-7 h-7 rounded-full flex items-center justify-center shadow-lg border border-[#04070E] cursor-pointer transition-transform hover:scale-110 z-20"
            style={{
              backgroundColor: voiceStatus.listening
                ? "#F43F5E"
                : voiceStatus.speaking
                  ? "#10B981"
                  : "#38BDF8",
              color: voiceStatus.listening ? "#FFFFFF" : "#04070E",
            }}
          >
            {voiceStatus.speaking ? (
              <Volume2 className="w-3.5 h-3.5 animate-pulse" />
            ) : voiceStatus.listening ? (
              <MicOff className="w-3.5 h-3.5" />
            ) : (
              <Mic className="w-3.5 h-3.5" />
            )}
          </button>
        </div>
      </div>
    </>
  );
};
