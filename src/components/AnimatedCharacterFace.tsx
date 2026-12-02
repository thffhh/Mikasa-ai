import React, { useEffect, useState } from "react";
import type { CharacterProfile, CompanionEmotion } from "../types/models";

interface AnimatedCharacterFaceProps {
  companion: CharacterProfile;
  emotion: CompanionEmotion;
  isSpeaking: boolean;
  isListening: boolean;
  size?: number;
  interactive?: boolean;
  className?: string;
}

export const AnimatedCharacterFace: React.FC<AnimatedCharacterFaceProps> = ({
  companion,
  emotion,
  isSpeaking,
  isListening,
  size = 120,
  interactive = true,
  className = "",
}) => {
  const [isBlinking, setIsBlinking] = useState(false);
  const [mouthFrame, setMouthFrame] = useState(0);
  const [tapPulse, setTapPulse] = useState(false);

  const idLower = companion.id.toLowerCase();
  const isEren = idLower === "eren";
  const isMikasa = idLower === "mikasa";

  const accent = isSpeaking
    ? "#10B981"
    : isListening
      ? "#38BDF8"
      : companion.accentColorHex || (isEren ? "#38BDF8" : "#F43F5E");

  // Natural autonomous blinking
  useEffect(() => {
    let blinkTimeout: number | undefined;
    const interval = window.setInterval(() => {
      setIsBlinking(true);
      blinkTimeout = window.setTimeout(() => setIsBlinking(false), 150);
    }, 3400);
    return () => {
      window.clearInterval(interval);
      if (blinkTimeout) window.clearTimeout(blinkTimeout);
    };
  }, []);

  // Cadence lip-sync frames when companion speaks
  useEffect(() => {
    if (!isSpeaking) {
      setMouthFrame(0);
      return;
    }
    const timer = window.setInterval(() => {
      setMouthFrame((prev) => (prev + 1) % 4);
    }, 135);
    return () => window.clearInterval(timer);
  }, [isSpeaking]);

  const handleFaceClick = () => {
    if (!interactive) return;
    setIsBlinking(true);
    setTapPulse(true);
    window.setTimeout(() => setIsBlinking(false), 160);
    window.setTimeout(() => setTapPulse(false), 450);
  };

  // Eye gaze & brow offsets driven by emotional state
  const eyeOffsetX = emotion === "Thinking" || emotion === "Analytical" ? 1.8 : 0;
  const eyeOffsetY = emotion === "Thinking" ? -1.4 : isListening ? -0.6 : 0;
  const browTilt =
    emotion === "Analytical" || isEren
      ? 2.2
      : emotion === "Happy" || emotion === "Excited"
        ? -1.5
        : -0.5;

  const hairFill = isEren ? "#2B211E" : isMikasa ? "#111827" : "#1E1B4B";
  const hairHighlight = isEren ? "#4A3731" : isMikasa ? "#25314B" : "#3B2F7F";
  const irisColor = isEren ? "#10B981" : isMikasa ? "#38BDF8" : accent;
  const skinTone = "#F8DFD4";
  const skinShadow = "#E8C3B4";

  // Mouth SVG path based on lip-sync frame or emotion
  const renderMouth = () => {
    if (isSpeaking) {
      if (mouthFrame === 1) {
        return <ellipse cx="80" cy="107" rx="8.5" ry="5.5" fill="#7F1D1D" stroke="#9F1239" strokeWidth="1.4" />;
      }
      if (mouthFrame === 2) {
        return <ellipse cx="80" cy="107" rx="6" ry="7.2" fill="#7F1D1D" stroke="#9F1239" strokeWidth="1.4" />;
      }
      if (mouthFrame === 3) {
        return <path d="M71 106 Q80 113 89 106 Q80 109 71 106 Z" fill="#9F1239" />;
      }
      return <path d="M72 106 Q80 110 88 106" fill="none" stroke="#9F1239" strokeWidth="2.2" strokeLinecap="round" />;
    }

    if (emotion === "Happy" || emotion === "Excited" || tapPulse) {
      return <path d="M70 104 Q80 113 90 104" fill="none" stroke="#9F1239" strokeWidth="2.4" strokeLinecap="round" />;
    }
    if (emotion === "Thinking" || emotion === "Analytical") {
      return <path d="M74 107 Q80 106 86 107" fill="none" stroke="#881337" strokeWidth="2" strokeLinecap="round" />;
    }
    return <path d="M73 106 Q80 110 87 106" fill="none" stroke="#9F1239" strokeWidth="2.1" strokeLinecap="round" />;
  };

  return (
    <div
      onClick={handleFaceClick}
      role={interactive ? "button" : undefined}
      tabIndex={interactive ? 0 : undefined}
      onKeyDown={(e) => {
        if (interactive && (e.key === "Enter" || e.key === " ")) {
          e.preventDefault();
          handleFaceClick();
        }
      }}
      aria-label={`${companion.name} animated face`}
      style={{ width: size, height: size, borderColor: accent }}
      className={`relative rounded-full overflow-hidden select-none bg-[#080D1A] border-2 transition-transform duration-200 ${
        interactive ? "cursor-pointer hover:scale-[1.03]" : ""
      } ${tapPulse ? "scale-105" : ""} ${className}`}
    >
      {/* Ambient holographic backdrop inside portrait */}
      <div
        className="absolute inset-0 pointer-events-none"
        style={{
          background: `radial-gradient(circle at 50% 35%, ${accent}38 0%, #0D1424 65%, #04070E 100%)`,
        }}
      />

      <svg
        viewBox="0 0 160 160"
        className="relative z-10 w-full h-full animate-face-breathe"
      >
        <defs>
          <linearGradient id={`scarf_${companion.id}`} x1="0" y1="0" x2="1" y2="1">
            <stop offset="0%" stopColor={isEren ? "#0EA5E9" : isMikasa ? "#E11D48" : accent} />
            <stop offset="100%" stopColor={isEren ? "#1E3A8A" : isMikasa ? "#881337" : "#312E81"} />
          </linearGradient>
        </defs>

        {/* Back hair silhouette */}
        <path
          d={
            isEren
              ? "M30 82 Q28 24 80 20 Q132 24 130 82 L134 114 Q118 118 116 98 L44 98 Q42 118 26 114 Z"
              : "M26 84 Q24 22 80 18 Q136 22 134 84 L138 128 Q120 132 114 110 L46 110 Q40 132 22 128 Z"
          }
          fill={hairFill}
        />

        {/* Neck & Shoulders */}
        <rect x="66" y="112" width="28" height="24" rx="10" fill={skinShadow} />
        <path
          d="M28 160 Q38 126 80 126 Q122 126 132 160 Z"
          fill="#131D33"
          stroke={accent}
          strokeOpacity="0.45"
          strokeWidth="1.5"
        />

        {/* Signature Scarf / Collar */}
        {isMikasa ? (
          <path
            d="M44 126 Q80 142 116 126 L122 146 Q80 160 38 146 Z"
            fill={`url(#scarf_${companion.id})`}
          />
        ) : (
          <path
            d="M52 126 L80 142 L108 126 L116 144 L80 156 L44 144 Z"
            fill={`url(#scarf_${companion.id})`}
          />
        )}

        {/* Ears */}
        <ellipse cx="38" cy="84" rx="5.5" ry="10" fill={skinShadow} />
        <ellipse cx="122" cy="84" rx="5.5" ry="10" fill={skinShadow} />

        {/* Face Base */}
        <path
          d="M40 62 Q40 34 80 34 Q120 34 120 62 L119 88 Q118 118 80 124 Q42 118 41 88 Z"
          fill={skinTone}
        />

        {/* Soft chin & cheek shading */}
        <ellipse cx="54" cy="94" rx="7.5" ry="4" fill="#FB7185" opacity={emotion === "Happy" || isSpeaking ? "0.32" : "0.18"} />
        <ellipse cx="106" cy="94" rx="7.5" ry="4" fill="#FB7185" opacity={emotion === "Happy" || isSpeaking ? "0.32" : "0.18"} />

        {/* Nose subtle line */}
        <path d="M80 83 L78.5 92 L82 93" fill="none" stroke={skinShadow} strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />

        {/* Eyes */}
        {isBlinking ? (
          <>
            <path d="M51 77 Q61 81 71 77" fill="none" stroke="#1E293B" strokeWidth="2.6" strokeLinecap="round" />
            <path d="M89 77 Q99 81 109 77" fill="none" stroke="#1E293B" strokeWidth="2.6" strokeLinecap="round" />
          </>
        ) : (
          <>
            {/* Left eye */}
            <ellipse cx="61" cy="76" rx="10.5" ry="8.5" fill="#FFFFFF" />
            <circle cx={61 + eyeOffsetX} cy={76.5 + eyeOffsetY} r="6.2" fill={irisColor} />
            <circle cx={61 + eyeOffsetX} cy={76.5 + eyeOffsetY} r="3.1" fill="#04070E" />
            <circle cx={63.5 + eyeOffsetX} cy={73.8 + eyeOffsetY} r="1.9" fill="#FFFFFF" />
            <path d="M49 72 Q61 65 72 72" fill="none" stroke="#0F172A" strokeWidth="2.5" strokeLinecap="round" />

            {/* Right eye */}
            <ellipse cx="99" cy="76" rx="10.5" ry="8.5" fill="#FFFFFF" />
            <circle cx={99 + eyeOffsetX} cy={76.5 + eyeOffsetY} r="6.2" fill={irisColor} />
            <circle cx={99 + eyeOffsetX} cy={76.5 + eyeOffsetY} r="3.1" fill="#04070E" />
            <circle cx={101.5 + eyeOffsetX} cy={73.8 + eyeOffsetY} r="1.9" fill="#FFFFFF" />
            <path d="M88 72 Q99 65 111 72" fill="none" stroke="#0F172A" strokeWidth="2.5" strokeLinecap="round" />
          </>
        )}

        {/* Eyebrows */}
        <path
          d={`M50 ${63 + browTilt} Q61 ${59 - browTilt} 72 ${63}`}
          fill="none"
          stroke={hairFill}
          strokeWidth="2.3"
          strokeLinecap="round"
        />
        <path
          d={`M88 ${63} Q99 ${59 - browTilt} 110 ${63 + browTilt}`}
          fill="none"
          stroke={hairFill}
          strokeWidth="2.3"
          strokeLinecap="round"
        />

        {/* Lip-synced Mouth */}
        {renderMouth()}

        {/* Front Bangs / Hair Framing */}
        {isEren ? (
          <path
            d="M35 66 Q44 22 80 20 Q116 22 125 66 Q114 44 102 58 Q93 38 80 60 Q68 38 56 59 Q46 44 35 66 Z"
            fill={hairFill}
          />
        ) : (
          <path
            d="M34 74 Q36 22 80 18 Q124 22 126 74 Q118 46 105 64 Q94 42 80 60 Q66 42 55 64 Q42 46 34 74 Z"
            fill={hairFill}
          />
        )}
        <path
          d="M54 34 Q80 26 106 34"
          fill="none"
          stroke={hairHighlight}
          strokeWidth="3"
          strokeLinecap="round"
          opacity="0.7"
        />

        {/* Listening Audio Temple Arcs */}
        {isListening && (
          <g stroke="#38BDF8" strokeWidth="2" fill="none" opacity="0.85">
            <path d="M24 72 Q18 84 24 96" strokeLinecap="round" />
            <path d="M136 72 Q142 84 136 96" strokeLinecap="round" />
          </g>
        )}
      </svg>

      {/* Voice speaking glow rim */}
      {isSpeaking && (
        <div
          className="pointer-events-none absolute inset-0 rounded-full animate-pulse"
          style={{ boxShadow: `inset 0 0 18px ${accent}99` }}
        />
      )}
    </div>
  );
};
