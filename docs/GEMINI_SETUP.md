# Gemini setup for MIKASA AI

MIKASA uses **Firebase AI Logic with the Gemini Developer API** as its single AI provider.

## Model routing in the Android app

- Companion chat, image understanding, document text analysis and research synthesis: `gemini-3.8-flash`.
- Structured Android command planning: `gemini-3.5-flash-lite`.
- Both are listed as stable Firebase AI Logic models and are marked as not requiring billing when used with the Gemini Developer API. Quotas and availability still apply.

The app's normal path uses `Firebase.ai` through Firebase AI Logic. It does not need an OpenAI key, OmniRoute, Cloudflare AI gateway, Firebase Functions, or a server-side API key for ordinary Gemini calls.

## Firebase console checklist (one-time owner action)

1. Open the Firebase project `mikasa-ai-96abe`.
2. Open **AI Logic** and start the setup wizard.
3. Select **Gemini Developer API** (Google AI), not **Agent Platform Gemini API / Vertex AI**.
4. Keep the project on the **Spark** plan. Do not attach a Cloud Billing account if you do not want to add a payment method.
5. Confirm Firebase AI Logic is enabled for the project.
6. In the Android app, sign in with the configured Google account and test a short chat message, then an image prompt.

Official setup: https://firebase.google.com/docs/ai-logic/get-started
Supported models: https://firebase.google.com/docs/ai-logic/models
Pricing and free-tier requirements: https://firebase.google.com/docs/ai-logic/pricing?api=dev

## Important free-tier limits

- Free access is quota-limited (requests/minute, requests/day and token limits). It is not unlimited.
- Quotas are shared at the Google project level across users of this app.
- When the free quota is exhausted, Gemini can return a rate-limit/quota error until it resets.
- Some advanced features and media-generation models require billing; this app's default chat and command-planning models are not intended to require billing on the Gemini Developer API free tier.

## Security notes

- Do not paste a Gemini API key into chat or commit one to GitHub.
- Firebase AI Logic is the recommended app integration because the Firebase SDK routes requests through the Firebase AI Logic service and can use App Check.
- The `google-services.json` file contains Firebase client configuration, not a private server credential. Restrict the associated Google API key to the Android app's package name and signing certificate fingerprints in Google Cloud Console when the app signing identity is finalized.
- A successful APK build only proves that the APK compiled. It does not prove the Firebase project is configured or that Gemini requests work on a physical device.

## Validation checklist

- [ ] Firebase AI Logic setup completed with Gemini Developer API.
- [ ] Spark plan remains active and no billing account is attached.
- [ ] Google Sign-In works on the device.
- [ ] Text chat returns a response.
- [ ] Structured command planning returns a safe action proposal.
- [ ] Image analysis works.
- [ ] Document analysis works for supported text extraction formats.
- [ ] App Check enforcement is tested with the real app installation.
