package com.syzygyhub.example.features.settings

import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygyhub.example.FakeAiTransport
import com.syzygyhub.example.RecordingStorage
import com.syzygyhub.example.features.assistant.data.AiSettingsStore
import com.syzygyhub.example.features.assistant.data.AssistantConfiguration
import com.syzygyhub.example.features.assistant.domain.AiSettings
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.settings.presentation.AiSettingsNotice
import com.syzygyhub.example.features.settings.presentation.AiSettingsViewModel
import com.syzygyhub.foundation.contracts.storage.StorageKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AiSettingsViewModelTest {
    private val log = mutableListOf<String>()
    private val plain = RecordingStorage("plain", log)
    private val secure = RecordingStorage("secure", log)
    private val configuration =
        AssistantConfiguration(
            isDemoMode = false,
            store = AiSettingsStore(plain, secure),
            demoProvider = FakeLLMProvider(delayMs = 0),
            transport = FakeAiTransport(),
        )
    private val form by lazy { AiSettingsViewModel(configuration) }

    private val saved get() = configuration.state.value

    @Before
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `saving stores the key first and empties its field`() {
        form.onProviderChanged(AssistantProvider.CLAUDE)
        form.onKeyChanged(" made-up-key ")
        assertFalse("made-up-key" in form.uiState.value.toString())
        form.save()

        assertEquals(listOf("secure set api_key.claude", "plain set ai_settings"), log)
        assertEquals("", form.key.value)
        assertEquals(AiSettingsNotice.SAVED, form.uiState.value.notice)
        assertEquals(AssistantProvider.CLAUDE, saved.choice.provider)
        assertEquals("made-up-key", runBlocking { secure.get(StorageKey.string("api_key.claude")) })
    }

    @Test
    fun `a model and a valid address are needed`() {
        form.onProviderChanged(AssistantProvider.CUSTOM)
        form.onAddressChanged("http://ai.example.test")
        form.onKeyChanged("made-up-key")
        form.save()
        assertTrue(form.uiState.value.isModelMissing)
        assertTrue(form.uiState.value.isAddressInvalid)
        assertTrue(log.isEmpty())

        form.onModelChanged("m1")
        form.onAddressChanged("https://ai.example.test")
        form.save()
        assertEquals(AiSettingsNotice.SAVED, form.uiState.value.notice)
        assertEquals("m1", saved.choice.values.model)
    }

    @Test
    fun `when the key cannot be saved nothing else is`() {
        secure.failing = true
        form.onProviderChanged(AssistantProvider.CLAUDE)
        form.onKeyChanged("made-up-key")
        form.save()

        assertEquals(AiSettingsNotice.KEY_NOT_SAVED, form.uiState.value.notice)
        assertTrue(log.isEmpty())
        assertEquals(AiSettings(), saved.settings)
        assertTrue(saved.savedKeys.isEmpty())
    }

    @Test
    fun `saving without a new key keeps the saved one, and remove key deletes it at once`() {
        form.onProviderChanged(AssistantProvider.CLAUDE)
        form.onKeyChanged("made-up-key")
        form.save()
        form.onModelChanged("another-model")
        form.save()
        assertEquals("another-model", saved.choice.values.model)

        form.removeKey()
        assertEquals("secure remove api_key.claude", log.last())
        assertEquals(AssistantProvider.DEMO, saved.choice.provider)
    }

    @Test
    fun `a typed key is dropped when the provider changes or the screen is left`() {
        form.onProviderChanged(AssistantProvider.CLAUDE)
        form.onKeyChanged("made-up-key")
        form.onProviderChanged(AssistantProvider.OPENAI)
        assertEquals("", form.key.value)

        form.onKeyChanged("made-up-key")
        form.onModelChanged("m1")
        form.reset()
        assertEquals("", form.key.value)
        assertEquals(AiSettings(), form.uiState.value.draft)
    }
}
