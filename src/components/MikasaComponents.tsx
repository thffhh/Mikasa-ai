import React, { useState } from "react";
import { Sparkles, Shield } from "lucide-react";
import {
  type AppOperatingMode,
  type CharacterProfile,
  type CompanionEmotion,
  OPERATING_MODE_META,
  type PendingConfirmationAction,
} from "../types/models";
import { AnimatedCharacterFace } from "./AnimatedCharacterFace";

export function companionAccentColor(companionId?: string | null): string {
  return companionId?.toLowerCase() === "eren" ? "#38BDF8" : "#F43F5E";
}

export function companionAvatarPath(companionId?: string | null): string {
  return companionId?.toLowerCase() === "eren"
    ? "/assets/img_eren_avatar.jpg"
    : "/assets/img_mikasa_avatar.jpg";
}

export const CosmicBackdrop: React.FC<{
  accentColor?: string;
  className?: string;
  children: React.ReactNode;
}> = ({ accentColor = "#38BDF8", className = "", children }) => {
  return (
    <div className={`relative w-full h-full bg-[#04070E] overflow-hidden ${className}`}>
      <div
        className="pointer-events-none absolute -top-28 -right-24 w-[420px] h-[420px] rounded-full blur-3xl transition-colors duration-500"
        style={{
          background: `radial-gradient(circle, ${accentColor}26 0%, #8B5CF60D 50%, transparent 75%)`,
        }}
      />
      <div
        className="pointer-events-none absolute -bottom-24 -left-24 w-[360px] h-[360px] rounded-full blur-3xl"
        style={{
          background: "radial-gradient(circle, #38BDF818 0%, transparent 72%)",
        }}
      />
      <div className="relative z-10 w-full h-full">{children}</div>
    </div>
  );
};

export const GlassCard: React.FC<{
  accentColor?: string;
  className?: string;
  onClick?: () => void;
  children: React.ReactNode;
}> = ({ accentColor = "#2B3B5E", className = "", onClick, children }) => {
  const interactive = Boolean(onClick);
  const Tag = interactive ? "button" : "div";
  return (
    <Tag
      type={interactive ? "button" : undefined}
      onClick={onClick}
      className={`rounded-[18px] bg-[#131D33]/90 backdrop-blur-md p-4 text-left shadow-lg transition-all ${
        interactive ? "cursor-pointer hover:brightness-110 active:scale-[0.99]" : ""
      } ${className}`}
      style={{
        border: `1px solid ${accentColor}88`,
      }}
    >
      {children}
    </Tag>
  );
};

