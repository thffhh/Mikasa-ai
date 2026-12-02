import express, { type Request, type Response } from "express";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { GoogleGenAI, Type } from "@google/genai";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = 3000;

function getAiClient(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error("GEMINI_API_KEY is not configured on the server. Please add it in Settings > Secrets.");
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: {
      headers: {
        "User-Agent": "aistudio-build",
      },
    },
  });
}

function resolveSafeModel(requested?: string): string {
  const clean = (requested || "").trim();
  if (clean === "gemini-3.1-flash-lite" || clean === "gemini-3.5-flash-lite") {
    return "gemini-3.1-flash-lite";
  }
  return "gemini-4-hydrogen";
}

function formatServerError(err: unknown): string {
  if (err instanceof Error) return err.message;
  return "Unexpected AI server error.";
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: "15mb" }));

  app.get("/api/health", (_req: Request, res: Response) => {
    res.json({ ok: true, service: "mikasa-ai" });
  });

  app.post("/api/ai/parse-command", async (req: Request, res: Response) => {
    try {
      const { userInput } = req.body as { userInput?: string };
      if (!userInput || !userInput.trim()) {
        res.json({
          toolName: "none",
          targetAppOrQuery: "",
          recipient: "",
          messageBody: "",
          companionTarget: "",
          requiresConfirmation: false,
          summary: "",
        });
        return;
      }

      const ai = getAiClient();
      const prompt = `Analyze this user voice or text request in MIKASA AI (Personal AI Workspace) and decide if a workspace/device tool should run.
The user may speak in English, Bengali (বাংলা), or Banglish (e.g., "amar task kholo", "battery check koro", "youtube a gan chalao", "eren ke dakho", "eta mone rekho").

Supported tools:
- navigate_route: navigate inside MIKASA AI to a module screen (targetAppOrQuery MUST be one of: home, chat, apps, workspace, hub, youtube, media, voice, phone, library, research, projects, tasks, memories, settings, profile, admin)
- open_app: open a connected or virtual web/phone app (e.g., Chrome, Messenger, WhatsApp, Telegram, Gmail, GitHub, Spotify, YouTube, Settings)
- open_window: open internal spatial workspace window (AI_CHAT, BROWSER, NOTES, CALCULATOR, FILE_VIEWER, YOUTUBE, MEDIA3)
- switch_companion: switch between Mikasa and Eren (companionTarget: "mikasa" or "eren")
- device_telemetry: check battery, storage, RAM, or system OS info
- set_alarm: set an alarm or timer (put HH:MM in messageBody, label in targetAppOrQuery)
- draft_sms: prepare an SMS message (put recipient in recipient, text in messageBody)
- create_task: create a todo task (put task title in targetAppOrQuery)
- create_project: create a new project (put project title in targetAppOrQuery, description in messageBody)
- create_memory: save a personal memory/preference (put short title in targetAppOrQuery, details in messageBody)
- youtube_search: search YouTube workspace (put query in targetAppOrQuery)
- github_research: search GitHub repositories (put query in targetAppOrQuery)
- none: normal conversation, question, greeting, or explanation

User input: "${userInput.replace(/"/g, '\\"')}"`;

      const response = await ai.models.generateContent({
        model: "gemini-3.1-flash-lite",
        contents: prompt,
        config: {
          responseMimeType: "application/json",
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              toolName: { type: Type.STRING, description: "One of: none, navigate_route, open_app, open_window, switch_companion, device_telemetry, set_alarm, draft_sms, create_task, create_project, create_memory, youtube_search, github_research" },
              targetAppOrQuery: { type: Type.STRING, description: "Route id, app name, window type, search query, or title" },
              recipient: { type: Type.STRING, description: "Contact name or phone number if drafting a message" },
              messageBody: { type: Type.STRING, description: "Message text, memory details, project description, or alarm HH:MM" },
              companionTarget: { type: Type.STRING, description: "mikasa or eren if switching companion" },
              requiresConfirmation: { type: Type.BOOLEAN, description: "True for external launches, SMS, or calls" },
              summary: { type: Type.STRING, description: "Concise human explanation of the planned action" },
            },
          },
        },
      });

      const parsed = JSON.parse((response.text ?? "{}").trim());
      res.json({
        toolName: parsed.toolName || "none",
        targetAppOrQuery: parsed.targetAppOrQuery || "",
        recipient: parsed.recipient || "",
        messageBody: parsed.messageBody || "",
        companionTarget: parsed.companionTarget || "",
        requiresConfirmation: Boolean(parsed.requiresConfirmation),
        summary: parsed.summary || "",
      });
    } catch (err) {
      res.status(500).json({ error: formatServerError(err) });
    }
  });

  app.post("/api/ai/chat-stream", async (req: Request, res: Response) => {
    res.setHeader("Content-Type", "text/event-stream");
    res.setHeader("Cache-Control", "no-cache");
    res.setHeader("Connection", "keep-alive");

    try {
      const {
        systemInstruction,
        userPrompt,
        historyPairs = [],
        modelName,
      } = req.body as {
        systemInstruction?: string;
        userPrompt?: string;
        historyPairs?: Array<{ role: string; text: string }>;
        modelName?: string;
      };

      if (!userPrompt || !userPrompt.trim()) {
        res.write(`data: ${JSON.stringify({ error: "Prompt cannot be empty." })}\n\n`);
        res.end();
        return;
      }

      const ai = getAiClient();
      const history = historyPairs.slice(-12).map((item) => ({
        role: item.role === "model" ? "model" : "user",
        parts: [{ text: item.text }],
      }));

      const chat = ai.chats.create({
        model: resolveSafeModel(modelName),
        config: {
          systemInstruction: systemInstruction || "You are MIKASA, an intelligent AI companion.",
        },
        history,
      });

      const streamResponse = await chat.sendMessageStream({ message: userPrompt });
      let accumulated = "";
      for await (const chunk of streamResponse) {
        const delta = chunk.text ?? "";
        if (delta) {
          accumulated += delta;
          res.write(`data: ${JSON.stringify({ delta, text: accumulated })}\n\n`);
        }
      }

      if (!accumulated.trim()) {
        res.write(`data: ${JSON.stringify({ error: "Model returned an empty response." })}\n\n`);
      } else {
        res.write(`data: ${JSON.stringify({ done: true, text: accumulated })}\n\n`);
      }
      res.end();
    } catch (err) {
      res.write(`data: ${JSON.stringify({ error: formatServerError(err) })}\n\n`);
      res.end();
    }
  });

  app.post("/api/ai/analyze-image", async (req: Request, res: Response) => {
    try {
      const { base64Data, mimeType, prompt, systemInstruction, modelName } = req.body as {
        base64Data?: string;
        mimeType?: string;
        prompt?: string;
        systemInstruction?: string;
        modelName?: string;
      };

      if (!base64Data) {
        res.status(400).json({ error: "Image data is required." });
        return;
      }

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: resolveSafeModel(modelName),
        contents: {
          parts: [
            {
              inlineData: {
                mimeType: mimeType || "image/jpeg",
                data: base64Data,
              },
            },
            {
              text:
                (prompt || "").trim() ||
                "Analyze this image clearly, extract any visible text, and summarize key insights.",
            },
          ],
        },
        config: {
          systemInstruction: systemInstruction || "You are MIKASA, a helpful multimodal AI companion.",
        },
      });

      const text = response.text?.trim();
      if (!text) {
        res.status(502).json({ error: "Empty multimodal response." });
        return;
      }
      res.json({ text });
    } catch (err) {
      res.status(500).json({ error: formatServerError(err) });
    }
  });

  app.post("/api/ai/analyze-document", async (req: Request, res: Response) => {
    try {
      const { fileName, fileContent, taskPrompt, systemInstruction, modelName } = req.body as {
        fileName?: string;
        fileContent?: string;
        taskPrompt?: string;
        systemInstruction?: string;
        modelName?: string;
      };

      if (!fileContent || !fileContent.trim()) {
        res.status(400).json({ error: "Document content is empty." });
        return;
      }

      const ai = getAiClient();
      const prompt = `File: ${fileName || "Document"}\nInstruction: ${
        taskPrompt || "Summarize key insights and explain clearly."
      }\nContent excerpt:\n${fileContent.slice(0, 12000)}`;

      const response = await ai.models.generateContent({
        model: resolveSafeModel(modelName),
        contents: prompt,
        config: {
          systemInstruction: systemInstruction || "You are MIKASA, an analytical AI workspace companion.",
        },
      });

      const text = response.text?.trim();
      if (!text) {
        res.status(502).json({ error: "Empty document analysis response." });
        return;
      }
      res.json({ text });
    } catch (err) {
      res.status(500).json({ error: formatServerError(err) });
    }
  });

  app.post("/api/ai/research", async (req: Request, res: Response) => {
    try {
      const { topic, systemInstruction, modelName } = req.body as {
        topic?: string;
        systemInstruction?: string;
        modelName?: string;
      };

      if (!topic || !topic.trim()) {
        res.status(400).json({ error: "Research topic is required." });
        return;
      }

      const ghResp = await fetch(
        `https://api.github.com/search/repositories?q=${encodeURIComponent(topic.trim())}&sort=stars&per_page=8`,
        {
          headers: {
            Accept: "application/vnd.github+json",
            "User-Agent": "MIKASA-AI-Web",
          },
        }
      );

      if (!ghResp.ok) {
        res.status(502).json({ error: `GitHub API returned HTTP ${ghResp.status}` });
        return;
      }

      const ghData = (await ghResp.json()) as {
        items?: Array<{
          full_name?: string;
          description?: string;
          stargazers_count?: number;
          language?: string;
          html_url?: string;
        }>;
      };

      const repos = (ghData.items || []).map((obj) => ({
        fullName: obj.full_name || "unknown",
        description: (obj.description || "").trim() || "No description",
        stars: obj.stargazers_count || 0,
        language: (obj.language || "").trim() || "Mixed",
        url: obj.html_url || "",
      }));

      const repoDigest =
        repos.length === 0
          ? "No GitHub repositories matched directly."
          : repos.map((r) => `- ${r.fullName} (${r.stars}★, ${r.language}): ${r.description}`).join("\n");

      const ai = getAiClient();
      const prompt = `Conduct a concise engineering & product research briefing on: "${topic.trim()}".
Live GitHub repositories discovered:
${repoDigest}

Include:
1. Key capabilities & architecture recommendations
2. Compatibility/licensing considerations for modern web & mobile runtimes
3. Next actionable steps inside MIKASA Workspace`;

      const aiResp = await ai.models.generateContent({
        model: resolveSafeModel(modelName),
        contents: prompt,
        config: {
          systemInstruction: systemInstruction || "You are an expert technical research strategist.",
        },
      });

      const briefing = aiResp.text?.trim() || "Research synthesis completed.";
      res.json({ repos, briefing });
    } catch (err) {
      res.status(500).json({ error: formatServerError(err) });
    }
  });

  app.post("/api/ai/summarize-media", async (req: Request, res: Response) => {
    try {
      const { title, contextNotes, systemInstruction, modelName } = req.body as {
        title?: string;
        contextNotes?: string;
        systemInstruction?: string;
        modelName?: string;
      };

      const ai = getAiClient();
      const prompt = `Media Title: ${title || "YouTube Video"}
Task: Provide a clear media summary, key takeaways, and discussion points based on the provided title/captions/notes.
Notes/Context:
${(contextNotes || title || "").slice(0, 12000)}`;

      const response = await ai.models.generateContent({
        model: resolveSafeModel(modelName),
        contents: prompt,
        config: {
          systemInstruction: systemInstruction || "You are MIKASA, an intelligent media companion.",
        },
      });

      const text = response.text?.trim();
      if (!text) {
        res.status(502).json({ error: "Empty media summary response." });
        return;
      }
      res.json({ text });
    } catch (err) {
      res.status(500).json({ error: formatServerError(err) });
    }
  });

  if (process.env.NODE_ENV !== "production") {
    const { createServer: createViteServer } = await import("vite");
    const vite = await createViteServer({
      server: { middlewareMode: true, hmr: false },
      appType: "spa",
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, "dist");
    app.use(express.static(distPath));
    app.get("/{*path}", (_req: Request, res: Response) => {
      res.sendFile(path.join(distPath, "index.html"));
    });
  }

  app.listen(PORT, "0.0.0.0", () => {
    console.log(`MIKASA AI server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error("Failed to start server:", err);
  process.exit(1);
});
