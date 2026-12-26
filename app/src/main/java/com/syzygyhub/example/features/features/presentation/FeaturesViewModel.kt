package com.syzygyhub.example.features.features.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.syzygy.ai.contracts.AIError
import com.syzygyhub.core.eventbus.EventBus
import com.syzygyhub.example.features.features.domain.ChatDemo
import com.syzygyhub.example.features.features.domain.CounterAction
import com.syzygyhub.example.features.features.domain.NetworkDemo
import com.syzygyhub.example.features.features.domain.NetworkState
import com.syzygyhub.example.features.features.domain.RefreshReport
import com.syzygyhub.example.features.features.domain.TokenRefreshDemo
import com.syzygyhub.example.features.features.domain.counterStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The event published on the Core event bus. */
data class DemoEvent(val number: Int)

data class RefreshState(
    val expired: Boolean = false,
    val running: Boolean = false,
    val report: RefreshReport? = null,
)

enum class StreamStatus { IDLE, STREAMING, DONE, CANCELLED, FAILED }

data class StreamState(
    val status: StreamStatus = StreamStatus.IDLE,
    val text: String = "",
)

/** State and actions of the Features screen. */
class FeaturesViewModel(
    private val eventBus: EventBus,
    private val networkDemo: NetworkDemo = NetworkDemo(),
    private val refreshDemo: TokenRefreshDemo = TokenRefreshDemo(),
    private val chatDemo: ChatDemo = ChatDemo(),
) : ViewModel() {
    private val networkState = MutableStateFlow<NetworkState>(NetworkState.Idle)
    val network: StateFlow<NetworkState> = networkState.asStateFlow()

    private val refreshState = MutableStateFlow(RefreshState())
    val refresh: StateFlow<RefreshState> = refreshState.asStateFlow()

    private val receivedEvents = MutableStateFlow(emptyList<DemoEvent>())

    /** What the subscriber received, oldest first. */
    val events: StateFlow<List<DemoEvent>> = receivedEvents.asStateFlow()

    private val subscription =
        eventBus.subscribe(DemoEvent::class) { event -> receivedEvents.update { it + event } }
    private var published = 0

    private val counter = counterStore()
    val count: StateFlow<Int> = counter.state

    private val streamState = MutableStateFlow(StreamState())
    val stream: StateFlow<StreamState> = streamState.asStateFlow()
    private var streamJob: Job? = null

    fun load(fail: Boolean = false) {
        if (networkState.value == NetworkState.Loading) return
        networkState.value = NetworkState.Loading
        viewModelScope.launch { networkState.value = networkDemo.load(fail) }
    }

    fun expireToken() {
        if (refreshState.value.running) return
        refreshDemo.expireAccessToken()
        refreshState.value = RefreshState(expired = true)
    }

    fun sendRequests() {
        if (refreshState.value.running) return
        refreshState.update { it.copy(running = true, report = null) }
        viewModelScope.launch {
            val report = refreshDemo.sendConcurrently()
            refreshState.value = RefreshState(report = report)
        }
    }

    fun publishEvent() {
        published += 1
        eventBus.publish(DemoEvent(published))
    }

    fun dispatch(action: CounterAction) {
        counter.dispatch(action)
    }

    fun startStream() {
        if (streamJob?.isActive == true) return
        streamState.value = StreamState(StreamStatus.STREAMING)
        streamJob =
            viewModelScope.launch {
                try {
                    chatDemo.reply("Hello Syzygy").collect { piece ->
                        streamState.update { it.copy(text = it.text + piece) }
                    }
                    streamState.update { it.copy(status = StreamStatus.DONE) }
                } catch (_: AIError) {
                    streamState.update { it.copy(status = StreamStatus.FAILED) }
                }
            }
    }

    fun cancelStream() {
        if (streamJob?.isActive != true) return
        streamJob?.cancel()
        streamState.update { it.copy(status = StreamStatus.CANCELLED) }
    }

    public override fun onCleared() {
        subscription.cancel()
        counter.dispose()
    }
}
