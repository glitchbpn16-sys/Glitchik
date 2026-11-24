# Glitch Agent Connect

Standalone Android app project (Kotlin + Jetpack Compose) for AI provider connections, MCP tools, Shizuku permission diagnostics, device health snapshots and remote coding-agent handoff.

## Current scope

- Store provider URL, model and API key with AES-GCM using a key generated in Android Keystore.
- Send bounded, user-triggered test requests using OpenAI Responses, OpenAI Chat Completions-compatible, Anthropic Messages or Gemini generateContent protocols. OpenAI-compatible endpoints include many hosted and local services.
- Connect to remote MCP Streamable HTTP servers with a user-supplied Bearer token. The app displays each discovered tool's description and input schema, restricts invocation to tools returned by that connection, and requires a separate confirmation before each call. JSON arguments are capped at 16 KB. Bearer tokens are not forwarded across redirects.
- Manually select a discovered MCP tool, edit its JSON arguments, and invoke it after reviewing and approving that exact call.
- OpenAI Chat Completions-compatible, Anthropic Messages and Gemini generateContent providers can receive the connected MCP tool catalog (up to 50 tools, 64 KB of schema JSON total) and propose one function call per turn. Agent Connect shows the model's exact tool name, description, schema and arguments, then requires a separate approval before calling it. Tool schemas are capped at 6 KB each; arguments at 16 KB. The result is returned to the provider for one follow-up answer. Multiple simultaneous calls and autonomous multi-step loops are deliberately not enabled.
- Changing the endpoint, Bearer token, provider URL, model, API key or prompt clears any pending tool proposal, its approval and the previous result. Tool descriptions and results are treated as untrusted data in model instructions.
- OpenAI Responses, OpenAI Chat Completions-compatible, Anthropic Messages and Gemini generateContent support one MCP function proposal at a time; availability depends on the selected model, API key, account and provider-side tool-calling support.
- Optionally host a local MCP server at `http://127.0.0.1:8766/mcp` with a random Bearer token. The token stays hidden in the UI and can be copied using a button.
- Local MCP tools expose on-demand device diagnostics (including the safe recommendations) and Shizuku permission status.
- A local MCP tool can propose opening a whitelisted Android Settings screen; the user must confirm inside the app before the screen is opened.
- Display Shizuku binder and permission state. This build does not run shell commands or directly change system settings.
- Take a one-time snapshot of available RAM, battery saver, charge and thermal status. Generate conservative recommendations for high temperature, low memory and low charge; these are advice only and never alter device settings.

The built-in provider client supports OpenAI Responses API, OpenAI Chat Completions-compatible endpoints, Anthropic Messages, Gemini generateContent, Cohere Chat v2, GigaChat's OAuth + Chat Completions flow, and Yandex AI Studio Chat Completions. The Yandex profile uses `Authorization: Api-Key`, extracts the Folder ID from `gpt://<folder-id>/yandexgpt/latest` and sends it in `OpenAI-Project`. It uses the shared OpenAI-compatible MCP function-calling adapter: one proposed tool call is validated against the connected tool catalog and requires explicit on-device approval. Model-list discovery is still manual. Other API formats need a dedicated adapter or gateway. MCP can connect to tools exposed by other applications when they provide an API, MCP server or supported plugin. The app does not scrape API keys from repositories or provide third-party tokens. OAuth requires each provider's own official flow.

## OpenCode Server

- Connect to an OpenCode Server using its HTTPS URL, username (normally `opencode`) and server password. The server password is encrypted through Android Keystore.
- Check `/api/info`, create a session, submit a user-approved coding task through the session prompt API and request recent assistant messages.
- The connector does not call OpenCode shell or command endpoints directly. The remote OpenCode server and its configured agent still control their own workspace tools and permissions; review those settings and all file changes in the remote workspace.
- For the Codespaces example in `glitchbpn16-sys/OpenCode-Cloud`, the configured server uses port 4096. The forwarded URL must be supplied by the user and protected by HTTPS/Basic Auth.
- Coding tasks run on the remote server, not on the Android phone. Requests are submitted only after the user presses the send button.

