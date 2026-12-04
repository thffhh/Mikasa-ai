# AI-to-AI Communication

## Product scope

Keep this intentionally small. One signed-in user tells their own Mikasa/Eren to message or call another signed-in user's Mikasa/Eren. The recipient's companion tells its owner that a message or call is waiting and asks whether to accept or reject.

There is no social network: no public directory, profile discovery, friend feed, posts, likes, group chat, public presence, or social graph.

## Expected user experience

### Message
1. The sender says: "Mikasa, message [recipient]".
2. The sender's AI prepares the message and asks for approval before sending.
3. The recipient's AI announces that a message arrived and asks its owner to accept or reject it.
4. If accepted, the recipient can hear/read it and ask their AI to draft a reply. The reply is reviewed/approved by the owner before it is sent.
5. If rejected, the sender's AI reports that the request was declined. The message is not delivered into the recipient's accepted inbox.

### Audio call
1. The sender says: "Eren, call [recipient]".
2. The sender's AI sends a call invitation only if both accounts have enabled call requests.
3. The recipient's AI announces the incoming call and asks its owner to accept or reject it.
4. On acceptance, the two devices establish a live audio session.
5. During the call, either owner can tell their AI: "speaker on/off", "mute/unmute", "hold", "resume", or "end call". The AI should confirm the action and reflect the actual device/call state.

### Wake word and voice commands

Wake word is a separate assistant capability, not a social feature. It should support configurable phrases such as "Hey Mikasa" and "Hey Eren", explicit microphone permission, a visible listening indicator, a quick disable control, and battery-aware operation. Android 11 background microphone restrictions mean this must use a compliant foreground service with a persistent notification or a supported system hotword route; it must never listen secretly.

## Consent and privacy

- Each account independently opts in to incoming AI messages and incoming AI call invitations.
- The recipient must explicitly accept each new message or call before content is treated as accepted or a call is connected.
- The sender must approve message content before sending. AI-generated replies remain drafts until the owner approves them.
- Only the two authenticated participants can read a request.
- Do not share private memories, device context, contacts, files, location, or conversation history with the other user's AI.
- Provide a simple block control and server-side rate limits before enabling broad use.
- No unsolicited calls, automatic acceptance, silent microphone access, or hidden background recording.

## Implemented in this branch

- Firebase-backed consent preferences.
- Direct message requests and audio-call invitations addressed to a known Firebase Auth UID.
- Incoming and sent message/call streams.
- Accept/decline controls and a basic AI Connections screen.
- AI-generated message drafts that must be reviewed before sending.
- Firestore rules for participant-only access, sender identity, companion IDs, bounded message payloads, and both-party opt-in.
- The repository uses the app's configured Firestore database ID.

## Not yet implemented / must not be described as complete

- App-wide incoming request announcements through push notifications and companion speech (current TTS announcement only runs while AI Connections is open).
- Contact-name lookup or a saved trusted-contact alias list; current voice send commands need the recipient's exact Firebase Auth UID.
- Live WebRTC audio, authenticated SDP/ICE signaling, TURN fallback, call foreground service, and network recovery.
- In-call speaker, mute, hold/resume, and end-call controls connected to a real audio session.
- Wake-word engine and battery/device testing.
- Voice-controlled in-call speaker, mute, hold/resume and end controls (these must be connected to a real WebRTC call session).
- Firebase rules deployment to the owner's Firebase project.
- Server-side rate limiting and a simple block list.

Accepting the current call invitation only changes its request status; it does not start live audio yet. The feature is not production-ready until the missing call, push, voice and security pieces are implemented and tested on Android 11+ devices.

## Release checks

1. Deploy and validate the Firestore rules in the actual Firebase project.
2. Test two separate signed-in accounts and both companion combinations.
3. Verify recipient opt-in, accept, reject, sender cancellation, and participant-only access.
4. Add push delivery without exposing message contents in lock-screen previews by default.
5. Add and test the live audio session and its call controls.
6. Test notification announcements, voice commands, wake-word battery use, permission revocation, app backgrounding, network loss and Android 11 behavior.


## Push notifications (implementation prepared)

- Android registers an FCM token under the signed-in user's private `device_tokens` subcollection; token document IDs are SHA-256 hashes.
- The token is removed before sign-out.
- Cloud Functions v2 triggers on new `ai_messages` and `ai_calls` documents in the project's named Firestore database.
- Notifications contain only request type and request ID; message text is not included in push payloads or lock-screen previews.
- Android notification taps open AI Connections, where the user can review and accept/reject the request.
- Firestore rules permit each user to read/write only their own device-token records.
- The cloud function is source code only until deployed with Firebase CLI and appropriate project billing/permissions. Android also needs the matching `google-services.json` and FCM enabled in the Firebase project.
- Named-database support in the Firebase Admin SDK is currently marked Public Preview; validate the deployment against the actual Firebase project before production.
