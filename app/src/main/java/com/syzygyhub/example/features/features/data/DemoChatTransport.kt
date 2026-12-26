package com.syzygyhub.example.features.features.data

import com.syzygy.ai.transport.HttpRequest
import com.syzygy.ai.transport.HttpResponsePart
import com.syzygy.ai.transport.HttpTransport
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Answers a Chat Completions request with a fixed server-sent event stream, one word at a
 * time. Nothing leaves the device and no API key is needed.
 */
class DemoChatTransport(
    private val wordDelayMs: Long = 150,
    private val reply: String = DEFAULT_REPLY,
) : HttpTransport {
    override fun execute(request: HttpRequest): Flow<HttpResponsePart> =
        flow {
            emit(HttpResponsePart.Head(200))
            reply.split(" ").forEachIndexed { index, word ->
                delay(wordDelayMs)
                val text = if (index == 0) word else " $word"
                emit(event(JSONObject().put("delta", JSONObject().put("content", text))))
            }
            emit(event(JSONObject().put("delta", JSONObject()).put("finish_reason", "stop")))
            emit(body("data: [DONE]\n\n"))
        }

    private fun event(choice: JSONObject) =
        body("data: ${JSONObject().put("choices", JSONArray().put(choice.put("index", 0)))}\n\n")

    private fun body(text: String) = HttpResponsePart.Body(text.toByteArray(Charsets.UTF_8))

    companion object {
        const val DEFAULT_REPLY =
            "Syzygy streams this answer one word at a time through the OpenAI compatible provider. " +
                "The transport is inside the app, so it works offline and needs no key. " +
                "Press Cancel while the words are arriving to stop the request."
    }
}
