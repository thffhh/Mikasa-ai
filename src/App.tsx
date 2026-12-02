import React, { useEffect, useState } from "react";
import {
  AppWindow,
  ArrowLeft,
  Compass,
  Grid,
  Home,
  MessageCircle,
  Mic,
  Music,
  Pause,
  Play,
  Square,
  X,
} from "lucide-react";
import { WorkspaceProvider, useWorkspace } from "./context/WorkspaceContext";
import { MediaPlaybackProvider, useMediaPlayback } from "./context/MediaPlaybackContext";
import { AuthScreen } from "./components/AuthScreen";
import { FloatingCompanion } from "./components/FloatingCompanion";
import {
  ConfirmationActionDialog,
  CosmicBackdrop,
  companionAccentColor,
  companionAvatarPath,
} from "./components/MikasaComponents";
import { HomeScreen } from "./screens/HomeScreen";
import { ChatScreen } from "./screens/ChatScreen";
import { AppsDiscoveryScreen } from "./screens/AppsDiscoveryScreen";
import { WorkspaceScreen } from "./screens/WorkspaceScreen";
import {
  LiveVoiceScreen,
  Media3PlayerScreen,
  YouTubeWorkspaceScreen,
} from "./screens/MediaAndVoiceScreens";
import {
  LibraryScreen,
  MemoriesScreen,
  PhoneAssistantScreen,
  ProjectsScreen,
  ResearchScreen,
  TasksScreen,
} from "./screens/ProductivityScreens";
import {
  AdminControlScreen,
  ProfileScreen,
  SettingsScreen,
  UniverseHubScreen,
} from "./screens/AdminAndSettingsScreens";
import type { RouteId } from "./types/models";

interface TopNavItem {
  route: RouteId;
  label: string;
  icon: React.ReactNode;
}

const TOP_NAV_ITEMS: TopNavItem[] = [
  { route: "home", label: "Home", icon: <Home className="w-5 h-5" /> },
  { route: "chat", label: "AI Chat", icon: <MessageCircle className="w-5 h-5" /> },
  { route: "apps", label: "Apps", icon: <Compass className="w-5 h-5" /> },
  { route: "workspace", label: "Workspace", icon: <AppWindow className="w-5 h-5" /> },
  { route: "hub", label: "Hub", icon: <Grid className="w-5 h-5" /> },
];

const SECONDARY_ROUTE_TITLES: Partial<Record<RouteId, string>> = {
  youtube: "YouTube Workspace",
  media: "Media Engine",
  voice: "Live Voice Mode",
  phone: "Phone & Device Assistant",
  library: "Multimodal Library",
  research: "Deep Research & GitHub",
  projects: "Projects Hub",
  tasks: "Tasks & Execution",
  memories: "Personal Memory Engine",
  settings: "Settings & Privacy",
  profile: "Profile & Account",
  admin: "Admin Control Center",
};

