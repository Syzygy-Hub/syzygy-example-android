package com.syzygyhub.example.showcase.services

import android.content.Context
import com.syzygy.services.deviceservices.AndroidDeviceProvider
import com.syzygy.services.pushnotifications.DefaultPushProvider
import com.syzygy.services.remoteconfig.NetworkRemoteConfigProvider
import com.syzygy.services.testing.StubPushAdapter
import com.syzygy.services.websocket.OkHttpWebSocketProvider
import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.action
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.contracts.websocket.WebSocketError
import com.syzygyhub.foundation.contracts.websocket.WebSocketMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Push, device, remote config and WebSocket. */
internal fun pushEntry(): ShowcaseEntry {
    val push = DefaultPushProvider(StubPushAdapter(token = "demo-device-token"))
    val events = mutableListOf<String>()
    push.addReceivedListener { events += "received ${it.title}" }
    var tapListening = false
    val payload = mapOf("notification" to mapOf("title" to "Sale"), "data" to mapOf("route" to "/offers"))

    fun show() = "Token: ${push.deviceToken ?: "none"}\n${events.takeLast(3).joinToString().ifEmpty { "No messages" }}"

    return entry(
        "DefaultPushProvider, PushAdapter",
        "Token and messages from a fake push service.",
        action("Ask permission") { "Granted: ${push.requestPermission()}. ${show()}" },
        action("Receive") {
            push.handleNotification(payload)
            show()
        },
        action("Tap") {
            push.handleNotificationTap(payload)
            // A tap made before anyone listens is kept for the first listener.
            if (!tapListening) {
                tapListening = true
                push.addTapListener { events += "tapped, route ${it.route}" }
            }
            show()
        },
        action("Unregister") {
            push.unregister()
            show()
        },
    )
}

internal fun deviceEntry(context: Context): ShowcaseEntry {
    val device = AndroidDeviceProvider(context)

    return entry(
        "DeviceProvider, AndroidDeviceProvider",
        "Facts about this device and app.",
        action("Read") {
            "${device.platform} ${device.osVersion}, app ${device.appVersion}, emulator: ${device.isEmulator}\n" +
                "ID: ${device.deviceId}"
        },
    )
}

private const val TTL_SECONDS = 60L

internal fun remoteConfigEntry(): ShowcaseEntry {
    val clock = HandClock(millis = 1_000_000)
    val server = FakeConfigServer()
    val config =
        NetworkRemoteConfigProvider(
            timeProvider = clock,
            networkClient = server,
            configUrl = "https://demo.invalid/config",
            defaults = mapOf("max_items" to 5),
            cacheTtlSeconds = TTL_SECONDS,
        )

    fun show() =
        "max_items: ${config.getInt("max_items")}, new_home: ${config.getBoolean("new_home")}, " +
            "requests: ${server.requests}"

    return entry(
        "RemoteConfigProvider, NetworkRemoteConfigProvider",
        "Values from a fake server, kept for $TTL_SECONDS seconds of a hand-set clock.",
        action("Read") { show() },
        action("Fetch") {
            config.fetch()
            show()
        },
        action("A minute later, fetch") {
            clock.millis += TTL_SECONDS * 1_000
            config.fetch()
            show()
        },
    )
}

private const val ECHO_TIMEOUT_MS = 5_000L

internal fun webSocketEntry(register: (AutoCloseable) -> Unit): ShowcaseEntry {
    var echo: LoopbackEchoServer? = null
    val socket = OkHttpWebSocketProvider(maxReconnectAttempts = 0).also(register)
    register { echo?.close() }

    fun show() = socket.connectionState.value.javaClass.simpleName

    suspend fun exchange(send: suspend () -> Unit): String =
        try {
            send()
            when (val reply = withTimeoutOrNull(ECHO_TIMEOUT_MS) { socket.messages.first() }) {
                is WebSocketMessage.Text -> "Echo: ${reply.text}"
                is WebSocketMessage.Binary -> "Echo: ${reply.data.size} bytes"
                null -> "No echo"
            }
        } catch (e: WebSocketError) {
            e.message.orEmpty()
        }

    return entry(
        "OkHttpWebSocketProvider",
        "A socket to a fake echo server inside the app.",
        action("Connect") {
            val server = echo ?: LoopbackEchoServer().also { echo = it }
            try {
                socket.connect(server.url)
                show()
            } catch (e: WebSocketError) {
                e.message.orEmpty()
            }
        },
        action("Send text") { exchange { socket.sendText("hello") } },
        action("Send bytes") { exchange { socket.sendBinary(byteArrayOf(1, 2, 3)) } },
        action("Disconnect") {
            socket.disconnect()
            show()
        },
    )
}
