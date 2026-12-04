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
    const match = authorization.match(/^Bearer\\s+(.+)$/i);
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
