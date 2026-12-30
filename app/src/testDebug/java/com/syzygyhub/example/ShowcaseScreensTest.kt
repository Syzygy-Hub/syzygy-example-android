package com.syzygyhub.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.syzygyhub.example.showcase.RESULT_TAG
import com.syzygyhub.example.showcase.ShowcaseItem
import com.syzygyhub.example.showcase.ShowcaseItemScreen
import com.syzygyhub.example.showcase.ShowcasePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Opens every entry of one showcase page, as a user would, and uses its first control. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShowcaseScreensTest(private val page: ShowcasePage) {
    @get:Rule
    val compose = createComposeRule()

    private var item by mutableStateOf<ShowcaseItem?>(null)

    private fun results(): List<String> =
        compose.onAllNodesWithTag(RESULT_TAG).fetchSemanticsNodes().map { node ->
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString()
        }

    @Test
    fun everyEntryOpensAndItsFirstControlGivesAResult() {
        compose.setContent { item?.let { key(it) { ShowcaseItemScreen(it, onBack = {}) } } }
        page.items.forEach { next ->
            item = next
            compose.waitForIdle()
            compose.onAllNodesWithText(next.title).onFirst().assertExists()
            compose.onNodeWithText(next.detail).assertExists()
            val before = results()
            assertTrue("${next.title} has no result", before.isNotEmpty())

            val controls = hasClickAction() and hasContentDescription("Navigate back").not()
            compose.onAllNodes(controls).onFirst().performScrollTo().performClick()
            compose.waitUntil("the result of ${next.title}", 10_000) { results() != before }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun pages() = ShowcasePage.entries
    }
}

/** What the lists promise. */
@RunWith(RobolectricTestRunner::class)
class ShowcaseListTest {
    @Test
    fun titlesAreUniqueOnEachPageAndEveryEntrySaysWhatItShows() {
        assertEquals(listOf(6, 18, 12, 12, 17, 8), ShowcasePage.entries.map { it.items.size })
        ShowcasePage.entries.forEach { page ->
            assertEquals(page.items.size, page.items.map { it.title }.distinct().size)
            assertTrue(page.items.all { it.detail.isNotBlank() })
        }
    }

    @Test
    fun nothingShownComesFromAClassName() {
        // R8 renames classes in release builds, which tests do not run on.
        val sources =
            File(
                "src/main/java/com/syzygyhub/example/showcase"
            ).walk().filter { it.extension == "kt" }.toList()
        assertTrue(sources.isNotEmpty())
        val offenders = sources.filter { "simpleName" in it.readText() || "javaClass" in it.readText() }
        assertEquals(emptyList<File>(), offenders)
    }
}