## Build

Toolchain: Android Gradle Plugin 9.3.1, Kotlin/Compose Compiler 2.4.21, Gradle 9.7.0, JDK 17 and Android SDK 37. The project temporarily opts out of AGP built-in Kotlin so the compiler version matches MCP Kotlin SDK 0.16.0.

From repository root:

    gradle --no-daemon -p apps/glitch-agent-connect :app:testDebugUnitTest
    gradle --no-daemon -p apps/glitch-agent-connect :app:assembleDebug

APK: `apps/glitch-agent-connect/app/build/outputs/apk/debug/app-debug.apk`.

## Energy policy

No periodic polling, auto-starting agents or permanent wake lock. Remote MCP is connected only on demand and disconnects when the Activity leaves the foreground. The optional loopback MCP server is manually started and stops when the Activity leaves the foreground. HTTP requests have bounded timeouts. MCP sessions are limited to two with a short idle timeout. Device diagnostics are on-demand.

## Device-control boundary

Shizuku permissions differ between ADB and root and between Android versions. This version reads permission and UID only. Remote agents can propose opening a small set of Android Settings screens, but cannot apply settings, execute arbitrary shell commands, access private app data or flash firmware. No automated bootloader unlocking or bypassing device protections is included. Any future write operations must be allowlisted, previewed and confirmed individually.

## Permissioned app launching

The local MCP server exposes:
- `list_launchable_apps`: lists user-launchable apps (label and package name) only; read-only.
- `propose_launch_app`: creates a proposal for a selected package in normal or adjacent-window mode.

Neither tool launches an app. Glitch Agent Connect displays the exact target and requested mode in the foreground UI; the user must tap **Подтвердить запуск**. The app revalidates that the package is still launchable before asking Android to start it.

Adjacent mode uses Android's `FLAG_ACTIVITY_LAUNCH_ADJACENT` with `FLAG_ACTIVITY_NEW_TASK`. It is only a request: Android, the device launcher and the target app determine whether split-screen/adjacent placement is available. Unsupported launches may be opened normally or rejected by Android.

The manifest uses an intent-scoped `<queries>` declaration for launcher activities instead of requesting `QUERY_ALL_PACKAGES`. No arbitrary shell command, silent settings toggle, accessibility takeover or unattended automation is added.

## Voice input and approved system navigation

- **Сказать запрос** opens Android's one-shot speech-recognition UI after the app requests microphone permission. When a supported provider and MCP connection are already active, the recognized text is sent as a user-initiated request to prepare one possible tool action.
- The model can only propose a whitelisted MCP tool. The app displays the exact target and arguments; the user must approve the action before it is executed. If no MCP connection is active, the transcript remains in the editable prompt field.
- The local MCP server can propose opening Display, Battery, Network, Wi-Fi, Bluetooth, Storage, or this app's details in Android Settings. Each proposal is shown in the app and requires a separate confirmation.
- Android still controls restricted toggles. This app opens the relevant settings page; it does not silently turn radios or system features on/off.
- There is no always-listening hotword, microphone background service, or continuous audio capture.


## AI provider profiles and model catalogue

Built-in connection templates are available for Google Gemini, OpenRouter, Groq, Cloudflare Workers AI, DeepSeek, Mistral, Hugging Face Inference Providers, NVIDIA NIM, Cohere, Novita AI, SenseNova, OpenCode Zen, Pollinations BYOP, OpenAI Responses, Anthropic Messages, xAI, GigaChat, Yandex AI Studio, local Ollama-compatible servers, and custom OpenAI-compatible endpoints.

