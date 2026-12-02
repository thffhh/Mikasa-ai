import React, { useEffect, useRef, useState } from "react";
import {
  ExternalLink,
  Maximize2,
  Minimize2,
  Music,
  Pause,
  PictureInPicture2,
  Play,
  Square,
  Video,
  X,
} from "lucide-react";
import { useMediaPlayback } from "../context/MediaPlaybackContext";
import type { RouteId } from "../types/models";

interface PersistentMediaDockProps {
  currentRoute: RouteId;
  onNavigate: (route: RouteId) => void;
}

export const PersistentMediaDock: React.FC<PersistentMediaDockProps> = ({
  currentRoute,
  onNavigate,
}) => {
  const {
    status,
    youtube,
    dockMode,
    setDockMode,
    youtubeSlotRect,
    attachVideoHost,
    togglePlayPause,
    stopPlayback,
    requestPictureInPicture,
    stopYouTube,
  } = useMediaPlayback();

  const miniVideoHostRef = useRef<HTMLDivElement | null>(null);
  const [pos, setPos] = useState<{ x: number; y: number }>(() => {
    if (typeof window === "undefined") return { x: 16, y: 360 };
    return {
      x: 16,
      y: Math.max(72, window.innerHeight - 280),
    };
  });

  const dragRef = useRef<{
    dragging: boolean;
    startX: number;
    startY: number;
    origX: number;
    origY: number;
  }>({ dragging: false, startX: 0, startY: 0, origX: 0, origY: 0 });

  const showingMediaFloat = status.active && currentRoute !== "media" && dockMode === "floating";
  const showingYouTubeFloat =
    youtube.active && currentRoute !== "youtube" && dockMode === "floating";

  // Attach persistent HTML5 video element when floating mini video overlay is shown
  useEffect(() => {
    if (currentRoute === "media") return; // Media3PlayerScreen manages its own inline host
    if (showingMediaFloat && miniVideoHostRef.current) {
      attachVideoHost(miniVideoHostRef.current);
      return () => {
        attachVideoHost(null);
      };
    } else {
      attachVideoHost(null);
    }
    return undefined;
  }, [attachVideoHost, currentRoute, showingMediaFloat]);

  const startDrag = (e: React.PointerEvent<HTMLDivElement>) => {
    if ((e.target as HTMLElement).closest("button")) return;
    e.currentTarget.setPointerCapture(e.pointerId);
    dragRef.current = {
      dragging: true,
      startX: e.clientX,
      startY: e.clientY,
      origX: pos.x,
      origY: pos.y,
    };
  };

  const moveDrag = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragRef.current.dragging) return;
    const maxX = Math.max(12, window.innerWidth - 320);
    const maxY = Math.max(12, window.innerHeight - 230);
    setPos({
      x: Math.min(maxX, Math.max(12, dragRef.current.origX + (e.clientX - dragRef.current.startX))),
      y: Math.min(maxY, Math.max(12, dragRef.current.origY + (e.clientY - dragRef.current.startY))),
    });
  };

  const endDrag = () => {
    dragRef.current.dragging = false;
  };

  // Compute YouTube single persistent iframe geometry without EVER unmounting the iframe!
  const ytInline = currentRoute === "youtube" && youtubeSlotRect !== null;
  const ytFrameStyle: React.CSSProperties = ytInline
    ? {
        position: "fixed",
        left: youtubeSlotRect.left,
        top: youtubeSlotRect.top,
        width: youtubeSlotRect.width,
        height: youtubeSlotRect.height,
        zIndex: 25,
        borderRadius: 14,
      }
    : showingYouTubeFloat
      ? {
          position: "fixed",
          left: pos.x + 1,
          top: pos.y + 37,
          width: 302,
          height: 170,
          zIndex: 39,
        }
      : {
          position: "fixed",
          left: 2,
          bottom: 2,
          width: 2,
          height: 2,
          opacity: 0.01,
          pointerEvents: "none",
          zIndex: 0,
        };

  return (
    <>
      {/* Single Persistent YouTube Iframe (never unmounts when changing screens/overlays) */}
      {youtube.active && youtube.embedUrl && (
        <iframe
          key="persistent-youtube-player"
          title={`YouTube player: ${youtube.title}`}
          src={youtube.embedUrl}
          style={ytFrameStyle}
          className="border-0 bg-black"
          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
          allowFullScreen
        />
      )}

      {/* Draggable Floating Mini Video Overlay for Media3 when working on other routes */}
      {showingMediaFloat && (
        <div
          style={{ left: pos.x, top: pos.y, width: 304, touchAction: "none" }}
          className="fixed z-30 rounded-2xl bg-[#0D1424]/95 border border-[#38BDF8]/70 shadow-2xl overflow-hidden"
        >
          <div
            onPointerDown={startDrag}
            onPointerMove={moveDrag}
            onPointerUp={endDrag}
            className="h-9 px-2.5 bg-[#131D33] border-b border-[#2B3B5E] flex items-center justify-between gap-2 cursor-grab active:cursor-grabbing select-none"
          >
            <div className="flex items-center gap-1.5 min-w-0">
              <Video className="w-3.5 h-3.5 text-[#38BDF8] shrink-0" />
              <span className="text-[11px] font-semibold text-[#F8FAFC] truncate">
                {status.title}
              </span>
            </div>
            <div className="flex items-center gap-1 shrink-0">
              <button
                type="button"
                onClick={() => void requestPictureInPicture()}
                title="Browser Picture-in-Picture"
                className="p-1 rounded text-[#A3B3C9] hover:text-[#38BDF8] cursor-pointer"
              >
                <PictureInPicture2 className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => onNavigate("media")}
                title="Expand in Media Engine"
                className="p-1 rounded text-[#A3B3C9] hover:text-[#38BDF8] cursor-pointer"
              >
                <Maximize2 className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => setDockMode("background")}
                title="Keep playing in background bar"
                className="p-1 rounded text-[#A3B3C9] hover:text-[#10B981] cursor-pointer"
              >
                <Minimize2 className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={stopPlayback}
                title="Stop video"
                className="p-1 rounded text-[#A3B3C9] hover:text-[#EF4444] cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
          <div ref={miniVideoHostRef} className="w-full h-[170px] bg-black" />
        </div>
      )}

      {/* Draggable Floating Shell for Persistent YouTube iframe when navigating away from YouTube */}
      {showingYouTubeFloat && !showingMediaFloat && (
        <div
          style={{ left: pos.x, top: pos.y, width: 304, height: 210, touchAction: "none" }}
          className="fixed z-30 rounded-2xl bg-[#0D1424]/95 border border-[#F43F5E]/70 shadow-2xl overflow-hidden pointer-events-auto"
        >
          <div
            onPointerDown={startDrag}
            onPointerMove={moveDrag}
            onPointerUp={endDrag}
            className="h-9 px-2.5 bg-[#131D33] border-b border-[#2B3B5E] flex items-center justify-between gap-2 cursor-grab active:cursor-grabbing select-none"
          >
            <div className="flex items-center gap-1.5 min-w-0">
              <Play className="w-3.5 h-3.5 text-[#F43F5E] shrink-0" />
              <span className="text-[11px] font-semibold text-[#F8FAFC] truncate">
                YouTube · {youtube.title}
              </span>
            </div>
            <div className="flex items-center gap-1 shrink-0">
              <button
                type="button"
                onClick={() => onNavigate("youtube")}
                title="Open YouTube Workspace"
                className="p-1 rounded text-[#A3B3C9] hover:text-[#38BDF8] cursor-pointer"
              >
                <ExternalLink className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => setDockMode("background")}
                title="Keep playing in background"
                className="p-1 rounded text-[#A3B3C9] hover:text-[#10B981] cursor-pointer"
              >
                <Minimize2 className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={stopYouTube}
                title="Close YouTube background playback"
                className="p-1 rounded text-[#A3B3C9] hover:text-[#EF4444] cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Background Media Control Bar (when minimized to background audio mode) */}
      {dockMode === "background" &&
        ((status.active && currentRoute !== "media") ||
          (youtube.active && currentRoute !== "youtube")) && (
          <div className="shrink-0 bg-[#131D33]/95 border-t border-[#2B3B5E] px-4 py-2 flex items-center gap-3 z-20">
            <button
              type="button"
              onClick={() => setDockMode("floating")}
              className="flex-1 flex items-center gap-2.5 min-w-0 text-left cursor-pointer"
              title="Tap to bring floating mini video back"
            >
              <Music className="w-4 h-4 text-[#10B981] shrink-0" />
              <div className="min-w-0">
                <div className="text-xs font-semibold text-[#F8FAFC] truncate">
                  {status.active ? status.title : `YouTube: ${youtube.title}`}
                </div>
                <div className="font-mono-label text-[10px] text-[#10B981]">
                  {status.active
                    ? status.isPlaying
                      ? "Playing in background · Tap to show video"
                      : "Paused · Tap to show video"
                    : "YouTube playing in background · Tap to show"}
                </div>
              </div>
            </button>

            <button
              type="button"
              onClick={() => setDockMode("floating")}
              className="rounded-xl bg-[#0D1424] border border-[#2B3B5E] px-2.5 py-1.5 text-[11px] font-semibold text-[#38BDF8] cursor-pointer"
            >
              Show Video
            </button>

            {status.active ? (
              <>
                <button
                  type="button"
                  onClick={togglePlayPause}
                  className="p-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] text-[#38BDF8] cursor-pointer"
                  aria-label={status.isPlaying ? "Pause media" : "Play media"}
                >
                  {status.isPlaying ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                </button>
                <button
                  type="button"
                  onClick={stopPlayback}
                  className="p-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] text-[#EF4444] cursor-pointer"
                  aria-label="Stop media"
                >
                  <Square className="w-4 h-4" />
                </button>
              </>
            ) : (
              <button
                type="button"
                onClick={stopYouTube}
                className="p-2 rounded-xl bg-[#0D1424] border border-[#2B3B5E] text-[#EF4444] cursor-pointer"
                aria-label="Stop YouTube"
              >
                <Square className="w-4 h-4" />
              </button>
            )}
          </div>
        )}
    </>
  );
};
