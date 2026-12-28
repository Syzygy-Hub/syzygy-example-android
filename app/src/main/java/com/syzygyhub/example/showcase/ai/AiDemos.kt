package com.syzygyhub.example.showcase.ai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.syzygy.ai.contracts.AIError
import com.syzygy.ai.contracts.llm.LLMMessage
import com.syzygy.ai.contracts.llm.LLMProvider
import com.syzygy.ai.contracts.llm.LLMRequest
import com.syzygy.ai.contracts.llm.LLMResponse
import com.syzygy.ai.contracts.llm.LLMStreamEvent
import com.syzygy.ai.contracts.llm.Role
import com.syzygy.ai.contracts.llm.ToolCall
import com.syzygy.ai.contracts.llm.ToolCallResult
import com.syzygy.ai.contracts.llm.ToolDefinition
import com.syzygy.ai.contracts.memory.MemoryEntry
import com.syzygy.ai.contracts.toSyzygyError
import com.syzygy.ai.memory.InMemoryMemoryManager
import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygy.ai.rag.InMemoryRAGProvider
import com.syzygy.ai.types.JSONValue
import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import kotlinx.coroutines.CancellationException
import java.util.Locale

private val themeTool =
    ToolDefinition(
        "set_theme",
        "Switches this page between a dark and a light theme",
        JSONValue
            .parse("""{"type":"object","properties":{"theme":{"type":"string","enum":["dark","light"]}}}""")
            .objectOrNull
            .orEmpty(),
    )

/** A streaming chat with one tool, which changes [theme]. */
internal class AiChat(
    private val provider: LLMProvider = FakeLLMProvider(delayMs = 150),
) {
    val lines = mutableStateListOf<String>()
    var busy by mutableStateOf(false)
        private set

    /** "dark" or "light" once the model has asked for it. */
    var theme by mutableStateOf<String?>(null)
        private set

    /** Sends [text] and shows the reply as it arrives. Cancel the caller to stop it. */
    suspend fun send(text: String) {
        if (text.isBlank() || busy) return
        busy = true
        lines += "You: $text"
        val messages = mutableListOf(LLMMessage(Role.USER, text))
        try {
            val first = reply(messages)
            if (first.toolCalls.isNotEmpty()) {
                messages += LLMMessage(Role.ASSISTANT, first.content, first.toolCalls)
                first.toolCalls.forEach { messages += run(it) }
                reply(messages)
            }
        } catch (e: CancellationException) {
            lines += "Stopped"
            throw e
        } catch (e: AIError) {
            lines += "Failed: ${e.code}"
        } finally {
            busy = false
        }
    }

    private suspend fun reply(messages: List<LLMMessage>): LLMResponse {
        lines += "AI: "
        val line = lines.lastIndex
        var response = LLMResponse()
        provider.stream(LLMRequest(messages, "demo", tools = listOf(themeTool))).collect {
            when (it) {
                is LLMStreamEvent.TextDelta -> lines[line] += it.text
                is LLMStreamEvent.Done -> response = it.response
                else -> Unit
            }
        }
        return response
    }

    private fun run(call: ToolCall): LLMMessage {
        val asked = call.arguments["theme"]?.stringOrNull
        val known = call.name == themeTool.name && (asked == "dark" || asked == "light")
        if (known) theme = asked
        val outcome = if (known) "The theme is now $asked" else "Unknown tool or theme"
        lines += outcome
        return LLMMessage(Role.TOOL, outcome, toolCallResult = ToolCallResult(call.id, outcome, !known))
    }
}

/** A call that fails with a chosen code, held as the error the screen shows. */
internal class AiFailure {
    var code by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<SyzygyError?>(null)
        private set
    var attempts = 0
        private set

    suspend fun fail(chosen: String) {
        code = chosen
        attempts++
        error =
            try {
                FakeLLMProvider(delayMs = 0, failWith = chosen)
                    .complete(LLMRequest(listOf(LLMMessage(Role.USER, "hello")), "demo"))
                null
            } catch (e: AIError) {
                e.toSyzygyError()
            }
    }

    suspend fun retry() {
        code?.let { fail(it) }
    }
}

private val notes =
    listOf(
        "Priya prefers the dark theme",
        "The team meets on Monday morning",
        "Refunds take five working days",
    )

/** The same notes in memory and in search, asked with one query. */
internal class AiKnowledge {
    private val memory = InMemoryMemoryManager()
    private val search = InMemoryRAGProvider()
    private var stored = false

    suspend fun ask(query: String): String {
        if (!stored) {
            notes.forEachIndexed { index, note ->
                memory.add(MemoryEntry("$index", note, timestamp = SyzygyTimestamp(index.toLong()), type = "note"))
                search.add("$index", note)
            }
            stored = true
        }
        val remembered = memory.retrieve(query, limit = 3).map { it.content }
        val found = search.retrieve(query).map { "${String.format(Locale.US, "%.2f", it.score)} ${it.content}" }
        return "Memory: ${list(remembered)}\nSearch: ${list(found)}"
    }

    private fun list(items: List<String>): String = items.joinToString("; ").ifEmpty { "nothing" }
}
