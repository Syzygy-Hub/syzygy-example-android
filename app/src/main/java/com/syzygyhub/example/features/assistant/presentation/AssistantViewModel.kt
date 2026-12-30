package com.syzygyhub.example.features.assistant.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.syzygy.ai.contracts.AIError
import com.syzygy.ai.contracts.AIErrorCode
import com.syzygy.ai.contracts.llm.LLMMessage
import com.syzygy.ai.contracts.llm.LLMRequest
import com.syzygy.ai.contracts.llm.LLMResponse
import com.syzygy.ai.contracts.llm.LLMStreamEvent
import com.syzygy.ai.contracts.llm.Role
import com.syzygy.ai.contracts.toSyzygyError
import com.syzygyhub.example.features.assistant.data.AssistantConfiguration
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.assistant.domain.SetThemeTool
import com.syzygyhub.foundation.errors.SyzygyError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: Int,
    val isFromUser: Boolean,
    val text: String,
)

data class AssistantUiState(
    val input: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val isReplying: Boolean = false,
    val error: SyzygyError? = null,
) {
    val canSend: Boolean get() = !isReplying && input.isNotBlank()
}

/** The chat. Messages are kept in memory only. */
class AssistantViewModel(
    private val configuration: AssistantConfiguration,
    private val tool: SetThemeTool,
) : ViewModel() {
    private val state = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = state.asStateFlow()

    /** What the provider is sent. It also holds the tool calls and results, which are not shown. */
    private val history = mutableListOf<LLMMessage>()

    /** The text of the reply that is arriving. */
    private var arrived = ""
    private var job: Job? = null

    init {
        viewModelScope.launch {
            // What was said to one provider is not sent to the next.
            configuration.state
                .map { it.choice.provider to it.choice.values.address }
                .distinctUntilChanged()
                .drop(1)
                .collect { clear() }
        }
    }

    fun onInputChanged(input: String) = state.update { it.copy(input = input) }

    fun send() {
        if (!state.value.canSend) return
        val text = state.value.input.trim()
        state.update { it.copy(input = "") }
        show(text, isFromUser = true)
        history += LLMMessage(Role.USER, text)
        start()
    }

    /** Sends the last message again, without repeating it in the list. */
    fun retry() {
        if (state.value.isReplying || history.none { it.role == Role.USER }) return
        while (history.last().role != Role.USER) history.removeAt(history.lastIndex)
        state.update { it.copy(messages = it.messages.dropLastWhile { message -> !message.isFromUser }) }
        start()
    }

    /** Stops the reply and keeps what arrived. */
    fun stop() {
        if (!state.value.isReplying) return
        job?.cancel()
        if (arrived.isNotEmpty()) history += LLMMessage(Role.ASSISTANT, arrived)
        state.update { it.copy(isReplying = false) }
    }

    fun clear() {
        job?.cancel()
        history.clear()
        state.update { AssistantUiState(input = it.input) }
    }

    private fun start() {
        arrived = ""
        state.update { it.copy(isReplying = true, error = null) }
        job =
            viewModelScope.launch {
                val error =
                    try {
                        reply()
                        null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: AIError) {
                        e.toSyzygyError()
                    } catch (e: Exception) {
                        // Such as storage that fails while the key is read.
                        AIError(AIErrorCode.PROVIDER, "The assistant could not reply.", cause = e).toSyzygyError()
                    }
                state.update { it.copy(isReplying = false, error = error) }
            }
    }

    /** Streams the answer. Each round of tool calls is run and its results are sent back. */
    private suspend fun reply() {
        val choice = configuration.state.value.choice
        val provider = configuration.makeProvider(choice)
        for (round in 0..MAX_TOOL_ROUNDS) {
            val request =
                LLMRequest(
                    messages = history.toList(),
                    model = choice.values.model.ifEmpty { DEMO_MODEL },
                    tools =
                        if (choice.provider == AssistantProvider.CUSTOM) {
                            emptyList()
                        } else {
                            listOf(
                                SetThemeTool.DEFINITION
                            )
                        },
                )
            var response = LLMResponse()
            provider.stream(request).collect { event ->
                when (event) {
                    is LLMStreamEvent.TextDelta -> showArriving(event.text)
                    is LLMStreamEvent.Done -> response = event.response
                    else -> Unit
                }
            }
            arrived = ""
            if (response.content.isEmpty() && response.toolCalls.isEmpty() && round == 0) {
                throw AIError(AIErrorCode.INVALID_RESPONSE, "The assistant sent an empty reply.")
            }
            if (response.toolCalls.isNotEmpty() && round == MAX_TOOL_ROUNDS) {
                throw AIError(AIErrorCode.INVALID_RESPONSE, "The assistant used too many tools for one message.")
            }
            if (response.content.isNotEmpty() || response.toolCalls.isNotEmpty()) {
                history += LLMMessage(Role.ASSISTANT, response.parts, response.toolCalls)
            }
            if (response.toolCalls.isEmpty()) return
            response.toolCalls.forEach { call ->
                val result = tool.run(call)
                history += LLMMessage(Role.TOOL, result.content, toolCallResult = result)
            }
        }
    }

    private fun showArriving(piece: String) {
        if (arrived.isEmpty()) {
            show(piece, isFromUser = false)
        } else {
            state.update {
                val last = it.messages.last()
                it.copy(messages = it.messages.dropLast(1) + last.copy(text = last.text + piece))
            }
        }
        arrived += piece
    }

    private fun show(
        text: String,
        isFromUser: Boolean,
    ) = state.update {
        val id = (it.messages.lastOrNull()?.id ?: 0) + 1
        it.copy(messages = it.messages + ChatMessage(id, isFromUser, text))
    }

    private companion object {
        const val MAX_TOOL_ROUNDS = 5
        const val DEMO_MODEL = "demo"
    }
}
