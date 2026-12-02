import React, { useEffect, useRef, useState } from "react";
import {
  BookmarkPlus,
  Image as ImageIcon,
  MessageSquarePlus,
  Mic,
  MicOff,
  Send,
  Sparkles,
  Trash2,
  Volume2,
  VolumeX,
} from "lucide-react";
import {
  CosmicBackdrop,
  EmptyStateCard,
  GlassCard,
  companionAccentColor,
  companionAvatarPath,
} from "../components/MikasaComponents";
import { useWorkspace } from "../context/WorkspaceContext";

export const ChatScreen: React.FC = () => {
  const {
    activeCompanion,
    conversations,
    activeConversationId,
    messages,
    aiStreamState,
    voiceStatus,
    autoSpeakChat,
    setAutoSpeakChat,
    switchCompanion,
    selectConversation,
    startNewConversation,
    deleteConversation,
    sendChatMessage,
    speakAloud,
    stopVoiceSpeaking,
    startVoiceListening,
    stopVoiceListening,
    addMemory,
    reportBanner,
  } = useWorkspace();

  const [inputText, setInputText] = useState("");
  const [selectedImage, setSelectedImage] = useState<{
    dataUrl: string;
    base64: string;
    mimeType: string;
    name: string;
  } | null>(null);

  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const feedEndRef = useRef<HTMLDivElement | null>(null);

  const activeAccent = companionAccentColor(activeCompanion.id);
  const starterPrompts = [
    "Check my battery, RAM & storage",
    "Open a Virtual Browser window",
    "Create task: Review workspace architecture",
    "Search TypeScript React tutorials on YouTube",
  ];

  useEffect(() => {
    feedEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages.length, aiStreamState.streamingText]);

  const handleImagePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    if (!file.type.startsWith("image/")) {
      reportBanner("Please select a valid image file.");
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = typeof reader.result === "string" ? reader.result : "";
      const commaIdx = dataUrl.indexOf(",");
      if (commaIdx === -1) return;
      const base64 = dataUrl.slice(commaIdx + 1);
      setSelectedImage({
        dataUrl,
        base64,
        mimeType: file.type || "image/jpeg",
        name: file.name,
      });
    };
    reader.readAsDataURL(file);
  };

  const handleSend = () => {
    if (aiStreamState.isStreaming) return;
    if (!inputText.trim() && !selectedImage) return;
    const text = inputText;
    const img = selectedImage;
    setInputText("");
    setSelectedImage(null);
    void sendChatMessage({
      userText: text,
      attachmentDataUrl: img?.dataUrl || null,
      attachmentBase64: img?.base64 || null,
      attachmentMimeType: img?.mimeType || null,
      attachmentLabel: img ? img.name : null,
      speakAloud: autoSpeakChat,
      voiceMode: autoSpeakChat,
    });
  };

  return (
    <CosmicBackdrop accentColor={activeAccent} className="flex flex-col h-full">
      {/* Companion Header + Switcher */}
      <div
        className="shrink-0 bg-[#131D33]/95 px-4 py-3"
        style={{ borderBottom: `1px solid ${activeAccent}59` }}
      >
        <div className="mx-auto max-w-4xl space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <img
                src={companionAvatarPath(activeCompanion.id)}
                alt={activeCompanion.name}
                className="w-11 h-11 rounded-full object-cover"
                style={{ border: `2px solid ${activeAccent}` }}
              />
              <div>
                <div className="text-base font-semibold text-[#F8FAFC]">
                  {activeCompanion.name}
                </div>
                <div className="flex items-center gap-1.5">
                  <span className="w-1.5 h-1.5 rounded-full bg-[#10B981]" />
                  <span
                    className="font-mono-label text-[10px]"
                    style={{ color: activeAccent }}
                  >
                    {aiStreamState.emotion} · {activeCompanion.gender}
                  </span>
                </div>
              </div>
            </div>

            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => switchCompanion("mikasa")}
                className={`rounded-full px-3 py-1.5 text-xs font-semibold transition-all cursor-pointer ${
                  activeCompanion.id !== "eren"
                    ? "bg-[#F43F5E]/25 border border-[#F43F5E] text-[#F8FAFC]"
                    : "bg-[#192642] border border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                Mikasa
              </button>
              <button
                type="button"
                onClick={() => switchCompanion("eren")}
                className={`rounded-full px-3 py-1.5 text-xs font-semibold transition-all cursor-pointer ${
                  activeCompanion.id === "eren"
                    ? "bg-[#38BDF8]/25 border border-[#38BDF8] text-[#F8FAFC]"
                    : "bg-[#192642] border border-[#2B3B5E] text-[#A3B3C9]"
                }`}
              >
                Eren
              </button>
              <button
                type="button"
                onClick={() => {
                  if (voiceStatus.speaking) stopVoiceSpeaking();
                  setAutoSpeakChat(!autoSpeakChat);
                }}
                title={autoSpeakChat ? "Voice replies ON" : "Enable automatic voice replies"}
                className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1.5 text-[11px] font-semibold border transition-all cursor-pointer ${
                  autoSpeakChat || voiceStatus.speaking
                    ? "bg-[#10B981]/20 border-[#10B981] text-[#10B981]"
                    : "bg-[#192642] border-[#2B3B5E] text-[#A3B3C9] hover:text-[#F8FAFC]"
                }`}
              >
                {voiceStatus.speaking ? (
                  <VolumeX className="w-3.5 h-3.5" />
                ) : (
                  <Volume2 className="w-3.5 h-3.5" />
                )}
                <span className="hidden sm:inline">
                  {voiceStatus.speaking ? "Stop" : autoSpeakChat ? "Voice On" : "Voice"}
                </span>
              </button>
              <button
                type="button"
                onClick={() => startNewConversation(false)}
                title="New chat"
                className="p-2 rounded-xl text-[#38BDF8] hover:bg-[#38BDF8]/15 transition-colors cursor-pointer"
              >
                <MessageSquarePlus className="w-5 h-5" />
              </button>
            </div>
          </div>

          {conversations.length > 0 && (
            <div className="flex items-center gap-2 overflow-x-auto pb-0.5">
              {conversations.map((conv) => {
                const selected = conv.id === activeConversationId;
                return (
                  <div
                    key={conv.id}
                    className={`inline-flex items-center gap-1 rounded-xl px-2.5 py-1 border shrink-0 ${
                      selected
                        ? "bg-[#38BDF8]/20 border-[#38BDF8] text-[#38BDF8]"
                        : "bg-[#080D1A] border-[#2B3B5E] text-[#A3B3C9]"
                    }`}
                  >
                    <button
                      type="button"
                      onClick={() => selectConversation(conv.id)}
                      className="font-mono-label text-[11px] max-w-[140px] truncate cursor-pointer"
                    >
                      {conv.title}
                    </button>
                    <button
                      type="button"
                      onClick={() => deleteConversation(conv.id)}
                      aria-label="Delete thread"
                      className="p-0.5 text-[#64748B] hover:text-[#F43F5E] cursor-pointer"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* Messages Feed */}
      <div className="flex-1 overflow-y-auto px-4 py-4">
        <div className="mx-auto max-w-4xl space-y-3">
          {messages.length === 0 && !aiStreamState.isStreaming && (
            <div className="space-y-4">
              <EmptyStateCard
                title={`Connected to ${activeCompanion.name}`}
                description="Ask anything, attach photos for visual Q&A, or trigger workspace & device tools naturally."
              />
              <div className="space-y-2">
                <div
                  className="font-mono-label text-[10px]"
                  style={{ color: activeAccent }}
                >
                  TRY A COMMAND
                </div>
                {starterPrompts.map((prompt) => (
                  <button
                    key={prompt}
                    type="button"
                    onClick={() => void sendChatMessage({ userText: prompt })}
                    className="w-full rounded-2xl bg-[#131D33]/85 px-4 py-3 flex items-center gap-2.5 text-left text-sm text-[#F8FAFC] hover:brightness-110 transition-all cursor-pointer"
                    style={{ border: `1px solid ${activeAccent}59` }}
                  >
                    <Sparkles className="w-4 h-4 shrink-0" style={{ color: activeAccent }} />
                    <span>{prompt}</span>
                  </button>
                ))}
              </div>
            </div>
          )}

          {messages.map((msg) => {
            const isUser = msg.role === "user";
            const accent = companionAccentColor(msg.companionId);
            return (
              <div
                key={msg.id}
                className={`flex ${isUser ? "justify-end" : "justify-start"}`}
              >
                <div
                  className={`max-w-[85%] sm:max-w-[75%] p-3.5 shadow-md ${
                    isUser
                      ? "bg-[#38BDF8]/15 rounded-2xl rounded-tr-sm"
                      : "bg-[#131D33]/95 rounded-2xl rounded-tl-sm"
                  }`}
                  style={{
                    border: `1px solid ${isUser ? "#38BDF8B3" : `${accent}B3`}`,
                  }}
                >
                  <div className="flex items-center justify-between gap-4">
                    <div className="flex items-center gap-1.5">
                      {!isUser && (
                        <img
                          src={companionAvatarPath(msg.companionId)}
                          alt=""
                          className="w-4 h-4 rounded-full object-cover"
                        />
                      )}
                      <span
                        className="font-mono-label text-[10px]"
                        style={{ color: isUser ? "#38BDF8" : accent }}
                      >
                        {isUser
                          ? "You"
                          : msg.companionId.charAt(0).toUpperCase() + msg.companionId.slice(1)}
                      </span>
                    </div>

                    {!isUser && (
                      <div className="flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() => speakAloud(msg.content)}
                          title="Read aloud"
                          className="p-1 text-[#A3B3C9] hover:text-[#38BDF8] cursor-pointer"
                        >
                          <Volume2 className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            addMemory(
                              msg.companionId,
                              msg.content.slice(0, 40),
                              msg.content,
                              "Chat Highlight"
                            )
                          }
                          title="Save to memory"
                          className="p-1 text-[#A3B3C9] hover:text-[#F43F5E] cursor-pointer"
                        >
                          <BookmarkPlus className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    )}
                  </div>

                  {msg.attachmentDataUrl && (
                    <img
                      src={msg.attachmentDataUrl}
                      alt="Attachment"
                      className="mt-2 max-h-48 rounded-xl object-cover border border-[#2B3B5E]"
                    />
                  )}
                  {msg.attachmentLabel && (
                    <div className="mt-1 font-mono-label text-[10px] text-[#38BDF8]">
                      [Attached: {msg.attachmentLabel}]
                    </div>
                  )}
                  <div className="mt-1.5 text-sm text-[#F8FAFC] whitespace-pre-wrap leading-relaxed">
                    {msg.content}
                  </div>
                </div>
              </div>
            );
          })}

          {aiStreamState.isStreaming && (
            <div className="flex justify-start">
              <GlassCard accentColor={activeAccent} className="max-w-[85%] sm:max-w-[75%]">
                <div className="flex items-center gap-2">
                  <span
                    className="w-3.5 h-3.5 rounded-full border-2 border-t-transparent animate-spin"
                    style={{ borderColor: activeAccent, borderTopColor: "transparent" }}
                  />
                  <span
                    className="font-mono-label text-[11px]"
                    style={{ color: activeAccent }}
                  >
                    {activeCompanion.name} is composing...
                  </span>
                </div>
                {aiStreamState.streamingText && (
                  <div className="mt-2 text-sm text-[#F8FAFC] whitespace-pre-wrap leading-relaxed">
                    {aiStreamState.streamingText}
                  </div>
                )}
              </GlassCard>
            </div>
          )}

          {aiStreamState.errorMessage && (
            <GlassCard accentColor="#F43F5E">
              <div className="font-mono-label text-[11px] text-[#F43F5E]">AI Error</div>
              <p className="mt-1 text-xs text-[#F8FAFC]">{aiStreamState.errorMessage}</p>
            </GlassCard>
          )}
          <div ref={feedEndRef} />
        </div>
      </div>

      {/* Floating Composer Dock */}
      <div className="shrink-0 rounded-t-[22px] bg-[#131D33]/96 border-t border-[#2B3B5E] px-4 py-3">
        <div className="mx-auto max-w-4xl space-y-2">
          {selectedImage && (
            <div className="flex items-center gap-2.5 pb-1">
              <img
                src={selectedImage.dataUrl}
                alt="Selected preview"
                className="w-12 h-12 rounded-xl object-cover border border-[#38BDF8]"
              />
              <div className="flex-1 text-xs text-[#38BDF8] truncate">
                Image ready for Gemini analysis ({selectedImage.name})
              </div>
              <button
                type="button"
                onClick={() => setSelectedImage(null)}
                className="p-1.5 text-[#A3B3C9] hover:text-[#F43F5E] cursor-pointer"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
          )}

          <div className="flex items-center gap-2">
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*"
              onChange={handleImagePick}
              className="hidden"
            />
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              aria-label="Pick photo"
              className="w-12 h-12 rounded-full bg-[#192642] border border-[#2B3B5E] flex items-center justify-center text-[#38BDF8] hover:border-[#38BDF8] transition-colors cursor-pointer shrink-0"
            >
              <ImageIcon className="w-5 h-5" />
            </button>

            <input
              type="text"
              value={inputText}
              onChange={(e) => setInputText(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter" && !e.shiftKey) {
                  e.preventDefault();
                  handleSend();
                }
              }}
              placeholder={
                voiceStatus.listening
                  ? voiceStatus.partialTranscript || "Listening... speak now"
                  : `Message or speak to ${activeCompanion.name}...`
              }
              className="flex-1 h-12 rounded-2xl bg-[#080D1A] border border-[#2B3B5E] px-4 text-sm text-[#F8FAFC] placeholder-[#64748B] focus:outline-none focus:border-[#38BDF8]"
            />

            <button
              type="button"
              onClick={() =>
                voiceStatus.listening ? stopVoiceListening() : startVoiceListening()
              }
              aria-label={voiceStatus.listening ? "Stop voice input" : "Speak voice message"}
              title={voiceStatus.listening ? "Stop Listening" : "Speak with Voice"}
              className={`w-12 h-12 rounded-full flex items-center justify-center transition-all cursor-pointer shrink-0 border ${
                voiceStatus.listening
                  ? "bg-[#F43F5E] border-[#F43F5E] text-white animate-pulse"
                  : "bg-[#192642] border-[#2B3B5E] text-[#38BDF8] hover:border-[#38BDF8]"
              }`}
            >
              {voiceStatus.listening ? <MicOff className="w-5 h-5" /> : <Mic className="w-5 h-5" />}
            </button>

            <button
              type="button"
              disabled={aiStreamState.isStreaming}
              onClick={handleSend}
              aria-label="Send"
              className="w-12 h-12 rounded-full flex items-center justify-center text-[#04070E] disabled:opacity-50 hover:brightness-110 transition-all cursor-pointer shrink-0"
              style={{ backgroundColor: activeAccent }}
            >
              <Send className="w-5 h-5" />
            </button>
          </div>
        </div>
      </div>
    </CosmicBackdrop>
  );
};
