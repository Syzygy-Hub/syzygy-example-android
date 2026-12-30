package com.syzygyhub.example.showcase

import com.syzygy.ai.contracts.AIErrorCode
import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygyhub.example.showcase.ai.AiChat
import com.syzygyhub.example.showcase.ai.AiFailure
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AiShowcaseTest {
    private val chat = AiChat(FakeLLMProvider(delayMs = 0))

    @Test
    fun theChatStreamsTheDemoReply() =
        runBlocking<Unit> {
            chat.send("Hello")

            assertEquals(listOf("You: Hello", "AI: This is a demo reply. No AI service is connected."), chat.lines)
            assertNull(chat.theme)
        }

    @Test
    fun theToolCallChangesTheThemeBothWays() =
        runBlocking<Unit> {
            chat.send("dark mode")
            assertEquals("dark", chat.theme)
            assertEquals(
                listOf("You: dark mode", "AI: Switching to dark mode.", "The theme is now dark", "AI: Done."),
                chat.lines,
            )

            chat.send("light mode")
            assertEquals("light", chat.theme)
        }

    @Test
    fun stoppingEndsTheReply() =
        runBlocking<Unit> {
            val slow = AiChat(FakeLLMProvider(delayMs = 1_000))
            val job = launch { slow.send("Hello") }
            delay(50)

            job.cancelAndJoin()

            assertEquals("Stopped", slow.lines.last())
            assertEquals(false, slow.busy)
        }

    @Test
    fun anErrorIsShownAndTheSameCallThenSucceeds() =
        runBlocking<Unit> {
            val failure = AiFailure()

            failure.fail(AIErrorCode.TIMEOUT)
            assertEquals(SyzygyErrorCode.timeout, failure.error?.code)
            failure.retry()

            assertNull(failure.error)
            assertTrue(failure.text.startsWith("Answered: "))
        }

    private fun open(title: String) = OpenEntry(ShowcasePage.AI, title)

    @Test
    fun memoryKeepsNamespacesApart() =
        runBlocking<Unit> {
            val memory = open("Memory")
            memory.tap("Remember a note")
            assertEquals(
                "Shared: Priya prefers the dark theme\nWork: The team meets on Monday",
                memory.tap("Remember one for work"),
            )
            assertEquals("Found: Priya prefers the dark theme", memory.tap("Search for \"theme\""))
            assertTrue(memory.tap("Forget work").endsWith("Work: nothing"))
        }

    @Test
    fun searchRanksTheDocuments() =
        runBlocking<Unit> {
            assertEquals("\"brewed tea\": tea 100%, coffee 50%", open("Search").tap("Search"))
            assertEquals("\"brewed tea\": tea 100%", open("Search").tap("Best matches only"))
        }

    @Test
    fun everyConnectorReadsItsMadeUpReply() =
        runBlocking<Unit> {
            assertEquals(
                listOf(
                    "POST https://made-up.invalid/v1/chat/completions\nHello from the OpenAI-style reply\n" +
                        "finished, tokens: 6",
                    "POST https://made-up.invalid/v1/messages\nHello from the Claude reply\nfinished, tokens: 6",
                    "POST https://made-up.invalid/ask\nHello from the custom reply\nfinished, tokens: not given",
                ),
                listOf("OpenAI-style", "Claude", "Custom").map { open("$it connector").tap("Ask") },
            )
            assertTrue("json_object" in open("OpenAI-style connector").tap("Ask for JSON"))
            assertTrue("tool_choice" in open("Claude connector").tap("Insist on a tool"))
            assertEquals("Streamed: Hello from the custom reply", open("Custom connector").tap("Stream"))
        }

    @Test
    fun theAgentRunsAToolOnlyWhenApproved() =
        runBlocking<Unit> {
            val agent = open("Agent")
            assertTrue("Tool set_theme: ran." in agent.tap("Run and approve the tool"))
            assertTrue("Tool set_theme: denied." in agent.tap("Run and refuse the tool"))
            assertEquals("Stopped with code: cancelled", agent.tap("Cancel a run"))
        }
}
