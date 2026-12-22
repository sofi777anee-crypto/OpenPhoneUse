package com.phoneuse.app

import com.phoneuse.auth.ApiKeyAuth
import com.phoneuse.auth.CompatibleResponsesAuth
import com.phoneuse.auth.SettingsPlanStore
import com.phoneuse.model.ChatCompletionsClient
import com.phoneuse.model.ClaudeClient
import com.phoneuse.model.ModelAuth
import com.phoneuse.model.ModelClient
import com.phoneuse.model.ModelOptions
import com.phoneuse.model.OpenAiResponsesClient
import com.phoneuse.usage.PlanLimitsFeed
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient

data class ModelSelection(
    val mode: AuthMode,
    val main: String,
    val light: String?,
    val baseUrl: String = "",
    val compatibleApi: CompatibleEndpoints.Api = CompatibleEndpoints.Api.CHAT_COMPLETIONS,
) {
    val quick: String get() = light ?: main
}

/** Where a run's model calls go, as the settings say (see [AgentRunner.resolveBackend]); [client] builds one. */
sealed interface ModelBackend {
    val selection: ModelSelection
    val mode: AuthMode get() = selection.mode

    /** A client for [options]. */
    fun client(options: ModelOptions, http: OkHttpClient): ModelClient

    /** The quick model for side calls (helper, suggestions, briefs); null = this provider has none, use the chosen one. */
    val lightModel: String? get() = selection.light

    class OpenAi(override val selection: ModelSelection, val auth: ModelAuth) : ModelBackend {
        // The plan route's responses may carry its 5-hour and weekly limits; they are read on the way through.
        override fun client(options: ModelOptions, http: OkHttpClient): ModelClient =
            OpenAiResponsesClient(auth, options, if (auth.planUsage) PlanLimitsFeed.watching(http) else http)
    }

    class Claude(private val apiKey: String, override val selection: ModelSelection) : ModelBackend {
        // Fast mode is OpenAI's priority tier.
        override fun client(options: ModelOptions, http: OkHttpClient): ModelClient =
            ClaudeClient(ClaudeClient.sdkClient(apiKey), options.copy(fast = false))
    }

    class Chat(override val selection: ModelSelection, private val endpoint: ChatCompletionsClient.Endpoint, private val apiKey: String) : ModelBackend {
        override fun client(options: ModelOptions, http: OkHttpClient): ModelClient =
            ChatCompletionsClient(endpoint, apiKey, options.copy(fast = false, webSearch = false), http)
    }

    class CompatibleResponses(override val selection: ModelSelection, private val apiKey: String) : ModelBackend {
        override fun client(options: ModelOptions, http: OkHttpClient): ModelClient =
            OpenAiResponsesClient(
                CompatibleResponsesAuth(selection.baseUrl, apiKey),
                options.copy(fast = false, webSearch = false, useSocket = false),
                http,
            )
    }
}

/**
 * The provider and sign-in these settings choose, or null when it has nothing configured (signed out, no key).
 * [planAuth] is the caller's one plan sign-in.
 */
internal suspend fun SettingsStore.chosenBackend(planAuth: ModelAuth): ModelBackend? {
    val selected = modelSelection()
    val mode = selected.mode
    return when (mode) {
        AuthMode.CHATGPT -> if (SettingsPlanStore(this).load() != null) ModelBackend.OpenAi(selected, planAuth) else null
        AuthMode.API_KEY -> apiKey.first().takeIf { it.isNotBlank() }?.let { ModelBackend.OpenAi(selected, ApiKeyAuth(it)) }
        AuthMode.CLAUDE -> providerKey(mode).first().takeIf { it.isNotBlank() }?.let { ModelBackend.Claude(it, selected) }
        AuthMode.GROK, AuthMode.GEMINI -> providerKey(mode).first().takeIf { it.isNotBlank() }?.let { key ->
            ModelBackend.Chat(selected, ModelProviders.endpoint(mode)!!, key)
        }
        AuthMode.COMPATIBLE -> compatibleCredentials().takeIf { (base, _) ->
            base.isNotBlank() && base == selected.baseUrl && selected.main.isNotBlank()
        }?.let { (base, key) ->
            if (selected.compatibleApi == CompatibleEndpoints.Api.RESPONSES) ModelBackend.CompatibleResponses(selected, key)
            else ModelBackend.Chat(selected, ModelProviders.compatibleEndpoint(base), key)
        }
    }
}
