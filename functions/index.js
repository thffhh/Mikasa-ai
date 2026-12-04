const crypto = require("node:crypto");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { logger } = require("firebase-functions");
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { getAuth } = require("firebase-admin/auth");

initializeApp();

// This project uses a named Firestore database. Keep this ID aligned with
// firebase.json and app/src/main/res/values/strings.xml.
const FIRESTORE_DATABASE_ID =
  "ai-studio-android-mikasaai-b6f815ca-b687-4a4a-9d17-7cc3cab8136b";
const db = getFirestore(FIRESTORE_DATABASE_ID);
const messaging = getMessaging();

async function notifyRecipient({ fromUid, toUid, type, requestId, eventId }) {
  if (typeof toUid !== "string" || !toUid || typeof requestId !== "string") {
    logger.warn("Skipping malformed AI request notification", { type, requestId });
    return;
  }

  const preferenceKey = type === "ai_message" ? "allowMessages" : "allowCalls";
  const [senderPreferences, recipientPreferences] = await Promise.all([
    db.collection("users").doc(fromUid).collection("communication_settings").doc("preferences").get(),
    db.collection("users").doc(toUid).collection("communication_settings").doc("preferences").get(),
  ]);
  if (!senderPreferences.get(preferenceKey) || !recipientPreferences.get(preferenceKey)) {
    logger.info("Skipping AI request push because consent is no longer enabled", { type, requestId });
    return;
  }

  const deliveryId = crypto
    .createHash("sha256")
    .update(`${type}:${eventId}`)
    .digest("hex");
  const deliveryRef = db.collection("_push_delivery").doc(deliveryId);
  const shouldSend = await db.runTransaction(async (tx) => {
    const prior = await tx.get(deliveryRef);
    if (prior.exists && prior.data().status === "SENT") return false;
    tx.set(deliveryRef, {
      type,
      toUid,
      requestId,
      status: "SENDING",
      updatedAt: new Date(),
    });
    return true;
  });
  if (!shouldSend) return;

  try {
    const tokenSnapshot = await db
      .collection("users")
      .doc(toUid)
      .collection("device_tokens")
      .get();
    const tokenDocs = tokenSnapshot.docs.filter((doc) => {
      const token = doc.get("token");
      return typeof token === "string" && token.length >= 20;
    });

    if (tokenDocs.length === 0) {
      await deliveryRef.set({ status: "NO_DEVICE_TOKEN", updatedAt: new Date() }, { merge: true });
      return;
    }

    let sent = 0;
    for (let offset = 0; offset < tokenDocs.length; offset += 500) {
      const chunk = tokenDocs.slice(offset, offset + 500);
      const response = await messaging.sendEachForMulticast({
        tokens: chunk.map((doc) => doc.get("token")),
        data: {
          type,
          requestId,
        },
        android: {
          priority: "high",
          ttl: 60 * 60 * 1000,
        },
      });
      sent += response.successCount;

      const invalidDeletes = [];
      response.responses.forEach((item, index) => {
        if (
          !item.success &&
          item.error &&
          [
            "messaging/invalid-registration-token",
            "messaging/registration-token-not-registered",
          ].includes(item.error.code)
        ) {
          invalidDeletes.push(chunk[index].ref.delete());
        }
      });
      await Promise.all(invalidDeletes);
    }

    await deliveryRef.set({
      status: sent > 0 ? "SENT" : "FAILED",
      sentCount: sent,
      updatedAt: new Date(),
    }, { merge: true });
    if (sent === 0) throw new Error("No FCM device accepted the AI request notification.");
  } catch (error) {
    await deliveryRef.delete().catch(() => undefined);
    logger.error("AI request push delivery failed", { type, requestId, error });
    throw error;
  }
}

exports.notifyAiMessageRequest = onDocumentCreated(
  {
    document: "ai_messages/{messageId}",
    database: FIRESTORE_DATABASE_ID,
    retry: true,
  },
  async (event) => {
    const data = event.data && event.data.data();
    if (!data || data.status !== "PENDING") return;
    await notifyRecipient({
      fromUid: data.fromUid,
      toUid: data.toUid,
      type: "ai_message",
      requestId: event.params.messageId,
      eventId: event.id,
    });
  }
);

exports.notifyAiCallRequest = onDocumentCreated(
  {
    document: "ai_calls/{callId}",
    database: FIRESTORE_DATABASE_ID,
    retry: true,
  },
  async (event) => {
    const data = event.data && event.data.data();
    if (!data || data.status !== "PENDING") return;
    await notifyRecipient({
      fromUid: data.fromUid,
      toUid: data.toUid,
      type: "ai_call",
      requestId: event.params.callId,
      eventId: event.id,
    });
  }
);


