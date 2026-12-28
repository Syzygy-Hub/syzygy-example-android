package com.syzygyhub.example.showcase.ai

import com.syzygy.ai.contracts.AIError
import com.syzygy.ai.contracts.llm.LLMMessage
import com.syzygy.ai.contracts.llm.LLMProvider
import com.syzygy.ai.contracts.llm.LLMRequest
import com.syzygy.ai.contracts.llm.LLMResponse
import com.syzygy.ai.contracts.llm.LLMStreamEvent
import com.syzygy.ai.contracts.llm.Role
import com.syzygy.ai.providers.ClaudeConfig
import com.syzygy.ai.providers.ClaudeProvider
import com.syzygy.ai.providers.CustomLLMProvider
import com.syzygy.ai.providers.CustomProviderSpec
import com.syzygy.ai.providers.CustomRequest
import com.syzygy.ai.providers.CustomStreamReader
import com.syzygy.ai.providers.OpenAICompatibleConfig
import com.syzygy.ai.providers.OpenAICompatibleProvider
import com.syzygy.ai.transport.HttpResponsePart
import com.syzygy.ai.transport.HttpTransport
import com.syzygy.ai.types.JSONValue
import kotlinx.coroutines.flow.flow

/** The made-up addresses are never contacted: each transport answers inside the app. */
private const val SERVER = "https://made-up.invalid"

internal enum class Connector(
    val label: String,
    val reply: String,
) {
    OPENAI(
        "OpenAI-style",
        """{"choices":[{"message":{"role":"assistant","content":"Hello from the OpenAI-style reply"},""" +
            """"finish_reason":"stop"}]}""",
    ),
    CLAUDE(
        "Claude",
        """{"type":"message","content":[{"type":"text","text":"Hello from the Claude reply"}],""" +
            """"stop_reason":"end_turn"}""",
    ),
    CUSTOM("Custom", """{"answer":"Hello from the custom reply"}"""),
}

/** Calls each connector against its made-up server reply. */
internal object AiConnectors {
    suspend fun run(connector: Connector): String {
        var sentTo = ""
        val transport =
            HttpTransport { request ->
                flow {
                    sentTo = "${request.method} ${request.url}"
                    emit(HttpResponsePart.Head(200))
                    emit(HttpResponsePart.Body(connector.reply.toByteArray()))
                }
            }
        return try {
            val response =
                provider(connector, transport)
                    .complete(LLMRequest(listOf(LLMMessage(Role.USER, "hello")), "demo-model"))
            "$sentTo\n${response.content}"
        } catch (e: AIError) {
            "Failed: ${e.code}"
        }
    }

    private fun provider(
        connector: Connector,
        transport: HttpTransport,
    ): LLMProvider =
        when (connector) {
            Connector.OPENAI -> OpenAICompatibleProvider(OpenAICompatibleConfig("$SERVER/v1"), transport)
            Connector.CLAUDE -> ClaudeProvider(ClaudeConfig(baseUrl = SERVER), transport)
            Connector.CUSTOM -> CustomLLMProvider(customSpec(), transport)
        }

    private fun customSpec() =
        CustomProviderSpec(
            buildRequest = { request, _ ->
                val question = JSONValue.StringValue(request.messages.last().text)
                CustomRequest("$SERVER/ask", JSONValue.Object(mapOf("question" to question)).stringify())
            },
            readResponse = { body -> LLMResponse(answer(body)) },
            // This made-up service sends its whole answer on one line.
            newStreamReader = {
                CustomStreamReader { line ->
                    val answer = answer(line)
                    listOf(LLMStreamEvent.TextDelta(answer), LLMStreamEvent.Done(LLMResponse(answer)))
                }
            },
        )

    private fun answer(body: String): String =
        requireNotNull(JSONValue.parse(body).objectOrNull?.get("answer")?.stringOrNull) { "No answer" }
}
