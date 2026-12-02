import type {
  CharacterProfile,
  CompanionEmotion,
  CompanionMemory,
  GitHubRepoResult,
  ParsedDeviceCommand,
} from "../types/models";

export async function parseNaturalCommand(userInput: string): Promise<ParsedDeviceCommand> {
  try {
    const res = await fetch("/api/ai/parse-command", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ userInput }),
    });
    if (!res.ok) {
      return {
        toolName: "none",
        targetAppOrQuery: "",
        recipient: "",
        messageBody: "",
        companionTarget: "",
        requiresConfirmation: false,
        summary: "",
      };
    }
    return (await res.json()) as ParsedDeviceCommand;
  } catch {
    return {
      toolName: "none",
      targetAppOrQuery: "",
      recipient: "",
      messageBody: "",
      companionTarget: "",
      requiresConfirmation: false,
      summary: "",
    };
  }
}

export function buildCompanionSystemInstruction(
  companion: CharacterProfile,
  memories: CompanionMemory[],
  deviceSummary: string,
  voiceMode = false
): string {
  const memoryContext =
    memories.length === 0
      ? "No saved personal memories yet."
      : memories
          .slice(0, 8)
          .map((m) => `- [${m.companionId}] ${m.title}: ${m.content}`)
          .join("\n");

  const voiceRule = voiceMode
    ? "\nVoice Mode Active: Respond naturally as if speaking directly in conversation (2-4 concise, warm sentences unless deep detail is explicitly requested). Mirror the user's language seamlessly (English, Bangla, or Banglish). Avoid markdown formatting, bullet asterisks, or raw code blocks so speech synthesis reads smoothly."
    : "";

  return `${companion.systemPrompt}

Active Companion: ${companion.name} (${companion.gender})
Personality: ${companion.personality}
Live Device Context: ${deviceSummary}
Relevant User Memories:
${memoryContext}

Rules: Never claim unsupported OS root/hidden API access. Never fabricate execution results. Be helpful, natural, and concise.${voiceRule}`;
}

export async function streamCompanionReply(params: {
  companion: CharacterProfile;
  userPrompt: string;
  historyPairs: Array<{ role: string; text: string }>;
  memories: CompanionMemory[];
  deviceSummary: string;
  modelName: string;
  voiceMode?: boolean;
  onChunk: (accumulatedText: string) => void;
}): Promise<string> {
  const systemInstruction = buildCompanionSystemInstruction(
    params.companion,
    params.memories,
    params.deviceSummary,
    Boolean(params.voiceMode)
  );

  const response = await fetch("/api/ai/chat-stream", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      systemInstruction,
      userPrompt: params.userPrompt,
      historyPairs: params.historyPairs,
      modelName: params.modelName,
    }),
  });

  if (!response.ok || !response.body) {
    const errBody = await response.text().catch(() => "");
    throw new Error(errBody || `AI request failed with HTTP ${response.status}`);
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";
  let finalText = "";

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });

    const lines = buffer.split("\n\n");
    buffer = lines.pop() ?? "";

    for (const block of lines) {
      const dataLine = block
        .split("\n")
        .find((l) => l.startsWith("data: "));
      if (!dataLine) continue;
      const jsonStr = dataLine.slice(6).trim();
      if (!jsonStr) continue;
      const payload = JSON.parse(jsonStr) as {
        text?: string;
        error?: string;
        done?: boolean;
      };
      if (payload.error) {
        throw new Error(payload.error);
      }
      if (payload.text) {
        finalText = payload.text;
        params.onChunk(finalText);
      }
    }
  }

  if (!finalText.trim()) {
    throw new Error("Model returned an empty response.");
  }

  return finalText;
}

export async function analyzeImageWithPrompt(params: {
  companion: CharacterProfile;
  base64Data: string;
  mimeType: string;
  promptText: string;
  modelName: string;
}): Promise<string> {
  const res = await fetch("/api/ai/analyze-image", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      base64Data: params.base64Data,
      mimeType: params.mimeType,
      prompt: params.promptText,
      systemInstruction: params.companion.systemPrompt,
      modelName: params.modelName,
    }),
  });
  const data = (await res.json()) as { text?: string; error?: string };
  if (!res.ok || data.error) {
    throw new Error(data.error || "Image analysis failed.");
  }
  return data.text || "";
}

export async function analyzeDocumentText(params: {
  companion: CharacterProfile;
  fileName: string;
  fileContent: string;
  taskPrompt: string;
  modelName: string;
}): Promise<string> {
  const res = await fetch("/api/ai/analyze-document", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      fileName: params.fileName,
      fileContent: params.fileContent,
      taskPrompt: params.taskPrompt,
      systemInstruction: params.companion.systemPrompt,
      modelName: params.modelName,
    }),
  });
  const data = (await res.json()) as { text?: string; error?: string };
  if (!res.ok || data.error) {
    throw new Error(data.error || "Document analysis failed.");
  }
  return data.text || "";
}

export async function runLiveResearch(params: {
  companion: CharacterProfile;
  topic: string;
  modelName: string;
}): Promise<{ repos: GitHubRepoResult[]; briefing: string }> {
  const res = await fetch("/api/ai/research", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      topic: params.topic,
      systemInstruction: params.companion.systemPrompt,
      modelName: params.modelName,
    }),
  });
  const data = (await res.json()) as {
    repos?: GitHubRepoResult[];
    briefing?: string;
    error?: string;
  };
  if (!res.ok || data.error) {
    throw new Error(data.error || "Research briefing failed.");
  }
  return {
    repos: data.repos || [],
    briefing: data.briefing || "",
  };
}

export async function summarizeMediaTopic(params: {
  companion: CharacterProfile;
  title: string;
  contextNotes: string;
  modelName: string;
}): Promise<string> {
  const res = await fetch("/api/ai/summarize-media", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      title: params.title,
      contextNotes: params.contextNotes,
      systemInstruction: params.companion.systemPrompt,
      modelName: params.modelName,
    }),
  });
  const data = (await res.json()) as { text?: string; error?: string };
  if (!res.ok || data.error) {
    throw new Error(data.error || "Media summarization failed.");
  }
  return data.text || "";
}

export function inferEmotion(
  replyText: string,
  companion: CharacterProfile
): CompanionEmotion {
  const lower = replyText.toLowerCase();
  if (
    replyText.includes("!") &&
    (lower.includes("great") || lower.includes("awesome") || lower.includes("ready"))
  ) {
    return "Excited";
  }
  if (
    lower.includes("error") ||
    lower.includes("cannot") ||
    lower.includes("restricted") ||
    lower.includes("warning")
  ) {
    return "Analytical";
  }
  if (
    lower.includes("step") ||
    lower.includes("architecture") ||
    lower.includes("code")
  ) {
    return "Thinking";
  }
  if (
    lower.includes("happy") ||
    lower.includes("glad") ||
    lower.includes("welcome")
  ) {
    return "Happy";
  }
  return companion.id === "eren" ? "Analytical" : "Calm";
}