const MikasaShell: React.FC = () => {
  const {
    authUser,
    userProfile,
    activeCompanion,
    pendingAction,
    statusBanner,
    requestedRoute,
    consumeRequestedRoute,
    confirmPendingAction,
    dismissPendingAction,
    clearBanner,
    updateFloatingOptIn,
  } = useWorkspace();

  const { status: mediaStatus, togglePlayPause, stopPlayback } = useMediaPlayback();
  const [currentRoute, setCurrentRoute] = useState<RouteId>("home");
  const [previousPrimaryRoute, setPreviousPrimaryRoute] = useState<RouteId>("home");

  const navigate = (next: RouteId) => {
    if (TOP_NAV_ITEMS.some((t) => t.route === currentRoute)) {
      setPreviousPrimaryRoute(currentRoute);
    }
    setCurrentRoute(next);
  };

  useEffect(() => {
    if (requestedRoute) {
      setCurrentRoute(requestedRoute);
      consumeRequestedRoute();
    }
  }, [requestedRoute, consumeRequestedRoute]);

  useEffect(() => {
    if (!statusBanner) return;
    const timer = window.setTimeout(() => {
      clearBanner();
    }, 4500);
    return () => window.clearTimeout(timer);
  }, [statusBanner, clearBanner]);

  if (!authUser) {
    return <AuthScreen />;
  }

  const secondaryTitle = SECONDARY_ROUTE_TITLES[currentRoute];
  const accent = companionAccentColor(activeCompanion.id);

  const renderScreen = () => {
    switch (currentRoute) {
      case "home":
        return <HomeScreen onNavigate={navigate} />;
      case "chat":
        return <ChatScreen />;
      case "apps":
        return (
          <AppsDiscoveryScreen
            onOpenWorkspace={() => navigate("workspace")}
            onOpenYouTube={() => navigate("youtube")}
          />
        );
      case "workspace":
        return <WorkspaceScreen />;
      case "hub":
        return <UniverseHubScreen onNavigate={navigate} />;
      case "youtube":
        return <YouTubeWorkspaceScreen />;
      case "media":
        return <Media3PlayerScreen />;
      case "voice":
        return <LiveVoiceScreen />;
      case "phone":
        return <PhoneAssistantScreen />;
      case "library":
        return <LibraryScreen />;
      case "research":
        return <ResearchScreen />;
      case "projects":
        return <ProjectsScreen />;
      case "tasks":
        return <TasksScreen />;
      case "memories":
        return <MemoriesScreen />;
      case "settings":
        return <SettingsScreen />;
      case "profile":
        return <ProfileScreen onNavigate={navigate} />;
      case "admin":
        return <AdminControlScreen />;
      default:
        return <HomeScreen onNavigate={navigate} />;
    }
  };

  return (
    <CosmicBackdrop accentColor={accent} className="h-screen w-screen flex overflow-hidden">
      {/* Desktop Navigation Rail */}
      <aside className="hidden md:flex flex-col w-20 lg:w-56 shrink-0 bg-[#080D1A]/95 border-r border-[#2B3B5E]/70 py-4 px-2.5 lg:px-3 justify-between">
        <div className="space-y-4">
          <div className="flex items-center gap-2.5 px-2">
            <img
              src="/assets/ic_mikasa_logo.jpg"
              alt="MIKASA AI"
              className="w-9 h-9 rounded-xl object-cover border border-[#38BDF8]/60 shrink-0"
            />
            <div className="hidden lg:block min-w-0">
              <div className="font-display text-sm font-bold text-[#F8FAFC] truncate">MIKASA AI</div>
              <div className="font-mono-label text-[10px] text-[#38BDF8] truncate">
                {activeCompanion.name.toUpperCase()} ACTIVE
              </div>
            </div>
          </div>

          <nav className="space-y-1">
            {TOP_NAV_ITEMS.map((item) => {
              const selected = currentRoute === item.route;
              return (
                <button
                  key={item.route}
                  type="button"
                  onClick={() => navigate(item.route)}
                  className={`w-full flex items-center justify-center lg:justify-start gap-3 rounded-2xl px-3 py-2.5 text-sm font-medium transition-all cursor-pointer ${
                    selected
                      ? "bg-[#38BDF8]/18 text-[#38BDF8] border border-[#38BDF8]/45"
                      : "text-[#A3B3C9] hover:text-[#F8FAFC] hover:bg-[#131D33]/70 border border-transparent"
                  }`}
                >
                  {item.icon}
                  <span className="hidden lg:inline">{item.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="space-y-2">
          <button
            type="button"
            onClick={() => updateFloatingOptIn(!userProfile?.floatingAssistantOptIn)}
            className={`w-full flex items-center justify-center lg:justify-start gap-2.5 rounded-2xl px-2.5 py-2 text-xs font-semibold border transition-colors cursor-pointer ${
              userProfile?.floatingAssistantOptIn
                ? "bg-[#10B981]/15 border-[#10B981]/60 text-[#10B981]"
                : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
            }`}
            title="Toggle always-on Floating Voice Orb"
          >
            <Mic className="w-4 h-4 shrink-0" />
            <span className="hidden lg:inline">
              {userProfile?.floatingAssistantOptIn ? "Floating Voice ON" : "Show Floating Orb"}
            </span>
          </button>

          <button
            type="button"
            onClick={() => navigate("profile")}
            className="w-full flex items-center justify-center lg:justify-start gap-2.5 rounded-2xl bg-[#0D1424] border border-[#2B3B5E] p-2 hover:border-[#38BDF8] transition-colors cursor-pointer"
          >
            <img
              src={companionAvatarPath(activeCompanion.id)}
              alt={activeCompanion.name}
              className="w-8 h-8 rounded-full object-cover shrink-0"
              style={{ border: `1.5px solid ${accent}` }}
            />
            <div className="hidden lg:block text-left min-w-0">
              <div className="text-xs font-semibold text-[#F8FAFC] truncate">
                {authUser.displayName}
              </div>
              <div className="font-mono-label text-[10px] text-[#64748B] truncate">
                {authUser.isAdmin ? "ADMIN · EXPLORER" : "WORKSPACE USER"}
              </div>
            </div>
          </button>
        </div>
      </aside>

      {/* Main Content Shell */}
      <div className="flex-1 min-w-0 flex flex-col h-full">
        {secondaryTitle && (
          <header className="shrink-0 h-14 px-4 bg-[#080D1A]/90 border-b border-[#2B3B5E]/70 flex items-center justify-between gap-3">
            <div className="flex items-center gap-2.5 min-w-0">
              <button
                type="button"
                onClick={() => setCurrentRoute(previousPrimaryRoute || "home")}
                className="p-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] text-[#F8FAFC] hover:border-[#38BDF8] cursor-pointer"
                aria-label="Go back"
              >
                <ArrowLeft className="w-4 h-4" />
              </button>
              <h1 className="font-display text-base font-bold text-[#F8FAFC] truncate">
                {secondaryTitle}
              </h1>
            </div>
            <div className="flex items-center gap-2 rounded-full bg-[#0D1424] border border-[#2B3B5E] pl-1.5 pr-3 py-1">
              <img
                src={companionAvatarPath(activeCompanion.id)}
                alt={activeCompanion.name}
                className="w-5 h-5 rounded-full object-cover"
              />
              <span className="font-mono-label text-[10px]" style={{ color: accent }}>
                {activeCompanion.name}
              </span>
            </div>
          </header>
        )}

        <main className="flex-1 min-h-0 relative">{renderScreen()}</main>

        {/* Background Media Mini-Bar */}
        {mediaStatus.active && currentRoute !== "media" && (
          <div className="shrink-0 bg-[#131D33]/95 border-t border-[#2B3B5E] px-4 py-2 flex items-center gap-3">
            <button
              type="button"
              onClick={() => navigate("media")}
              className="flex-1 flex items-center gap-2.5 min-w-0 text-left cursor-pointer"
            >
              <Music className="w-4 h-4 text-[#38BDF8] shrink-0" />
              <div className="min-w-0">
                <div className="text-xs font-semibold text-[#F8FAFC] truncate">
                  {mediaStatus.title}
                </div>
                <div className="font-mono-label text-[10px] text-[#A3B3C9]">
                  {mediaStatus.isPlaying ? "Playing in background" : "Paused"}
                </div>
              </div>
            </button>
            <button
              type="button"
              onClick={togglePlayPause}
              className="p-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] text-[#38BDF8] cursor-pointer"
              aria-label={mediaStatus.isPlaying ? "Pause media" : "Play media"}
            >
              {mediaStatus.isPlaying ? (
                <Pause className="w-4 h-4" />
              ) : (
                <Play className="w-4 h-4" />
              )}
            </button>
            <button
              type="button"
              onClick={stopPlayback}
              className="p-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] text-[#EF4444] cursor-pointer"
              aria-label="Stop media"
            >
              <Square className="w-4 h-4" />
            </button>
          </div>
        )}

        {/* Mobile Bottom Navigation */}
        <nav className="flex md:hidden shrink-0 bg-[#080D1A]/95 border-t border-[#2B3B5E]/80 px-1 py-1.5">
          {TOP_NAV_ITEMS.map((item) => {
            const selected = currentRoute === item.route;
            return (
              <button
                key={item.route}
                type="button"
                onClick={() => navigate(item.route)}
                className={`flex-1 flex flex-col items-center justify-center gap-1 py-1.5 rounded-xl text-[11px] font-medium cursor-pointer ${
                  selected ? "text-[#38BDF8]" : "text-[#A3B3C9]"
                }`}
              >
                {item.icon}
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>
      </div>

      {/* Floating Always-On Companion Voice Orb */}
      <FloatingCompanion onNavigate={navigate} />

      {/* Confirmation Dialog */}
      {pendingAction && (
        <ConfirmationActionDialog
          action={pendingAction}
          onConfirm={confirmPendingAction}
          onDismiss={dismissPendingAction}
        />
      )}

      {/* Status Toast Banner */}
      {statusBanner && (
        <div className="fixed bottom-20 md:bottom-6 right-4 z-50 max-w-sm rounded-2xl bg-[#192642] border border-[#38BDF8]/70 px-4 py-3 shadow-2xl flex items-center gap-3">
          <span className="text-xs text-[#F8FAFC] flex-1">{statusBanner}</span>
          <button
            type="button"
            onClick={clearBanner}
            className="text-[#A3B3C9] hover:text-[#F8FAFC] cursor-pointer"
            aria-label="Dismiss message"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}
    </CosmicBackdrop>
  );
};

export const App: React.FC = () => {
  return (
    <MediaPlaybackProvider>
      <WorkspaceProvider>
        <MikasaShell />
      </WorkspaceProvider>
    </MediaPlaybackProvider>
  );
};

export default App;
