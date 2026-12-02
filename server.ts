import express, { type Request, type Response } from "express";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { GoogleGenAI, Type } from "@google/genai";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = 3000;

interface ModelRouteConfig {
  provider?: "gemini" | "openai_compatible";
  modelId?: string;
  endpointUrl?: string;
}

function getAiClient(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY?.trim();
  if (!apiKey) {
    throw new Error(
      "GEMINI_API_KEY is not configured on the server. Add GEMINI_API_KEY in Settings > Secrets (or activate a local OpenAI-compatible model in Admin Panel)."
    );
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

function resolveGeminiModel(requested?: string): string {
  const clean = (requested || "").trim();
  if (!clean) return "gemini-4-hydrogen";
  if (clean === "gemini-3.5-flash-lite") return "gemini-3.1-flash-lite";
  if (/^[a-zA-Z0-9._-]+$/.test(clean) && clean.startsWith("gemini-")) {
    return clean;
  }
  return "gemini-4-hydrogen";
}

function isOpenAiCompatible(cfg?: ModelRouteConfig): boolean {
  return cfg?.provider === "openai_compatible" && Boolean(cfg.endpointUrl?.trim());
}

function buildOpenAiEndpoint(baseUrl: string): string {
  const trimmed = baseUrl.trim().replace(/\/+$/, "");
  if (!/^https?:\/\//i.test(trimmed)) {
    throw new Error("Custom model endpoint URL must start with http:// or https://");
  }
  if (trimmed.endsWith("/chat/completions")) return trimmed;
  return `${trimmed}/chat/completions`;
}

function openAiHeaders(): Record<string, string> {
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
  };
  const customKey = process.env.CUSTOM_LLM_API_KEY?.trim();
  if (customKey) {
    headers.Authorization = `Bearer ${customKey}`;
  }
  return headers;
}

async function runOpenAiCompletion(params: {
  modelConfig: ModelRouteConfig;
  systemInstruction: string;
  messages: Array<{ role: "user" | "assistant"; content: string }>;
  jsonMode?: boolean;
}): Promise<string> {
  const endpoint = buildOpenAiEndpoint(params.modelConfig.endpointUrl || "");
  const modelId = (params.modelConfig.modelId || "").trim() || "llama3.2";

  const resp = await fetch(endpoint, {
    method: "POST",
    headers: openAiHeaders(),
    body: JSON.stringify({
      model: modelId,
      stream: false,
      ...(params.jsonMode ? { response_format: { type: "json_object" } } : {}),
      messages: [
        { role: "system", content: params.systemInstruction },
        ...params.messages,
      ],
    }),
  });

  if (!resp.ok) {
    const body = await resp.text().catch(() => "");
    throw new Error(`Custom model HTTP ${resp.status}: ${body.slice(0, 240) || resp.statusText}`);
  }

  const data = (await resp.json()) as {
    choices?: Array<{ message?: { content?: string } }>;
  };
  const text = data.choices?.[0]?.message?.content?.trim();
  if (!text) {
    throw new Error("Custom model returned an empty response.");
  }
  return text;
}

async function streamOpenAiCompletion(params: {
  modelConfig: ModelRouteConfig;
  systemInstruction: string;
  messages: Array<{ role: "user" | "assistant"; content: string }>;
  onDelta: (delta: string, accumulated: string) => void;
}): Promise<string> {
  const endpoint = buildOpenAiEndpoint(params.modelConfig.endpointUrl || "");
  const modelId = (params.modelConfig.modelId || "").trim() || "llama3.2";

  const resp = await fetch(endpoint, {
    method: "POST",
    headers: openAiHeaders(),
    body: JSON.stringify({
      model: modelId,
      stream: true,
      messages: [
        { role: "system", content: params.systemInstruction },
        ...params.messages,
      ],
    }),
  });

  if (!resp.ok || !resp.body) {
    const body = await resp.text().catch(() => "");
    throw new Error(`Custom model HTTP ${resp.status}: ${body.slice(0, 240) || resp.statusText}`);
  }

  const contentType = resp.headers.get("content-type") || "";
  if (!contentType.includes("text/event-stream")) {
    const json = (await resp.json()) as {
      choices?: Array<{ message?: { content?: string } }>;
    };
    const text = json.choices?.[0]?.message?.content || "";
    if (text) {
      params.onDelta(text, text);
    }
    return text;
  }

  const reader = resp.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";
  let accumulated = "";

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    const blocks = buffer.split(/\r?\n\r?\n/);
    buffer = blocks.pop() ?? "";
    for (const block of blocks) {
      for (const rawLine of block.split(/\r?\n/)) {
        const line = rawLine.trim();
        if (!line.startsWith("data:")) continue;
        const payload = line.slice(5).trim();
        if (!payload || payload === "[DONE]") continue;
        try {
          const parsed = JSON.parse(payload) as {
            choices?: Array<{ delta?: { content?: string }; message?: { content?: string } }>;
          };
          const delta =
            parsed.choices?.[0]?.delta?.content ??
            parsed.choices?.[0]?.message?.content ??
            "";
          if (delta) {
            accumulated += delta;
            params.onDelta(delta, accumulated);
          }
        } catch {
          // ignore partial SSE chunks
        }
      }
    }
  }

  return accumulated;
}