export const CompanionAvatarStage: React.FC<{
  companion: CharacterProfile;
  emotion: CompanionEmotion;
  isSpeaking: boolean;
  isListening: boolean;
  size?: number;
  onSwitchCompanion?: (id: string) => void;
}> = ({
  companion,
  emotion,
  isSpeaking,
  isListening,
  size = 118,
  onSwitchCompanion,
}) => {
  const [showClassicPhoto, setShowClassicPhoto] = useState(false);
  const isEren = companion.id.toLowerCase() === "eren";
  const baseAccent = isSpeaking
    ? "#10B981"
    : isListening
      ? "#38BDF8"
      : emotion === "Excited"
        ? "#F43F5E"
        : emotion === "Thinking" || emotion === "Analytical"
          ? "#38BDF8"
          : companion.accentColorHex || (isEren ? "#38BDF8" : "#F43F5E");

  const statusText = isSpeaking ? "Speaking" : isListening ? "Listening" : emotion;
  const stageSize = size + 38;

  return (
    <div className="flex flex-col items-center">
      <div
        className="relative flex items-center justify-center"
        style={{ width: stageSize, height: stageSize }}
      >
        <div
          className="absolute inset-1 rounded-full transition-colors duration-300"
          style={{
            background: `radial-gradient(circle, ${baseAccent}44 0%, transparent 72%)`,
          }}
        />
        <svg
          viewBox="0 0 160 160"
          className="absolute inset-0 w-full h-full pointer-events-none"
        >
          <g className="animate-orbit-slow">
            <circle
              cx="80"
              cy="80"
              r="74"
              fill="none"
              stroke={baseAccent}
              strokeWidth="2.8"
              strokeDasharray="110 355"
              strokeLinecap="round"
              opacity="0.9"
            />
            <circle
              cx="80"
              cy="80"
              r="74"
              fill="none"
              stroke="#38BDF8"
              strokeWidth="2"
              strokeDasharray="85 380"
              strokeDashoffset="230"
              strokeLinecap="round"
              opacity="0.65"
            />
          </g>
          <g className="animate-orbit-reverse">
            <circle
              cx="80"
              cy="80"
              r="63"
              fill="none"
              stroke="#8B5CF6"
              strokeWidth="1.8"
              strokeDasharray="60 335"
              strokeLinecap="round"
              opacity="0.55"
            />
          </g>
          {Array.from({ length: 12 }).map((_, i) => {
            const rad = (i * 30 * Math.PI) / 180;
            const x1 = 80 + 70 * Math.cos(rad);
            const y1 = 80 + 70 * Math.sin(rad);
            const x2 = 80 + 74 * Math.cos(rad);
            const y2 = 80 + 74 * Math.sin(rad);
            return (
              <line
                key={i}
                x1={x1}
                y1={y1}
                x2={x2}
                y2={y2}
                stroke={baseAccent}
                strokeWidth="1.6"
                opacity={i % 3 === 0 ? 0.75 : 0.28}
              />
            );
          })}
        </svg>

        {showClassicPhoto ? (
          <img
            src={companionAvatarPath(companion.id)}
            alt={`${companion.name} avatar portrait`}
            className="rounded-full object-cover relative z-10 transition-all duration-300"
            style={{
              width: size,
              height: size,
              border: `2.5px solid ${baseAccent}`,
            }}
          />
        ) : (
          <AnimatedCharacterFace
            companion={companion}
            emotion={emotion}
            isSpeaking={isSpeaking}
            isListening={isListening}
            size={size}
            className="relative z-10"
          />
        )}

        <div
          className="absolute bottom-0.5 z-20 flex items-center gap-1.5 rounded-full bg-[#04070E]/95 px-2.5 py-0.5"
          style={{ border: `1px solid ${baseAccent}BF` }}
        >
          {isSpeaking || isListening ? (
            <span className="flex items-center gap-0.5 h-3">
              <span
                className="w-0.5 h-2 rounded-full animate-pulse"
                style={{ backgroundColor: baseAccent }}
              />
              <span
                className="w-0.5 h-3 rounded-full animate-pulse"
                style={{ backgroundColor: baseAccent }}
              />
              <span
                className="w-0.5 h-1.5 rounded-full animate-pulse"
                style={{ backgroundColor: baseAccent }}
              />
            </span>
          ) : (
            <span
              className="w-1.5 h-1.5 rounded-full"
              style={{ backgroundColor: baseAccent }}
            />
          )}
          <span className="font-mono-label text-[10px]" style={{ color: baseAccent }}>
            {statusText}
          </span>
        </div>
      </div>

      <div className="mt-2.5 flex flex-wrap items-center justify-center gap-2">
        {onSwitchCompanion && (
          <div className="inline-flex items-center gap-1 rounded-full bg-[#0D1424]/95 border border-[#2B3B5E] p-1">
            <button
              type="button"
              onClick={() => onSwitchCompanion("mikasa")}
              className={`flex items-center gap-1.5 rounded-full pl-1.5 pr-3.5 py-1 text-xs font-semibold transition-all cursor-pointer ${
                !isEren
                  ? "bg-[#F43F5E]/25 text-[#F8FAFC] border border-[#F43F5E]/85"
                  : "text-[#A3B3C9] hover:text-[#F8FAFC] border border-transparent"
              }`}
            >
              <img
                src="/assets/img_mikasa_avatar.jpg"
                alt=""
                className="w-5 h-5 rounded-full object-cover"
              />
              Mikasa
            </button>
            <button
              type="button"
              onClick={() => onSwitchCompanion("eren")}
              className={`flex items-center gap-1.5 rounded-full pl-1.5 pr-3.5 py-1 text-xs font-semibold transition-all cursor-pointer ${
                isEren
                  ? "bg-[#38BDF8]/25 text-[#F8FAFC] border border-[#38BDF8]/85"
                  : "text-[#A3B3C9] hover:text-[#F8FAFC] border border-transparent"
              }`}
            >
              <img
                src="/assets/img_eren_avatar.jpg"
                alt=""
                className="w-5 h-5 rounded-full object-cover"
              />
              Eren
            </button>
          </div>
        )}

        <button
          type="button"
          onClick={() => setShowClassicPhoto((prev) => !prev)}
          className="rounded-full bg-[#0D1424]/95 border border-[#2B3B5E] px-2.5 py-1 font-mono-label text-[10px] text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
          title="Switch between Live Animated Face and Classic Portrait"
        >
          {showClassicPhoto ? "Animated Face" : "Portrait"}
        </button>
      </div>
    </div>
  );
};

