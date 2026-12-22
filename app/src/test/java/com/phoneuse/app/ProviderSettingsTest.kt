package com.phoneuse.app

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.phoneuse.security.SecretBox
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the AI models page reads and removes per provider, whichever one is the default. */
class ProviderSettingsTest {
    private class MemoryPrefs : DataStore<Preferences> {
        val state = MutableStateFlow(emptyPreferences())
        private val lock = Mutex()
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            lock.withLock { transform(state.value).also { state.value = it } }
    }

    private val box = object : SecretBox {
        override fun seal(plain: String) = plain
        override fun open(sealed: String): String? = sealed
    }
    private val prefs = MemoryPrefs()
    private val settings = SettingsStore(prefs, box)

    @Test fun eachProviderKeepsItsOwnModelWhileAnotherIsTheDefault() = runBlocking {
        settings.setAuthMode(AuthMode.CHATGPT)
        settings.setModel("claude-x", AuthMode.CLAUDE)
        assertEquals("claude-x", settings.modelFor(AuthMode.CLAUDE).first())
        assertFalse(settings.modelAutoFor(AuthMode.CLAUDE).first())
        assertTrue(settings.modelAutoFor(AuthMode.GEMINI).first())
        assertEquals(ModelProviders.defaultModel(AuthMode.GEMINI), settings.modelFor(AuthMode.GEMINI).first())
    }

    @Test fun clearingTheCompatibleServerForgetsItsKeyAndModels() = runBlocking {
        settings.saveCompatibleServer("https://a.example/v1/", "key-a")
        settings.setModel("m-a", AuthMode.COMPATIBLE)
        settings.saveCompatibleServer("https://b.example/v1/", "key-b")
        settings.clearCompatibleServer()
        assertEquals("" to "", settings.compatibleCredentials())
        assertEquals("", settings.modelFor(AuthMode.COMPATIBLE).first())
        assertTrue(prefs.state.value.asMap().keys.none { it.name.startsWith("model_server_") || it.name == "model_compatible" })
    }

    @Test fun anOldScreenContentChoiceIsDropped() = runBlocking {
        prefs.edit { it[stringPreferencesKey("screen_content")] = "TEXT_ONLY" }
        settings.dropRetiredPrefs()
        assertFalse(prefs.state.value.contains(stringPreferencesKey("screen_content")))
    }

    @Test fun compatibleProtocolDefaultsToChatAndCanSwitchWithoutLosingModel() = runBlocking {
        assertEquals(CompatibleEndpoints.Api.CHAT_COMPLETIONS, settings.compatibleApi.first())
        val base = "https://a.example/v1/"
        settings.saveCompatibleServer(base, "key", CompatibleEndpoints.Api.RESPONSES)
        settings.setModel("custom-model", AuthMode.COMPATIBLE)
        settings.setAuthMode(AuthMode.COMPATIBLE)
        assertEquals(CompatibleEndpoints.Api.RESPONSES, settings.modelSelection().compatibleApi)
        assertTrue(settings.chosenBackend(UnusedAuth) is ModelBackend.CompatibleResponses)
        settings.saveCompatibleServer(base, "key", CompatibleEndpoints.Api.CHAT_COMPLETIONS)
        assertEquals("custom-model", settings.modelSelection().main)
        assertTrue(settings.chosenBackend(UnusedAuth) is ModelBackend.Chat)
        settings.clearCompatibleServer()
        assertEquals(CompatibleEndpoints.Api.CHAT_COMPLETIONS, settings.compatibleApi.first())
    }

    private object UnusedAuth : com.phoneuse.model.ModelAuth {
        override val baseUrl = "https://unused.example/v1/"
        override val unauthorizedMessage = "unused"
        override suspend fun headers() = emptyMap<String, String>()
        override suspend fun onUnauthorized() = false
    }
}
