package com.syzygyhub.example.features.features

import com.syzygy.ai.transport.HttpTransport
import com.syzygyhub.core.eventbus.EventBus
import com.syzygyhub.example.features.features.data.DemoChatTransport
import com.syzygyhub.example.features.features.data.DemoServer
import com.syzygyhub.example.features.features.domain.ChatDemo
import com.syzygyhub.example.features.features.domain.CounterAction
import com.syzygyhub.example.features.features.domain.NetworkDemo
import com.syzygyhub.example.features.features.domain.NetworkState
import com.syzygyhub.example.features.features.domain.RefreshReport
import com.syzygyhub.example.features.features.domain.TokenRefreshDemo
import com.syzygyhub.example.features.features.presentation.DemoEvent
import com.syzygyhub.example.features.features.presentation.FeaturesViewModel
import com.syzygyhub.example.features.features.presentation.StreamStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TIMEOUT_MS = 10_000L

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FeaturesDemoTest {
    @Before
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun server() = DemoServer(latencyMs = 20)

    private fun viewModel(chat: ChatDemo = ChatDemo(DemoChatTransport(wordDelayMs = 1, reply = "one two three"))) =
        FeaturesViewModel(EventBus(), NetworkDemo(server()), TokenRefreshDemo(server()), chat)

    @Test
    fun `a request succeeds, fails cleanly and succeeds on retry`() =
        runBlocking {
            val demo = NetworkDemo(server())
            assertTrue(demo.load() is NetworkState.Success)
            assertEquals(NetworkState.Failure(500), demo.load(fail = true))
            assertTrue(demo.load() is NetworkState.Success)
        }

    @Test
    fun `concurrent requests with an expired token share one refresh`() =
        runBlocking {
            val server = DemoServer(latencyMs = 100)
            val demo = TokenRefreshDemo(server)
            assertEquals(RefreshReport(0, 5, 5), demo.sendConcurrently())
            repeat(3) {
                demo.expireAccessToken()
                assertEquals(RefreshReport(1, 5, 5), demo.sendConcurrently())
            }
            assertEquals(3, server.refreshCount)
        }

    @Test
    fun `the subscriber receives published events in order`() =
        runBlocking {
            val viewModel = viewModel()
            repeat(3) { viewModel.publishEvent() }
            val received = withTimeout(TIMEOUT_MS) { viewModel.events.first { it.size == 3 } }
            assertEquals(listOf(DemoEvent(1), DemoEvent(2), DemoEvent(3)), received)
            viewModel.onCleared()
        }

    @Test
    fun `the counter store follows its actions`() {
        val viewModel = viewModel()
        viewModel.dispatch(CounterAction.INCREMENT)
        viewModel.dispatch(CounterAction.INCREMENT)
        viewModel.dispatch(CounterAction.DECREMENT)
        assertEquals(1, viewModel.count.value)
        viewModel.dispatch(CounterAction.RESET)
        assertEquals(0, viewModel.count.value)
    }

    @Test
    fun `the reply streams to the end`() =
        runBlocking {
            val viewModel = viewModel()
            viewModel.startStream()
            val done = withTimeout(TIMEOUT_MS) { viewModel.stream.first { it.status == StreamStatus.DONE } }
            assertEquals("one two three", done.text)
        }

    @Test
    fun `cancel stops the stream and aborts the transport`() =
        runBlocking {
            val aborted = CompletableDeferred<Unit>()
            val slow = DemoChatTransport(wordDelayMs = 100)
            val transport = HttpTransport { slow.execute(it).onCompletion { aborted.complete(Unit) } }
            val viewModel = viewModel(ChatDemo(transport))
            viewModel.startStream()
            withTimeout(TIMEOUT_MS) { viewModel.stream.first { it.text.isNotEmpty() } }
            viewModel.cancelStream()
            withTimeout(TIMEOUT_MS) { aborted.await() }
            val state = viewModel.stream.value
            assertEquals(StreamStatus.CANCELLED, state.status)
            assertTrue(state.text.length < DemoChatTransport.DEFAULT_REPLY.length)
        }
}
