package com.syzygyhub.example.showcase.foundation

import com.syzygyhub.foundation.contracts.analytics.AnalyticsEvent
import com.syzygyhub.foundation.contracts.analytics.AnalyticsProvider
import com.syzygyhub.foundation.contracts.analytics.AnalyticsValue
import com.syzygyhub.foundation.contracts.auth.AuthProvider
import com.syzygyhub.foundation.contracts.auth.AuthState
import com.syzygyhub.foundation.contracts.auth.AuthToken
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityProvider
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.contracts.logging.LogEntry
import com.syzygyhub.foundation.contracts.logging.LoggerProtocol
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.network.NetworkResponse
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import com.syzygyhub.foundation.contracts.websocket.WebSocketConnectionState
import com.syzygyhub.foundation.contracts.websocket.WebSocketError
import com.syzygyhub.foundation.contracts.websocket.WebSocketMessage
import com.syzygyhub.foundation.contracts.websocket.WebSocketProvider
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow

// In-memory stand-ins for the showcase. Nothing here leaves the device.

internal class FakeLogger : LoggerProtocol {
    val entries = mutableListOf<LogEntry>()

    override fun log(entry: LogEntry) {
        entries += entry
    }
}

internal class FakeAnalytics : AnalyticsProvider {
    val log = mutableListOf<String>()

    override fun track(event: AnalyticsEvent) {
        log += "track ${event.name} ${event.properties.values.joinToString()}"
    }

    override fun identify(
        userId: String,
        traits: Map<String, AnalyticsValue>,
    ) {
        log += "identify $userId ${traits.keys.joinToString()}"
    }

    override fun reset() {
        log.clear()
    }
}

internal class FakeAuth : AuthProvider {
    private val current = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    override val state: StateFlow<AuthState> = current
    private var issued = 0

    override fun authenticate(token: AuthToken) {
        current.value = AuthState.Authenticated(token)
    }

    override suspend fun refresh(): AuthToken {
        check(current.value.token != null) { "Sign in first" }
        issued++
        val token = AuthToken("demo-token-$issued", expiresAt = SyzygyTimestamp(Long.MAX_VALUE))
        authenticate(token)
        return token
    }

    override fun signOut() {
        current.value = AuthState.Unauthenticated
    }

    override fun canUseBiometric(): Boolean = false

    override suspend fun authenticateWithBiometric(reason: String): Boolean = false

    override suspend fun refreshToken(): Boolean = runCatching { refresh() }.isSuccess
}

internal class FakeConnectivity : ConnectivityProvider {
    private val current = MutableStateFlow(ConnectivityState.UNKNOWN)
    override val state: StateFlow<ConnectivityState> = current
    override val isConnected: Boolean get() = current.value.isConnected

    fun set(state: ConnectivityState) {
        current.value = state
    }

    override fun dispose() {
        current.value = ConnectivityState.UNKNOWN
    }
}

internal class FakeNetworkClient : NetworkClientProtocol {
    override suspend fun execute(request: NetworkRequest): NetworkResponse {
        val found = request.url.endsWith("/items")
        val body = if (found) "apple, pear" else "not found"
        return NetworkResponse(if (found) 200 else 404, body.toByteArray(), emptyMap())
    }

    override fun dispose() = Unit
}

internal class FakeStorage : StorageProvider {
    private val values = mutableMapOf<String, String>()

    override suspend fun <T : Any> get(key: StorageKey<T>): T? =
        values[key.identifier]?.let(key::decode) ?: key.defaultValue

    override suspend fun <T : Any> set(
        value: T,
        key: StorageKey<T>,
    ) {
        values[key.identifier] = key.encode(value)
    }

    override suspend fun <T : Any> remove(key: StorageKey<T>) {
        values.remove(key.identifier)
    }

    override suspend fun clear() = values.clear()
}

/** Echoes back whatever is sent. */
internal class FakeWebSocket : WebSocketProvider {
    private val current = MutableStateFlow<WebSocketConnectionState>(WebSocketConnectionState.Disconnected())
    override val connectionState: StateFlow<WebSocketConnectionState> = current
    private val inbox = Channel<WebSocketMessage>(Channel.UNLIMITED)
    override val messages: Flow<WebSocketMessage> = inbox.receiveAsFlow()

    override suspend fun connect(url: String) {
        current.value = WebSocketConnectionState.Connected
    }

    override suspend fun sendText(message: String) = echo(WebSocketMessage.Text(message))

    override suspend fun sendBinary(data: ByteArray) = echo(WebSocketMessage.Binary(data))

    private fun echo(message: WebSocketMessage) {
        if (current.value != WebSocketConnectionState.Connected) throw WebSocketError("Not connected")
        inbox.trySend(message)
    }

    override fun disconnect() {
        current.value = WebSocketConnectionState.Disconnected()
    }

    override fun dispose() {
        disconnect()
        inbox.close()
    }
}
