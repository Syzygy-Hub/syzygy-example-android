package com.syzygyhub.example.showcase.foundation

import com.syzygyhub.example.showcase.entry
import com.syzygyhub.example.showcase.nameOf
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

// Foundation's contracts, each backed by an in-app fake.

internal fun loggerEntry() =
    entry(
        "Logging contract",
        "LoggerProtocol, LogEntry and LogLevel. The fake keeps entries in memory.",
    ) {
        val logger = FakeLogger()

        fun show() =
            logger.entries.takeLast(3).joinToString("\n") { "${it.level}: ${it.message}" } +
                "\n${logger.entries.size} logged"

        action("Debug") {
            logger.debug("Cache checked")
            show()
        }
        action("Info") {
            logger.info("Screen opened")
            show()
        }
        action("Warning") {
            logger.warning("Disk nearly full")
            show()
        }
        action("Error") {
            logger.error("Save failed")
            show()
        }
        action("Critical") {
            logger.critical("Database unreadable")
            show()
        }
    }

internal fun analyticsEntry() =
    entry(
        "Analytics contract",
        "AnalyticsProvider, AnalyticsEvent and AnalyticsValue. The fake sends nothing.",
    ) {
        val analytics = FakeAnalytics()

        fun show() = analytics.log.takeLast(3).joinToString("\n").ifEmpty { "Nothing recorded" }

        action("Track purchase") {
            val items = AnalyticsValue.list(AnalyticsValue.obj("qty" to AnalyticsValue.of(2)))
            analytics.track(
                AnalyticsEvent("purchase", mapOf("total" to AnalyticsValue.of(9.5), "items" to items)),
            )
            show()
        }
        action("Identify") {
            analytics.identify("user-1", mapOf("plan" to AnalyticsValue.of("pro")))
            show()
        }
        action("Reset") {
            analytics.reset()
            show()
        }
    }

internal fun authEntry() =
    entry(
        "Auth contract",
        "AuthProvider, AuthState and AuthToken. The fake has no server and no biometric hardware.",
    ) {
        val auth = FakeAuth()

        fun show(): String {
            val state = auth.state.value
            return "${nameOf(state)}, token: ${state.token?.accessToken ?: "none"}"
        }

        action("Sign in") {
            auth.authenticate(AuthToken("demo-token"))
            show()
        }
        action("Refresh") {
            if (auth.refreshToken()) show() else "Sign in first"
        }
        action("Biometric") {
            val signedIn = auth.canUseBiometric() && auth.authenticateWithBiometric("Showcase")
            if (signedIn) show() else "Biometrics are not available in this fake"
        }
        action("Sign out") {
            auth.signOut()
            show()
        }
    }

internal fun connectivityEntry() =
    entry(
        "Connectivity contract",
        "ConnectivityProvider and ConnectivityState. You choose what the fake reports.",
    ) {
        val connectivity = FakeConnectivity()

        fun show(state: ConnectivityState): String {
            connectivity.set(state)
            return "${connectivity.state.value}, connected: ${connectivity.isConnected}"
        }

        action("Go online") { show(ConnectivityState.CONNECTED) }
        action("Go offline") { show(ConnectivityState.DISCONNECTED) }
        action("Not known") { show(ConnectivityState.UNKNOWN) }
    }

internal fun networkEntry() =
    entry(
        "Network contract",
        "NetworkClientProtocol, NetworkRequest, NetworkResponse and NetworkMethod, answered inside the app.",
    ) {
        val client = FakeNetworkClient()

        suspend fun send(path: String): String {
            val request = NetworkRequest("https://example.invalid/$path", NetworkMethod.GET)
            val response = client.execute(request)
            return "${request.method.value} /$path: ${response.statusCode}, success: ${response.isSuccess}\n" +
                response.data.decodeToString()
        }

        action("Get items") { send("items") }
        action("Get a missing page") { send("missing") }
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

internal fun storageEntry() =
    entry(
        "Storage contract",
        "StorageProvider, StorageKey and StorageCodec: typed storage. The fake keeps it in memory.",
    ) {
        val storage = FakeStorage()
        val count = StorageKey.int("count", defaultValue = 0)
        val point = StorageKey("point", PointCodec)

        suspend fun show() = "count: ${storage.get(count)}, point: ${storage.get(point) ?: "none"}"

        action("Save") {
            val next = (storage.get(count) ?: 0) + 1
            storage.set(next, count)
            storage.set(Point(next, next * 2), point)
            show()
        }
        action("Remove point") {
            storage.remove(point)
            show()
        }
        action("Clear") {
            storage.clear()
            show()
        }
    }

internal fun webSocketEntry() =
    entry(
        "WebSocket contract",
        "WebSocketProvider, WebSocketMessage and WebSocketConnectionState. The fake echoes what you send.",
    ) {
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

        fun show() = nameOf(socket.connectionState.value)

        action("Connect") {
            socket.connect("wss://example.invalid")
            show()
        }
        action("Send text") { send { socket.sendText("hello") } }
        action("Send bytes") { send { socket.sendBinary(byteArrayOf(1, 2, 3)) } }
        action("Disconnect") {
            socket.disconnect()
            show()
        }
    }
