import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from "react";

export interface BackgroundMediaStatus {
  active: boolean;
  isPlaying: boolean;
  title: string;
  uri: string;
  sourceType: "MEDIA3_LOCAL" | "MEDIA3_REMOTE";
  playbackRate: number;
  error: string | null;
}

export interface PersistentYouTubeStatus {
  active: boolean;
  title: string;
  query: string;
  embedUrl: string;
}

export interface SlotRect {
  left: number;
  top: number;
  width: number;
  height: number;
}

export type DockDisplayMode = "floating" | "background";

interface MediaPlaybackContextValue {
  status: BackgroundMediaStatus;
  youtube: PersistentYouTubeStatus;
  dockMode: DockDisplayMode;
  setDockMode: (mode: DockDisplayMode) => void;
  youtubeSlotRect: SlotRect | null;
  setYouTubeSlotRect: (rect: SlotRect | null) => void;
  playMedia: (uri: string, title: string, sourceType: "MEDIA3_LOCAL" | "MEDIA3_REMOTE") => void;
  togglePlayPause: () => void;
  stopPlayback: () => void;
  setPlaybackRate: (rate: number) => void;
  attachVideoHost: (host: HTMLDivElement | null) => void;
  requestPictureInPicture: () => Promise<void>;
  clearError: () => void;
  playYouTube: (embedUrl: string, title: string, query: string) => void;
  stopYouTube: () => void;
}

const DEFAULT_SAMPLE_URI =
  "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4";
const DEFAULT_SAMPLE_TITLE = "Sample Authorized Stream (For Bigger Blazes)";

const MediaPlaybackContext = createContext<MediaPlaybackContextValue | null>(null);

