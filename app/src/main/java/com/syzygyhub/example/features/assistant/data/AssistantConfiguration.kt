package com.syzygyhub.example.features.assistant.data

import com.syzygy.ai.contracts.llm.LLMProvider
import com.syzygy.ai.providers.ClaudeConfig
import com.syzygy.ai.providers.ClaudeProvider
import com.syzygy.ai.providers.CustomLLMProvider
import com.syzygy.ai.providers.OpenAICompatibleConfig
import com.syzygy.ai.providers.OpenAICompatibleProvider
import com.syzygy.ai.transport.HttpTransport
import com.syzygyhub.example.features.assistant.domain.AiSettings
import com.syzygyhub.example.features.assistant.domain.AssistantChoice
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * What is saved, and the provider that leads to.
 *
 * @property savedKeys Which providers have a key. The keys themselves are read only when a request is sent.
 */
data class AssistantState(
    val isDemoMode: Boolean,
    val settings: AiSettings = AiSettings(),
    val savedKeys: Set<AssistantProvider> = emptySet(),
) {
    val choice: AssistantChoice
        get() {
            val usesDemo = isDemoMode || settings.provider !in savedKeys
            val provider = if (usesDemo) AssistantProvider.DEMO else settings.provider
            return AssistantChoice(provider, settings[provider])
        }
}

/**
 * The saved AI settings, and the provider they lead to.
 *
 * @param demoProvider Used in Demo mode and without a key.
 * @param transport How the other providers reach their server.
 */
class AssistantConfiguration(
    isDemoMode: Boolean,
    private val store: AiSettingsStore,
    private val demoProvider: LLMProvider,
    private val transport: HttpTransport,
) {
    private val current = MutableStateFlow(AssistantState(isDemoMode))
    val state: StateFlow<AssistantState> = current.asStateFlow()

    /** Reads what is stored. Anything unreadable counts as not saved. */
    suspend fun load() {
        val settings = readable { store.settings() } ?: AiSettings()
        val keys = AssistantProvider.entries.filter { !readable { store.key(it) }.isNullOrEmpty() }
        current.update { it.copy(settings = settings, savedKeys = keys.toSet()) }
    }

    /** Fails with what the storage throws. */
    suspend fun saveKey(
        provider: AssistantProvider,
        key: String,
    ) {
        store.saveKey(provider, key)
        current.update { it.copy(savedKeys = it.savedKeys + provider) }
    }

    /** Fails with what the storage throws. */
    suspend fun saveSettings(settings: AiSettings) {
        store.saveSettings(settings)
        current.update { it.copy(settings = settings) }
    }

    /** Fails with what the storage throws. */
    suspend fun removeKey(provider: AssistantProvider) {
        store.removeKey(provider)
        current.update { it.copy(savedKeys = it.savedKeys - provider) }
    }

    fun makeProvider(choice: AssistantChoice): LLMProvider {
        val address = choice.values.address
        val key: suspend () -> String? = { store.key(choice.provider) }
        return when (choice.provider) {
            AssistantProvider.DEMO -> demoProvider
            AssistantProvider.OPENAI ->
                OpenAICompatibleProvider(OpenAICompatibleConfig(baseUrl = address, apiKey = key), transport)
            AssistantProvider.CLAUDE -> ClaudeProvider(ClaudeConfig(apiKey = key), transport)
            AssistantProvider.CUSTOM -> CustomLLMProvider(customService(address, key), transport)
        }
    }

    private suspend fun <T> readable(read: suspend () -> T): T? =
        try {
            read()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
}
