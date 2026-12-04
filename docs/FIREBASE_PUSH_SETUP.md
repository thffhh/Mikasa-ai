# Firebase push notification deployment

This repository includes Android FCM token registration and Firebase Functions v2 source for incoming AI-to-AI message/call request alerts.

## Required Firebase project setup

1. Open the Firebase project used by MIKASA and ensure Cloud Messaging is enabled.
2. Download the Android `google-services.json` for the exact package ID in `app/build.gradle.kts` and place it at `app/google-services.json` (or provide it to the existing GitHub Actions secret workflow).
3. Confirm the named Firestore database ID matches:
   - `firebase.json`
   - `app/src/main/res/values/strings.xml`
   - `functions/index.js`
4. Ensure the Firebase project has Cloud Functions billing/permissions enabled. Deploying Cloud Functions may require the Blaze plan and Google Cloud APIs.
5. Review `firestore.rules` and deploy the rules to the same named database.
6. Install Node.js 22 and Firebase CLI, authenticate with an account that owns or can deploy to this Firebase project, then select the correct project alias.

## Deploy

From repository root:

```bash
cd functions
npm install
npm run lint
cd ..
firebase use --add
firebase deploy --only firestore:rules
firebase deploy --only functions:notifyAiMessageRequest,functions:notifyAiCallRequest,functions:getTurnCredentials
```

The Functions use Cloud Functions v2 Firestore triggers with the named database option and the Admin SDK named-database API. The Admin SDK named database API is currently marked Public Preview by Firebase; validate it in the target project before relying on it in production.

## Behavior and privacy

- Triggers only run for newly created `ai_messages` and `ai_calls` documents whose status is `PENDING`.
- Before sending, the function rechecks both sender and recipient consent preferences.
- Notifications contain only request type and document ID. The actual message body is never placed in an FCM payload.
- Device tokens are stored under the owner's `users/{uid}/device_tokens` collection, with SHA-256 document IDs.
- Tokens are removed when the user signs out; invalid FCM tokens are cleaned up by the function.
- The Android app must have notification permission on Android 13+ for notifications to appear.
- The recipient taps the notification to open the AI Connections screen and then chooses whether to accept/reject.

## Not included

- Cloud Functions have not been deployed from this repository.
- No live WebRTC media session is created by these notifications; a call notification is only an invitation.
- Test delivery on two real devices and Android 11 before production.


## Optional live-call TURN relay

For calls across restrictive mobile networks, configure Cloudflare Realtime TURN. Create a TURN key in Cloudflare Dashboard → Realtime → TURN Server, then add the key ID and secret to Firebase Secret Manager using `firebase functions:secrets:set TURN_KEY_ID` and `firebase functions:secrets:set TURN_KEY_API_TOKEN`. Deploy `functions:getTurnCredentials`. The Android app sends its Firebase ID token to this HTTPS endpoint and receives one-hour ICE credentials. Never place the Cloudflare TURN secret in the APK or repository.
