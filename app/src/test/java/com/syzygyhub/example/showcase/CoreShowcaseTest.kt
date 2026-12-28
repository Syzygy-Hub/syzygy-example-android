package com.syzygyhub.example.showcase

import com.syzygyhub.example.showcase.core.coreEntries
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CoreShowcaseTest {
    private val entries = coreEntries()

    private suspend fun run(
        title: String,
        label: String,
    ): String =
        entries
            .first { it.title.startsWith(title) }
            .actions
            .first { it.label == label }
            .run()

    @Test
    fun everyControlShowsAResult() =
        runTest {
            assertEquals(11, entries.size)
            entries.forEach { item ->
                assertTrue(item.summary.isNotBlank() && item.actions.isNotEmpty())
                item.actions.forEach { assertTrue("${item.title}: ${it.label}", it.run().isNotBlank()) }
            }
            assertEquals(entries.size, entries.map { it.title }.distinct().size)
        }

    @Test
    fun errorsShowTheirCodes() =
        runTest {
            assertTrue(run("Errors", "Wrong config type").startsWith("type_mismatch"))
            assertTrue(run("Errors", "Wrong flag type").startsWith("type_mismatch"))
            assertTrue(run("Errors", "Not registered").startsWith("not_registered"))
            assertTrue(run("Errors", "Circular dependency").startsWith("circular_dependency"))
        }

    @Test
    fun aCancelledSubscriberGetsNothingMore() =
        runTest {
            run("EventBus", "Subscribe")
            assertTrue(run("EventBus", "Publish").endsWith("received: event 1"))
            run("EventBus", "Cancel")

            assertTrue(run("EventBus", "Publish").endsWith("published: 2, received: event 1"))
        }

    @Test
    fun aHandSetClockDecidesWhenATaskRuns() =
        runTest {
            assertEquals(
                "Before the clock moved, ran: false. After it moved, ran: true",
                run("CoroutineScheduler", "Use a hand-set clock"),
            )
        }
}
