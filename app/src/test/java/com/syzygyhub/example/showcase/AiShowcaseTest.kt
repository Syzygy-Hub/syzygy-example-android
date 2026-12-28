package com.syzygyhub.example.showcase

import com.syzygy.ai.contracts.AIErrorCode
import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygyhub.example.showcase.ai.AiChat
import com.syzygyhub.example.showcase.ai.AiConnectors
import com.syzygyhub.example.showcase.ai.AiFailure
import com.syzygyhub.example.showcase.ai.AiKnowledge
import com.syzygyhub.example.showcase.ai.Connector
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
    fun aChosenErrorBecomesASyzygyError() =
        runBlocking<Unit> {
            val failure = AiFailure()

            failure.fail(AIErrorCode.AUTHENTICATION)
            assertEquals(SyzygyErrorCode.unauthenticated, failure.error?.code)
            failure.retry()

            assertEquals(2, failure.attempts)
        }

    @Test
    fun memoryAndSearchFindTheNote() =
        runBlocking<Unit> {
            val knowledge = AiKnowledge()

            assertEquals(
                "Memory: Priya prefers the dark theme\nSearch: 1.00 Priya prefers the dark theme",
                knowledge.ask("dark theme"),
            )
            assertEquals("Memory: nothing\nSearch: nothing", knowledge.ask("zebra"))
        }

    @Test
    fun everyConnectorReadsItsMadeUpReply() =
        runBlocking<Unit> {
            assertEquals(
                listOf(
                    "POST https://made-up.invalid/v1/chat/completions\nHello from the OpenAI-style reply",
                    "POST https://made-up.invalid/v1/messages\nHello from the Claude reply",
                    "POST https://made-up.invalid/ask\nHello from the custom reply",
                ),
                Connector.entries.map { AiConnectors.run(it) },
            )
        }
}
