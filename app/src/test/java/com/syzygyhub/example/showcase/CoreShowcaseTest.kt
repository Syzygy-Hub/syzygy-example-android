package com.syzygyhub.example.showcase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CoreShowcaseTest {
    private fun open(title: String) = OpenEntry(ShowcasePage.CORE, title)

    @Test
    fun errorsShowTheirCodes() =
        runTest {
            assertTrue(open("Errors").tap("Wrong config type").startsWith("type_mismatch"))
            assertTrue(open("Errors").tap("Wrong flag type").startsWith("type_mismatch"))
            assertTrue(open("Errors").tap("Not registered").startsWith("not_registered"))
            assertTrue(open("Errors").tap("Circular dependency").startsWith("circular_dependency"))
        }

    @Test
    fun aCancelledSubscriberGetsNothingMore() =
        runTest {
            val bus = open("Event bus")
            bus.tap("Subscribe")
            assertTrue(bus.tap("Publish").endsWith("received: event 1"))
            bus.tap("Cancel")

            assertTrue(bus.tap("Publish").endsWith("published: 2, received: event 1"))
        }

    @Test
    fun aHandSetClockDecidesWhenATaskRuns() =
        runTest {
            assertEquals(
                "Before the clock moved, ran: false. After it moved, ran: true",
                open("Scheduling").tap("Use a hand-set clock"),
            )
        }
}
