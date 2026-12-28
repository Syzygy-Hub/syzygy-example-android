package com.syzygyhub.example

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.syzygyhub.example.showcase.ai.AiShowcaseScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Draws every card of the AI showcase and uses each one. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AiShowcaseScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun scrollTo(text: String): SemanticsNodeInteraction {
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(text))
        return compose.onNodeWithText(text)
    }

    private fun waitFor(text: String) =
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun everyCardIsDrawnAndAnswers() {
        compose.setContent { AiShowcaseScreen(onBack = {}) }

        scrollTo("Ask for dark mode").performScrollTo().performClick()
        waitFor("The theme is now dark")
        scrollTo("Bad key").performScrollTo().performClick()
        waitFor("AI code: authentication")
        scrollTo("Find").performScrollTo().performClick()
        waitFor("Memory: Priya")
        scrollTo("Claude").performScrollTo().performClick()
        waitFor("Hello from the Claude reply")
    }
}
