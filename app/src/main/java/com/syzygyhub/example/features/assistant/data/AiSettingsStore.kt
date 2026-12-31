package com.syzygyhub.example.features.assistant.data

import com.syzygyhub.example.features.assistant.domain.AiSettings
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.assistant.domain.ProviderValues
import com.syzygyhub.foundation.contracts.storage.StorageCodec
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import org.json.JSONObject

private val SETTINGS_KEY = StorageKey("ai_settings", SettingsCodec)

/** Keeps the settings in ordinary storage and the API keys in secure storage, one entry per provider. */
class AiSettingsStore(
    private val plain: StorageProvider,
    private val secure: StorageProvider,
) {
    suspend fun settings(): AiSettings = plain.get(SETTINGS_KEY) ?: AiSettings()

    suspend fun saveSettings(settings: AiSettings) = plain.set(settings, SETTINGS_KEY)

    suspend fun key(provider: AssistantProvider): String? = secure.get(entry(provider))

    suspend fun saveKey(
        provider: AssistantProvider,
        key: String,
    ) = secure.set(key, entry(provider))

    suspend fun removeKey(provider: AssistantProvider) = secure.remove(entry(provider))

    private fun entry(provider: AssistantProvider) = StorageKey.string("api_key.${provider.id}")
}

private object SettingsCodec : StorageCodec<AiSettings> {
    override fun encode(value: AiSettings): String {
        val json = JSONObject().put("provider", value.provider.id)
        AssistantProvider.entries.forEach {
            json.put(it.id, JSONObject().put("address", value[it].address).put("model", value[it].model))
        }
        return json.toString()
    }

    override fun decode(encoded: String): AiSettings {
        val json = JSONObject(encoded)
        val chosen = AssistantProvider.entries.first { it.id == json.getString("provider") }
        return AssistantProvider.entries.fold(AiSettings(chosen)) { settings, provider ->
            val values = json.optJSONObject(provider.id) ?: return@fold settings
            settings.with(provider, ProviderValues(values.getString("address"), values.getString("model")))
        }
    }
}