export const TelemetryGaugeRing: React.FC<{
  label: string;
  valueText: string;
  progress: number;
  accent: string;
}> = ({ label, valueText, progress, accent }) => {
  const clamped = Math.min(1, Math.max(0, progress));
  const r = 15;
  const circ = 2 * Math.PI * r;
  const offset = circ * (1 - clamped);

  return (
    <GlassCard accentColor={accent} className="min-w-[144px] bg-[#080D1A]/90 shrink-0 !p-3">
      <div className="flex items-center gap-2.5">
        <div className="relative w-10 h-10 flex items-center justify-center shrink-0">
          <svg className="w-10 h-10 -rotate-90" viewBox="0 0 38 38">
            <circle
              cx="19"
              cy="19"
              r={r}
              fill="none"
              stroke={`${accent}29`}
              strokeWidth="4"
            />
            <circle
              cx="19"
              cy="19"
              r={r}
              fill="none"
              stroke={accent}
              strokeWidth="4"
              strokeLinecap="round"
              strokeDasharray={circ}
              strokeDashoffset={offset}
              className="transition-all duration-500"
            />
          </svg>
          <span className="absolute font-mono-label text-[9px]" style={{ color: accent }}>
            {Math.round(clamped * 100)}%
          </span>
        </div>
        <div className="min-w-0">
          <div className="font-mono-label text-[10px] text-[#A3B3C9] truncate">{label}</div>
          <div className="text-xs font-bold text-[#F8FAFC] truncate">{valueText}</div>
        </div>
      </div>
    </GlassCard>
  );
};

export const ModeBadge: React.FC<{ mode: AppOperatingMode }> = ({ mode }) => {
  const meta = OPERATING_MODE_META[mode];
  return (
    <span
      className="inline-flex items-center rounded-lg px-2 py-0.5 font-mono-label text-[10px]"
      style={{
        backgroundColor: `${meta.color}24`,
        border: `1px solid ${meta.color}88`,
        color: meta.color,
      }}
    >
      {meta.badge}
    </span>
  );
};

export const SectionHeader: React.FC<{
  title: string;
  subtitle?: string;
  actionLabel?: string;
  onAction?: () => void;
}> = ({ title, subtitle, actionLabel, onAction }) => {
  return (
    <div className="flex items-center justify-between gap-3">
      <div className="min-w-0">
        <h2 className="font-display text-lg font-semibold text-[#F8FAFC] leading-tight">
          {title}
        </h2>
        {subtitle && (
          <p className="text-xs text-[#A3B3C9] truncate mt-0.5">{subtitle}</p>
        )}
      </div>
      {actionLabel && onAction && (
        <button
          type="button"
          onClick={onAction}
          className="shrink-0 rounded-[10px] bg-[#38BDF8]/12 border border-[#38BDF8]/40 px-3 py-1.5 text-xs font-semibold text-[#38BDF8] hover:bg-[#38BDF8]/20 transition-colors cursor-pointer"
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
};

export const EmptyStateCard: React.FC<{
  icon?: React.ReactNode;
  title: string;
  description: string;
}> = ({ icon, title, description }) => {
  return (
    <GlassCard accentColor="#38BDF8" className="w-full">
      <div className="flex items-center gap-3">
        <div className="w-11 h-11 rounded-full bg-[#38BDF8]/15 border border-[#38BDF8]/40 flex items-center justify-center shrink-0 text-[#38BDF8]">
          {icon || <Sparkles className="w-5 h-5" />}
        </div>
        <div>
          <h3 className="text-sm font-semibold text-[#F8FAFC]">{title}</h3>
          <p className="text-xs text-[#A3B3C9] mt-0.5">{description}</p>
        </div>
      </div>
    </GlassCard>
  );
};

export const ConfirmationActionDialog: React.FC<{
  action: PendingConfirmationAction;
  onConfirm: () => void;
  onDismiss: () => void;
}> = ({ action, onConfirm, onDismiss }) => {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
      <div className="w-full max-w-md rounded-3xl bg-[#131D33] border border-[#2B3B5E] p-6 shadow-2xl space-y-4">
        <div className="flex flex-col items-center text-center gap-2">
          <div className="w-11 h-11 rounded-full bg-[#F59E0B]/15 border border-[#F59E0B]/50 flex items-center justify-center text-[#F59E0B]">
            <Shield className="w-5 h-5" />
          </div>
          <h3 className="font-display text-lg font-bold text-[#F8FAFC]">{action.title}</h3>
        </div>

        <div className="space-y-2.5">
          <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 font-mono-label text-xs text-[#38BDF8] break-all">
            Target: {action.targetLabel}
          </div>
          <p className="text-sm text-[#A3B3C9] whitespace-pre-line">{action.description}</p>
          <p className="text-xs text-[#64748B]">
            MIKASA never performs external launches or sends messages without your explicit confirmation.
          </p>
        </div>

        <div className="flex items-center justify-end gap-2 pt-2">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-xl border border-[#2B3B5E] px-4 py-2 text-sm font-medium text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className="rounded-xl bg-[#38BDF8] px-4 py-2 text-sm font-bold text-[#04070E] hover:brightness-110 cursor-pointer"
          >
            Confirm &amp; Execute
          </button>
        </div>
      </div>
    </div>
  );
};
