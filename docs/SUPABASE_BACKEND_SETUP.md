# Mikasa Supabase backend foundation

Supabase project: `vfotxarwwexfpoeqvqol` (Mumbai / `ap-south-1`).

## Current backend scope

The Supabase project has the following tables with RLS enabled:
- `profiles`
- `communication_preferences`
- `direct_messages`
- `call_invitations`
- `call_sessions`
- `call_ice_candidates`
- `push_tokens`
- `admin_users`

The messaging and call-signaling tables are enabled in the `supabase_realtime` publication. No service-role key is required in the Android app.

## Android public configuration

Use the Supabase project URL and a publishable key (or legacy anon key) in the Android client. A publishable key is designed to be public and is safe to ship in a client app when every exposed table has correct RLS. Never put a Supabase secret/service-role key in the APK or GitHub.

## Authentication choice

Mikasa will use Supabase email + password authentication. Email/password auth is enabled by default for hosted Supabase projects. Email confirmation is enabled by default; signup users may need to open the confirmation email before they can sign in. The hosted default email sender is rate-limited and best-effort, so it is suitable for testing but not a high-volume production email service.

## Migration status

This is a backend foundation only. The current Android `main` branch still uses Firebase Authentication, Firestore, Firebase Storage, Firebase Messaging, and Firebase AI Logic. Do not remove Firebase dependencies until the Android repositories, auth state, Gemini client, media storage, and push-notification flows have been migrated and tested.

## Call limitations

WebRTC media is peer-to-peer and independent of Supabase. Supabase Realtime carries signaling; it is not a TURN relay. STUN-only calls may fail on restrictive NAT/CGNAT networks. Background incoming-call notifications still require a trusted push sender (for example FCM with server-side credentials); never embed service-role or FCM server secrets in the app.

## Owner bootstrap

Do not make an account an admin based on editable user metadata. After the owner signs up, grant the owner role to that exact Auth user UUID from the SQL editor using a controlled administrative operation. Keep `admin_users` writes unavailable to ordinary authenticated users.
