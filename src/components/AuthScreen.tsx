import React from "react";
import { LayoutGrid, AppWindow, Shield, Sparkles } from "lucide-react";
import { CosmicBackdrop, GlassCard } from "./MikasaComponents";
import { useWorkspace } from "../context/WorkspaceContext";

export const AuthScreen: React.FC = () => {
  const { signInWithGoogle } = useWorkspace();

  return (
    <div className="min-h-screen w-full bg-[#04070E] relative overflow-y-auto">
      <CosmicBackdrop accentColor="#F43F5E" className="min-h-screen">
        <div className="relative w-full h-80 overflow-hidden">
          <img
            src="/assets/img_workspace_banner.jpg"
            alt=""
            className="w-full h-full object-cover opacity-45"
          />
          <div
            className="absolute inset-0"
            style={{
              background:
                "linear-gradient(to bottom, rgba(4,7,14,0.15) 0%, rgba(4,7,14,0.88) 72%, #04070E 100%)",
            }}
          />
        </div>

        <div className="relative z-10 -mt-56 mx-auto max-w-xl px-6 pb-10 flex flex-col items-center">
          <div className="inline-flex items-center gap-2 rounded-full bg-[#080D1A]/85 border border-[#38BDF8]/55 px-3.5 py-1.5">
            <span className="w-2 h-2 rounded-full bg-[#10B981]" />
            <span className="font-mono-label text-[11px] text-[#38BDF8] tracking-wider">
              YOUR PERSONAL AI UNIVERSE
            </span>
          </div>

          <img
            src="/assets/ic_mikasa_logo.jpg"
            alt="MIKASA AI emblem"
            className="mt-4 w-16 h-16 rounded-2xl object-cover animate-pulse-glow border border-[#F43F5E]/70 shadow-lg"
          />

          <h1 className="mt-3.5 font-display text-4xl font-bold tracking-tight text-[#F8FAFC]">
            MIKASA AI
          </h1>
          <p className="mt-2 text-center text-sm text-[#A3B3C9] max-w-md">
            Dual AI companions, app discovery, spatial desktop windows, live voice &amp; media unified in one personal workspace.
          </p>

          <div className="mt-6 w-full grid grid-cols-2 gap-3.5 items-start">
            <GlassCard accentColor="#F43F5E" className="bg-[#131D33]/85">
              <div className="flex flex-col items-center text-center">
                <img
                  src="/assets/img_mikasa_avatar.jpg"
                  alt="Mikasa preview"
                  className="w-[72px] h-[72px] rounded-full object-cover border-2 border-[#F43F5E]"
                />
                <div className="mt-2 text-base font-semibold text-[#F8FAFC]">Mikasa</div>
                <div className="font-mono-label text-[10px] text-[#F43F5E]">
                  Calm Orchestrator
                </div>
              </div>
            </GlassCard>

            <GlassCard accentColor="#38BDF8" className="bg-[#131D33]/85 mt-2.5">
              <div className="flex flex-col items-center text-center">
                <img
                  src="/assets/img_eren_avatar.jpg"
                  alt="Eren preview"
                  className="w-[72px] h-[72px] rounded-full object-cover border-2 border-[#38BDF8]"
                />
                <div className="mt-2 text-base font-semibold text-[#F8FAFC]">Eren</div>
                <div className="font-mono-label text-[10px] text-[#38BDF8]">
                  Tech Strategist
                </div>
              </div>
            </GlassCard>
          </div>

          <div className="mt-7 w-full space-y-2.5">
            <AuthFeatureRow
              icon={<LayoutGrid className="w-5 h-5" />}
              title="Smart App Discovery (Modes A / B / C)"
              subtitle="Virtual web runtime, connected intents & external launch controls"
              accent="#38BDF8"
            />
            <AuthFeatureRow
              icon={<AppWindow className="w-5 h-5" />}
              title="Spatial Multi-Window Workspace"
              subtitle="Drag, resize, tile & sync windows inside an interactive desktop canvas"
              accent="#8B5CF6"
            />
            <AuthFeatureRow
              icon={<Shield className="w-5 h-5" />}
              title="Zero-Trust Workspace Isolation"
              subtitle="User-scoped memories, tasks, projects & explicit command confirmation"
              accent="#10B981"
            />
          </div>

          <div className="mt-6 w-full space-y-2.5">
            <button
              type="button"
              onClick={() => signInWithGoogle(true)}
              className="w-full h-14 rounded-[18px] bg-[#38BDF8] text-[#04070E] font-bold text-base flex items-center justify-center gap-2.5 hover:brightness-110 transition-all cursor-pointer shadow-lg shadow-[#38BDF8]/20"
            >
              <Sparkles className="w-5 h-5" />
              Continue with Google
            </button>
          </div>
        </div>
      </CosmicBackdrop>
    </div>
  );
};

const AuthFeatureRow: React.FC<{
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  accent: string;
}> = ({ icon, title, subtitle, accent }) => (
  <GlassCard accentColor={accent} className="bg-[#080D1A]/85 !p-3.5">
    <div className="flex items-center gap-3">
      <div
        className="w-10 h-10 rounded-xl flex items-center justify-center shrink-0"
        style={{
          backgroundColor: `${accent}26`,
          border: `1px solid ${accent}59`,
          color: accent,
        }}
      >
        {icon}
      </div>
      <div>
        <div className="text-sm font-semibold text-[#F8FAFC]">{title}</div>
        <div className="text-xs text-[#A3B3C9]">{subtitle}</div>
      </div>
    </div>
  </GlassCard>
);
