package com.syzygyhub.example.features.features.domain

import com.syzygy.services.auth.JWTAuthProvider
import com.syzygy.services.auth.TokenRefreshConfig
import com.syzygy.services.networking.AuthenticatedNetworkClient
import com.syzygy.services.networking.NetworkError
import com.syzygy.services.networking.OkHttpNetworkClient
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.features.features.data.DEMO_SERVER_URL
import com.syzygyhub.example.features.features.data.DemoServer
import com.syzygyhub.foundation.contracts.auth.AuthToken
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.net.URI

/** What a batch of requests did. */
data class RefreshReport(
    val refreshes: Int,
    val succeeded: Int,
    val total: Int,
)

/**
 * Concurrent requests that share one token refresh. It has its own auth provider and keeps
 * its tokens in memory, so the app's sign-in is never touched.
 */
class TokenRefreshDemo(private val server: DemoServer = DemoServer()) {
    private val transport = OkHttpNetworkClient(maxRetries = 0, client = server.client())

    private val auth =
        JWTAuthProvider(
            storage = InMemoryStorageProvider(),
            refreshConfig = TokenRefreshConfig("$DEMO_SERVER_URL/auth/refresh"),
            refreshClient = transport,
        ).apply { authenticate(token("initial", System.currentTimeMillis() + HOUR_MS)) }

    private val api = AuthenticatedNetworkClient(transport, auth, listOf(URI(DEMO_SERVER_URL).host))

    /** Replaces the access token with one that expired a second ago. */
    fun expireAccessToken() {
        auth.authenticate(token("expired", System.currentTimeMillis() - SECOND_MS))
    }

    suspend fun sendConcurrently(count: Int = 5): RefreshReport =
        coroutineScope {
            val before = server.refreshCount
            val results = List(count) { async { fetchProfile() } }.awaitAll()
            RefreshReport(server.refreshCount - before, results.count { it }, count)
        }

    private suspend fun fetchProfile(): Boolean =
        try {
            api.execute(NetworkRequest("$DEMO_SERVER_URL/profile", NetworkMethod.GET)).isSuccess
        } catch (_: NetworkError) {
            false
        }

    private fun token(
        name: String,
        expiresAtMs: Long,
    ) = AuthToken("${DemoServer.ACCESS_PREFIX}$name", "demo-refresh", SyzygyTimestamp(expiresAtMs))

    private companion object {
        const val SECOND_MS = 1_000L
        const val HOUR_MS = 3_600_000L
    }
}
