package com.syzygyhub.example.features.features.domain

import com.syzygy.ai.contracts.llm.LLMMessage
import com.syzygy.ai.contracts.llm.LLMRequest
import com.syzygy.ai.contracts.llm.LLMStreamEvent
import com.syzygy.ai.contracts.llm.Role
import com.syzygy.ai.providers.OpenAICompatibleConfig
import com.syzygy.ai.providers.OpenAICompatibleProvider
import com.syzygy.ai.transport.HttpTransport
import com.syzygyhub.example.features.features.data.DEMO_SERVER_URL
import com.syzygyhub.example.features.features.data.DemoChatTransport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map

/** A streamed reply from the AI layer's OpenAI-compatible provider, with no API key. */
class ChatDemo(transport: HttpTransport = DemoChatTransport()) {
    private val provider =
        OpenAICompatibleProvider(OpenAICompatibleConfig(baseUrl = "$DEMO_SERVER_URL/v1"), transport)

    /** The reply's text pieces. Cancelling the collector aborts the request. */
    fun reply(prompt: String): Flow<String> =
        provider
            .stream(LLMRequest(listOf(LLMMessage(Role.USER, prompt)), model = "demo"))
            .filterIsInstance<LLMStreamEvent.TextDelta>()
            .map { it.text }
}
