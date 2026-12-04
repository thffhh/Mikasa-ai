# Wake phrase, privacy center and mission planner

## Wake phrase listener

- The user must explicitly enable Wake Phrase in the app and grant microphone and notification permissions.
- The service runs as a visible foreground microphone service with an ongoing notification and Stop action.
- Android on-device speech recognition is preferred when available.
- On Android versions/devices without an on-device recognizer, the feature remains unavailable unless the user explicitly enables the system speech-recognition fallback. The fallback provider may process audio remotely.
- Supported wake phrases: Hey Mikasa, Hey Eren, and the listed Bangla equivalents.
- A recognized phrase posts a notification and opens the selected companion's voice screen after the user taps it. It does not silently start a recording or submit a command.
- The listener stops after a wake phrase and must be enabled again to listen continuously.
- This is a speech-recognition based listener, not a dedicated DSP hotword engine. Battery consumption and recognition reliability vary by device/provider.
- Android 11 devices typically do not expose the modern on-device recognizer API. The default remains off; cloud/system fallback is opt-in.

## Privacy Center

- Shows microphone, notification, overlay, accessibility and notification-listener permission state.
- Provides direct links to Android system settings for reviewing and revoking permissions.
- Permission states are read from Android; this screen does not grant privileged access itself.

## Goal-to-Action Mission Planner

- Uses the active companion AI to propose 3–7 short task steps for a user goal.
- Generated steps are a preview only.
- The user must explicitly approve before tasks are created in their personal Tasks list.
- The planner prompt prohibits purchases, sending messages/calls, deletion, security changes and external device control.
- The planner does not autonomously execute external actions.

## Not yet implemented

- A dedicated low-power keyword spotting model / DSP integration.
- Automatic start of voice capture after wake phrase; current behavior opens the voice screen for a user-initiated start.
- Reliable continuous recognition and battery tests across Android 11 OEM devices.
- Full privacy export/delete workflow and remote account data erasure.
- Multi-step agent execution with cancellable per-step confirmations and recovery. Mission Planner currently produces and saves task previews only.
