package com.syzygyhub.example.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.syzygyhub.example.features.assistant.data.AssistantConfiguration
import com.syzygyhub.example.features.assistant.domain.AiSettings
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.assistant.domain.ProviderValues
import com.syzygyhub.example.features.assistant.domain.isValidAddress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AiSettingsNotice { SAVED, KEY_NOT_SAVED, SETTINGS_NOT_SAVED, KEY_NOT_REMOVED }

/** @property draft The values on screen, for every provider. Nothing is used until it is saved. */
data class AiSettingsUiState(
    val draft: AiSettings,
    val isModelMissing: Boolean = false,
    val isAddressInvalid: Boolean = false,
    val notice: AiSettingsNotice? = null,
) {
    val provider: AssistantProvider get() = draft.provider
    val values: ProviderValues get() = draft[provider]
}

/** The form on "AI Settings". */
class AiSettingsViewModel(
    private val configuration: AssistantConfiguration,
) : ViewModel() {
    private val state = MutableStateFlow(saved())
    val uiState: StateFlow<AiSettingsUiState> = state.asStateFlow()

    // Kept out of the state class, whose text form would show it.
    private val typedKey = MutableStateFlow("")

    /** What is typed in the key field. A saved key is never put here. */
    val key: StateFlow<String> = typedKey.asStateFlow()

    fun onProviderChanged(provider: AssistantProvider) {
        // A typed key belongs to the provider it was typed for.
        typedKey.value = ""
        state.update { AiSettingsUiState(it.draft.copy(provider = provider)) }
    }

    fun onAddressChanged(address: String) = edit { it.copy(address = address) }

    fun onModelChanged(model: String) = edit { it.copy(model = model) }

    fun onKeyChanged(key: String) {
        typedKey.value = key
    }

    fun save() {
        val provider = state.value.provider
        val values = state.value.values.let { ProviderValues(it.address.trim(), it.model.trim()) }
        val isModelMissing = provider != AssistantProvider.DEMO && values.model.isEmpty()
        val isAddressInvalid = provider.hasAddress && !isValidAddress(values.address)
        state.update {
            it.copy(isModelMissing = isModelMissing, isAddressInvalid = isAddressInvalid, notice = null)
        }
        if (isModelMissing || isAddressInvalid) return

        val newKey = typedKey.value.trim()
        // Only the provider on screen is saved; edits to another one stay in the form.
        val settings = configuration.state.value.settings.copy(provider = provider).with(provider, values)
        viewModelScope.launch {
            // The key goes first: when that fails, nothing else is saved.
            val notice =
                when {
                    newKey.isNotEmpty() && !works { configuration.saveKey(provider, newKey) } ->
                        AiSettingsNotice.KEY_NOT_SAVED
                    !works { configuration.saveSettings(settings) } -> AiSettingsNotice.SETTINGS_NOT_SAVED
                    else -> AiSettingsNotice.SAVED
                }
            if (notice == AiSettingsNotice.SAVED) typedKey.value = ""
            state.update { it.copy(notice = notice) }
        }
    }

    fun removeKey() {
        val provider = state.value.provider
        viewModelScope.launch {
            val removed = works { configuration.removeKey(provider) }
            state.update { it.copy(notice = AiSettingsNotice.KEY_NOT_REMOVED.takeUnless { removed }) }
        }
    }

    /** Forgets what was typed and not saved. */
    fun reset() {
        typedKey.value = ""
        state.value = saved()
    }

    private fun saved() = AiSettingsUiState(configuration.state.value.settings)

    private fun edit(change: (ProviderValues) -> ProviderValues) =
        state.update { AiSettingsUiState(it.draft.with(it.provider, change(it.values))) }

    private suspend fun works(write: suspend () -> Unit): Boolean =
        try {
            write()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
}
