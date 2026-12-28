package com.syzygyhub.example.showcase.services

import android.content.Context
import com.syzygy.services.connectivity.AndroidConnectivityProvider
import com.syzygy.services.networking.OkHttpNetworkClient
import com.syzygy.services.testing.ConsoleAnalyticsProvider
import com.syzygy.services.testing.ConsoleCrashReporter
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygy.services.testing.StubPushProvider
import com.syzygyhub.example.features.features.data.DemoServer
import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.ShowcaseToggle
import com.syzygyhub.example.showcase.action
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.contracts.analytics.AnalyticsEvent
import com.syzygyhub.foundation.contracts.analytics.AnalyticsValue
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.storage.StorageKey

/** Crash reporting, the testing doubles, redaction and online/offline. */
internal fun crashEntry(): ShowcaseEntry {
    val reporter = ConsoleCrashReporter()
    var steps = 0

    fun show() =
        "Breadcrumbs: ${reporter.getBreadcrumbs().takeLast(3).joinToString { it.message }.ifEmpty { "none" }}, " +
            "keys: ${reporter.getCustomKeys()}"

    return entry(
        "CrashReporter, ConsoleCrashReporter",
        "A fake reporter: reports go to the console and nowhere else.",
        action("Leave breadcrumb") {
            reporter.leaveBreadcrumb("step ${++steps}")
            show()
        },
        action("Record error") {
            reporter.setCustomKey("screen", "showcase")
            reporter.recordError(IllegalStateException("Demo error"))
            "Written to the console. ${show()}"
        },
        action("Clear") {
            reporter.clearBreadcrumbs()
            show()
        },
    )
}

internal fun testingEntry(): ShowcaseEntry {
    val lines = mutableListOf<String>()
    val analytics = ConsoleAnalyticsProvider(HandClock(millis = 1_000), debugLogging = true, output = lines::add)
    val storage = InMemoryStorageProvider()
    val push = StubPushProvider()
    val key = StorageKey.int("visits")

    return entry(
        "ConsoleAnalyticsProvider, InMemoryStorageProvider, StubPushProvider",
        "The doubles for tests. Nothing is sent or saved.",
        action("Track screen") {
            analytics.trackScreen("showcase")
            lines.last()
        },
        action("Count a visit") {
            storage.set((storage.get(key) ?: 0) + 1, key)
            "Visits: ${storage.get(key)}"
        },
        action("Stub push") { "Granted: ${push.requestPermission()}, token: ${push.deviceToken}" },
    )
}

internal fun redactionEntry(register: (AutoCloseable) -> Unit): ShowcaseEntry {
    val logger = RecordingLogger()
    val client = OkHttpNetworkClient(maxRetries = 0, logger = logger, client = DemoServer().client()).also(register)

    return entry(
        "Redaction",
        "Secrets are hidden in what Services logs. These are made-up values.",
        action("Log a request") {
            logger.entries.clear()
            client.execute(
                NetworkRequest(
                    "https://ann:hunter2@demo.invalid/items?page=2&api_key=k-123&sig=s-456#access_token=t-789",
                    NetworkMethod.GET,
                    mapOf("X-Auth-Token" to "t-000", "Accept" to "application/json"),
                ),
            )
            val sent = logger.entries.first().metadata
            "url: ${sent["url"]}\nX-Auth-Token: ${sent["header.X-Auth-Token"]}\nAccept: ${sent["header.Accept"]}"
        },
        action("Track an event") {
            var line = ""
            ConsoleAnalyticsProvider(debugLogging = true, output = { line = it }).track(
                AnalyticsEvent(
                    "checkout",
                    mapOf(
                        "card_number" to AnalyticsValue.of("4111111111111111"),
                        "otp" to AnalyticsValue.of("246810"),
                        "items" to AnalyticsValue.of("2"),
                    ),
                ),
            )
            line.substringBefore(" ts=")
        },
    )
}

internal fun connectivityEntry(
    context: Context,
    register: (AutoCloseable) -> Unit,
): ShowcaseEntry {
    // Made on first use, so the system callback exists only if the card is used.
    var detector: AndroidConnectivityProvider? = null
    var pretend = false
    register { detector?.dispose() }

    fun show(): String {
        val real = detector ?: AndroidConnectivityProvider(context).also { detector = it }
        val seen = if (pretend) ConnectivityState.DISCONNECTED else real.state.value
        return "${seen.name.lowercase()}${if (pretend) " (pretending)" else ""}"
    }

    return ShowcaseEntry(
        "AndroidConnectivityProvider",
        "Online or offline, from the system. The switch fakes being offline in this card only.",
        listOf(action("Check") { show() }),
        ShowcaseToggle("Pretend offline", isOn = { pretend }) { on ->
            pretend = on
            show()
        },
    )
}
