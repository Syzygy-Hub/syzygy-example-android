package com.syzygyhub.example

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.syzygyhub.example.showcase.ui.UiShowcaseScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Draws every card of the UI showcase and uses a few of them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiShowcaseScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun scrollTo(text: String): SemanticsNodeInteraction {
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(text))
        return compose.onNodeWithText(text)
    }

    @Test
    fun everyCardIsDrawnAndAnswers() {
        compose.setContent { UiShowcaseScreen(onBack = {}) }

        scrollTo("Submit").performClick()
        scrollTo("Forbidden").performScrollTo().performClick()
        scrollTo("Not known yet")
        scrollTo("Succeed").performScrollTo().performClick()
        scrollTo("Japanese")
        scrollTo("Start over")
        scrollTo("Save, tracked").performScrollTo().performClick()
        compose.onNodeWithText("button_tap", substring = true).assertExists()
        scrollTo("A file address").performScrollTo().performClick()
        compose.waitUntil(10_000) {
            compose
                .onAllNodesWithContentDescription("Demo picture, Image failed to load")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithText("reason=unsupported_address", substring = true).assertExists()
        scrollTo("Fill in").performScrollTo().performClick()
        compose.onNodeWithText("Grouped for +1: (987) 654 - 3210").performScrollTo().assertIsDisplayed()
    }
}