function normalizeGeminiHistory(
  historyPairs: Array<{ role: string; text: string }>
): Array<{ role: "user" | "model"; parts: Array<{ text: string }> }> {
  const cleaned = historyPairs
    .slice(-12)
    .map((item) => ({
      role: (item.role === "model" ? "model" : "user") as "user" | "model",
      text: (item.text || "").trim(),
    }))
    .filter((item) => item.text.length > 0);

  // Merge consecutive identical roles so Gemini chat history remains strictly alternating
  const merged: Array<{ role: "user" | "model"; parts: Array<{ text: string }> }> = [];
  for (const item of cleaned) {
    const prev = merged[merged.length - 1];
    if (prev && prev.role === item.role) {
      prev.parts[0].text += `\n${item.text}`;
    } else {
      merged.push({ role: item.role, parts: [{ text: item.text }] });
    }
  }

  // Gemini chat history should start with user and end with model before sending a new user turn
  while (merged.length > 0 && merged[0].role !== "user") {
    merged.shift();
  }
  while (merged.length > 0 && merged[merged.length - 1].role === "user") {
    merged.pop();
  }
  return merged;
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

  app.get("/api/ai/status", (_req: Request, res: Response) => {
    res.json({
      ok: true,
      geminiConfigured: Boolean(process.env.GEMINI_API_KEY?.trim()),
      customLlmKeyConfigured: Boolean(process.env.CUSTOM_LLM_API_KEY?.trim()),
      defaultGeminiModel: "gemini-4-hydrogen",
    });
  });

  app.post("/api/ai/test-model", async (req: Request, res: Response) => {
    const started = Date.now();
    try {
      const { modelName, modelConfig } = req.body as {
        modelName?: string;
        modelConfig?: ModelRouteConfig;
      };

      if (isOpenAiCompatible(modelConfig)) {
        const reply = await runOpenAiCompletion({
          modelConfig: modelConfig!,
          systemInstruction: "You are MIKASA AI diagnostic responder.",
          messages: [{ role: "user", content: "Reply with a short confirmation that you are online." }],
        });
        res.json({
          ok: true,
          latencyMs: Date.now() - started,
          modelUsed: modelConfig?.modelId || modelName || "custom-model",
          reply: reply.slice(0, 220),
        });
        return;
      }

      const ai = getAiClient();
      const resolved = resolveGeminiModel(modelConfig?.modelId || modelName);
      const response = await ai.models.generateContent({
        model: resolved,
        contents: "Reply in one short sentence confirming you are online for MIKASA AI.",
      });
      res.json({
        ok: true,
        latencyMs: Date.now() - started,
        modelUsed: resolved,
        reply: (response.text || "Online").trim().slice(0, 220),
      });
    } catch (err) {
      res.status(500).json({ ok: false, error: formatServerError(err) });
    }
  });

  app.post("/api/ai/parse-command", async (req: Request, res: Response) => {
    try {
      const { userInput, modelConfig } = req.body as {
        userInput?: string;
        modelConfig?: ModelRouteConfig;
      };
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

      const prompt = `Analyze this user voice or text request in MIKASA AI (Personal AI Workspace) and decide if a workspace/device tool should run.
The user may speak in English, Bengali (বাংলা), or Banglish (e.g., "amar task kholo", "battery check koro", "youtube a gan chalao", "eren ke dakho", "eta mone rekho", "agi mission start koro").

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

Respond ONLY with JSON containing keys: toolName, targetAppOrQuery, recipient, messageBody, companionTarget, requiresConfirmation, summary.
User input: "${userInput.replace(/"/g, '\\"')}"`;

      let rawJson = "{}";
      if (isOpenAiCompatible(modelConfig)) {
        rawJson = await runOpenAiCompletion({
          modelConfig: modelConfig!,
          systemInstruction: "Output strict JSON only.",
          messages: [{ role: "user", content: prompt }],
          jsonMode: true,
        });
      } else {
        const ai = getAiClient();
        const response = await ai.models.generateContent({
          model: "gemini-3.1-flash-lite",
          contents: prompt,
          config: {
            responseMimeType: "application/json",
            responseSchema: {
              type: Type.OBJECT,
              properties: {
                toolName: {
                  type: Type.STRING,
                  description:
                    "One of: none, navigate_route, open_app, open_window, switch_companion, device_telemetry, set_alarm, draft_sms, create_task, create_project, create_memory, youtube_search, github_research",
                },
                targetAppOrQuery: { type: Type.STRING },
                recipient: { type: Type.STRING },
                messageBody: { type: Type.STRING },
                companionTarget: { type: Type.STRING },
                requiresConfirmation: { type: Type.BOOLEAN },
                summary: { type: Type.STRING },
              },
            },
          },
        });
        rawJson = (response.text ?? "{}").trim();
      }

      const parsed = JSON.parse(rawJson);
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
        modelConfig,
      } = req.body as {
        systemInstruction?: string;
        userPrompt?: string;
        historyPairs?: Array<{ role: string; text: string }>;
        modelName?: string;
        modelConfig?: ModelRouteConfig;
      };

      if (!userPrompt || !userPrompt.trim()) {
        res.write(`data: ${JSON.stringify({ error: "Prompt cannot be empty." })}\n\n`);
        res.end();
        return;
      }

      const sysText = systemInstruction || "You are MIKASA, an intelligent AI companion.";

      if (isOpenAiCompatible(modelConfig)) {
        const msgs = [
          ...historyPairs
            .slice(-12)
            .filter((h) => h.text?.trim())
            .map((h) => ({
              role: (h.role === "model" ? "assistant" : "user") as "user" | "assistant",
              content: h.text,
            })),
          { role: "user" as const, content: userPrompt },
        ];

        const accumulated = await streamOpenAiCompletion({
          modelConfig: modelConfig!,
          systemInstruction: sysText,
          messages: msgs,
          onDelta: (delta, total) => {
            res.write(`data: ${JSON.stringify({ delta, text: total })}\n\n`);
          },
        });

        if (!accumulated.trim()) {
          res.write(`data: ${JSON.stringify({ error: "Model returned an empty response." })}\n\n`);
        } else {
          res.write(`data: ${JSON.stringify({ done: true, text: accumulated })}\n\n`);
        }
        res.end();
        return;
      }

      const ai = getAiClient();
      const history = normalizeGeminiHistory(historyPairs);

      const chat = ai.chats.create({
        model: resolveGeminiModel(modelConfig?.modelId || modelName),
        config: {
          systemInstruction: sysText,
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

  app.post("/api/ai/agi-plan", async (req: Request, res: Response) => {
    try {
      const {
        goal,
        systemInstruction,
        deviceSummary,
        modelName,
        modelConfig,
      } = req.body as {
        goal?: string;
        systemInstruction?: string;
        deviceSummary?: string;
        modelName?: string;
        modelConfig?: ModelRouteConfig;
      };

      if (!goal || !goal.trim()) {
        res.status(400).json({ error: "AGI goal is required." });
        return;
      }

      const prompt = `You are the MIKASA AGI Autonomous Goal Orchestrator.
Decompose the user's goal into 3 to 5 concrete, high-value workspace execution steps and provide a clear reasoning trace plus final briefing.
User Goal: "${goal.trim()}"
Live Workspace & Device Context: ${deviceSummary || "Web Spatial Workspace"}

Allowed actionType values for each step:
- create_project: Create a tracked project (targetQuery = concise project title, detail = project description)
- create_task: Create an actionable checklist task (targetQuery = clear task title, detail = acceptance criteria)
- create_memory: Store a strategic memory or key decision (targetQuery = short memory title, detail = memory content)
- open_window: Open a workspace window (targetQuery MUST be one of: BROWSER, NOTES, CALCULATOR, AI_CHAT, FILE_VIEWER, YOUTUBE)
- youtube_search: Search YouTube workspace for tutorials/media (targetQuery = search phrase)
- github_research: Run live GitHub & Gemini research briefing (targetQuery = focused technical topic)
- ai_synthesis: Pure analytical reasoning & strategic synthesis step (targetQuery = section title, detail = synthesis output)

Return strict JSON with keys:
- reasoningTrace (string: 2-4 concise sentences explaining strategic plan)
- finalBriefing (string: concise motivating completion summary matching user language English/Bangla/Banglish)
- steps (array of { title, actionType, detail, targetQuery })`;

      let rawJson = "{}";
      if (isOpenAiCompatible(modelConfig)) {
        rawJson = await runOpenAiCompletion({
          modelConfig: modelConfig!,
          systemInstruction: systemInstruction || "Output valid JSON only.",
          messages: [{ role: "user", content: prompt }],
          jsonMode: true,
        });
      } else {
        const ai = getAiClient();
        const response = await ai.models.generateContent({
          model: resolveGeminiModel(modelConfig?.modelId || modelName),
          contents: prompt,
          config: {
            systemInstruction:
              systemInstruction || "You are MIKASA AGI Planner, an autonomous workspace orchestrator.",
            responseMimeType: "application/json",
            responseSchema: {
              type: Type.OBJECT,
              properties: {
                reasoningTrace: { type: Type.STRING },
                finalBriefing: { type: Type.STRING },
                steps: {
                  type: Type.ARRAY,
                  items: {
                    type: Type.OBJECT,
                    properties: {
                      title: { type: Type.STRING },
                      actionType: { type: Type.STRING },
                      detail: { type: Type.STRING },
                      targetQuery: { type: Type.STRING },
                    },
                  },
                },
              },
            },
          },
        });
        rawJson = (response.text ?? "{}").trim();
      }

      const parsed = JSON.parse(rawJson) as {
        reasoningTrace?: string;
        finalBriefing?: string;
        steps?: Array<{
          title?: string;
          actionType?: string;
          detail?: string;
          targetQuery?: string;
        }>;
      };

      const validActions = new Set([
        "create_project",
        "create_task",
        "create_memory",
        "open_window",
        "youtube_search",
        "github_research",
        "ai_synthesis",
      ]);

      const normalizedSteps = (parsed.steps || []).slice(0, 6).map((s, idx) => ({
        id: `agi_step_${idx + 1}`,
        title: (s.title || `Step ${idx + 1}`).trim(),
        actionType: validActions.has(s.actionType || "")
          ? s.actionType
          : "ai_synthesis",
        detail: (s.detail || "").trim(),
        targetQuery: (s.targetQuery || s.title || goal.trim()).trim(),
        status: "pending" as const,
      }));

      res.json({
        goal: goal.trim(),
        reasoningTrace: parsed.reasoningTrace || "Decomposed goal into autonomous workspace operations.",
        finalBriefing: parsed.finalBriefing || "AGI mission steps executed inside MIKASA Workspace.",
        steps: normalizedSteps,
      });
    } catch (err) {
      res.status(500).json({ error: formatServerError(err) });
    }
  });

  app.post("/api/ai/analyze-image", async (req: Request, res: Response) => {
    try {
      const { base64Data, mimeType, prompt, systemInstruction, modelName, modelConfig } = req.body as {
        base64Data?: string;
        mimeType?: string;
        prompt?: string;
        systemInstruction?: string;
        modelName?: string;
        modelConfig?: ModelRouteConfig;
      };

      if (!base64Data) {
        res.status(400).json({ error: "Image data is required." });
        return;
      }

      if (isOpenAiCompatible(modelConfig)) {
        const endpoint = buildOpenAiEndpoint(modelConfig?.endpointUrl || "");
        const resp = await fetch(endpoint, {
          method: "POST",
          headers: openAiHeaders(),
          body: JSON.stringify({
            model: (modelConfig?.modelId || "").trim() || "llama3.2",
            messages: [
              { role: "system", content: systemInstruction || "You are MIKASA, a visual AI companion." },
              {
                role: "user",
                content: [
                  {
                    type: "text",
                    text:
                      (prompt || "").trim() ||
                      "Analyze this image clearly, extract any visible text, and summarize key insights.",
                  },
                  {
                    type: "image_url",
                    image_url: { url: `data:${mimeType || "image/jpeg"};base64,${base64Data}` },
                  },
                ],
              },
            ],
          }),
        });
        if (!resp.ok) {
          const body = await resp.text().catch(() => "");
          throw new Error(`Custom vision model HTTP ${resp.status}: ${body.slice(0, 200)}`);
        }
        const data = (await resp.json()) as {
          choices?: Array<{ message?: { content?: string } }>;
        };
        const text = data.choices?.[0]?.message?.content?.trim();
        if (!text) throw new Error("Empty multimodal response.");
        res.json({ text });
        return;
      }

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: resolveGeminiModel(modelConfig?.modelId || modelName),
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
      const { fileName, fileContent, taskPrompt, systemInstruction, modelName, modelConfig } = req.body as {
        fileName?: string;
        fileContent?: string;
        taskPrompt?: string;
        systemInstruction?: string;
        modelName?: string;
        modelConfig?: ModelRouteConfig;
      };

      if (!fileContent || !fileContent.trim()) {
        res.status(400).json({ error: "Document content is empty." });
        return;
      }

      const prompt = `File: ${fileName || "Document"}\nInstruction: ${
        taskPrompt || "Summarize key insights and explain clearly."
      }\nContent excerpt:\n${fileContent.slice(0, 12000)}`;

      if (isOpenAiCompatible(modelConfig)) {
        const text = await runOpenAiCompletion({
          modelConfig: modelConfig!,
          systemInstruction: systemInstruction || "You are MIKASA, an analytical AI workspace companion.",
          messages: [{ role: "user", content: prompt }],
        });
        res.json({ text });
        return;
      }

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: resolveGeminiModel(modelConfig?.modelId || modelName),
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
      const { topic, systemInstruction, modelName, modelConfig } = req.body as {
        topic?: string;
        systemInstruction?: string;
        modelName?: string;
        modelConfig?: ModelRouteConfig;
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

      const prompt = `Conduct a concise engineering & product research briefing on: "${topic.trim()}".
Live GitHub repositories discovered:
${repoDigest}

Include:
1. Key capabilities & architecture recommendations
2. Compatibility/licensing considerations for modern web & mobile runtimes
3. Next actionable steps inside MIKASA Workspace`;

      if (isOpenAiCompatible(modelConfig)) {
        const briefing = await runOpenAiCompletion({
          modelConfig: modelConfig!,
          systemInstruction: systemInstruction || "You are an expert technical research strategist.",
          messages: [{ role: "user", content: prompt }],
        });
        res.json({ repos, briefing });
        return;
      }

      const ai = getAiClient();
      const aiResp = await ai.models.generateContent({
        model: resolveGeminiModel(modelConfig?.modelId || modelName),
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
      const { title, contextNotes, systemInstruction, modelName, modelConfig } = req.body as {
        title?: string;
        contextNotes?: string;
        systemInstruction?: string;
        modelName?: string;
        modelConfig?: ModelRouteConfig;
      };

      const prompt = `Media Title: ${title || "YouTube Video"}
Task: Provide a clear media summary, key takeaways, and discussion points based on the provided title/captions/notes.
Notes/Context:
${(contextNotes || title || "").slice(0, 12000)}`;

      if (isOpenAiCompatible(modelConfig)) {
        const text = await runOpenAiCompletion({
          modelConfig: modelConfig!,
          systemInstruction: systemInstruction || "You are MIKASA, an intelligent media companion.",
          messages: [{ role: "user", content: prompt }],
        });
        res.json({ text });
        return;
      }

      const ai = getAiClient();
      const response = await ai.models.generateContent({
        model: resolveGeminiModel(modelConfig?.modelId || modelName),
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