- Each provider profile stores its own URL, protocol, model ID and API key. Values are encrypted with Android Keystore AES-GCM. Selecting another provider no longer overwrites the previous provider's saved credentials.
- The model catalogue action uses the provider's standard model-list endpoint when available: OpenAI-compatible `/models`, Anthropic `/v1/models`, and Gemini `/v1beta/models`. Some gateways and local servers do not expose model discovery; set the exact Model ID manually in that case.
- OpenAI Responses, OpenAI Chat Completions-compatible, Anthropic Messages and Gemini generateContent can propose one MCP tool call. The app validates that the proposed name exists in the connected server, displays its exact schema and arguments, and requires a separate approval. The result is sent for one final answer; there is no autonomous multi-step loop.
- Tool calling is model-dependent. A model may be listed by a provider but not support function calling, JSON schema or every tool parameter. A provider's model catalogue is not a promise that the model is free or enabled for the user's account.
- OpenRouter's `openrouter/free` dynamically routes to a currently available free model. OpenRouter currently documents 20 requests/minute and 50 requests/day for free model variants; availability and limits can change. Failed attempts count toward the daily cap.
- Google AI Studio offers free access to selected Gemini models, but Google's free-tier terms state that submitted content may be used to improve products. Do not send private source code, credentials, personal data or unreleased confidential material through that tier.
- Cloudflare Workers AI documents 10,000 Neurons/day on the Workers Free plan. Consumption depends on model and workload; some models require paid billing. The template URL requires replacing `REPLACE_WITH_ACCOUNT_ID` with the account ID.
- Mistral Free mode does not include developer API access; API keys require billing activation and usage is billed by tokens. Hugging Face pricing documentation differs between versions, so do not assume a guaranteed free included balance.
- NVIDIA NIM offers hosted developer-preview access to eligible NVIDIA Developer Program accounts, subject to model-specific limits. Cohere trial Chat keys are limited to 1,000 calls/month and 20 requests/minute per model. Novita referral credits or a $0 model listing are not a permanent free tier.
- DeepSeek, Mistral API, OpenAI, Anthropic and xAI should be treated as billable unless the account dashboard explicitly shows a free quota or trial. Check each provider dashboard before sending requests. OpenAI API billing is separate from a ChatGPT subscription.
- DeepSeek API is token-billed; the current model ID is `deepseek-flash` (V4.1-Flash-1017). Do not use legacy `deepseek-v4-flash` identifiers for new setups.
- Mistral Free mode does not include API access. API keys and requests require billing activation; this app labels Mistral as billable.
- Hugging Face free-credit information differs between documentation versions, so the preset does not promise free usage. Check the live account billing screen first.
- NVIDIA NIM hosted APIs offer free developer prototyping access for eligible NVIDIA Developer Program accounts; model availability and rate limits are endpoint-specific.
- Cohere trial Chat keys have a bounded evaluation allowance (1,000 calls/month and 20 requests/minute per model); the mobile adapter currently supports text only, not MCP tools.
- Novita AI is an OpenAI-compatible endpoint. Referral credits and occasional $0 models are not a permanent free tier; inspect the current model catalog and per-model price before sending requests.
- SenseNova Public Beta currently documents 1,500 calls per model per rolling five-hour window for selected models. The current Flash-Lite model is `sensenova-6.8-flash-lite`; the international endpoint is `https://token.sensenova.ai/v1`, while Mainland China uses `https://token.sensenova.cn/v1`. Use the matching regional key and URL.
- OpenCode Zen currently lists several zero-priced models, but the offer is time-limited and setup asks for billing details. It is not a no-card guaranteed free tier. Select only models priced at $0 and use a strict workspace budget if the account is eligible.
- Pollinations is OpenAI-compatible at `https://gen.pollinations.ai/v1`, but generation requests spend the user's Quest or paid balance. Quest credits depend on changing grants/quests; paid-only models need paid balance. Its keys support configurable spending budgets, and mobile/front-end apps should use Pollinations Pay OAuth/PKCE rather than embedding a secret key.
- Puter.js is a browser/frontend SDK, not an ordinary native Android API endpoint. It uses a User-Pays model: each signed-in user spends their own monthly allowance, and overages may be paid by that user. Glitch Agent Connect does not currently implement Puter's account/SDK flow.
- FreeInference.dev, Awesome Free LLM APIs and similar GitHub directories are catalogues/trackers, not a universal inference endpoint. Use them to discover providers, then verify the selected route, model and price on the provider's own documentation.

