package com.syzygyhub.example

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.syzygyhub.example.di.AppHost
import com.syzygyhub.example.navigation.AppNavigation
import com.syzygyhub.example.theme.AppTheme
import com.syzygyhub.example.theme.Appearance
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Walks through the app's screens as a user would. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val mainScope = MainScope()
    private val host = AppHost(fakePlatform(mainScope = mainScope))

    @Before
    fun setUp() {
        mainScope.launch { host.start() }
        compose.setContent { AppTheme(Appearance.LIGHT) { AppNavigation(host) } }
        waitFor("Email")
    }

    private fun waitFor(text: String) =
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun tap(text: String) = compose.onNode(hasText(text) and hasClickAction()).performClick()

    private fun back() = compose.onNodeWithContentDescription("Navigate back").performClick()

    private fun assertBadge(shown: Boolean) {
        val badge = compose.onNodeWithContentDescription("Demo mode is on")
        if (shown) badge.assertIsDisplayed() else badge.assertDoesNotExist()
    }

    private fun signIn() {
        tap("Use the demo account")
        tap("Sign in")
        waitFor("Hello, Demo User")
    }

    @Test
    fun everyScreenOpensUnderTheDemoBadge() {
        assertBadge(shown = true)
        signIn()
        assertBadge(shown = true)

        tap("Activity")
        waitFor("5 minutes ago")
        assertBadge(shown = true)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Activity 20"))
        waitForNoProgress()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Activity 40"))
        waitForNoProgress()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Activity 45"))
        back()

        tap("Showcase")
        listOf("Together", "Foundation", "Core", "Services", "UI", "AI").forEach { page ->
            tap(page)
            waitFor(page)
            assertBadge(shown = true)
            back()
        }
        back()

        tap("Settings")
        compose.onNodeWithText("3.5.7").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sign out").performScrollTo().performClick()
        waitFor("Use the demo account")
        assertBadge(shown = true)
    }

    @Test
    fun turningDemoModeOffAsksFirstAndEndsAtSignIn() {
        signIn()
        tap("Settings")
        tap("Demo mode")
        compose.onNodeWithText("Turn off Demo mode?").assertIsDisplayed()
        compose.onNodeWithText("You will be signed out and the demo data is cleared.").assertIsDisplayed()
        tap("Cancel")
        assertBadge(shown = true)

        tap("Demo mode")
        tap("Turn off")
        waitFor("Email")
        assertBadge(shown = false)
        compose.onNodeWithText("Use the demo account").assertDoesNotExist()

        tap("Settings")
        compose.onNodeWithText("Not configured").assertExists()
        compose.onNodeWithText("Sign out").assertDoesNotExist()
        tap("Demo mode")
        waitFor("Use the demo account")
        assertBadge(shown = true)
    }

    @Test
    fun appearanceIsChosenInSettings() {
        tap("Settings")
        tap("Dark")
        assertEquals(Appearance.DARK, host.appearance.current.value)
    }

    private fun waitForNoProgress() =
        compose.waitUntil(10_000) {
            compose
                .onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
                .fetchSemanticsNodes()
                .isEmpty()
        }
}
