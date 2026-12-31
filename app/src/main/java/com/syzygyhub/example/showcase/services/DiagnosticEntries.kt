package com.syzygyhub.example.showcase.services

import com.syzygy.services.connectivity.AndroidConnectivityProvider
import com.syzygy.services.crashreporting.CrashReporter
import com.syzygy.services.networking.OkHttpNetworkClient
import com.syzygy.services.testing.Breadcrumb
import com.syzygy.services.testing.ConsoleAnalyticsProvider
import com.syzygy.services.testing.ConsoleCrashReporter
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.example.showcase.together.DemoServer
import com.syzygyhub.foundation.contracts.analytics.AnalyticsEvent
import com.syzygyhub.foundation.contracts.analytics.AnalyticsValue
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest

internal fun crashEntry() =
    entry(
        "Crash reporting",
        "CrashReporter, ConsoleCrashReporter and Breadcrumb. Reports go to the console and nowhere else.",
    ) {
        val reporter = ConsoleCrashReporter()
        // What the rest of an app sees.
        val reports: CrashReporter = reporter
        var steps = 0

        fun trail(): String {
            val last: List<Breadcrumb> = reporter.getBreadcrumbs().takeLast(3)
            return last.joinToString { it.message }.ifEmpty { "none" }
        }

        fun show() = "Breadcrumbs: ${trail()}, keys: ${reporter.getCustomKeys()}"

        action("Leave breadcrumb") {
            reports.leaveBreadcrumb("step ${++steps}")
            show()
        }
        action("Record error") {
            reports.setCustomKey("screen", "showcase")
            reports.recordError(IllegalStateException("Demo error"))
            "Written to the console. ${show()}"
        }
        action("Clear") {
            reports.clearBreadcrumbs()
            show()
        }
    }

internal fun analyticsEntry() =
    entry(
        "Analytics",
        "ConsoleAnalyticsProvider: prints events for development and sends nothing.",
    ) {
        val lines = mutableListOf<String>()
        val analytics = ConsoleAnalyticsProvider(HandClock(millis = 1_000), debugLogging = true, output = lines::add)

        action("Track a screen") {
            analytics.trackScreen("showcase", mapOf("page" to AnalyticsValue.of("Services")))
            lines.last()
        }
        action("Identify") {
            analytics.identify("user-1", mapOf("plan" to AnalyticsValue.of("pro")))
            lines.last()
        }
        action("Reset") {
            analytics.reset()
            lines.last()
        }
    }

internal fun redactionEntry() =
    entry(
        "Redaction",
        "Secrets are hidden in what Services logs. These are made-up values.",
    ) {
        val logger = RecordingLogger()
        val client = closing(OkHttpNetworkClient(maxRetries = 0, logger = logger, client = DemoServer().client()))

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
        }
        action("Log an address with a space in it") {
            val crashes = ConsoleCrashReporter()
            crashes.leaveBreadcrumb("https://demo.invalid/p?password=correct horse&page=2")
            crashes.getBreadcrumbs().last().message
        }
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
        }
    }

internal fun connectivityEntry() =
    entry(
        "Online and offline",
        "AndroidConnectivityProvider: what the system says, or a state you pretend, in this entry only.",
    ) {
        val detector = AndroidConnectivityProvider(context)
        closing(AutoCloseable { detector.dispose() })
        var pretended: ConnectivityState? = null

        fun show(): String {
            val state = pretended ?: detector.state.value
            return state.name.lowercase() + if (pretended == null) ", from the system" else ", pretending"
        }

        fun pretend(state: ConnectivityState?): String {
            pretended = state
            return show()
        }

        action("Ask the system") { pretend(null) }
        action("Pretend connected") { pretend(ConnectivityState.CONNECTED) }
        action("Pretend offline") { pretend(ConnectivityState.DISCONNECTED) }
        action("Pretend not known") { pretend(ConnectivityState.UNKNOWN) }
    }
