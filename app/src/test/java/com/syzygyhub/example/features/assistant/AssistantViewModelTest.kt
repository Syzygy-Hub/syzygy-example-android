package com.syzygyhub.example.features.assistant

import com.syzygy.ai.contracts.AIErrorCode
import com.syzygy.ai.contracts.llm.LLMProvider
import com.syzygy.ai.contracts.llm.LLMRequest
import com.syzygy.ai.contracts.llm.LLMResponse
import com.syzygy.ai.contracts.llm.LLMStreamEvent
import com.syzygy.ai.contracts.llm.Role
import com.syzygy.ai.contracts.llm.ToolCall
import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygy.ai.types.JSONValue
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.FakeAiTransport
import com.syzygyhub.example.await
import com.syzygyhub.example.features.assistant.data.AiSettingsStore
import com.syzygyhub.example.features.assistant.data.AssistantConfiguration
import com.syzygyhub.example.features.assistant.domain.AiSettings
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.assistant.domain.ProviderValues
import com.syzygyhub.example.features.assistant.domain.SetThemeTool
import com.syzygyhub.example.features.assistant.presentation.AssistantViewModel
import com.syzygyhub.example.theme.Appearance
import com.syzygyhub.foundation.errors.isRetryable
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val KEY = "made-up-key-123"

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AssistantViewModelTest {
    private val chosen = mutableListOf<Appearance>()

    /** A provider that streams what [answer] does, and records what it was sent. */
    private class ScriptedProvider(
        private val answer: suspend (emit: suspend (LLMStreamEvent) -> Unit) -> Unit,
    ) : LLMProvider {
        val requests = mutableListOf<LLMRequest>()

        override suspend fun complete(request: LLMRequest) = error("The assistant streams")

        override fun stream(request: LLMRequest): Flow<LLMStreamEvent> =
            flow {
                requests += request
                answer(::emit)
            }
    }

    /** Answers each request with the next of [answers]. */
    private fun scripted(answers: Iterator<LLMResponse>) =
        ScriptedProvider { emit ->
            val answer = answers.next()
            if (answer.content.isNotEmpty()) emit(LLMStreamEvent.TextDelta(answer.content))
            emit(LLMStreamEvent.Done(answer))
        }

    private fun scripted(vararg answers: LLMResponse) = scripted(answers.iterator())

    @Before
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun configuration(
        demo: LLMProvider = FakeLLMProvider(delayMs = 0),
        transport: FakeAiTransport = FakeAiTransport(),
    ) = AssistantConfiguration(
        isDemoMode = false,
        store = AiSettingsStore(InMemoryStorageProvider(), InMemoryStorageProvider()),
        demoProvider = demo,
        transport = transport,
    )

    private fun chat(configuration: AssistantConfiguration) =
        AssistantViewModel(configuration, SetThemeTool { chosen += it })

    private fun chat(provider: LLMProvider) = chat(configuration(provider))

    private suspend fun AssistantViewModel.ask(text: String) {
        onInputChanged(text)
        send()
        uiState.await { !it.isReplying }
    }

    private val AssistantViewModel.texts get() = uiState.value.messages.map { it.text }

    private fun themeCall(
        theme: String,
        name: String = "set_theme",
    ) = LLMResponse("", listOf(ToolCall("call-1", name, mapOf("theme" to JSONValue.StringValue(theme)))))

    @Test
    fun `the demo assistant changes the appearance and says so`() =
        runBlocking {
            val chat = chat(FakeLLMProvider(delayMs = 0))
            chat.ask(" dark mode ")
            assertEquals(listOf("dark mode", "Switching to dark mode.", "Done."), chat.texts)
            assertEquals(listOf(Appearance.DARK), chosen)
            assertEquals("", chat.uiState.value.input)

            chat.ask("Hello")
            assertEquals("This is a demo reply. No AI service is connected.", chat.texts.last())
        }

    @Test
    fun `every theme works, and the result goes back to the provider`() =
        runBlocking {
            listOf("dark", "light", "system").forEach { theme ->
                val provider = scripted(themeCall(theme), LLMResponse("Done."))
                chat(provider).ask("please")
                val sent = provider.requests[1].messages
                assertEquals(listOf(Role.USER, Role.ASSISTANT, Role.TOOL), sent.map { it.role })
                assertEquals(false, sent.last().toolCallResult?.isError)
            }
            assertEquals(listOf(Appearance.DARK, Appearance.LIGHT, Appearance.SYSTEM), chosen)
        }

    @Test
    fun `an unknown tool or a bad argument sends an error back and changes nothing`() =
        runBlocking {
            val noArguments = LLMResponse("", listOf(ToolCall("call-1", "set_theme", emptyMap())))
            listOf(themeCall("sepia"), themeCall("DARK"), themeCall("dark", name = "delete_all"), noArguments).forEach {
                val provider = scripted(it, LLMResponse("Sorry."))
                val chat = chat(provider)
                chat.ask("please")
                assertEquals(true, provider.requests[1].messages.last().toolCallResult?.isError)
                assertEquals("Sorry.", chat.texts.last())
            }
            assertTrue(chosen.isEmpty())
        }

    @Test
    fun `at most five tool rounds are run for one message`() =
        runBlocking {
            val provider = scripted(generateSequence { themeCall("dark") }.iterator())
            val chat = chat(provider)
            chat.ask("please")
            assertEquals(5, chosen.size)
            assertEquals(6, provider.requests.size)
            val error = checkNotNull(chat.uiState.value.error)
            assertEquals("The assistant used too many tools for one message.", error.message)
            assertFalse(error.isRetryable)
        }

    @Test
    fun `stop keeps what arrived, and the next message continues from it`() =
        runBlocking {
            val stopped = CompletableDeferred<Unit>()
            val slow =
                ScriptedProvider { emit ->
                    emit(LLMStreamEvent.TextDelta("One "))
                    emit(LLMStreamEvent.TextDelta("two"))
                    try {
                        awaitCancellation()
                    } finally {
                        stopped.complete(Unit)
                    }
                }
            val chat = chat(slow)
            chat.onInputChanged("count")
            chat.send()
            chat.uiState.await { it.messages.lastOrNull()?.text == "One two" }
            chat.onInputChanged("not yet")
            chat.send()
            assertEquals(1, slow.requests.size)

            chat.stop()
            stopped.await()
            assertFalse(chat.uiState.value.isReplying)
            assertEquals(listOf("count", "One two"), chat.texts)
            assertNull(chat.uiState.value.error)

            chat.send()
            assertEquals(listOf("count", "One two", "not yet"), slow.requests.last().messages.map { it.text })
            chat.clear()
            assertTrue(chat.texts.isEmpty())
            assertFalse(chat.uiState.value.isReplying)
        }

    @Test
    fun `retry sends the same message without repeating it`() =
        runBlocking {
            val transport = FakeAiTransport(429 to "{}", 200 to "data: {\"text\":\"Hi\"}\n\ndata: [DONE]\n\n")
            val configuration = configuration(transport = transport)
            configuration.use(AssistantProvider.CUSTOM)
            val chat = chat(configuration)
            chat.ask("Hello")
            assertTrue(checkNotNull(chat.uiState.value.error).isRetryable)
            assertEquals(listOf("Hello"), chat.texts)

            chat.retry()
            chat.uiState.await { !it.isReplying }
            assertEquals(listOf("Hello", "Hi"), chat.texts)
            assertNull(chat.uiState.value.error)
            val (first, second) = transport.requests.map { it.body.decodeToString() }
            assertEquals(first, second)
        }

    @Test
    fun `an empty reply is an error`() =
        runBlocking {
            val chat = chat(scripted(LLMResponse()))
            chat.ask("Hello")
            assertEquals("The assistant sent an empty reply.", chat.uiState.value.error?.message)
        }

    @Test
    fun `any other failure is an error too, not a crash`() =
        runBlocking {
            val chat = chat(ScriptedProvider { error("secret detail") })
            chat.ask("Hello")
            assertEquals("The assistant could not reply.", chat.uiState.value.error?.message)
            assertFalse(chat.uiState.value.isReplying)
        }

    @Test
    fun `an error that retrying cannot fix is shown as such`() =
        runBlocking {
            val chat = chat(FakeLLMProvider(delayMs = 0, failWith = AIErrorCode.AUTHENTICATION))
            chat.ask("Hello")
            assertFalse(checkNotNull(chat.uiState.value.error).isRetryable)
        }

    @Test
    fun `changing the provider or address clears the chat, changing only the model does not`() =
        runBlocking {
            val transport = FakeAiTransport(*Array(2) { 200 to "data: {\"text\":\"Hi\"}\n\ndata: [DONE]\n\n" })
            val configuration = configuration(transport = transport)
            val chat = chat(configuration)
            chat.ask("Hello")
            assertEquals(2, chat.texts.size)
            configuration.use(AssistantProvider.CUSTOM)
            assertTrue(chat.texts.isEmpty())

            chat.ask("Hello")
            val settings = configuration.state.value.settings
            val values = settings[AssistantProvider.CUSTOM]
            configuration.saveSettings(settings.with(AssistantProvider.CUSTOM, values.copy(model = "m2")))
            assertEquals(2, chat.texts.size)
            val moved = values.copy(address = "https://other.example.test")
            configuration.saveSettings(settings.with(AssistantProvider.CUSTOM, moved))
            assertTrue(chat.texts.isEmpty())
        }

    @Test
    fun `the custom service gets the documented request and no tools`() =
        runBlocking {
            val transport =
                FakeAiTransport(200 to "data: {\"text\":\"Hel\"}\n\ndata: {\"text\":\"lo\"}\n\ndata: [DONE]\n\n")
            val configuration = configuration(transport = transport)
            configuration.use(AssistantProvider.CUSTOM)
            val chat = chat(configuration)
            chat.ask("Hi")

            assertEquals(listOf("Hi", "Hello"), chat.texts)
            val request = transport.requests.single()
            assertEquals("POST https://ai.example.test/v1", "${request.method} ${request.url}")
            assertEquals("Bearer $KEY", request.headers["Authorization"])
            val expected = """{"model":"m1","messages":[{"role":"user","content":"Hi"}],"stream":true}"""
            assertEquals(JSONObject(expected).toString(), JSONObject(request.body.decodeToString()).toString())
        }

    @Test
    fun `the key is sent only in its header and never appears in an error`() =
        runBlocking {
            listOf(AssistantProvider.OPENAI, AssistantProvider.CLAUDE, AssistantProvider.CUSTOM).forEach { provider ->
                val transport = FakeAiTransport(401 to """{"error":{"message":"Bad key $KEY"}}""")
                val configuration = configuration(transport = transport)
                configuration.use(provider)
                val chat = chat(configuration)
                chat.ask("Hello")

                val request = transport.requests.single()
                assertEquals("$provider", 1, request.headers.values.count { KEY in it })
                assertFalse("$provider", KEY in request.body.decodeToString() || KEY in request.url)
                val error = checkNotNull(chat.uiState.value.error)
                assertFalse("$provider ${error.message}", KEY in error.message)
                assertFalse("$provider", KEY in chat.uiState.value.toString())
                assertFalse("$provider", KEY in (error as Throwable).stackTraceToString())
            }
        }

    /** Chooses [provider], with a key and made-up values. */
    private suspend fun AssistantConfiguration.use(provider: AssistantProvider) {
        saveSettings(AiSettings(provider).with(provider, ProviderValues("https://ai.example.test/v1", "m1")))
        saveKey(provider, KEY)
    }
}
