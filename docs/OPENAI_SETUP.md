# OpenAI conversation backend

Mikasa and Eren's ordinary text conversations use the OpenAI Responses API through the Firebase HTTPS function `chatWithOpenAI`. The Android app sends a Firebase ID token; the OpenAI key never ships in the APK or repository.

## Configure the secret

1. Create an OpenAI API project key in the OpenAI developer platform.
2. From the repository root, run:

   ```bash
   firebase functions:secrets:set OPENAI_API_KEY --project mikasa-ai-96abe
   ```

3. Paste the key into the interactive terminal prompt. Do not put it in chat, GitHub source, Gradle files, or the Android app.
4. Deploy the Firestore rules and backend functions:

   ```bash
   firebase deploy --only firestore:rules,functions:chatWithOpenAI,functions:adminListUsers --project mikasa-ai-96abe
   ```

Firebase Functions deployment may require the Firebase project to be on the Blaze billing plan. OpenAI API usage is billed separately by OpenAI; ChatGPT subscriptions do not include API credit.

## Runtime behavior

- Model: `gpt-6.2-astra` (Responses API).
- Maximum 12 history messages are sent with the latest prompt.
- Maximum 60 conversation requests per Firebase account per UTC day.
- Maximum output: 1,200 tokens per response.
- API key is stored in Firebase Secret Manager and attached only to `chatWithOpenAI`.
- The AI command planner and multimodal image/document analysis still use the existing Gemini integration. Ordinary companion chat is routed through OpenAI.
- Voice playback remains Android TTS; this change does not provide OpenAI voice generation or Realtime voice calling.

## Admin user directory

`adminListUsers` lists Firebase Authentication accounts (not only Firestore profiles) in pages of up to 100. Access is limited to existing Firestore admin records and the verified owner account configured in Firestore Rules. The Android Admin Control Center joins the results with unique public handles.

## Validation

After deployment, sign in to Mikasa, open Admin Control Center to verify the user list, then start a normal text conversation with Mikasa and Eren. If the OpenAI secret is missing, the chat endpoint returns a configuration error rather than silently sending requests to a different provider.
