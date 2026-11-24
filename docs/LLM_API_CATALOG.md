# Каталог LLM API, бесплатных уровней и каталогов моделей

**Проверено 24 ноября 2026 года.** Это каталог маршрутов и типов доступа, а не обещание безлимитного бесплатного API. Квоты меняются по модели, региону, аккаунту, плану и времени; перед первым запросом проверяй официальную страницу провайдера и цену выбранной модели.

## 0. Российские варианты и оплата в РФ

| Сервис | API | Что по бесплатности и оплате |
|---|---|---|
| [GigaChat API](https://developers.sber.ru/docs/ru/gigachat/individuals-quickstart) | Native OAuth + Chat Completions | В действующей документации описан Freemium для физических лиц, но с 01.09.2026 новые клиенты направляются на Cloud.ru для платного доступа. 365 млн токенов — условия для действующих пользователей, не обещание новым аккаунтам; бесплатный Freemium только для личного некоммерческого использования. |
| [Yandex AI Studio](https://yandex.cloud/ru/docs/overview/api) | REST/gRPC, OpenAI-compatible Chat Completions/Responses | Стартовый грант до 4 000 ₽ для физлица на 60 дней, если российская банковская карта привязана при создании платежного аккаунта. Новые физлица работают в платном режиме; после исчерпания гранта/окончания срока расход может стать платным. В Glitch Agent Connect есть Chat Completions адаптер с `Authorization: Api-Key`, `OpenAI-Project` из Folder ID и ручным Model URI; function calling подключён через общий MCP-адаптер и требует подтверждения действия. Каталог моделей пока вводится вручную. |
| [Cloud.ru Foundation Models](https://cloud.ru/docs/foundation-models/ug/topics/api-ref) | OpenAI-compatible API | API тарифицируется по выбранной модели. Стартовый грант Cloud.ru для физлиц не покрывает Foundation Models; рекламный грант 20 000 ₽ предназначен для юрлиц и ИП. Не считать бесплатным источником токенов. |
| [Локальные модели](https://github.com/ggml-org/llama.cpp) | llama.cpp / Ollama | Нет оплаты за API-токены и не нужна карта, но модели исполняются на твоём CPU/GPU/RAM. Для Redmi и ПК с 4 ГБ RAM подходят только маленькие квантованные модели и короткие тесты. |

Yandex Cloud требует платёжный аккаунт даже для ряда бесплатных сервисов; стартовый грант связан с привязкой российской карты и ограничен по сроку. Не включать автопополнение или платный fallback. Для несовершеннолетнего проверять условия регистрации и биллинга с законным представителем; возрастную проверку не обходить.

## 1. Действительно полезные бесплатные/условно бесплатные API

| Провайдер | API / модель | Как устроена бесплатность | Важные ограничения |
|---|---|---|---|
| [Google AI Studio / Gemini](https://ai.google.dev/gemini-api/docs/pricing) | Gemini API, включая отдельные Flash/Gemma модели | Выбранные модели имеют бесплатные квоты, без оплаты за каждый запрос в пределах лимита | Квоты зависят от модели/региона/проекта; условия использования данных бесплатного уровня отличаются от платного. Не отправлять секреты и приватный код без проверки условий |
| [Groq](https://console.groq.com/docs/rate-limits) | OpenAI-compatible Chat Completions, Whisper | Бесплатный доступ для подходящих аккаунтов и моделей, лимиты по RPM/TPM/дню | Смотри конкретную модель в Console. Developer tier нельзя считать бесплатной квотой |
| [OpenRouter Free](https://openrouter.ai/collections/free-models) | `https://openrouter.ai/api/v1`, `openrouter/free` и модели с суффиксом `:free` | Переменный каталог моделей с нулевой ценой за токен | Публичные лимиты: 20 RPM и 50 RPD для free variants; каталог и лимит меняются. Ошибочные запросы могут расходовать квоту |
| [Cloudflare Workers AI](https://developers.cloudflare.com/workers-ai/platform/pricing/) | OpenAI-compatible endpoint на аккаунте Cloudflare | Workers Free: 10 000 Neurons в сутки, общий лимит на модели | Это не фиксированное число токенов; стоимость модели выражена в Neurons. Некоторые модели требуют платный план. Нужны Account ID и API token |
| [NVIDIA NIM](https://docs.api.nvidia.com/nim/reference/llm-apis) | `https://integrate.api.nvidia.com/v1/chat/completions` | Hosted developer-preview доступ для подходящих участников NVIDIA Developer Program | Модели, очередь, лимиты и условия меняются. Не production SLA и не гарантированная круглосуточная скорость |
| [Cohere Trial](https://docs.cohere.com/v2/docs/rate-limits) | Chat v2, Embed, Rerank | Бесплатный trial key для ограниченного тестирования | Chat: до 20 RPM и 1 000 API calls/month для trial key. В Glitch Agent Connect сейчас текстовый Chat v2 адаптер, без MCP tool calling |
| [SenseNova Public Beta](https://www.sensenova.ai/token-plan) | OpenAI-compatible `/v1/chat/completions`; `sensenova-6.8-flash-lite` | Публичная бета: 1 500 вызовов на модель за скользящее окно 5 часов для выбранных моделей | Регион ключа должен совпадать с endpoint: international `token.sensenova.ai`, Mainland China `token.sensenova.cn`. Квота/модели могут измениться |

## 2. Временные нулевые цены, trial и сервисы с оплатой

| Сервис | Что может быть доступно | Почему это не гарантированно бесплатный API |
|---|---|---|
| [OpenCode Zen](https://dev.opencode.ai/docs/zen) | Список проверенных coding-моделей, включая временные модели с ценой $0: Big Pickle, DeepSeek V4 Flash Free, Nemotron и др. | Для Zen просят billing details; цены других моделей указаны в том же каталоге, а некоторые $0-акции ограничены по времени. Не включать авто-fallback на платные модели |
| [Pollinations API](https://gen.pollinations.ai/docs) | OpenAI-compatible text API, а также image/video/audio/embeddings; OAuth/PKCE для мобильных/браузерных приложений через Pollinations Pay | Запросы расходуют пользовательский Quest или paid balance. Quest credits зависят от задач/грантов и не гарантированы; paid-only модели требуют платный баланс. Секретный ключ `sk_` имеет настраиваемый бюджет |
| [Puter.js](https://docs.puter.com/user-pays-model/) | JavaScript SDK для браузерных приложений, пользовательская квота на AI/хранилище | Это User-Pays, а не общий API-ключ: каждый вошедший пользователь расходует свой месячный лимит, а перерасход оплачивает сам пользователь. Не является native Android REST endpoint |
| [Novita AI](https://novita.ai/docs/) | OpenAI-compatible Chat Completions, иногда реферальные кредиты или отдельные модели с $0 ценой | Реферальные/промо-кредиты не постоянный бесплатный план; проверяй модель и цену в live catalog |
| [DeepSeek API](https://api-docs.deepseek.com/quick_start/pricing/) | OpenAI-compatible Chat Completions и Responses API; Flash/Pro модели | API тарифицируется по токенам. Бесплатный сайт/приложение DeepSeek не означает бесплатный API |
| [Mistral API](https://docs.mistral.ai/admin/billing-usage/usage-limits) | Developer API и Chat Completions | Mistral Free mode для чат-инструментов/Vibe/Studio не включает Developer API; для API требуется billing activation |
| [Hugging Face Inference Providers](https://huggingface.co/docs/inference-providers/pricing) | Каталог routed open models и единая API-точка | Условия встроенных кредитов менялись/различаются между документами. Не считай баланс включённым без проверки аккаунта |
| [OpenAI API](https://platform.openai.com/pricing/) | Responses API и Chat Completions-compatible инструменты | API оплачивается отдельно от подписки ChatGPT |
| [Anthropic API](https://docs.anthropic.com/en/api/messages) | Messages API | Оплачивается по тарифам API; Claude.ai подписка не является API-кредитом |
| [xAI API](https://docs.x.ai/) | OpenAI-compatible Chat Completions | Считать платным, пока dashboard не показывает доступный trial или нулевую квоту |
| [Cerebras](https://www.cerebras.ai/pricing) | Промо-кредиты $5 на ограниченный период | Пробный пакет требует платёжный метод, истекает и не является no-card free tier |
| [SambaNova](https://cloud.sambanova.ai/plans) | Free plan / pay-as-you-go | Для первого API-запроса текущая страница просит добавить платёжный метод и купить кредиты |
| [DeepInfra](https://deepinfra.com/pricing) | Inference API для open models | Проверяй цену и trial в собственном аккаунте; не считать постоянным бесплатным no-card API |

## 3. Каталоги и агрегаторы бесплатных API

Эти проекты помогают найти провайдеров и проверить лимиты. Они сами по себе **не являются универсальным inference endpoint** и не дают одну общую квоту/ключ.

- **FreeInference.dev** — https://freeinference.dev/  
  Машиночитаемый каталог, около 50 провайдеров и 367 моделей по состоянию на 22.11.2026. Есть `/v1/models`, JSON-данные, RSS и agent skill. Используй его для discovery, затем переходи к официальной странице провайдера; не отправляй prompt на его каталог endpoint, считая его прокси.
- **Free Inference source repository** — https://github.com/surendranb/free-inference  
  Исходный репозиторий/данные каталога FreeInference.dev.
- **Awesome Free LLM APIs** — https://github.com/devanasolver/awesome-free-llm-apis  
  Список permanent free, freemium и trial-провайдеров. Проверка в README указана на 18.10.2026; перепроверь условия.
- **Free LLM API Hub** — https://github.com/pacocartones/free-llm-api-hub  
  Каталог no-credit-card провайдеров со ссылками на официальные источники; зафиксированная в README проверка от 08.10.2026 уже старше текущей даты.
- **Free LLM listing** — https://github.com/richbrianx/free-llm-listing  
  Автообновляемый каталог, но last updated в README от 22.05.2026 — считать устаревшим кандидатом, не источником текущей доступности.
- **PricePerToken free API comparison** — https://pricepertoken.com/free-ai-api  
  Удобная таблица, но проверяй каждый claim по официальному тарифу.
- **Puter AI gateway** — https://developer.puter.com/  
  Это не free inference directory и не server API key; он передаёт расходы/квоты на вошедший пользовательский аккаунт.

## 4. Протоколы и что уже поддерживают Glitch проекты

### Glitch Agent Connect (Android)

- OpenAI Responses — text, plus one function-call proposal at a time (если модель поддерживает).
- OpenAI-compatible Chat Completions — text и MCP proposal.
- Anthropic Messages — text и tool proposal.
- Gemini generateContent — text и function-call proposal.
- Cohere Chat v2 — только text, без MCP function-calling.
- Каталог моделей: `GET /models` для OpenAI-compatible и Anthropic; Gemini `/v1beta/models`, если провайдер это поддерживает.
- Отдельные профили и ключи шифруются Android Keystore AES-GCM.

### Gemini-on-ds (Discord/Telegram bridge)

- OpenAI Responses, Anthropic Messages, Gemini generateContent и OpenAI-compatible Chat Completions.
- OpenAI-compatible adapters: OpenRouter, Groq, DeepSeek, Mistral, Cloudflare Workers AI, NVIDIA NIM, SenseNova.
- Native Cohere Chat v2 response parser.
- Cloudflare требует и API token, и Account ID. SenseNova URL ограничен двумя официальными региональными hostnames.
- Если OpenRouter key отсутствует, `AI_DEFAULT_PROVIDER` нужно задать явно; бот не выбирает потенциально платный ключ сам.
- Fallback disabled by default. Keep `AI_FALLBACK_ORDER` empty unless every model/provider is approved for charges.

### OpenCode Cloud

OpenCode can use custom providers and OpenCode Zen; its own API credentials are not shared automatically with Glitch Agent Connect or Gemini-on-ds. Check model pricing before selecting.

## 5. Privacy, age and spend protections

1. Never paste API keys in source code, GitHub commits, issues, logs, public chats or app screenshots. Store them in protected local secrets or environment variables.
2. Do not send private source code, passwords, personal data or unreleased materials to free tiers without reviewing data-use/training/retention terms.
3. A listed model may still be inaccessible to the account, may not support tools/vision, or may change its ID.
4. Keep paid fallback lists empty. Do not allow automatic selection of a billable provider simply because a key exists.
5. Providers may set account-age, guardian-consent, country and identity requirements. Use only accounts the user is eligible to use; do not bypass checks or use a false birth date.
6. No quota bypass, key scraping, shared leaked keys, card-free trial abuse or unauthorized relay is included in Glitch projects.


## 6. Regional API providers now available in Glitch Agent Connect

These profiles have been added to the provider selector. Their presence only pre-fills a documented endpoint; the owner must supply their own eligible API key and current Model ID. Every profile uses the existing OpenAI-compatible adapter unless a separate protocol is explicitly stated.

| Region | Provider / profile | Base URL in the app | Free access / billing class | Official docs |
|---|---|---|---|---|
| Asia — Singapore | Alibaba Cloud Model Studio / Qwen | `https://workspace-id.ap-southeast-1.maas.aliyuncs.com/compatible-mode/v1` | Some models have a 90-day quota in Singapore only. Turn on **Free Quota Only** before requests: by default exhausted quota may fall through to pay-as-you-go. Replace `workspace-id` with the account's Workspace ID. | [OpenAI compatibility](https://www.alibabacloud.com/help/en/model-studio/compatibility-of-openai-with-dashscope), [free quota](https://www.alibabacloud.com/help/en/model-studio/new-free-quota) |
| Asia — China | Volcano Engine Ark / Doubao | `https://ark.cn-beijing.volces.com/api/v3` | New accounts may have model-specific trial quota. **安心体验 / worry-free mode** caps inference to the gifted 500,000-token quota and pauses when exhausted; it does not cover plugins/knowledge bases. Enable it yourself in the console. | [Free quota](https://console.volcengine.com/ark/region:ark+cn-beijing/docs/free-inference-quota), [worry-free mode](https://console.volcengine.com/ark/region:ark+cn-beijing/docs/free-tokens-only-mode) |
| Asia — international | Z.AI / Zhipu GLM | `https://api.z.ai/api/paas/v4` | Account balance/resource package; do not assume recurring free tokens. Z.AI has separate coding-plan endpoints that should not be mixed with this API profile. | [API reference](https://docs.z.ai/api-reference/introduction), [MCP calling](https://docs.z.ai/guides/capabilities/mcp-call) |
| Asia — international | Moonshot AI / Kimi | `https://api.moonshot.ai/v1` | Usage billed; no recurring free quota assumed. Mainland China uses a different service host and account/model scope. | [Kimi API overview](https://platform.moonshot.ai/docs) |
| Europe — France | Scaleway Generative APIs | `https://api.scaleway.ai/v1` | Official page says the service is free while it remains in beta; future general availability switches to pay-as-you-go per token. No unlimited lifetime guarantee. | [Pricing / beta status](https://www.scaleway.com/en/generative-apis/) |
| Europe — France | OVHcloud AI Endpoints | `https://oai.endpoints.kepler.ai.cloud.ovh.net/v1` | Public playground is available without sign-in, but API use requires a Public Cloud project and access token. No recurring free token allowance is asserted here. | [Responses API](https://docs.ovhcloud.com/en/guides/public-cloud/ai-machine-learning/ai-endpoints-responses-api), [model catalog](https://www.ovhcloud.com/en/public-cloud/ai-endpoints/catalog/) |
| USA / global | Cerebras Inference | `https://api.cerebras.ai/v1` | One-time $5 promotional credit, valid 30 days, requires a valid payment method. API pauses after expiry/exhaustion unless PayGo is separately purchased; it does not automatically enroll into paid use. | [Pricing](https://www.cerebras.ai/pricing) |
| USA / global | DeepInfra | `https://api.deepinfra.com/v1/openai` | Pay-per-token by model; no continuing free allowance is assumed. | [API reference](https://github.com/deepinfra/docs/blob/main/api-reference/introduction.mdx), [quickstart](https://github.com/deepinfra/docs/blob/main/quickstart.mdx) |
| USA / global | Together AI | `https://api.together.xyz/v1` | Treat as paid unless the user's own account displays an active trial/credit. Playground access is not a free API allowance. | [Documentation](https://docs.together.ai/) |
| USA / global | Fireworks AI | `https://api.fireworks.ai/inference/v1` | Treat inference as paid unless the dashboard displays a current trial. Model catalog and image workflow APIs are separate. | [Documentation](https://docs.fireworks.ai/) |
| USA / global | Perplexity Sonar API | `https://api.perplexity.ai` | Paid API; a consumer subscription is not an API token balance. | [API documentation](https://docs.perplexity.ai/) |

**Compatibility note:** The new profiles use the shared OpenAI Chat Completions code path, including single-call MCP proposals and explicit user approval. Tool use still depends on the selected model and provider exposing standard `tool_calls`. OVHcloud's most recently documented tool calling is specifically on its Responses route; Chat Completions tool support can vary by model and must be tested separately.

**Availability note:** Not every provider will accept accounts or payment instruments issued in Russia. Some services require identity verification, a specific region, a payment method, or minimum account age. The profiles do not bypass those checks. Use provider eligibility as published by each service; do not add foreign payment details or false identity data.