export const MediaPlaybackProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const keepaliveDockRef = useRef<HTMLDivElement | null>(null);
  const videoElRef = useRef<HTMLVideoElement | null>(null);
  const activeHostRef = useRef<HTMLDivElement | null>(null);
  const statusRef = useRef<BackgroundMediaStatus | null>(null);

  const [dockMode, setDockMode] = useState<DockDisplayMode>("floating");
  const [youtubeSlotRect, setYouTubeSlotRect] = useState<SlotRect | null>(null);

  const [status, setStatus] = useState<BackgroundMediaStatus>({
    active: false,
    isPlaying: false,
    title: DEFAULT_SAMPLE_TITLE,
    uri: DEFAULT_SAMPLE_URI,
    sourceType: "MEDIA3_REMOTE",
    playbackRate: 1.0,
    error: null,
  });

  const [youtube, setYoutube] = useState<PersistentYouTubeStatus>({
    active: false,
    title: "lofi coding focus",
    query: "lofi coding focus",
    embedUrl: "",
  });

  useEffect(() => {
    statusRef.current = status;
  }, [status]);

  useEffect(() => {
    const video = document.createElement("video");
    video.controls = true;
    video.playsInline = true;
    video.preload = "metadata";
    video.src = DEFAULT_SAMPLE_URI;
    video.className = "w-full h-full object-contain bg-black";
    videoElRef.current = video;

    const onPlay = () => {
      setStatus((prev) => ({ ...prev, active: true, isPlaying: true, error: null }));
    };
    const onPause = () => {
      // Ignore transient pause caused strictly by DOM reparenting if document still hidden?
      // Real user pause or natural end updates state normally:
      setStatus((prev) => ({ ...prev, isPlaying: false }));
    };
    const onEnded = () => {
      setStatus((prev) => ({ ...prev, isPlaying: false }));
    };
    const onError = () => {
      setStatus((prev) => ({
        ...prev,
        isPlaying: false,
        error: "Playback failed. Check stream URL, CORS headers, or media format.",
      }));
    };

    video.addEventListener("play", onPlay);
    video.addEventListener("pause", onPause);
    video.addEventListener("ended", onEnded);
    video.addEventListener("error", onError);

    if (keepaliveDockRef.current) {
      keepaliveDockRef.current.appendChild(video);
    }

    return () => {
      video.removeEventListener("play", onPlay);
      video.removeEventListener("pause", onPause);
      video.removeEventListener("ended", onEnded);
      video.removeEventListener("error", onError);
      video.pause();
      video.removeAttribute("src");
      video.load();
      video.remove();
      videoElRef.current = null;
    };
  }, []);

  const attachVideoHost = useCallback((host: HTMLDivElement | null) => {
    const video = videoElRef.current;
    if (!video) return;
    const wasPlaying = !video.paused || Boolean(statusRef.current?.isPlaying);
    const target = host || keepaliveDockRef.current;
    activeHostRef.current = host;

    if (target && video.parentElement !== target) {
      target.appendChild(video);
      // Browsers sometimes pause an HTMLVideoElement during DOM reparenting; resume seamlessly
      if (wasPlaying && video.paused) {
        window.setTimeout(() => {
          if (video.paused) {
            void video.play().catch(() => {
              // ignore browser restriction
            });
          }
        }, 0);
      }
    }
  }, []);

  const playMedia = useCallback(
    (uri: string, title: string, sourceType: "MEDIA3_LOCAL" | "MEDIA3_REMOTE") => {
      const video = videoElRef.current;
      if (!video) return;
      setStatus((prev) => ({
        ...prev,
        active: true,
        title,
        uri,
        sourceType,
        error: null,
      }));
      if (video.src !== uri) {
        video.src = uri;
        video.load();
      }
      video.playbackRate = status.playbackRate;
      video.play().catch((err: unknown) => {
        setStatus((prev) => ({
          ...prev,
          isPlaying: false,
          error:
            err instanceof Error
              ? err.message
              : "Browser blocked autoplay. Press Play in the player.",
        }));
      });
    },
    [status.playbackRate]
  );

  const togglePlayPause = useCallback(() => {
    const video = videoElRef.current;
    if (!video) return;
    if (!video.paused) {
      video.pause();
    } else {
      setStatus((prev) => ({ ...prev, active: true, error: null }));
      video.play().catch((err: unknown) => {
        setStatus((prev) => ({
          ...prev,
          error: err instanceof Error ? err.message : "Unable to resume playback.",
        }));
      });
    }
  }, []);

  const stopPlayback = useCallback(() => {
    const video = videoElRef.current;
    if (video) {
      video.pause();
      video.currentTime = 0;
    }
    setStatus((prev) => ({
      ...prev,
      active: false,
      isPlaying: false,
      error: null,
    }));
  }, []);

  const setPlaybackRate = useCallback((rate: number) => {
    const video = videoElRef.current;
    if (video) {
      video.playbackRate = rate;
    }
    setStatus((prev) => ({ ...prev, playbackRate: rate }));
  }, []);

  const requestPictureInPicture = useCallback(async () => {
    const video = videoElRef.current;
    if (!video) return;
    try {
      if (document.pictureInPictureElement) {
        await document.exitPictureInPicture();
      } else if (document.pictureInPictureEnabled && video.requestPictureInPicture) {
        await video.requestPictureInPicture();
      }
    } catch {
      // ignore if PiP unavailable for audio-only or browser policy
    }
  }, []);

  const clearError = useCallback(() => {
    setStatus((prev) => ({ ...prev, error: null }));
  }, []);

  const playYouTube = useCallback((embedUrl: string, title: string, query: string) => {
    setYoutube({
      active: true,
      title,
      query,
      embedUrl,
    });
  }, []);

  const stopYouTube = useCallback(() => {
    setYoutube((prev) => ({
      ...prev,
      active: false,
      embedUrl: "",
    }));
  }, []);

  return (
    <MediaPlaybackContext.Provider
      value={{
        status,
        youtube,
        dockMode,
        setDockMode,
        youtubeSlotRect,
        setYouTubeSlotRect,
        playMedia,
        togglePlayPause,
        stopPlayback,
        setPlaybackRate,
        attachVideoHost,
        requestPictureInPicture,
        clearError,
        playYouTube,
        stopYouTube,
      }}
    >
      {children}
      {/* Keepalive container stays inside viewport (2x2px near-transparent) so browsers never suspend background video */}
      <div
        ref={keepaliveDockRef}
        aria-hidden="true"
        className="fixed bottom-0 left-0 w-0.5 h-0.5 opacity-[0.01] pointer-events-none overflow-hidden z-0"
      />
    </MediaPlaybackContext.Provider>
  );
};

export function useMediaPlayback(): MediaPlaybackContextValue {
  const ctx = useContext(MediaPlaybackContext);
  if (!ctx) throw new Error("useMediaPlayback must be used inside MediaPlaybackProvider");
  return ctx;
}
