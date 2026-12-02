import React, { useEffect, useRef, useState } from "react";
import {
  Bookmark,
  BookmarkCheck,
  ExternalLink,
  FileAudio,
  Film,
  Globe,
  Mic,
  MicOff,
  PictureInPicture2,
  Play,
  Radio,
  RefreshCw,
  Search,
  Sparkles,
  Square,
  Volume2,
  VolumeX,
} from "lucide-react";
import { useWorkspace } from "../context/WorkspaceContext";
import { useMediaPlayback } from "../context/MediaPlaybackContext";
import {
  CompanionAvatarStage,
  EmptyStateCard,
  GlassCard,
  SectionHeader,
  companionAccentColor,
} from "../components/MikasaComponents";
import { launchExternalUrl } from "../services/deviceEngine";

const YOUTUBE_TOPICS = ["Coding Lo-Fi", "React & TypeScript", "AI Systems", "Anime OST"];

export const YouTubeWorkspaceScreen: React.FC = () => {
  const {
    activeCompanion,
    mediaState,
    mediaHistory,
    setYouTubeQuery,
    selectActiveMedia,
    toggleMediaFavorite,
    summarizeMediaTopic,
  } = useWorkspace();
  const { youtube, playYouTube, stopYouTube, setYouTubeSlotRect, setDockMode } =
    useMediaPlayback();

  const [query, setQuery] = useState(
    youtube.active ? youtube.query : mediaState.youtubeQuery || "lofi coding focus"
  );
  const [notesInput, setNotesInput] = useState("");
  const playerSlotRef = useRef<HTMLDivElement | null>(null);
  const accent = companionAccentColor(activeCompanion.id);

  useEffect(() => {
    if (mediaState.youtubeQuery) {
      setQuery(mediaState.youtubeQuery);
    }
  }, [mediaState.youtubeQuery]);

  const encodedQuery = encodeURIComponent(query.trim() || "lofi coding focus");
  const embedUrl = `https://www.youtube.com/embed?listType=search&list=${encodedQuery}&autoplay=1&enablejsapi=1`;
  const externalSearchUrl = `https://www.youtube.com/results?search_query=${encodedQuery}`;

  // Ensure initial mount loads persistent iframe if not active yet
  useEffect(() => {
    if (!youtube.active) {
      playYouTube(embedUrl, query.trim() || "lofi coding focus", query.trim() || "lofi coding focus");
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Measure the slot container so the single persistent YouTube iframe docks seamlessly over it
  useEffect(() => {
    const updateRect = () => {
      const el = playerSlotRef.current;
      if (!el) return;
      const r = el.getBoundingClientRect();
      if (r.width > 40 && r.height > 40) {
        setYouTubeSlotRect({
          left: Math.round(r.left),
          top: Math.round(r.top),
          width: Math.round(r.width),
          height: Math.round(r.height),
        });
      }
    };
    updateRect();
    const ro = new ResizeObserver(updateRect);
    if (playerSlotRef.current) ro.observe(playerSlotRef.current);
    const scrollParent = playerSlotRef.current?.closest(".overflow-y-auto");
    scrollParent?.addEventListener("scroll", updateRect, { passive: true });
    window.addEventListener("resize", updateRect);
    return () => {
      ro.disconnect();
      scrollParent?.removeEventListener("scroll", updateRect);
      window.removeEventListener("resize", updateRect);
      setYouTubeSlotRect(null);
    };
  }, [setYouTubeSlotRect]);

  const handleLoadSearch = (q: string) => {
    const clean = q.trim();
    if (!clean) return;
    setQuery(clean);
    setYouTubeQuery(clean);
    selectActiveMedia(clean, "YOUTUBE", clean);
    const nextUrl = `https://www.youtube.com/embed?listType=search&list=${encodeURIComponent(clean)}&autoplay=1&enablejsapi=1`;
    playYouTube(nextUrl, clean, clean);
  };

  const ytHistory = mediaHistory.filter((m) => m.sourceType === "YOUTUBE");

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor={accent} className="space-y-3">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div>
            <h2 className="font-display text-lg font-bold text-[#F8FAFC]">YouTube Workspace</h2>
            <p className="text-xs text-[#A3B3C9]">
              Persistent YouTube player · keeps playing in floating/background dock even while switching screens
            </p>
          </div>
          <div className="flex items-center gap-2 self-start">
            {youtube.active && (
              <>
                <button
                  type="button"
                  onClick={() => setDockMode("background")}
                  className="inline-flex items-center gap-1 rounded-xl bg-[#10B981]/15 border border-[#10B981]/60 px-2.5 py-1.5 text-xs font-semibold text-[#10B981] cursor-pointer"
                >
                  Background Mode
                </button>
                <button
                  type="button"
                  onClick={stopYouTube}
                  className="inline-flex items-center gap-1 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/60 px-2.5 py-1.5 text-xs font-semibold text-[#FCA5A5] cursor-pointer"
                >
                  <Square className="w-3 h-3" />
                  Stop
                </button>
              </>
            )}
            <button
              type="button"
              onClick={() => launchExternalUrl(externalSearchUrl)}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3 py-1.5 text-xs font-semibold text-[#F8FAFC] hover:border-[#38BDF8] cursor-pointer"
            >
              <ExternalLink className="w-3.5 h-3.5 text-[#38BDF8]" />
              Open on YouTube
            </button>
          </div>
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            handleLoadSearch(query);
          }}
          className="flex flex-col sm:flex-row gap-2"
        >
          <div className="relative flex-1">
            <Search className="w-4 h-4 text-[#64748B] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search YouTube topics, tutorials, music..."
              className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] pl-9 pr-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />
          </div>
          <button
            type="submit"
            className="rounded-xl bg-[#F43F5E] px-4 py-2 text-xs font-bold text-white hover:brightness-110 cursor-pointer"
          >
            Load Player
          </button>
        </form>

        <div className="flex flex-wrap gap-2">
          {YOUTUBE_TOPICS.map((topic) => (
            <button
              key={topic}
              type="button"
              onClick={() => handleLoadSearch(topic)}
              className={`rounded-xl px-3 py-1 text-xs font-medium border transition-colors cursor-pointer ${
                query.toLowerCase() === topic.toLowerCase()
                  ? "bg-[#38BDF8]/20 border-[#38BDF8] text-[#F8FAFC]"
                  : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
              }`}
            >
              {topic}
            </button>
          ))}
        </div>
      </GlassCard>

      <GlassCard accentColor="#F43F5E" className="!p-0 overflow-hidden">
        <div
          ref={playerSlotRef}
          className="aspect-video w-full bg-black flex flex-col items-center justify-center gap-2 text-xs text-[#A3B3C9]"
        >
          {!youtube.active && (
            <button
              type="button"
              onClick={() => handleLoadSearch(query)}
              className="inline-flex items-center gap-2 rounded-xl bg-[#F43F5E] px-4 py-2 text-xs font-bold text-white cursor-pointer"
            >
              <Play className="w-4 h-4" />
              Resume YouTube Player
            </button>
          )}
        </div>
      </GlassCard>

      <GlassCard accentColor="#8B5CF6" className="space-y-3">
        <SectionHeader
          title="AI Video Assistant"
          subtitle={`Ask ${activeCompanion.name} to summarize or explain this topic`}
        />
        <textarea
          value={notesInput}
          onChange={(e) => setNotesInput(e.target.value)}
          rows={2}
          placeholder="Optional context, timestamps, or questions about this video..."
          className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#8B5CF6]"
        />
        <button
          type="button"
          disabled={mediaState.isSummarizing}
          onClick={() => void summarizeMediaTopic(query, notesInput)}
          className="inline-flex items-center gap-2 rounded-xl bg-[#8B5CF6] px-4 py-2 text-xs font-bold text-white hover:brightness-110 disabled:opacity-50 cursor-pointer"
        >
          <Sparkles className="w-3.5 h-3.5" />
          {mediaState.isSummarizing ? "Generating AI Briefing..." : "Summarize / Explain"}
        </button>

        {mediaState.aiSummary && (
          <div className="rounded-xl bg-[#04070E] border border-[#8B5CF6]/50 p-3 text-sm text-[#F8FAFC] whitespace-pre-wrap leading-relaxed">
            {mediaState.aiSummary}
          </div>
        )}
      </GlassCard>

      <div className="space-y-2.5">
        <SectionHeader
          title="YouTube History & Favorites"
          subtitle={`${ytHistory.length} saved sessions`}
        />
        {ytHistory.length === 0 ? (
          <EmptyStateCard
            title="No YouTube sessions yet"
            description="Search or select a topic above to record your playback history."
          />
        ) : (
          <div className="space-y-2">
            {ytHistory.map((item) => (
              <GlassCard key={item.id} accentColor="#2B3B5E" className="!p-3">
                <div className="flex items-center justify-between gap-3">
                  <button
                    type="button"
                    onClick={() => handleLoadSearch(item.uriOrVideoId)}
                    className="flex-1 text-left min-w-0 cursor-pointer"
                  >
                    <div className="text-sm font-semibold text-[#F8FAFC] truncate">{item.title}</div>
                    <div className="font-mono-label text-[10px] text-[#64748B] truncate">
                      {new Date(item.createdAt).toLocaleString()}
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => toggleMediaFavorite(item.id, !item.favorite)}
                    className={`p-2 rounded-xl border transition-colors cursor-pointer ${
                      item.favorite
                        ? "bg-[#F59E0B]/20 border-[#F59E0B] text-[#F59E0B]"
                        : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
                    }`}
                    title={item.favorite ? "Remove from Favorites" : "Add to Favorites"}
                  >
                    {item.favorite ? (
                      <BookmarkCheck className="w-4 h-4" />
                    ) : (
                      <Bookmark className="w-4 h-4" />
                    )}
                  </button>
                </div>
              </GlassCard>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

const SPEED_OPTIONS = [0.75, 1.0, 1.25, 1.5, 2.0];

export const Media3PlayerScreen: React.FC = () => {
  const { mediaHistory, selectActiveMedia } = useWorkspace();
  const {
    status,
    dockMode,
    setDockMode,
    playMedia,
    stopPlayback,
    setPlaybackRate,
    attachVideoHost,
    requestPictureInPicture,
    clearError,
  } = useMediaPlayback();

  const videoHostRef = useRef<HTMLDivElement | null>(null);
  const videoFileInputRef = useRef<HTMLInputElement | null>(null);
  const audioFileInputRef = useRef<HTMLInputElement | null>(null);
  const [streamUrl, setStreamUrl] = useState(
    "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
  );

  useEffect(() => {
    const el = videoHostRef.current;
    attachVideoHost(el);
    return () => {
      attachVideoHost(null);
    };
  }, [attachVideoHost]);

  const handleLocalFile = (file: File | undefined) => {
    if (!file) return;
    const objUrl = URL.createObjectURL(file);
    selectActiveMedia(file.name, "MEDIA3_LOCAL", objUrl);
    playMedia(objUrl, file.name, "MEDIA3_LOCAL");
  };

  const handlePlayStreamUrl = (e: React.FormEvent) => {
    e.preventDefault();
    const clean = streamUrl.trim();
    if (!clean) return;
    const title = clean.split("/").pop()?.split("?")[0] || "Remote HTTPS Stream";
    selectActiveMedia(title, "MEDIA3_REMOTE", clean);
    playMedia(clean, title, "MEDIA3_REMOTE");
  };

  const playerHistory = mediaHistory.filter((m) => m.sourceType !== "YOUTUBE");

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-4">
      <GlassCard accentColor="#38BDF8" className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="font-display text-lg font-bold text-[#F8FAFC]">
              Media Engine &amp; Background Audio
            </h2>
            <p className="text-xs text-[#A3B3C9]">
              Persistent video &amp; audio engine · keeps playing when navigating to Chat, Workspace, or overlays
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => setDockMode(dockMode === "floating" ? "background" : "floating")}
              className="rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3 py-1.5 text-xs font-semibold text-[#10B981] hover:border-[#10B981] cursor-pointer"
              title="Choose how media plays when switching to other screens"
            >
              On Switch: {dockMode === "floating" ? "Floating Video" : "Background Audio"}
            </button>
            <button
              type="button"
              onClick={() => void requestPictureInPicture()}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3 py-1.5 text-xs font-semibold text-[#38BDF8] hover:border-[#38BDF8] cursor-pointer"
            >
              <PictureInPicture2 className="w-3.5 h-3.5" />
              Pop-out PiP
            </button>
            {status.active && (
              <button
                type="button"
                onClick={stopPlayback}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/60 px-3 py-1.5 text-xs font-semibold text-[#EF4444] hover:bg-[#EF4444]/25 cursor-pointer"
              >
                <Square className="w-3.5 h-3.5" />
                Stop Playback
              </button>
            )}
          </div>
        </div>

        <div
          ref={videoHostRef}
          className="w-full aspect-video rounded-xl bg-black border border-[#2B3B5E] overflow-hidden flex items-center justify-center"
        />

        {status.error && (
          <div className="flex items-center justify-between gap-2 rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/50 px-3 py-2 text-xs text-[#FCA5A5]">
            <span>{status.error}</span>
            <button
              type="button"
              onClick={clearError}
              className="text-xs underline text-[#F8FAFC] cursor-pointer"
            >
              Dismiss
            </button>
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="min-w-0">
            <div className="text-xs text-[#64748B] font-mono-label">NOW LOADED</div>
            <div className="text-sm font-semibold text-[#F8FAFC] truncate">{status.title}</div>
          </div>

          <div className="flex flex-wrap items-center gap-1.5">
            {SPEED_OPTIONS.map((rate) => (
              <button
                key={rate}
                type="button"
                onClick={() => setPlaybackRate(rate)}
                className={`rounded-lg px-2.5 py-1 font-mono-label text-xs border cursor-pointer ${
                  status.playbackRate === rate
                    ? "bg-[#38BDF8]/25 border-[#38BDF8] text-[#F8FAFC]"
                    : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
                }`}
              >
                {rate}x
              </button>
            ))}
          </div>
        </div>
      </GlassCard>

      <GlassCard accentColor="#8B5CF6" className="space-y-3">
        <SectionHeader
          title="Load Local Media or Stream"
          subtitle="Pick a device file or paste an authorized HTTPS video/audio stream URL"
        />

        <div className="flex flex-wrap gap-2">
          <input
            ref={videoFileInputRef}
            type="file"
            accept="video/*"
            className="hidden"
            onChange={(e) => {
              handleLocalFile(e.target.files?.[0]);
              e.target.value = "";
            }}
          />
          <input
            ref={audioFileInputRef}
            type="file"
            accept="audio/*"
            className="hidden"
            onChange={(e) => {
              handleLocalFile(e.target.files?.[0]);
              e.target.value = "";
            }}
          />
          <button
            type="button"
            onClick={() => videoFileInputRef.current?.click()}
            className="inline-flex items-center gap-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3.5 py-2 text-xs font-semibold text-[#F8FAFC] hover:border-[#38BDF8] cursor-pointer"
          >
            <Film className="w-4 h-4 text-[#38BDF8]" />
            Pick Local Video
          </button>
          <button
            type="button"
            onClick={() => audioFileInputRef.current?.click()}
            className="inline-flex items-center gap-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-3.5 py-2 text-xs font-semibold text-[#F8FAFC] hover:border-[#8B5CF6] cursor-pointer"
          >
            <FileAudio className="w-4 h-4 text-[#8B5CF6]" />
            Pick Local Audio
          </button>
        </div>

        <form onSubmit={handlePlayStreamUrl} className="flex flex-col sm:flex-row gap-2">
          <div className="relative flex-1">
            <Globe className="w-4 h-4 text-[#64748B] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="url"
              value={streamUrl}
              onChange={(e) => setStreamUrl(e.target.value)}
              placeholder="https://example.com/stream.mp4"
              className="w-full rounded-xl bg-[#04070E] border border-[#2B3B5E] pl-9 pr-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />
          </div>
          <button
            type="submit"
            className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#38BDF8] px-4 py-2 text-xs font-bold text-[#04070E] hover:brightness-110 cursor-pointer"
          >
            <Play className="w-3.5 h-3.5" />
            Play Stream
          </button>
        </form>
      </GlassCard>

      <div className="space-y-2.5">
        <SectionHeader
          title="Media Playback History"
          subtitle={`${playerHistory.length} recent streams & local files`}
        />
        {playerHistory.length === 0 ? (
          <EmptyStateCard
            title="No local or remote streams played yet"
            description="Select a local file or play an authorized stream above."
          />
        ) : (
          <div className="space-y-2">
            {playerHistory.map((item) => (
              <GlassCard
                key={item.id}
                accentColor="#2B3B5E"
                onClick={() =>
                  playMedia(
                    item.uriOrVideoId,
                    item.title,
                    item.sourceType === "MEDIA3_LOCAL" ? "MEDIA3_LOCAL" : "MEDIA3_REMOTE"
                  )
                }
                className="w-full !p-3"
              >
                <div className="flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <div className="text-sm font-semibold text-[#F8FAFC] truncate">{item.title}</div>
                    <div className="font-mono-label text-[10px] text-[#38BDF8]">
                      {item.sourceType}
                    </div>
                  </div>
                  <Play className="w-4 h-4 text-[#38BDF8] shrink-0" />
                </div>
              </GlassCard>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

const VOICE_LANGUAGES = [
  { label: "English", tag: "en-US" },
  { label: "Bangla", tag: "bn-BD" },
  { label: "Japanese", tag: "ja-JP" },
  { label: "Hindi", tag: "hi-IN" },
  { label: "Arabic", tag: "ar-SA" },
];

const VOICE_QUICK_PHRASES = [
  "Hello, amar sathe kotha bolo!",
  "Amar battery o RAM check koro",
  "Workspace a Notes window kholo",
  "Create task: Daily progress review",
];

export const LiveVoiceScreen: React.FC = () => {
  const {
    activeCompanion,
    userProfile,
    messages,
    aiStreamState,
    voiceStatus,
    handsFreeVoice,
    setHandsFreeVoice,
    lastVoiceExchange,
    switchCompanion,
    updateLanguage,
    startVoiceListening,
    stopVoiceListening,
    stopVoiceSpeaking,
    speakAloud,
    sendChatMessage,
  } = useWorkspace();

  const [fallbackText, setFallbackText] = useState("");
  const currentLang = userProfile?.preferredLanguage || "en-US";
  const accent = companionAccentColor(activeCompanion.id);
  const recentMessages = messages.slice(-6);

  return (
    <div className="h-full overflow-y-auto px-4 md:px-6 py-4 space-y-5 flex flex-col items-center">
      <div className="w-full max-w-2xl space-y-4">
        <GlassCard accentColor={accent} className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="font-display text-lg font-bold text-[#F8FAFC]">Live Voice Mode</h2>
              <p className="text-xs text-[#A3B3C9]">
                Hands-free conversational loop · speaks back &amp; listens automatically in English, Bangla, or Banglish
              </p>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setHandsFreeVoice(!handsFreeVoice)}
                className={`inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1 font-mono-label text-[10px] border cursor-pointer ${
                  handsFreeVoice
                    ? "bg-[#10B981]/20 border-[#10B981] text-[#10B981]"
                    : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                <Radio className="w-3 h-3" />
                {handsFreeVoice ? "HANDS-FREE LOOP ON" : "SINGLE TURN"}
              </button>
              <button
                type="button"
                onClick={() =>
                  speakAloud(
                    currentLang.startsWith("bn")
                      ? `হ্যালো! আমি ${activeCompanion.name}, আপনার সাথে কথা বলতে এবং কাজ করতে প্রস্তুত।`
                      : `Hello! I'm ${activeCompanion.name}, ready to talk and help with your workspace.`,
                    currentLang,
                    false
                  )
                }
                className="font-mono-label text-[10px] rounded-lg px-2.5 py-1 bg-[#0D1424] border border-[#2B3B5E] text-[#38BDF8] hover:border-[#38BDF8] cursor-pointer"
              >
                TEST VOICE
              </button>
            </div>
          </div>

          <div className="flex flex-wrap gap-2">
            {VOICE_LANGUAGES.map((lang) => (
              <button
                key={lang.tag}
                type="button"
                onClick={() => updateLanguage(lang.tag)}
                className={`rounded-xl px-3 py-1.5 text-xs font-semibold border transition-colors cursor-pointer ${
                  currentLang === lang.tag
                    ? "bg-[#38BDF8]/25 border-[#38BDF8] text-[#F8FAFC]"
                    : "bg-[#0D1424] border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
                }`}
              >
                {lang.label}
              </button>
            ))}
          </div>
        </GlassCard>

        <div className="flex flex-col items-center py-2">
          <CompanionAvatarStage
            companion={activeCompanion}
            emotion={aiStreamState.emotion}
            isSpeaking={voiceStatus.speaking}
            isListening={voiceStatus.listening}
            size={136}
            onSwitchCompanion={switchCompanion}
          />
        </div>

        <GlassCard accentColor={voiceStatus.listening ? "#38BDF8" : "#2B3B5E"} className="space-y-2">
          <div className="flex items-center justify-between">
            <span className="font-mono-label text-[11px] text-[#38BDF8]">
              {voiceStatus.listening
                ? "LISTENING..."
                : voiceStatus.speaking
                  ? `${activeCompanion.name.toUpperCase()} SPEAKING...`
                  : aiStreamState.isStreaming
                    ? "THINKING & STREAMING..."
                    : "STANDBY"}
            </span>
            <span className="font-mono-label text-[10px] text-[#64748B]">{currentLang}</span>
          </div>

          {voiceStatus.partialTranscript && (
            <div className="rounded-xl bg-[#04070E] border border-[#38BDF8]/40 p-2.5 text-xs text-[#A3B3C9]">
              <span className="text-[#38BDF8] font-semibold">You: </span>
              {voiceStatus.partialTranscript}
            </div>
          )}

          {aiStreamState.streamingText && (
            <div className="rounded-xl bg-[#04070E] border border-[#8B5CF6]/40 p-2.5 text-sm text-[#F8FAFC] whitespace-pre-wrap">
              {aiStreamState.streamingText}
            </div>
          )}

          {!aiStreamState.streamingText && lastVoiceExchange && (
            <div className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-2.5 space-y-1 text-xs">
              <div className="text-[#A3B3C9]">
                <span className="text-[#38BDF8] font-semibold">You: </span>
                {lastVoiceExchange.userText}
              </div>
              <div className="text-[#F8FAFC] leading-relaxed">
                <span className="font-semibold" style={{ color: accent }}>
                  {activeCompanion.name}:{" "}
                </span>
                {lastVoiceExchange.replyText}
              </div>
            </div>
          )}

          {voiceStatus.error && (
            <div className="rounded-xl bg-[#EF4444]/15 border border-[#EF4444]/45 p-2.5 text-xs text-[#FCA5A5]">
              {voiceStatus.error}
            </div>
          )}
        </GlassCard>

        <div className="flex flex-col items-center gap-3">
          <button
            type="button"
            onClick={() =>
              voiceStatus.listening ? stopVoiceListening() : startVoiceListening(currentLang)
            }
            className={`w-20 h-20 rounded-full flex items-center justify-center transition-all shadow-xl cursor-pointer ${
              voiceStatus.listening
                ? "bg-[#F43F5E] text-white scale-105 ring-4 ring-[#F43F5E]/35"
                : "bg-[#38BDF8] text-[#04070E] hover:brightness-110 ring-4 ring-[#38BDF8]/25"
            }`}
            title={voiceStatus.listening ? "Stop Listening" : "Tap to Speak"}
          >
            {voiceStatus.listening ? <MicOff className="w-8 h-8" /> : <Mic className="w-8 h-8" />}
          </button>
          <span className="text-xs text-[#A3B3C9] text-center">
            {voiceStatus.listening
              ? "Listening — tap orb to stop"
              : voiceStatus.recognitionAvailable
                ? "Tap orb to talk — replies automatically in voice"
                : "Speech recognition unavailable in this browser — type a spoken prompt below"}
          </span>

          {voiceStatus.speaking && (
            <button
              type="button"
              onClick={stopVoiceSpeaking}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#EF4444]/20 border border-[#EF4444] px-4 py-2 text-xs font-semibold text-[#FCA5A5] cursor-pointer"
            >
              <VolumeX className="w-4 h-4" />
              Stop Voice
            </button>
          )}
        </div>

        <GlassCard accentColor="#2B3B5E" className="space-y-3">
          <div className="flex items-center gap-2 text-xs font-semibold text-[#A3B3C9]">
            <Volume2 className="w-4 h-4 text-[#38BDF8]" />
            Quick Spoken Prompts &amp; Text-to-Voice
          </div>

          <div className="flex flex-wrap gap-1.5">
            {VOICE_QUICK_PHRASES.map((phrase) => (
              <button
                key={phrase}
                type="button"
                disabled={aiStreamState.isStreaming}
                onClick={() =>
                  void sendChatMessage({ userText: phrase, speakAloud: true, voiceMode: true })
                }
                className="rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-2.5 py-1 text-[11px] text-[#38BDF8] hover:border-[#38BDF8] cursor-pointer"
              >
                {phrase}
              </button>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              const clean = fallbackText.trim();
              if (!clean) return;
              setFallbackText("");
              void sendChatMessage({ userText: clean, speakAloud: true, voiceMode: true });
            }}
            className="flex gap-2"
          >
            <input
              type="text"
              value={fallbackText}
              onChange={(e) => setFallbackText(e.target.value)}
              placeholder={`Ask ${activeCompanion.name} in English or Banglish...`}
              className="flex-1 rounded-xl bg-[#04070E] border border-[#2B3B5E] px-3 py-2 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />
            <button
              type="submit"
              disabled={aiStreamState.isStreaming || !fallbackText.trim()}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#38BDF8] px-4 py-2 text-xs font-bold text-[#04070E] disabled:opacity-45 cursor-pointer"
            >
              {aiStreamState.isStreaming ? (
                <RefreshCw className="w-3.5 h-3.5 animate-spin" />
              ) : (
                <Volume2 className="w-3.5 h-3.5" />
              )}
              Speak
            </button>
          </form>
        </GlassCard>

        {recentMessages.length > 0 && (
          <GlassCard accentColor="#2B3B5E" className="space-y-2">
            <SectionHeader
              title="Recent Voice Conversation"
              subtitle="Tap speaker icon on any reply to hear it again"
            />
            <div className="space-y-2 max-h-60 overflow-y-auto pr-1">
              {recentMessages.map((msg) => {
                const isUser = msg.role === "user";
                return (
                  <div
                    key={msg.id}
                    className="rounded-xl bg-[#04070E] border border-[#2B3B5E] p-2.5 text-xs flex items-start justify-between gap-2"
                  >
                    <div className="min-w-0">
                      <span
                        className="font-mono-label text-[10px]"
                        style={{ color: isUser ? "#38BDF8" : accent }}
                      >
                        {isUser ? "YOU" : msg.companionId.toUpperCase()}
                      </span>
                      <p className="text-[#F8FAFC] mt-0.5 whitespace-pre-wrap">{msg.content}</p>
                    </div>
                    {!isUser && (
                      <button
                        type="button"
                        onClick={() => speakAloud(msg.content)}
                        className="p-1.5 rounded-lg text-[#38BDF8] hover:bg-[#131D33] shrink-0 cursor-pointer"
                        title="Replay aloud"
                      >
                        <Volume2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          </GlassCard>
        )}
      </div>
    </div>
  );
};
