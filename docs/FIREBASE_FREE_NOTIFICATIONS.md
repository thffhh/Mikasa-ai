# Firebase-free Mikasa notifications

This change adds an Android-owned notification foreground service that listens to the signed-in user's Supabase Realtime INSERT events for `direct_messages` and `call_invitations`, then posts local Android notifications.

## Delivery model

- No FCM token, Firebase Messaging API, ntfy, UnifiedPush distributor, or additional user-installed app is used by this service.
- The app maintains a Supabase Realtime WebSocket while the Android foreground service is alive.
- The service posts a persistent low-priority notification while listening and high-priority local notifications for incoming message/call requests.
- Tapping an incoming notification opens the existing Connect route and passes the request ID.

## Important limits

This is a live connection, **not a push service**. It cannot wake an app that Android has force-stopped, guarantee delivery after process termination, work without network access, or bypass Doze/OEM battery restrictions. The user must launch Mikasa and authenticate with Supabase so the service can start. Android may stop it; opening the app again is the recovery path.

The app's root navigation and workspace are still Firebase-backed. The Supabase email/password screen is not yet wired into the app root, so this service is an integration component and is not yet active in the released app flow. Firebase dependencies and the legacy Firebase messaging service are intentionally retained until the remaining Firebase-backed auth/workspace repositories are migrated and tested. Removing them now would break existing screens.

## Next migration work

1. Wire Supabase email/password auth into the root app and migrate the workspace repositories to the Supabase user UUID.
2. Wire the Supabase audio-call screen and message UI to the Supabase communication/realtime layer.
3. Remove the legacy Firebase auth, Firestore, Storage, App Check and Messaging dependencies only after all callers have been migrated.
4. Test on two physical Android phones, including background/Doze/reconnect behavior.
