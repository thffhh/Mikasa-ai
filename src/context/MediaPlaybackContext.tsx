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

interface MediaPlaybackContextValue {
  status: BackgroundMediaStatus;
  playMedia: (uri: string, title: string, sourceType: "MEDIA3_LOCAL" | "MEDIA3_REMOTE") => void;
  togglePlayPause: () => void;
  stopPlayback: () => void;
  setPlaybackRate: (rate: number) => void;
  attachVideoHost: (host: HTMLDivElement | null) => void;
  clearError: () => void;
}

const DEFAULT_SAMPLE_URI =
  "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4";
const DEFAULT_SAMPLE_TITLE = "Sample Authorized Stream (For Bigger Blazes)";

const MediaPlaybackContext = createContext<MediaPlaybackContextValue | null>(null);

export const MediaPlaybackProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const hiddenDockRef = useRef<HTMLDivElement | null>(null);
  const videoElRef = useRef<HTMLVideoElement | null>(null);
  const activeHostRef = useRef<HTMLDivElement | null>(null);

  const [status, setStatus] = useState<BackgroundMediaStatus>({
    active: false,
    isPlaying: false,
    title: DEFAULT_SAMPLE_TITLE,
    uri: DEFAULT_SAMPLE_URI,
    sourceType: "MEDIA3_REMOTE",
    playbackRate: 1.0,
    error: null,
  });

  useEffect(() => {
    const video = document.createElement("video");
    video.controls = true;
    video.playsInline = true;
    video.preload = "metadata";
    video.src = DEFAULT_SAMPLE_URI;
    video.className = "w-full h-full object-contain bg-black rounded-xl";
    videoElRef.current = video;

    const onPlay = () => {
      setStatus((prev) => ({ ...prev, active: true, isPlaying: true, error: null }));
    };
    const onPause = () => {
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

    if (hiddenDockRef.current) {
      hiddenDockRef.current.appendChild(video);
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
    if (host) {
      activeHostRef.current = host;
      if (video.parentElement !== host) {
        host.appendChild(video);
      }
    } else {
      activeHostRef.current = null;
      if (hiddenDockRef.current && video.parentElement !== hiddenDockRef.current) {
        hiddenDockRef.current.appendChild(video);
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

  const clearError = useCallback(() => {
    setStatus((prev) => ({ ...prev, error: null }));
  }, []);

  return (
    <MediaPlaybackContext.Provider
      value={{
        status,
        playMedia,
        togglePlayPause,
        stopPlayback,
        setPlaybackRate,
        attachVideoHost,
        clearError,
      }}
    >
      {children}
      <div
        ref={hiddenDockRef}
        aria-hidden="true"
        className="fixed -left-[9999px] -top-[9999px] w-px h-px opacity-0 pointer-events-none overflow-hidden"
      />
    </MediaPlaybackContext.Provider>
  );
};

export function useMediaPlayback(): MediaPlaybackContextValue {
  const ctx = useContext(MediaPlaybackContext);
  if (!ctx) throw new Error("useMediaPlayback must be used inside MediaPlaybackProvider");
  return ctx;
}
