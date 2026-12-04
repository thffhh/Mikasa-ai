const crypto = require("node:crypto");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { logger } = require("firebase-functions");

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
