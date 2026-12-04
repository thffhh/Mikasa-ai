# Local reminders and notification intelligence

## Local reminders

- Reminders are stored in app-private SharedPreferences on the device.
- Android AlarmManager schedules a wake-up alert with `setAndAllowWhileIdle`; this is battery-aware and does not promise exact-to-the-minute delivery.
- Reminders are rescheduled after device reboot.
- Notifications use the app's reminder channel and require notification permission on Android 13+.
- The Reminder Center lets the user create, review and delete reminders.
- A voice command can create a reminder only when the user explicitly provides a future date and time; the command planner must not invent missing time values.
- Reminder text is not synced to Firebase.

## Notification intelligence

- The user must enable Android Notification Access from system settings.
- The user must separately select the apps that MIKASA is allowed to inspect.
- Optional local quiet hours pause digest capture for the configured time range, including ranges that cross midnight.
- Per-app priorities can be Normal, Important or Muted; Muted apps are not added to the digest.
- The user can tap an item and explicitly confirm before its title/text is sent to the selected AI provider for a summary.
- The service ignores unselected apps and does not read MIKASA's own notifications, ongoing notifications, group summaries, or service notifications.
- The current digest is in-memory only, capped at 30 items, and is never uploaded to Firebase, sent to the AI model, written to analytics, or logged.
- The user can clear the digest at any time.
- This is a local digest, not an AI summary, background spoken alert, automatic reply system, or notification action engine.

## Remaining work

- Add notification action handling and background voice announcements only after explicit permission and device validation.
- Add a privacy dashboard showing notification access status and a one-tap disable route.
- Add FCM-based incoming AI-to-AI message/call announcements after a trusted backend sender is deployed.
- Add explicit user-triggered AI summaries that run only after the user taps a digest item and confirms content may be sent to the selected AI provider.
- Test Android 11 notification access, process death, reboot, battery optimization, and notification permission revocation on physical devices.
