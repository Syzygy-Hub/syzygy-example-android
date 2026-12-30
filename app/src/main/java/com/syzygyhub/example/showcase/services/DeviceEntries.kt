package com.syzygyhub.example.showcase.services

import com.syzygy.services.deviceservices.AndroidDeviceProvider
import com.syzygy.services.deviceservices.DeviceProvider
import com.syzygy.services.pushnotifications.DefaultPushProvider
import com.syzygy.services.pushnotifications.NotificationPayload
import com.syzygy.services.pushnotifications.PushAdapter
import com.syzygy.services.pushnotifications.PushProvider
import com.syzygy.services.pushnotifications.PushSubscription
import com.syzygy.services.remoteconfig.NetworkRemoteConfigProvider
import com.syzygy.services.remoteconfig.RemoteConfigProvider
import com.syzygy.services.testing.StubPushAdapter
import com.syzygy.services.testing.StubPushProvider
import com.syzygy.services.websocket.OkHttpWebSocketProvider
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.example.showcase.nameOf
import com.syzygyhub.foundation.contracts.websocket.WebSocketError
import com.syzygyhub.foundation.contracts.websocket.WebSocketMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

internal fun pushEntry() =
    entry(
        "Push notifications",
        "PushProvider, PushAdapter, NotificationPayload and PushSubscription, with a fake push service.",
    ) {
        val adapter: PushAdapter = StubPushAdapter(token = "demo-device-token")
        val push: PushProvider = DefaultPushProvider(adapter)
        val events = mutableListOf<String>()
        push.addReceivedListener { note: NotificationPayload -> events += "received ${note.title}" }
        var taps: PushSubscription? = null
        val payload = mapOf("notification" to mapOf("title" to "Sale"), "data" to mapOf("route" to "/offers"))

        fun show() =
            "Token: ${push.deviceToken ?: "none"}\n" +
                events.takeLast(3).joinToString().ifEmpty { "No messages" }

        action("Ask permission") { "Granted: ${push.requestPermission()}. ${show()}" }
        action("Receive") {
            push.handleNotification(payload)
            show()
        }
        action("Tap") {
            push.handleNotificationTap(payload)
            // A tap made before anyone listens is kept for the first listener.
            if (taps == null) taps = push.addTapListener { events += "tapped, route ${it.route}" }
            show()
        }
        action("Stop listening for taps") {
            taps?.unsubscribe()
            taps = null
            show()
        }
        action("Use the test double") {
            val double: PushProvider = StubPushProvider()
            "Granted: ${double.requestPermission()}, token: ${double.deviceToken}"
        }
        action("Unregister") {
            push.unregister()
            show()
        }
    }

internal fun deviceEntry() =
    entry(
        "Device",
        "DeviceProvider and AndroidDeviceProvider: facts about this device and app.",
    ) {
        val device: DeviceProvider = AndroidDeviceProvider(context)

        action("Read") {
            "${device.platform} ${device.osVersion}, app ${device.appVersion}, emulator: ${device.isEmulator}\n" +
                "ID: ${device.deviceId}"
        }
    }

private const val TTL_SECONDS = 60L

internal fun remoteConfigEntry() =
    entry(
        "Remote config",
        "RemoteConfigProvider and NetworkRemoteConfigProvider: values from a fake server, kept for a " +
            "minute of a hand-set clock.",
    ) {
        val clock = HandClock(millis = 1_000_000)
        val server = FakeConfigServer()
        val config: RemoteConfigProvider =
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

        action("Read") { show() }
        action("Fetch") {
            config.fetch()
            show()
        }
        action("A minute later, fetch") {
            clock.millis += TTL_SECONDS * 1_000
            config.fetch()
            show()
        }
    }

private const val ECHO_TIMEOUT_MS = 5_000L

internal fun webSocketEntry() =
    entry(
        "WebSocket",
        "OkHttpWebSocketProvider, connected to an echo server inside the app.",
    ) {
        var echo: LoopbackEchoServer? = null
        val socket = closing(OkHttpWebSocketProvider(maxReconnectAttempts = 0))
        closing(AutoCloseable { echo?.close() })

        fun show() = nameOf(socket.connectionState.value)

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

        action("Connect") {
            val server = echo ?: LoopbackEchoServer().also { echo = it }
            try {
                socket.connect(server.url)
                show()
            } catch (e: WebSocketError) {
                e.message.orEmpty()
            }
        }
        action("Send text") { exchange { socket.sendText("hello") } }
        action("Send bytes") { exchange { socket.sendBinary(byteArrayOf(1, 2, 3)) } }
        action("Disconnect") {
            socket.disconnect()
            show()
        }
    }
