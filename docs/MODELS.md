# AI models and sign-in

OpenPhoneUse has no model of its own. You choose who runs the AI, and what a task needs goes straight from your phone to that provider.

## What you can use

- **ChatGPT plan:** sign in with ChatGPT and use your plan's usage (OpenAI's "Sign in with ChatGPT" for apps). The app lists the models your account offers, such as GPT-6.3 Astra, GPT-6.2 Sol and GPT-6.1 Terra.
- **OpenAI API key:** the same models, billed per token.
- **Claude, Grok or Gemini:** paste that provider's API key. Signing in with a Claude or Gemini subscription is not offered, because their terms do not allow other apps to use it.
- **Other (OpenAI-compatible):** pick a hosted service (OpenRouter, Groq, Mistral, Together, DeepSeek, Cerebras, Fireworks, Kimi, Z.ai, Qwen, MiniMax, Hugging Face, NVIDIA, SambaNova, DeepInfra, Nebius, SiliconFlow, Cohere, Upstage, CLOVA Studio) or a server on the phone (Ollama, LM Studio, vLLM, llama.cpp, Jan), or enter any server's base URL, then choose a model from the list it offers. A local server may need no key. The model must support tool calling, and the app always sends screenshots, so choose a model that can read images. Plain http works only for a server on the phone itself (localhost); use https for anything else.

By default GPT-6.3 Astra makes the decisions with fast mode on, and a lighter helper model does repetitive screen work. You can switch the AI, the model and fast mode from the model sheet in the chat; how long the model thinks is set automatically (medium). Fast mode is available with an OpenAI API key and a ChatGPT plan. It may be refused for some models or accounts, and the app then leaves it out.

## Cost

### Custom server API format

In the custom server connection form, choose **Chat Completions** (the default for existing settings) or **Responses API** before saving. Use Responses for gateways that reject `/chat/completions` and require `/responses`. Enter the base URL, such as `https://example.com/v1/`; a pasted `/responses` URL is normalized automatically. Both formats use the server's `/models` catalog. Selecting a format does not test inference or guarantee that every model supports images and tools. Hosted web search, priority tier and WebSocket transport remain disabled for custom servers.

The **Custom APK** GitHub Actions workflow builds a debug-signed installable APK and uploads it as an artifact after tests and lint pass. This is a development build, not an official release; its signature differs from the official app.

The app is free and MIT-licensed. Model usage is paid to your provider: signing in with ChatGPT uses your ChatGPT plan's usage, and an API key is billed per token. Fast mode uses OpenAI's priority tier, so it uses your plan faster or can cost more on the API.

## Web search

Questions use the provider's own hosted web search with OpenAI and Claude. It is not available with Grok or Gemini.

## Skydive

Skydive has its own ChatGPT sign-in and its own risks. Read [SKYDIVE.md](SKYDIVE.md) before you use it.

How each provider is wired in is in [ARCHITECTURE.md](ARCHITECTURE.md#model-providers).
