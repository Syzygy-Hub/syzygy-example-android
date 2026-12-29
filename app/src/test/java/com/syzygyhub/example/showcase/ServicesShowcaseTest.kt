package com.syzygyhub.example.showcase

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.syzygy.services.connectivity.AndroidConnectivityProvider
import com.syzygyhub.example.showcase.services.ServicesShowcase
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
class ServicesShowcaseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val showcase = ServicesShowcase(context)

    @After
    fun tearDown() = showcase.close()

    private fun card(title: String) = showcase.entries.first { it.title.startsWith(title) }

    private suspend fun run(
        title: String,
        label: String,
    ): String = card(title).actions.first { it.label == label }.run()

    // runBlocking: the WebSocket card waits on a real socket, which virtual time would not.
    @Test
    fun everyControlShowsAResult() =
        runBlocking<Unit> {
            assertEquals(12, showcase.entries.size)
            showcase.entries.forEach { item ->
                assertTrue(item.summary.isNotBlank() && item.actions.isNotEmpty())
                item.actions.forEach { assertTrue("${item.title}: ${it.label}", it.run().isNotBlank()) }
            }
            assertEquals(showcase.entries.size, showcase.entries.map { it.title }.distinct().size)
        }

    @Test
    fun aFailedRequestIsRetried() =
        runBlocking<Unit> {
            assertTrue(run("OkHttpNetworkClient", "Fail once, retry").startsWith("200"))
            assertTrue(run("OkHttpNetworkClient", "Not found").startsWith("NetworkError not_found"))
        }

    @Test
    fun anExpiredTokenIsRefreshedOnTheHandSetClock() =
        runBlocking<Unit> {
            assertTrue(run("JWTAuthProvider", "Sign in").endsWith("refreshes: 0"))

            val result = run("JWTAuthProvider", "Let it expire, then call API")

            assertTrue(result, result.startsWith("Profile: 200. Authenticated") && result.endsWith("refreshes: 1"))
            assertTrue(run("JWTAuthProvider", "Sign out").startsWith("Unauthenticated, token: none"))
        }

    @Test
    fun remoteConfigIsFetchedAgainOnlyAfterTheCacheExpires() =
        runBlocking<Unit> {
            assertEquals("max_items: 5, new_home: false, requests: 0", run("RemoteConfigProvider", "Read"))
            run("RemoteConfigProvider", "Fetch")
            assertTrue(run("RemoteConfigProvider", "Fetch").endsWith("requests: 1"))
            assertEquals(
                "max_items: 20, new_home: true, requests: 2",
                run("RemoteConfigProvider", "A minute later, fetch"),
            )
        }

    @Test
    fun aTapBeforeTheListenerIsDelivered() =
        runBlocking<Unit> {
            assertTrue(run("DefaultPushProvider", "Tap").endsWith("tapped, route /offers"))
        }

    @Test
    fun theEchoServerSendsBackTextAndBytes() =
        runBlocking<Unit> {
            assertEquals("WebSocket is not connected", run("OkHttpWebSocketProvider", "Send text"))
            assertEquals("Connected", run("OkHttpWebSocketProvider", "Connect"))
            assertEquals("Echo: hello", run("OkHttpWebSocketProvider", "Send text"))
            assertEquals("Echo: 3 bytes", run("OkHttpWebSocketProvider", "Send bytes"))
            assertEquals("Disconnected", run("OkHttpWebSocketProvider", "Disconnect"))
        }

    @Test
    fun noSecretReachesTheLog() =
        runBlocking<Unit> {
            val logged = run("Redaction", "Log a request") + run("Redaction", "Track an event")

            listOf("hunter2", "k-123", "s-456", "t-789", "t-000", "4111111111111111", "246810").forEach {
                assertFalse("$it in $logged", it in logged)
            }
            assertTrue(logged, "page=2" in logged && "application/json" in logged)
        }

    @Test
    fun pretendOfflineOverridesTheDetector() =
        runBlocking<Unit> {
            val toggle = checkNotNull(card("AndroidConnectivityProvider").toggle)
            val real = run("AndroidConnectivityProvider", "Check")

            assertEquals("disconnected (pretending)", toggle.onChange(true))
            assertTrue(toggle.isOn())
            assertEquals(real, toggle.onChange(false))
        }

    @Test
    fun theDetectorFollowsTheSystemNetwork() {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val shadow = shadowOf(manager)
        val network = checkNotNull(manager.activeNetwork)

        fun capabilities(vararg capability: Int): NetworkCapabilities =
            ShadowNetworkCapabilities.newInstance().also { all ->
                capability.forEach { shadowOf(all).addCapability(it) }
            }
        shadow.setNetworkCapabilities(
            network,
            capabilities(NetworkCapabilities.NET_CAPABILITY_INTERNET, NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        )

        // The app has a detector of its own.
        val others = shadow.networkCallbacks.toSet()
        val provider = AndroidConnectivityProvider(context)
        assertEquals(ConnectivityState.CONNECTED, provider.state.value)

        val callback = (shadow.networkCallbacks - others).single()
        callback.onCapabilitiesChanged(network, capabilities(NetworkCapabilities.NET_CAPABILITY_INTERNET))
        assertEquals(ConnectivityState.DISCONNECTED, provider.state.value)
        callback.onCapabilitiesChanged(
            network,
            capabilities(NetworkCapabilities.NET_CAPABILITY_INTERNET, NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        )
        assertEquals(ConnectivityState.CONNECTED, provider.state.value)
        callback.onLost(network)
        assertEquals(ConnectivityState.DISCONNECTED, provider.state.value)

        provider.dispose()
        provider.dispose()
        assertEquals(others, shadow.networkCallbacks.toSet())
    }
}