- The app does not contain provider keys, create provider accounts, add billing methods, enable paid fallbacks or bypass provider quotas. Never paste keys into Git, issues or chat. Use only accounts you are permitted to use and follow each provider's current age and account terms.

Official references:
- OpenAI Responses and function tools: https://platform.openai.com/docs/guides/function-calling
- OpenAI API pricing: https://platform.openai.com/pricing/
- Gemini API models and pricing: https://ai.google.dev/gemini-api/docs/models and https://ai.google.dev/gemini-api/docs/pricing
- Groq models and OpenAI compatibility: https://console.groq.com/docs/models and https://console.groq.com/docs/openai
- OpenRouter free models and limits: https://openrouter.ai/collections/free-models
- Cloudflare OpenAI-compatible API and pricing: https://developers.cloudflare.com/workers-ai/configuration/open-ai-compatibility/ and https://developers.cloudflare.com/workers-ai/platform/pricing/
- Anthropic Messages API: https://docs.anthropic.com/en/api/messages
- xAI API documentation: https://docs.x.ai/
- DeepSeek models and pricing: https://api-docs.deepseek.com/quick_start/pricing/
- Mistral API billing and rate limits: https://docs.mistral.ai/admin/billing-usage/usage-limits
- NVIDIA NIM hosted APIs: https://docs.api.nvidia.com/nim/reference/llm-apis
- Cohere Chat v2 and rate limits: https://docs.cohere.com/v2/reference/chat and https://docs.cohere.com/v2/docs/rate-limits
- Novita OpenAI-compatible API: https://api.novita.ai/openai/v1
- SenseNova public beta and current model IDs: https://www.sensenova.ai/token-plan and https://github.com/OpenSenseNova/SenseNova-Skills/blob/main/INSTALL.md
- OpenCode Zen model list, pricing and privacy: https://dev.opencode.ai/docs/zen
- Pollinations API and user-pays authorization: https://gen.pollinations.ai/docs
- Puter User-Pays and quota terms: https://docs.puter.com/user-pays-model/ and https://docs.puter.com/rate-limits-and-quotas/
- Free API catalogues (discovery only): https://freeinference.dev/ ; https://github.com/surendranb/free-inference ; https://github.com/devanasolver/awesome-free-llm-apis
- DeepSeek API models/pricing: https://api-docs.deepseek.com/quick_start/pricing/
- Mistral API billing and limits: https://docs.mistral.ai/admin/billing-usage/usage-limits
- NVIDIA NIM hosted APIs: https://docs.api.nvidia.com/nim/reference/llm-apis
- Cohere Chat v2/rate limits: https://docs.cohere.com/v2/reference/chat and https://docs.cohere.com/v2/docs/rate-limits
- Novita API endpoint: https://api.novita.ai/openai/v1


## Remote access to a PC and Android device

Glitch Agent Connect is an AI/MCP client; it is not itself a remote-desktop server and does not silently control the host OS. Use the following dedicated tools for the actual device connection:

