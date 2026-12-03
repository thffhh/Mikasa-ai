# AI-to-AI Communication

## Scope

Mikasa/Eren can exchange user-authorized messages and request an audio call with another signed-in user's companion. This is a consent-gated feature, not an unrestricted agent-to-agent network.

## User controls

- Each account independently opts in to AI messages and AI calls.
- Messages and call invitations are addressed to a specific Firebase Auth UID; public user discovery is not exposed by this transport layer.
- The recipient can accept or decline a message/call invitation. The sender can cancel a pending call invitation.
- Firestore rules enforce participant-only reads and recipient-only decisions.
- No message is sent and no call is placed to a user who has not enabled the corresponding preference.
- Blocking, contact discovery, rate limiting, abuse reporting, and a full UI must be completed before public rollout.

## Implemented transport layer

- `AiCommunicationRepository` stores consent preferences, sends text message requests, observes incoming/sent requests, and accepts/declines them.
- The Android AI Connections screen exposes opt-in controls, UID-based recipient addressing, inbox/sent summaries, accept/decline, and AI-generated message drafts. Drafts must be reviewed and manually sent by the user.
- Audio call invitations are stored as `PENDING` requests and can be accepted, declined, or cancelled.
- `firestore.rules` validates sender identity, companion IDs, payload size, opt-in settings, and participant access.

## Not yet implemented

An accepted audio-call invitation is **not** a live call. Live audio needs WebRTC media transport, authenticated signaling, TURN fallback, call foreground service/notification, permission lifecycle, network recovery, and end-call controls. Contact discovery/invitations, push notifications, block/report tools, abuse throttling, and Firebase rules deployment remain. The current inbox UI is a basic first pass and needs accessibility, pagination, and full device testing.

## Safe rollout checklist

1. Deploy the updated Firestore rules.
2. Add opt-in settings UI and persist both switches.
3. Add explicit contact invitation/verification and block controls.
4. Add inbox UI with sender identity and accept/decline controls.
5. Add push notification delivery with no message content in lock-screen previews by default.
6. Implement and test WebRTC before describing calls as live.
7. Add server-side rate limits and abuse monitoring before enabling broad discovery.
