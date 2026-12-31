package com.syzygyhub.example.features.assistant

import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.FakeAiTransport
import com.syzygyhub.example.features.assistant.data.AiSettingsStore
import com.syzygyhub.example.features.assistant.data.AssistantConfiguration
import com.syzygyhub.example.features.assistant.domain.AiSettings
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.assistant.domain.ProviderValues
import com.syzygyhub.example.features.assistant.domain.isValidAddress
import com.syzygyhub.foundation.contracts.storage.StorageKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AssistantConfigurationTest {
    private val plain = InMemoryStorageProvider()
    private val secure = InMemoryStorageProvider()

    private suspend fun load(isDemoMode: Boolean = false) =
        AssistantConfiguration(
            isDemoMode,
            AiSettingsStore(plain, secure),
            FakeLLMProvider(delayMs = 0),
            FakeAiTransport(),
        ).apply { load() }

    @Test
    fun `the starting values are the documented ones`() {
        val settings = AiSettings()
        assertEquals(AssistantProvider.DEMO, settings.provider)
        assertEquals(ProviderValues("https://api.openai.com/v1", ""), settings[AssistantProvider.OPENAI])
        assertEquals(ProviderValues("", "claude-opus-5-6"), settings[AssistantProvider.CLAUDE])
        assertEquals(ProviderValues(), settings[AssistantProvider.CUSTOM])
    }

    @Test
    fun `the provider in use, for every combination of Demo mode, provider and key`() =
        runBlocking {
            for (isDemoMode in listOf(true, false)) {
                for (provider in AssistantProvider.entries) {
                    for (hasKey in listOf(true, false)) {
                        secure.clear()
                        val configuration = load(isDemoMode)
                        configuration.saveSettings(AiSettings(provider))
                        if (hasKey) configuration.saveKey(provider, "made-up-key")

                        val expected = if (!isDemoMode && hasKey) provider else AssistantProvider.DEMO
                        val case = "demo=$isDemoMode $provider key=$hasKey"
                        assertEquals(case, expected, configuration.state.value.choice.provider)
                        assertEquals("$case, restarted", expected, load(isDemoMode).state.value.choice.provider)
                    }
                }
            }
        }

    @Test
    fun `each provider keeps its own values and key across restarts, the key in secure storage only`() =
        runBlocking {
            val mine = ProviderValues("https://ai.example.test/chat", "mine")
            val configuration = load()
            configuration.saveKey(AssistantProvider.CUSTOM, "made-up-key")
            configuration.saveSettings(AiSettings(AssistantProvider.CUSTOM).with(AssistantProvider.CUSTOM, mine))

            val restarted = load().state.value
            assertEquals(mine, restarted.settings[AssistantProvider.CUSTOM])
            assertEquals("claude-opus-5-6", restarted.settings[AssistantProvider.CLAUDE].model)
            assertEquals(setOf(AssistantProvider.CUSTOM), restarted.savedKeys)
            assertEquals("made-up-key", secure.get(StorageKey.string("api_key.custom")))
            assertFalse("made-up-key" in plain.get(StorageKey.string("ai_settings")).orEmpty())
            assertFalse("made-up-key" in restarted.toString())
        }

    @Test
    fun `removing a key leaves the others and goes back to the demo assistant`() =
        runBlocking {
            val configuration = load()
            configuration.saveKey(AssistantProvider.CLAUDE, "one")
            configuration.saveKey(AssistantProvider.OPENAI, "two")
            configuration.saveSettings(AiSettings(AssistantProvider.CLAUDE))
            configuration.removeKey(AssistantProvider.CLAUDE)

            assertEquals(AssistantProvider.DEMO, configuration.state.value.choice.provider)
            assertNull(secure.get(StorageKey.string("api_key.claude")))
            assertEquals("two", secure.get(StorageKey.string("api_key.openai")))
        }

    @Test
    fun `unreadable settings start again from the defaults`() =
        runBlocking {
            plain.set("not JSON", StorageKey.string("ai_settings"))
            assertEquals(AiSettings(), load().state.value.settings)
        }

    @Test
    fun `an address is https, or http to this device`() {
        listOf("https://a.test", "https://a.test/v1", "HTTPS://A.test", "http://localhost:11434/v1", "http://127.0.0.1")
            .forEach { assertTrue(it, isValidAddress(it)) }
        listOf("", "a.test", "http://a.test", "https://", "https://u:p@a.test", "https://a b.test", "ftp://a.test")
            .forEach { assertFalse(it, isValidAddress(it)) }
    }
}
