const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_003";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated requests are denied across user and global collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("characters").get());
  await assertFails(unauth.collection("admin_config").get());
  await assertFails(unauth.collection("audit_logs").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
});

test("Owner can create and partially update profile while preserving createdAt and userId", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      activeCompanionId: "mikasa",
      preferredLanguage: "en-US",
      lowPerformanceMode: false,
      floatingAssistantOptIn: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      activeCompanionId: "eren",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's subcollections", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Secret Task",
      notes: "Confidential",
      priority: "HIGH",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage workspace_apps, workspace_windows, conversations, messages, memories, projects, tasks, media_history, action_logs, library_items", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      companionId: "mikasa",
      title: "Morning Briefing",
      lastMessage: "Hello Mikasa",
      archived: false,
      temporary: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      companionId: "mikasa",
      role: "user",
      content: "Hello Mikasa!",
      emotion: "Neutral",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      companionId: "mikasa",
      title: "Preferred Language",
      content: "User likes concise technical answers.",
      source: "Chat",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("workspace_apps").doc("com_android_chrome").set({
      userId: ALICE_UID,
      packageName: "com.android.chrome",
      appName: "Chrome",
      category: "Browser",
      operatingMode: "VIRTUAL",
      compatibilityReason: "Web runtime supported inside isolated MIKASA WebView.",
      webUrl: "https://www.google.com",
      pinned: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("workspace_windows").doc("win_1").set({
      userId: ALICE_UID,
      title: "AI Chat",
      windowType: "AI_CHAT",
      minimized: false,
      maximized: false,
      posX: 20,
      posY: 40,
      widthDp: 300,
      heightDp: 360,
      zIndex: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "MIKASA Launch",
      description: "Core Android rollout",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      title: "Test App Discovery",
      notes: "Verify PackageManager on Android 11",
      priority: "HIGH",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("media_history").doc("med_1").set({
      userId: ALICE_UID,
      title: "Big Buck Bunny",
      sourceType: "MEDIA3_REMOTE",
      uriOrVideoId: "https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
      positionMs: 12000,
      favorite: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("action_logs").doc("log_1").set({
      userId: ALICE_UID,
      companionId: "eren",
      command: "Check battery",
      toolName: "device_telemetry",
      status: "EXECUTED",
      details: "Battery 84% (Discharging)",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("library_items").doc("lib_1").set({
      userId: ALICE_UID,
      title: "architecture.txt",
      mimeType: "text/plain",
      summary: "System architecture overview.",
      contentSnippet: "MIKASA AI modular architecture...",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_future").set({
      userId: ALICE_UID,
      title: "Tampered",
      notes: "",
      priority: "LOW",
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject @DocumentId `id` inside written map
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_id_leak").set({
      id: "task_id_leak",
      userId: ALICE_UID,
      title: "Bad ID",
      notes: "",
      priority: "LOW",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Admin RBAC protects characters, admin_config, and audit_logs while blocking email spoofing", async () => {
  const ts = new Date(Date.now() - 5000);
  const regularUser = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofedAdmin = testEnv.authenticatedContext("spoof_uid", { email: "devineitachi6@gmail.com", email_verified: false }).firestore();
  const verifiedAdmin = testEnv.authenticatedContext(ADMIN_UID, { email: "devineitachi6@gmail.com", email_verified: true }).firestore();

  // Regular user and unverified email spoof cannot modify characters or admin_config
  const charPayload = {
    name: "Levi",
    gender: "Male",
    tagline: "Tactical Systems Lead",
    personality: "Sharp, disciplined, ultra-concise.",
    systemPrompt: "You are Levi, a tactical assistant.",
    voicePitch: 0.9,
    voiceRate: 1.05,
    accentColorHex: "#38BDF8",
    enabled: true,
    version: 1,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(regularUser.collection("characters").doc("levi").set(charPayload));
  await assertFails(spoofedAdmin.collection("characters").doc("levi").set(charPayload));
  await assertFails(regularUser.collection("audit_logs").get());

  // Verified admin succeeds
  await assertSucceeds(verifiedAdmin.collection("characters").doc("levi").set(charPayload));
  await assertSucceeds(
    verifiedAdmin.collection("admin_config").doc("global").set({
      defaultModel: "gemini-3.8-flash",
      fastModel: "gemini-3.5-flash-lite",
      reasoningModel: "gemini-4-argon",
      youtubeEnabled: true,
      virtualWebEnabled: true,
      floatingModeAllowed: true,
      voiceEnabled: true,
      maintenanceMode: false,
      updatedBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    verifiedAdmin.collection("audit_logs").doc("aud_1").set({
      actorUid: ADMIN_UID,
      actorEmail: "devineitachi6@gmail.com",
      action: "UPDATE_CHARACTER",
      target: "levi",
      createdAt: ts,
    })
  );
  await assertSucceeds(verifiedAdmin.collection("audit_logs").get());
  // Audit logs are immutable
  await assertFails(verifiedAdmin.collection("audit_logs").doc("aud_1").delete());
});
