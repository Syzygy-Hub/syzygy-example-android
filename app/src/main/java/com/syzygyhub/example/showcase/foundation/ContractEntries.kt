package com.syzygyhub.example.showcase.foundation

import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.action
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.contracts.analytics.AnalyticsEvent
import com.syzygyhub.foundation.contracts.analytics.AnalyticsValue
import com.syzygyhub.foundation.contracts.auth.AuthToken
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.storage.StorageCodec
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.websocket.WebSocketError
import com.syzygyhub.foundation.contracts.websocket.WebSocketMessage
import kotlinx.coroutines.flow.first

/** Entries for Foundation's contracts, each backed by an in-app fake. */
internal fun contractEntries(): List<ShowcaseEntry> =
    listOf(
        loggerEntry(),
        analyticsEntry(),
        authEntry(),
        connectivityEntry(),
        networkEntry(),
        storageEntry(),
        webSocketEntry(),
    )

private fun loggerEntry(): ShowcaseEntry {
    val logger = FakeLogger()

    fun show() =
        logger.entries.takeLast(3).joinToString("\n") { "${it.level}: ${it.message}" } +
            "\n${logger.entries.size} logged"

    return entry(
        "LoggerProtocol, LogEntry, LogLevel",
        "Logging contract. Fake: entries are kept in memory.",
        action("Debug") {
            logger.debug("Cache checked")
            show()
        },
        action("Info") {
            logger.info("Screen opened")
            show()
        },
        action("Warning") {
            logger.warning("Disk nearly full")
            show()
        },
        action("Error") {
            logger.error("Save failed")
            show()
        },
        action("Critical") {
            logger.critical("Database unreadable")
            show()
        },
    )
}

private fun analyticsEntry(): ShowcaseEntry {
    val analytics = FakeAnalytics()

    fun show() = analytics.log.takeLast(3).joinToString("\n").ifEmpty { "Nothing recorded" }

    return entry(
        "AnalyticsProvider, AnalyticsEvent, AnalyticsValue",
        "Tracking contract. Fake: nothing is sent.",
        action("Track purchase") {
            val items = AnalyticsValue.list(AnalyticsValue.obj("qty" to AnalyticsValue.of(2)))
            analytics.track(
                AnalyticsEvent("purchase", mapOf("total" to AnalyticsValue.of(9.5), "items" to items)),
            )
            show()
        },
        action("Identify") {
            analytics.identify("user-1", mapOf("plan" to AnalyticsValue.of("pro")))
            show()
        },
        action("Reset") {
            analytics.reset()
            show()
        },
    )
}

private fun authEntry(): ShowcaseEntry {
    val auth = FakeAuth()

    fun show(): String {
        val state = auth.state.value
        return "${state.javaClass.simpleName}, token: ${state.token?.accessToken ?: "none"}"
    }

    return entry(
        "AuthProvider, AuthState, AuthToken",
        "Authentication contract. Fake: no server, and no biometric hardware.",
        action("Sign in") {
            auth.authenticate(AuthToken("demo-token"))
            show()
        },
        action("Refresh") {
            if (auth.refreshToken()) show() else "Sign in first"
        },
        action("Biometric") {
            val signedIn = auth.canUseBiometric() && auth.authenticateWithBiometric("Showcase")
            if (signedIn) show() else "Biometrics are not available in this fake"
        },
        action("Sign out") {
            auth.signOut()
            show()
        },
    )
}

private fun connectivityEntry(): ShowcaseEntry {
    val connectivity = FakeConnectivity()

    fun show(state: ConnectivityState): String {
        connectivity.set(state)
        return "${connectivity.state.value}, connected: ${connectivity.isConnected}"
    }

    return entry(
        "ConnectivityProvider, ConnectivityState",
        "Online or offline. Fake: you choose the state.",
        action("Go online") { show(ConnectivityState.CONNECTED) },
        action("Go offline") { show(ConnectivityState.DISCONNECTED) },
    )
}

private fun networkEntry(): ShowcaseEntry {
    val client = FakeNetworkClient()

    suspend fun send(path: String): String {
        val request = NetworkRequest("https://example.invalid/$path", NetworkMethod.GET)
        val response = client.execute(request)
        return "${request.method.value} /$path: ${response.statusCode}, success: ${response.isSuccess}\n" +
            response.data.decodeToString()
    }

    return entry(
        "NetworkClientProtocol, NetworkRequest, NetworkResponse",
        "HTTP contract. Fake: an in-app server answers.",
        action("Get items") { send("items") },
        action("Get a missing page") { send("missing") },
    )
}

private data class Point(
    val x: Int,
    val y: Int,
)

private object PointCodec : StorageCodec<Point> {
    override fun encode(value: Point) = "${value.x},${value.y}"

    override fun decode(encoded: String): Point {
        val (x, y) = encoded.split(",")
        return Point(x.toInt(), y.toInt())
    }
}

private fun storageEntry(): ShowcaseEntry {
    val storage = FakeStorage()
    val count = StorageKey.int("count", defaultValue = 0)
    val point = StorageKey("point", PointCodec)

    suspend fun show() = "count: ${storage.get(count)}, point: ${storage.get(point) ?: "none"}"

    return entry(
        "StorageProvider, StorageKey, StorageCodec",
        "Typed storage contract. Fake: memory only.",
        action("Save") {
            val next = (storage.get(count) ?: 0) + 1
            storage.set(next, count)
            storage.set(Point(next, next * 2), point)
            show()
        },
        action("Remove point") {
            storage.remove(point)
            show()
        },
        action("Clear") {
            storage.clear()
            show()
        },
    )
}

private fun webSocketEntry(): ShowcaseEntry {
    val socket = FakeWebSocket()

    suspend fun send(write: suspend () -> Unit): String =
        try {
            write()
            when (val echo = socket.messages.first()) {
                is WebSocketMessage.Text -> "Echo: ${echo.text}"
                is WebSocketMessage.Binary -> "Echo: ${echo.data.size} bytes"
            }
        } catch (error: WebSocketError) {
            "${error.code.rawValue}: ${error.message}"
        }

    fun show() = socket.connectionState.value.javaClass.simpleName

    return entry(
        "WebSocketProvider, WebSocketMessage, WebSocketConnectionState",
        "Live connection contract. Fake: echoes what you send.",
        action("Connect") {
            socket.connect("wss://example.invalid")
            show()
        },
        action("Send text") { send { socket.sendText("hello") } },
        action("Send bytes") { send { socket.sendBinary(byteArrayOf(1, 2, 3)) } },
        action("Disconnect") {
            socket.disconnect()
            show()
        },
    )
}
