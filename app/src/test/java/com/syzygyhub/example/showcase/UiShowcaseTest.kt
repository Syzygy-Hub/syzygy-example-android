package com.syzygyhub.example.showcase

import com.syzygyhub.example.showcase.ui.DemoError
import com.syzygyhub.example.showcase.ui.FeedDemo
import com.syzygyhub.example.showcase.ui.FormDemo
import com.syzygyhub.example.showcase.ui.LoopbackImageServer
import com.syzygyhub.example.showcase.ui.Recorder
import com.syzygyhub.example.showcase.ui.ScreenDemo
import com.syzygyhub.example.showcase.ui.SwitchableConnectivity
import com.syzygyhub.example.showcase.ui.UiShowcase
import com.syzygyhub.foundation.contracts.analytics.AnalyticsEvent
import com.syzygyhub.foundation.contracts.analytics.AnalyticsValue
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.primitives.state.LoadState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.net.HttpURLConnection
import java.net.URL

@RunWith(RobolectricTestRunner::class)
class UiShowcaseTest {
    @Test
    fun everyFeatureHasItsOwnEntry() {
        UiShowcase().use { showcase ->
            assertEquals(9, showcase.entries.size)
            assertEquals(9, showcase.entries.map { it.title }.distinct().size)
            assertTrue(showcase.entries.all { it.summary.isNotBlank() })
        }
    }

    @Test
    fun theFormReportsItsProblemsOnSubmit() {
        val form = FormDemo()

        form.submit()
        assertTrue(form.submitted)
        assertEquals("Problems: Enter an email address, An email address needs an @", form.result)

        form.type("a@b")
        form.submit()
        assertEquals("Sent to the demo", form.result)
    }

    @Test
    fun theScreenKeepsItsValueThroughARefreshAndAFailure() =
        runBlocking<Unit> {
            val screen = ScreenDemo()

            screen.retry(pauseMs = 0)
            screen.load()
            assertEquals("Profile, version 1", screen.state.value)
            screen.fail()
            assertEquals("Profile, version 1", screen.state.value)
            assertTrue(screen.state is LoadState.Failed)
            screen.empty()
            assertEquals(LoadState.Empty, screen.state)
        }

    @Test
    fun theFeedGrowsToThreePagesAndRecoversFromAFailure() =
        runBlocking<Unit> {
            val feed = FeedDemo(pauseMs = 0)

            feed.loadNext()
            feed.failNext = true
            feed.loadNext()
            assertTrue((feed.state as LoadState.Failed).error is DemoError)
            assertEquals(8, feed.state.value?.items?.size)

            feed.loadNext()
            feed.loadNext()
            assertEquals(24, feed.state.value?.items?.size)
            assertEquals(false, feed.state.value?.hasNextPage)
            assertEquals(4, feed.requests)

            feed.restart()
            assertEquals(null, feed.state.value)
        }

    @Test
    fun theFakeDetectorReportsWhatItIsTold() {
        val detector = SwitchableConnectivity()
        assertTrue(detector.isConnected)

        detector.report(ConnectivityState.DISCONNECTED)

        assertEquals(ConnectivityState.DISCONNECTED, detector.state.value)
    }

    @Test
    fun theRecorderShowsTheLastEvents() {
        val recorder = Recorder()
        assertEquals("Nothing recorded", recorder.show())

        repeat(6) { recorder.track(AnalyticsEvent("e$it", mapOf("button" to AnalyticsValue.of("save")))) }

        assertEquals(4, recorder.show().lines().size)
        assertTrue(recorder.show().endsWith("Event e5 {button=save}"))
    }

    @Test
    fun theImageServerServesAPictureAndRefusesTheRest() {
        LoopbackImageServer().use { server ->
            fun open(path: String) = URL(server.base + path).openConnection() as HttpURLConnection

            assertEquals(200, open("/picture.png").responseCode)
            assertTrue(open("/picture.png").inputStream.use { it.readBytes() }.isNotEmpty())
            assertEquals(11 * 1024 * 1024, open("/huge.png").contentLength)
            assertEquals(404, open("/nothing").responseCode)
        }
    }
}
