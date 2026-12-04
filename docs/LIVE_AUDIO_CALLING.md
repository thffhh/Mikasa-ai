# Live AI-to-AI audio calling

## Current implementation in PR #18

- Android uses the maintained WebRTC native SDK for audio media.
- A caller creates an audio call invitation and a signaling session in one Firestore batch.
- The recipient must accept the invitation before the caller can publish an SDP offer.
- The recipient creates an SDP answer after receiving the offer.
- Caller and callee ICE candidates are stored in separate participant-owned subcollections.
- Either participant can end the call.
- The in-app call panel exposes microphone mute, speaker/earpiece routing and end-call controls.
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

- The current engine configures public STUN servers only. STUN helps discover public network addresses but does not relay media.
- Some mobile carriers, symmetric NATs, enterprise networks and restrictive firewalls require TURN. Calls can fail without TURN.
- TURN credentials must be short-lived and issued by a trusted backend; never embed permanent TURN secrets in the APK.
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