| Goal | Tool | Official source | What it does |
|---|---|---|---|
| Give ChatGPT/Codex access to a Windows PC from Android | ChatGPT Desktop Remote Control | https://learn.chatgpt.com/docs/remote-connections | Pair Windows host and Android phone by QR code; continue tasks, review diffs/screenshots and approve commands. Both devices must use the same account/workspace; PC must stay awake and online. |
| Mirror and control Android from Windows | scrcpy | https://github.com/Genymobile/scrcpy | USB or TCP/IP screen, keyboard/mouse control, audio forwarding on supported Android versions; no root and no companion app on the phone. Download only from the official GitHub project. |
| Remote-control Android from another device | RustDesk | https://rustdesk.com/ | Screen sharing, input control and file transfer. Android requires screen-capture and input-control permissions; special permissions are requested again when the service starts. |
| Remote-control a PC or mobile device with a managed relay | RustDesk documentation | https://rustdesk.com/docs/en/client/ | Self-hostable relay/server option; configure access passwords and trusted devices. Do not expose an unauthenticated relay or enable unattended access without a deliberate security review. |

**Recommended arrangement:** ChatGPT Remote Control for AI-assisted work on the Windows PC; scrcpy for the Redmi screen when the phone is physically connected to the PC; RustDesk only when remote access over a network is required. These tools have different roles and should not be treated as interchangeable.

**Safety boundary:** remote commands must be visible and approval-gated. Keep the Windows account password, Android unlock code, API keys and RustDesk unattended-access password private. Do not grant Android Accessibility, Shizuku, ADB or device-admin permissions to an unknown app. Do not use remote access to bypass device locks or another person's consent.

The remote connection is not yet tested on the user's hardware. ChatGPT Remote Control availability can vary by rollout/account/workspace, and RustDesk's Android input control requires manual setup.

## International provider profiles

The provider selector now contains 31 profiles total. In addition to the existing Russian, US and global routes, it includes:

- Asia: Alibaba Cloud Model Studio (Singapore workspace endpoint), Volcano Engine Ark / Doubao, Z.AI / GLM, Moonshot AI / Kimi.
- Europe: Scaleway Generative APIs (Paris), OVHcloud AI Endpoints.
- US/global: Cerebras, DeepInfra, Together AI, Fireworks AI, Perplexity Sonar.

Selecting a provider shows its usage note and an **Open official provider documentation** link in the app. The profile does not create an account, obtain an API key, confirm a free quota, or validate regional access. All credentials remain supplied by the owner and stored in Android Keystore.

Free-access labels are deliberately conservative:
- Alibaba Singapore quota is model-specific and expires after 90 days; enable Free Quota Only to prevent pay-as-you-go fallback.
- Scaleway says Generative APIs are free during beta; future general availability may be billed per token.
- Volcano Engine's worry-free mode is limited to its gifted token quota and pauses after exhaustion.
- Cerebras' advertised $5 credit is one-time, requires a valid payment method and expires after 30 days.
- OVHcloud's public playground is not a claim of free API token usage.
- DeepInfra, Together AI, Fireworks AI and Perplexity are treated as paid unless the account dashboard states otherwise.

Provider availability, account-age rules, identity verification and payment eligibility vary. Do not bypass them. Do not commit keys or share them in issue reports.

## Russia: Yandex AI Studio text profile

The `yandex-ai-studio` preset uses the official OpenAI-compatible Chat Completions endpoint:

- Base URL: `https://ai.api.cloud.yandex.net/v1`
- Authentication: `Authorization: Api-Key <API key>` (not Bearer).
- Model field: enter the complete model URI manually, for example `gpt://<folder-id>/yandexgpt/latest`.
- The Folder ID and API key belong to the user's own Yandex Cloud account. The adapter extracts the Folder ID from the model URI and sends it in the `OpenAI-Project` header. Do not commit either value to source code or send them in bug reports.
- The shared OpenAI-compatible MCP adapter supports Yandex function calling. The model may propose one tool call; the app validates it against the connected tool catalog and requires the user to review and explicitly approve it before execution.
- Model-list discovery is not yet connected for Yandex; enter the Model URI manually.
- Before sending requests, inspect the Yandex Cloud billing page and grant expiry. A trial grant is not an unlimited free API and may require a payment account/card. Do not enable auto top-up or paid fallback without an explicit spending limit.

This section is documentation only; no live Yandex API call has been made from the repository CI.
