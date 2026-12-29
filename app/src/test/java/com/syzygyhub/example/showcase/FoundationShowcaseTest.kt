package com.syzygyhub.example.showcase

import com.syzygyhub.example.showcase.foundation.ShowcaseDateFormatter
import com.syzygyhub.example.showcase.foundation.foundationEntries
import com.syzygyhub.foundation.primitives.time.SyzygyDateStyle
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneOffset
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class FoundationShowcaseTest {
    private val entries = foundationEntries()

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
            entries.forEach { item ->
                assertTrue(item.summary.isNotBlank() && item.actions.isNotEmpty())
                item.actions.forEach { assertTrue("${item.title}: ${it.label}", it.run().isNotBlank()) }
            }
            assertEquals(entries.size, entries.map { it.title }.distinct().size)
        }

    @Test
    fun appendingPagesIgnoresARepeat() =
        runTest {
            run("Page", "Load next page")
            val second = run("Page", "Load next page")

            assertEquals(second, run("Page", "Repeat this page"))
            assertTrue(second.endsWith("item 1, item 2, item 3, item 4"))
        }

    @Test
    fun aFailureKeepsTheLoadedValue() =
        runTest {
            run("LoadState", "Succeed")

            assertTrue(run("LoadState", "Fail").startsWith("Failed, value: Three fruits"))
        }

    @Test
    fun theFormatterHandlesEveryStyle() {
        val formatter = ShowcaseDateFormatter(Locale.US, ZoneOffset.UTC)
        val now = SyzygyTimestamp(600_000)

        fun format(style: SyzygyDateStyle) = formatter.format(SyzygyTimestamp(300_000), style, now)

        assertEquals("1/1/70", format(SyzygyDateStyle.SHORT))
        assertEquals("Jan 1, 1970", format(SyzygyDateStyle.MEDIUM))
        assertTrue(format(SyzygyDateStyle.TIME).startsWith("12:05"))
        assertEquals("5 minutes ago", format(SyzygyDateStyle.RELATIVE))
    }
}
