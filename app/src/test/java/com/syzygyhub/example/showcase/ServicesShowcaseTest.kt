package com.syzygyhub.example.showcase

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.syzygy.services.connectivity.AndroidConnectivityProvider
import com.syzygyhub.example.showcase.services.ShowcaseStorage
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.contracts.storage.StorageKey
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
class ServicesShowcaseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val opened = mutableListOf<OpenEntry>()

    @After
    fun tearDown() = opened.forEach { it.close() }

    private fun open(title: String) = OpenEntry(ShowcasePage.SERVICES, title).also(opened::add)

    @Test
    fun aFailedRequestIsRetried() =
        runBlocking<Unit> {
            val entry = open("Networking")
            assertTrue(entry.tap("Fail once, retry").startsWith("200"))
            assertTrue(entry.tap("Not found").startsWith("NetworkError not_found"))
        }

    @Test
    fun anExpiredTokenIsRefreshedOnTheHandSetClock() =
        runBlocking<Unit> {
            val entry = open("Authentication")
            assertTrue(entry.tap("Sign in").endsWith("refreshes: 0"))

            val result = entry.tap("Let it expire, then call API")

            assertTrue(result, result.startsWith("Profile: 200. Authenticated") && result.endsWith("refreshes: 1"))
            assertTrue(entry.tap("Sign out").startsWith("Unauthenticated, token: none"))
        }

    @Test
    fun remoteConfigIsFetchedAgainOnlyAfterTheCacheExpires() =
        runBlocking<Unit> {
            val entry = open("Remote config")
            assertEquals("max_items: 5, new_home: false, requests: 0", entry.tap("Read"))
            entry.tap("Fetch")
            assertTrue(entry.tap("Fetch").endsWith("requests: 1"))
            assertEquals(
                "max_items: 20, new_home: true, requests: 2",
                entry.tap("A minute later, fetch"),
            )
        }

    @Test
    fun aTapBeforeTheListenerIsDelivered() =
        runBlocking<Unit> {
            val entry = open("Push notifications")
            assertTrue(entry.tap("Tap").endsWith("tapped, route /offers"))
        }

    @Test
    fun theEchoServerSendsBackTextAndBytes() =
        runBlocking<Unit> {
            val entry = open("WebSocket")
            assertEquals("WebSocket is not connected", entry.tap("Send text"))
            assertEquals("Connected", entry.tap("Connect"))
            assertEquals("Echo: hello", entry.tap("Send text"))
            assertEquals("Echo: 3 bytes", entry.tap("Send bytes"))
            assertEquals("Disconnected", entry.tap("Disconnect"))
        }

    @Test
    fun noSecretReachesTheLog() =
        runBlocking<Unit> {
            val entry = open("Redaction")
            val logged = entry.tap("Log a request") + entry.tap("Track an event")

            listOf("hunter2", "k-123", "s-456", "t-789", "t-000", "4111111111111111", "246810").forEach {
                assertFalse("$it in $logged", it in logged)
            }
            assertTrue(logged, "page=2" in logged && "application/json" in logged)
        }

    @Test
    fun everyConnectivityStateCanBePretended() =
        runBlocking<Unit> {
            val entry = open("Online and offline")
            val real = entry.tap("Ask the system")

            assertEquals("connected, pretending", entry.tap("Pretend connected"))
            assertEquals("disconnected, pretending", entry.tap("Pretend offline"))
            assertEquals("unknown, pretending", entry.tap("Pretend not known"))
            assertEquals(real, entry.tap("Ask the system"))
        }

    @Test
    fun aSecretWithASpaceInItIsHidden() =
        runBlocking<Unit> {
            assertEquals(
                "https://demo.invalid/p?password=<redacted>&page=2",
                open("Redaction").tap("Log an address with a space in it"),
            )
        }

    @Test
    fun signingOutForgetsWhatWasSaved() =
        runBlocking<Unit> {
            open("Storage").tap("Save plain")
            open("Files").tap("Write and read")
            val storage = ShowcaseStorage(context)
            val note = StorageKey.string("note")
            assertEquals("note 1", storage.plain.get(note))

            storage.clear()
            assertNull(storage.plain.get(note))
            assertFalse(storage.folder.exists())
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