const turnKeyId = defineSecret("TURN_KEY_ID");
const turnKeyApiToken = defineSecret("TURN_KEY_API_TOKEN");

exports.getTurnCredentials = onRequest(
  {
    region: "us-central1",
    secrets: [turnKeyId, turnKeyApiToken],
    cors: false,
    maxInstances: 10,
  },
  async (req, res) => {
    res.set("Cache-Control", "no-store, max-age=0");
    if (req.method !== "POST") {
      res.status(405).json({ error: "POST required." });
      return;
    }
    const authorization = req.get("Authorization") || "";
    const match = authorization.match(/^Bearer\s+(.+)$/i);
    if (!match) {
      res.status(401).json({ error: "Sign-in required." });
      return;
    }

    try {
      const decoded = await getAuth().verifyIdToken(match[1]);
      const keyId = turnKeyId.value();
      const keySecret = turnKeyApiToken.value();
      if (!keyId || !keySecret) {
        logger.error("TURN secrets are not configured.");
        res.status(503).json({ error: "Live-call relay is not configured." });
        return;
      }

      const response = await fetch(
        `https://rtc.live.cloudflare.com/v1/turn/keys/${encodeURIComponent(keyId)}/credentials/generate-ice-servers`,
        {
          method: "POST",
          headers: {
            Authorization: `Bearer ${keySecret}`,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            ttl: 3600,
            customIdentifier: decoded.uid.slice(0, 64),
          }),
        }
      );
      if (!response.ok) {
        logger.error("TURN credential provider rejected the request.", {
          status: response.status,
        });
        res.status(502).json({ error: "Could not create relay credentials." });
        return;
      }
      const payload = await response.json();
      if (!Array.isArray(payload.iceServers) || payload.iceServers.length === 0) {
        res.status(502).json({ error: "Relay provider returned invalid ICE servers." });
        return;
      }
      res.status(200).json({
        iceServers: payload.iceServers,
        expiresInSeconds: 3600,
      });
    } catch (error) {
      logger.warn("TURN credentials request failed authentication or provider validation.", {
        error: error && error.message ? error.message : String(error),
      });
      res.status(401).json({ error: "Could not authorize relay credentials." });
    }
  }
);


// OpenAI conversation requests are authenticated by Firebase ID tokens.
// The API key is stored only in Firebase Secret Manager, never in the Android app.
const openAiApiKey = defineSecret("OPENAI_API_KEY");

