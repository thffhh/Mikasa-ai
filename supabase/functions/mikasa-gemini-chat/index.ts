import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json({ error: "Method not allowed." }, 405);

  const authHeader = req.headers.get("Authorization");
  const apiKey = req.headers.get("apikey");
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const publishableKey = Deno.env.get("SUPABASE_PUBLISHABLE_KEY") ?? Deno.env.get("SUPABASE_ANON_KEY");
  const geminiKey = Deno.env.get("GEMINI_API_KEY");
  if (!authHeader?.startsWith("Bearer ") || !apiKey || !supabaseUrl || !publishableKey) {
    return json({ error: "A valid signed-in Supabase session is required." }, 401);
  }
  if (!geminiKey) return json({ error: "Gemini is not configured on the server yet." }, 503);

  const authResponse = await fetch(`${supabaseUrl}/auth/v1/user`, {
    headers: { apikey: publishableKey, Authorization: authHeader },
  });
  if (!authResponse.ok) return json({ error: "Your session is invalid or expired. Sign in again." }, 401);

  let input: Record<string, unknown>;
  try {
    const raw = await req.text();
    if (raw.length > 7_500_000) return json({ error: "Request is too large." }, 413);
    input = JSON.parse(raw);
  } catch {
    return json({ error: "Invalid JSON request." }, 400);
  }

  const prompt = typeof input.prompt === "string" ? input.prompt.trim() : "";
  const systemInstruction = typeof input.systemInstruction === "string"
    ? input.systemInstruction.slice(0, 12_000)
    : "You are a helpful AI assistant. Reply in the user's language.";
  const model = typeof input.model === "string" && /^[a-zA-Z0-9._-]{1,100}$/.test(input.model)
    ? input.model : (Deno.env.get("GEMINI_MODEL") ?? "gemini-2.5-flash");
  const history = Array.isArray(input.history) ? input.history.slice(-16) : [];
  if (!prompt || prompt.length > 24_000) return json({ error: "Prompt must contain 1–24000 characters." }, 400);

  const parts: Array<Record<string, unknown>> = [{ text: prompt }];
  const imageBase64 = typeof input.imageBase64 === "string" ? input.imageBase64 : "";
  if (imageBase64) {
    const mimeType = typeof input.imageMimeType === "string" ? input.imageMimeType : "image/jpeg";
    if (!["image/jpeg", "image/png", "image/webp"].includes(mimeType)) {
      return json({ error: "Unsupported image type." }, 400);
    }
    if (imageBase64.length > 5_500_000 || !/^[A-Za-z0-9+/]*={0,2}$/.test(imageBase64)) {
      return json({ error: "Image is too large or invalid." }, 413);
    }
    parts.push({ inlineData: { mimeType, data: imageBase64 } });
  }

  const contents = [];
  for (const item of history) {
    if (!item || typeof item !== "object") continue;
    const role = (item as Record<string, unknown>).role;
    const content = (item as Record<string, unknown>).content;
    if ((role === "user" || role === "model") && typeof content === "string" && content.length <= 12_000) {
      contents.push({ role, parts: [{ text: content }] });
    }
  }
  contents.push({ role: "user", parts });

  const geminiResponse = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": geminiKey },
      body: JSON.stringify({
        systemInstruction: { parts: [{ text: systemInstruction }] },
        contents,
        generationConfig: { temperature: 0.7, maxOutputTokens: 2048 },
      }),
    },
  );
  const responseText = await geminiResponse.text();
  if (!geminiResponse.ok) {
    return json({ error: geminiResponse.status === 429
      ? "Gemini free-tier quota/rate limit reached. Try again later."
      : "Gemini request failed. Check the server model and API configuration." }, geminiResponse.status === 429 ? 429 : 502);
  }
  try {
    const data = JSON.parse(responseText);
    const answer = data?.candidates?.[0]?.content?.parts
      ?.map((part: { text?: string }) => part.text ?? "").join("").trim();
    if (!answer) return json({ error: "Gemini returned an empty response." }, 502);
    return json({ text: answer, model });
  } catch {
    return json({ error: "Gemini returned an unreadable response." }, 502);
  }
});
