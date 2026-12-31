package com.syzygyhub.example.showcase.ai

import com.syzygy.ai.SyzygyAI
import com.syzygy.ai.contracts.AIError
import com.syzygy.ai.contracts.llm.ContentPart
import com.syzygy.ai.contracts.llm.FinishReason
import com.syzygy.ai.contracts.llm.LLMMessage
import com.syzygy.ai.contracts.llm.LLMProvider
import com.syzygy.ai.contracts.llm.LLMRequest
import com.syzygy.ai.contracts.llm.LLMResponse
import com.syzygy.ai.contracts.llm.LLMStreamEvent
import com.syzygy.ai.contracts.llm.ResponseFormat
import com.syzygy.ai.contracts.llm.Role
import com.syzygy.ai.contracts.llm.TokenUsage
import com.syzygy.ai.contracts.llm.ToolChoice
import com.syzygy.ai.providers.ClaudeConfig
import com.syzygy.ai.providers.ClaudeProvider
import com.syzygy.ai.providers.CustomLLMProvider
import com.syzygy.ai.providers.CustomProviderSpec
import com.syzygy.ai.providers.CustomRequest
import com.syzygy.ai.providers.CustomStreamReader
import com.syzygy.ai.providers.OpenAICompatibleConfig
import com.syzygy.ai.providers.OpenAICompatibleProvider
import com.syzygy.ai.transport.HttpRequest
import com.syzygy.ai.transport.HttpResponsePart
import com.syzygy.ai.transport.HttpTransport
import com.syzygy.ai.types.JSONValue
import com.syzygyhub.example.showcase.entry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** The made-up address is never contacted: [MadeUpServer] answers inside the app. */
private const val SERVER = "https://made-up.invalid"

/** Gives every request the same [reply], and remembers the last one. */
private class MadeUpServer(private val reply: String) : HttpTransport {
    var asked = "nothing"
        private set
    var body = ""
        private set

    override fun execute(request: HttpRequest): Flow<HttpResponsePart> =
        flow {
            asked = "${request.method} ${request.url}"
            body = request.body.decodeToString()
            emit(HttpResponsePart.Head(200))
            emit(HttpResponsePart.Body(reply.toByteArray()))
        }
}

private val hello = LLMRequest(listOf(LLMMessage(Role.USER, listOf(ContentPart.Text("hello")))), "demo-model")

private suspend fun MadeUpServer.ask(
    provider: LLMProvider,
    request: LLMRequest = hello,
): String =
    try {
        val response = provider.complete(request)
        val usage: TokenUsage? = response.tokenUsage
        val ending = if (response.finishReason == FinishReason.STOP) "finished" else "${response.finishReason}"
        "$asked\n${response.content}\n$ending, tokens: ${usage?.totalTokens ?: "not given"}"
    } catch (e: AIError) {
        "Failed: ${e.code}"
    }

internal fun openAiEntry() =
    entry(
        "OpenAI-style connector",
        "OpenAICompatibleProvider, OpenAICompatibleConfig and ResponseFormat, with a made-up server reply and no key.",
    ) {
        val server =
            MadeUpServer(
                """{"choices":[{"message":{"role":"assistant","content":"Hello from the OpenAI-style reply"},""" +
                    """"finish_reason":"stop"}],""" +
                    """"usage":{"prompt_tokens":1,"completion_tokens":5,"total_tokens":6}}""",
            )
        val provider = OpenAICompatibleProvider(OpenAICompatibleConfig("$SERVER/v1"), server)
        action("Ask") { server.ask(provider) }
        action("Ask for JSON") {
            server.ask(provider, hello.copy(responseFormat = ResponseFormat.JsonObject))
            "Sent: ${server.body}"
        }
        action("Library version") { "SyzygyAI ${SyzygyAI.VERSION}" }
    }

internal fun claudeEntry() =
    entry(
        "Claude connector",
        "ClaudeProvider, ClaudeConfig and ToolChoice, with a made-up server reply and no key.",
    ) {
        val server =
            MadeUpServer(
                """{"type":"message","content":[{"type":"text","text":"Hello from the Claude reply"}],""" +
                    """"stop_reason":"end_turn","usage":{"input_tokens":1,"output_tokens":5}}""",
            )
        val provider = ClaudeProvider(ClaudeConfig(baseUrl = SERVER), server)
        action("Ask") { server.ask(provider) }
        action("Insist on a tool") {
            server.ask(provider, hello.copy(tools = listOf(panelThemeTool), toolChoice = ToolChoice.Required))
            "Sent: ${server.body}"
        }
    }

internal fun customEntry() =
    entry(
        "Custom connector",
        "CustomLLMProvider, CustomProviderSpec, CustomRequest and CustomStreamReader: your own service's format.",
    ) {
        val server = MadeUpServer("""{"answer":"Hello from the custom reply"}""")
        val provider = CustomLLMProvider(customSpec(), server)
        action("Ask") { server.ask(provider) }
        action("Stream") {
            var text = ""
            provider.stream(hello).collect { if (it is LLMStreamEvent.TextDelta) text += it.text }
            "Streamed: $text"
        }
    }

private fun customSpec() =
    CustomProviderSpec(
        buildRequest = { request, _ ->
            val question = JSONValue.StringValue(request.messages.last().text)
            CustomRequest("$SERVER/ask", JSONValue.Object(mapOf("question" to question)).stringify())
        },
        readResponse = { body -> LLMResponse(answer(body), finishReason = FinishReason.STOP) },
        // This made-up service sends its whole answer on one line.
        newStreamReader = {
            CustomStreamReader { line ->
                if (line.isBlank()) {
                    emptyList()
                } else {
                    listOf(LLMStreamEvent.TextDelta(answer(line)), LLMStreamEvent.Done(LLMResponse()))
                }
            }
        },
    )

private fun answer(body: String): String =
    requireNotNull(JSONValue.parse(body).objectOrNull?.get("answer")?.stringOrNull) { "No answer" }
