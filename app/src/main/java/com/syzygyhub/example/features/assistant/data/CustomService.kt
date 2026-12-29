package com.syzygyhub.example.features.assistant.data

import com.syzygy.ai.contracts.AIError
import com.syzygy.ai.contracts.AIErrorCode
import com.syzygy.ai.contracts.llm.LLMRequest
import com.syzygy.ai.contracts.llm.LLMResponse
import com.syzygy.ai.contracts.llm.LLMStreamEvent
import com.syzygy.ai.providers.CustomProviderSpec
import com.syzygy.ai.providers.CustomRequest
import com.syzygy.ai.providers.CustomStreamReader
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

/**
 * A template for a service no built-in provider covers. Copy it and change the request and the two
 * readers to what your service expects. It sends no tools.
 *
 * - Request: `POST` with `{"model","messages":[{"role","content"}],"stream"}`.
 * - Reply: `{"text"}`. Streamed: lines of `data: {"text"}`, then `data: [DONE]`.
 */
fun customService(
    url: String,
    key: suspend () -> String?,
) = CustomProviderSpec(
    buildRequest = { request, stream ->
        CustomRequest(url, body(request, stream), mapOf("Authorization" to "Bearer ${read(key)}"))
    },
    readResponse = { LLMResponse(JSONObject(it).getString("text")) },
    newStreamReader = { CustomStreamReader(::readLine) },
)

private fun body(
    request: LLMRequest,
    stream: Boolean,
): String {
    val messages =
        request.messages.map {
            JSONObject().put("role", it.role.name.lowercase()).put("content", it.text)
        }
    return JSONObject()
        .put("model", request.model)
        .put("messages", JSONArray(messages))
        .put("stream", stream)
        .toString()
}

private fun readLine(line: String): List<LLMStreamEvent> {
    if (!line.startsWith("data:")) return emptyList()
    val data = line.removePrefix("data:").trim()
    // The library fills in the text that has arrived.
    if (data == "[DONE]") return listOf(LLMStreamEvent.Done(LLMResponse()))
    return listOf(LLMStreamEvent.TextDelta(JSONObject(data).getString("text")))
}

private suspend fun read(key: suspend () -> String?): String =
    try {
        key().orEmpty()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw AIError(AIErrorCode.AUTHENTICATION, "The API key could not be read", cause = e)
    }
