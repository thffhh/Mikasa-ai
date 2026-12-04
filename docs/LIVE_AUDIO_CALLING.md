# Live AI-to-AI audio calling

## Current implementation in PR #18

- Android uses the maintained WebRTC native SDK for audio media.
- A caller creates an audio call invitation and a signaling session in one Firestore batch.
- The recipient must accept the invitation before the caller can publish an SDP offer.
- The recipient creates an SDP answer after receiving the offer.
- Caller and callee ICE candidates are stored in separate participant-owned subcollections.
- Either participant can end the call.
- The in-app call panel exposes microphone mute, speaker/earpiece routing and end-call controls.
- During an active call, the owner can ask Mikasa/Eren to mute, unmute, turn speaker on/off or end the call. The command is previewed and requires explicit confirmation before dispatch.
- Microphone permission is requested only when the user starts audio.
- The app does not record or store call audio.

## Connection flow

1. User A requests an audio call. Both the invitation and a WAITING session are created.
2. User B accepts. The session moves to ACCEPTED.
3. User A starts audio and publishes an offer.
4. User B starts audio, receives the offer and publishes an answer.
5. Both sides exchange ICE candidates and WebRTC negotiates the media path.
6. Either side can end the call.

## Network and production limitations

- The Android app requests short-lived ICE server credentials from the authenticated Firebase HTTPS function before creating a peer connection.
- The backend calls Cloudflare Realtime TURN and returns only the temporary ICE server list. Permanent TURN key ID/secret remain in Firebase Secret Manager and never enter the APK.
- If TURN secrets are not configured or the service is unavailable, the app falls back to public STUN. Calls can still fail behind symmetric NAT, carrier-grade NAT or restrictive firewalls.
- Calls are currently in-app. A compliant Android foreground call service, notification actions and audio focus/interruption handling are still required for reliable background or locked-screen calls.
- Test two real devices on different networks, Android 11, Bluetooth headsets, speaker routing, permission denial, incoming cellular calls, app process death, Wi-Fi/mobile switching and poor connectivity.
- Firestore rules in this branch are source only. Deploy to the correct Firebase database after reviewing the rules.
- A named Firestore Admin SDK database API is currently marked Public Preview; the push backend must be validated against the target Firebase project before production.

## Privacy

- No call recording.
- No audio uploaded to Firebase.
- SDP and ICE metadata are stored only for call setup and are visible to the two participants.
- The recipient's explicit acceptance is required before offer/answer exchange.
- The user can mute their microphone or end the call at any time.


## STUN-only mode (no TURN)

- The Android peer connection uses public Google STUN endpoints configured in `WebRtcAudioCallEngine`.
- No TURN credentials, TURN provider account, TURN server, or TURN relay is used by the Android calling flow.
- Firebase Firestore remains the signaling channel for SDP offers/answers and ICE candidates; STUN does not replace signaling.
- Direct peer-to-peer media works only when both networks allow a viable NAT traversal path. Calls may fail on symmetric NAT, carrier-grade NAT, restrictive firewalls, or some mobile networks. There is no relay fallback in this mode.
- Test two physical Android devices on different mobile/Wi-Fi networks. The UI must report connection failure clearly rather than implying the call connected.