exports.chatWithOpenAI = onRequest(
  {
    region: "us-central1",
    secrets: [openAiApiKey],
    cors: false,
    maxInstances: 20,
    timeoutSeconds: 75,
    memory: "256MiB",
  },
  async (req, res) => {
    res.set("Cache-Control", "no-store, max-age=0");
    if (req.method !== "POST") {
      res.status(405).json({ error: "POST required." });
      return;
    }

    const authorization = req.get("Authorization") || "";
    const match = authorization.match(/^Bearer\\s+(.+)$/i);
    if (!match) {
      res.status(401).json({ error: "Sign in to continue." });
      return;
    }

    try {
      const decoded = await getAuth().verifyIdToken(match[1]);
      const user = await getAuth().getUser(decoded.uid);
      if (user.disabled) {
        res.status(403).json({ error: "This account is disabled." });
        return;
      }

      const body = req.body || {};
      const systemPrompt = typeof body.systemPrompt === "string" ? body.systemPrompt : "";
      const prompt = typeof body.prompt === "string" ? body.prompt.trim() : "";
      const history = Array.isArray(body.history) ? body.history.slice(-12) : [];
      if (!prompt || prompt.length > 5000 || systemPrompt.length > 7000) {
        res.status(400).json({ error: "Conversation input is empty or too long." });
        return;
      }
      const cleanHistory = history.map((item) => ({
        role: item && item.role === "assistant" ? "assistant" : "user",
        content: typeof (item && item.content) === "string" ? item.content.slice(0, 4000) : "",
      })).filter((item) => item.content.length > 0);
      const totalChars = systemPrompt.length + prompt.length +
        cleanHistory.reduce((sum, item) => sum + item.content.length, 0);
      if (totalChars > 24000) {
        res.status(413).json({ error: "Conversation context is too large. Start a new chat or shorten the history." });
        return;
      }

      const apiKey = openAiApiKey.value();
      if (!apiKey) {
        logger.error("OPENAI_API_KEY secret is not configured.");
        res.status(503).json({ error: "OpenAI is not configured on the server yet." });
        return;
      }

      // Per-account daily cap protects the owner's API budget from runaway usage.
      const day = new Date().toISOString().slice(0, 10);
      const usageRef = db.collection("_openai_usage").doc(decoded.uid);
      await db.runTransaction(async (tx) => {
        const prior = await tx.get(usageRef);
        const data = prior.exists ? prior.data() : {};
        const count = data.day === day ? (data.count || 0) : 0;
        if (count >= 60) {
          const error = new Error("Daily AI chat limit reached. Please try again tomorrow.");
          error.code = "RESOURCE_EXHAUSTED";
          throw error;
        }
        tx.set(usageRef, { day, count: count + 1, updatedAt: new Date() }, { merge: true });
      });

      const input = [
        ...cleanHistory,
        { role: "user", content: prompt },
      ];
      const openAiResponse = await fetch("https://api.openai.com/v1/responses", {
        method: "POST",
        headers: {
          Authorization: `Bearer ${apiKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          model: "gpt-6.2-astra",
          instructions: systemPrompt || "You are a helpful conversational AI companion.",
          input,
          max_output_tokens: 1200,
        }),
      });

      const responseBody = await openAiResponse.json().catch(() => ({}));
      if (!openAiResponse.ok) {
        logger.error("OpenAI API request failed.", {
          status: openAiResponse.status,
          code: responseBody.error && responseBody.error.code,
        });
        const status = openAiResponse.status === 429 ? 429 : 502;
        res.status(status).json({
          error: openAiResponse.status === 429
            ? "OpenAI rate limit or account quota reached. Try again later."
            : "OpenAI could not complete this response. Check the server API configuration.",
        });
        return;
      }

      const text = Array.isArray(responseBody.output)
        ? responseBody.output
          .filter((item) => item && item.type === "message" && Array.isArray(item.content))
          .flatMap((item) => item.content)
          .filter((item) => item && item.type === "output_text" && typeof item.text === "string")
          .map((item) => item.text)
          .join("\\n")
        : "";
      if (!text.trim()) {
        res.status(502).json({ error: "OpenAI returned an empty response." });
        return;
      }
      res.status(200).json({ text });
    } catch (error) {
      if (error && error.code === "RESOURCE_EXHAUSTED") {
        res.status(429).json({ error: error.message });
        return;
      }
      logger.error("OpenAI conversation endpoint failed.", {
        message: error && error.message,
      });
      res.status(401).json({ error: "Could not authenticate or process this conversation." });
    }
  }
);


async function requireAdminUid(idToken) {
  const decoded = await getAuth().verifyIdToken(idToken);
  const [adminRecord, userRecord] = await Promise.all([
    db.collection("admins").doc(decoded.uid).get(),
    getAuth().getUser(decoded.uid),
  ]);
  const ownerEmail = decoded.email_verified === true &&
    decoded.email === "devineitachi6@gmail.com";
  if (!adminRecord.exists && !ownerEmail) {
    const error = new Error("Admin access required.");
    error.code = "PERMISSION_DENIED";
    throw error;
  }
  if (userRecord.disabled) {
    const error = new Error("This admin account is disabled.");
    error.code = "PERMISSION_DENIED";
    throw error;
  }
  return decoded.uid;
}

// Lists Firebase Authentication accounts (not just users who have already
// created a Firestore profile), 100 at a time for the admin directory.
exports.adminListUsers = onRequest(
  { region: "us-central1", cors: false, maxInstances: 5, timeoutSeconds: 30 },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "POST required." });
      return;
    }
    const match = (req.get("Authorization") || "").match(/^Bearer\\s+(.+)$/i);
    if (!match) {
      res.status(401).json({ error: "Sign in required." });
      return;
    }
    try {
      await requireAdminUid(match[1]);
      const body = req.body || {};
      const requestedLimit = Number(body.limit || 100);
      const pageSize = Math.max(1, Math.min(100, Number.isFinite(requestedLimit) ? requestedLimit : 100));
      const pageToken = typeof body.pageToken === "string" && body.pageToken
        ? body.pageToken : undefined;
      const page = await getAuth().listUsers(pageSize, pageToken);
      res.status(200).json({
        users: page.users.map((user) => ({
          uid: user.uid,
          displayName: user.displayName || "",
          email: user.email || "",
          disabled: user.disabled,
          createdAt: user.metadata.creationTime || "",
          lastSignInAt: user.metadata.lastSignInTime || "",
        })),
        nextPageToken: page.pageToken || "",
      });
    } catch (error) {
      const denied = error && error.code === "PERMISSION_DENIED";
      logger.error("Admin user directory request failed.", { message: error && error.message });
      res.status(denied ? 403 : 500).json({
        error: denied ? "Admin access required." : "Could not load Firebase Authentication users.",
      });
    }
  }
);
