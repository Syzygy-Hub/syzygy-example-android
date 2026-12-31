package com.syzygyhub.example.showcase

import com.syzygy.ai.transport.HttpTransport
import com.syzygyhub.example.showcase.together.ChatDemo
import com.syzygyhub.example.showcase.together.DemoChatTransport
import com.syzygyhub.example.showcase.together.DemoServer
import com.syzygyhub.example.showcase.together.NetworkDemo
import com.syzygyhub.example.showcase.together.NetworkState
import com.syzygyhub.example.showcase.together.RefreshReport
import com.syzygyhub.example.showcase.together.TokenRefreshDemo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TIMEOUT_MS = 10_000L

@RunWith(RobolectricTestRunner::class)
class TogetherShowcaseTest {
    private fun server() = DemoServer(latencyMs = 20)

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

    private fun open(title: String) = OpenEntry(ShowcasePage.TOGETHER, title)

    @Test
    fun `the subscriber receives published events in order`() =
        runBlocking {
            val events = open("Events")
            events.tap("Publish an event")
            assertEquals(
                "The subscriber received 2; the latest is event #2.",
                events.tap("Publish an event"),
            )
        }

    @Test
    fun `the counter store follows its actions`() =
        runBlocking {
            val counter = open("State")
            counter.tap("Add one")
            assertEquals("Count: 2", counter.tap("Add one"))
            assertEquals("Count: 1", counter.tap("Subtract one"))
            assertEquals("Count: 0", counter.tap("Reset"))
        }

    @Test
    fun `the reply streams to the end`() =
        runBlocking {
            val chat = ChatDemo(DemoChatTransport(wordDelayMs = 1, reply = "one two three"))
            assertEquals("one two three", chat.reply("hello").toList().joinToString(""))
        }

    @Test
    fun `cancel aborts the transport`() =
        runBlocking {
            val aborted = CompletableDeferred<Unit>()
            val slow = DemoChatTransport(wordDelayMs = 100)
            val transport = HttpTransport { slow.execute(it).onCompletion { aborted.complete(Unit) } }
            ChatDemo(transport).reply("hello").first()
            withTimeout(TIMEOUT_MS) { aborted.await() }
        }
}
