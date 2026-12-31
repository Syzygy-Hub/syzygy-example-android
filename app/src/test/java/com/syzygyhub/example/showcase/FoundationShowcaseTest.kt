package com.syzygyhub.example.showcase

import com.syzygyhub.example.showcase.foundation.ShowcaseDateFormatter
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
    private fun open(title: String) = OpenEntry(ShowcasePage.FOUNDATION, title)

    @Test
    fun appendingPagesIgnoresARepeat() =
        runTest {
            val paging = open("Paging")
            paging.tap("Load next page")
            val second = paging.tap("Load next page")

            assertEquals(second, paging.tap("Repeat this page"))
            assertTrue(second.endsWith("item 1, item 2, item 3, item 4"))
        }

    @Test
    fun aFailureKeepsTheLoadedValue() =
        runTest {
            val state = open("Load state")
            state.tap("Succeed")

            assertTrue(state.tap("Fail").startsWith("Failed, value: Three fruits"))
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
