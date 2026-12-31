# AI provider setup — source milestone 0.33.0

AI is disabled by default. Prewritten offline dialogue remains available without an API key or internet connection.

After the first launch, edit `config/ancientbuilders-common.toml`:

```toml
[dialogue]
    aiEnabled = true
    offlineFallback = true
    provider = "gemini"
    fallbackProviders = "openrouter,cohere"
    geminiApiKey = "YOUR_GEMINI_KEY"
    cohereApiKey = "YOUR_COHERE_KEY"
    openrouterApiKey = "YOUR_OPENROUTER_KEY"
    customApiKey = ""
    geminiModel = "gemini-3.8-flash"
    cohereModel = "command-a-plus-05-2026"
    openrouterModel = "openrouter/free"
    customModel = ""
    customEndpoint = ""
    timeoutSeconds = 25
```

The selected primary provider is tried first. The fallback list is tried in order; providers without a required key are skipped. A provider that repeatedly fails enters a per-provider exponential cooldown (15, 30, 60, 120, then 180 seconds maximum); a successful response clears that provider’s failure history. The Conversations journal page shows configured-provider health without exposing keys or custom endpoint URLs. The `custom` adapter can be keyless for a local compatible endpoint. When all remote attempts fail, built-in offline dialogue is used if `offlineFallback = true`. The current default order is Gemini, OpenRouter free router, then Cohere trial. Change the model IDs and order as provider availability evolves.

## Cost and quota cautions

- **Gemini:** model availability, free-tier eligibility and rate limits depend on the current model and Google project/account. Check the official [Gemini API pricing](https://ai.google.dev/gemini-api/docs/pricing) before enabling usage.
- **OpenRouter:** `openrouter/free` routes to a currently available free model. Free variants are rate-limited, and available models can change. The current published limits for free variants include request-per-minute and daily caps; check [OpenRouter free models](https://openrouter.ai/collections/free-models) and [rate limits](https://openrouter.ai/docs/api_reference/limits).
- **Cohere:** trial keys are free but limited and not permitted for production/commercial use; production keys are billed. Check [Cohere rate limits](https://docs.cohere.com/docs/rate-limits) and [pricing](https://cohere.com/pricing).
- **Local/custom:** a compatible local inference endpoint can avoid per-request cloud charges, but uses the machine's own hardware and electricity.

No provider is guaranteed to remain free. Do not use AI mode until you understand the provider's current quota and billing terms. The mod does not include paid-only cloud dependencies; offline dialogue is the zero-API fallback.

## Environment-variable overrides

The following environment variables override values in the common configuration:

- `ANCIENT_BUILDERS_GEMINI_API_KEY`
- `ANCIENT_BUILDERS_COHERE_API_KEY`
- `ANCIENT_BUILDERS_OPENROUTER_API_KEY`
- `ANCIENT_BUILDERS_CUSTOM_API_KEY`
- `ANCIENT_BUILDERS_GEMINI_MODEL`, `ANCIENT_BUILDERS_COHERE_MODEL`, `ANCIENT_BUILDERS_OPENROUTER_MODEL`, `ANCIENT_BUILDERS_CUSTOM_MODEL`
- `ANCIENT_BUILDERS_CUSTOM_ENDPOINT`

Never commit the config file, environment dumps or credentials. API keys must not be copied into chat logs or issue reports. When AI is enabled, dialogue and the bounded memory context are sent to the selected cloud provider. Gemini uses the stateless Interactions API with `store = false`; this prevents Gemini from storing Interaction objects, while this mod continues to keep its own persistent per-Builder memory locally in the Minecraft world save. Do not include personal/sensitive information in Builder dialogue.

## Gemini API privacy and request mode

The Gemini adapter uses `POST /v1beta/interactions`, sends the API key in the `x-goog-api-key` header, and sets `store: false`. It is stateless at the provider: the mod sends its own bounded character context on each turn and does not use provider-side conversation IDs. The API documentation identifies Interactions as the recommended API and documents `store=false` as the opt-out from provider-side Interaction storage. See the [official Interactions API overview](https://ai.google.dev/gemini-api/docs/interactions-overview). The existing `gemini-3.8-flash` model identifier is listed as supported in that API model table.

## Deliberately excluded

OpenAI-hosted and Claude-hosted providers are not built-in options. The `custom` adapter is a generic compatible HTTP endpoint selected by the user; it is not a recommendation to use either excluded provider.

## Optional local text-to-speech

TTS is independent of the LLM provider and is disabled by default. In the `[voice]` section:

```toml
[voice]
    enabled = true
    provider = "system"
    voice = "default"
```

The system adapter calls Windows SAPI on Windows, the built-in `say` command on macOS, or `espeak-ng` on Linux. On Linux, install `espeak-ng` or set `ANCIENT_BUILDERS_ESPEAK` to the executable path. Set `voice` to an installed system voice name (or an espeak voice). Speech runs asynchronously and only reads the Builder reply; failure to find a voice engine/audio device is harmless. `/ancientbuilders voice test` queues a short local test once TTS is enabled. No cloud TTS provider or voice cloning is included.


### Custom endpoint transport safety

Custom OpenAI-compatible endpoints can use HTTPS remotely. Plain HTTP is accepted only for local loopback hosts (`localhost`, `127.0.0.1` or `::1`) for local inference; remote cleartext endpoints are rejected before a configured bearer token can be sent. Do not embed credentials in the endpoint URL.
