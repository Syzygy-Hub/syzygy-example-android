package com.syzygyhub.example.showcase.together

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.syzygy.ai.contracts.AIError
import com.syzygyhub.core.eventbus.EventBus
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.example.showcase.ShowcaseItem
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.ui.android.components.feedback.ProgressBar
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Entries that use several Syzygy libraries. Everything runs inside the app, so it works offline. */
internal val togetherItems: List<ShowcaseItem> =
    listOf(networking(), tokenRefresh(), events(), state(), streaming(), theme())

private fun networking() =
    entry(
        "Networking",
        "OkHttpNetworkClient and NetworkError: a request that works, one the server fails, and a retry.",
    ) {
        val demo = NetworkDemo()

        fun describe(state: NetworkState) =
            when (state) {
                is NetworkState.Success -> "Received: ${state.items.joinToString()}"
                is NetworkState.Failure -> "The server could not answer (HTTP ${state.status}). Load again to retry."
            }

        action("Load items") { describe(demo.load()) }
        action("Load with a server error") { describe(demo.load(fail = true)) }
    }

private fun tokenRefresh() =
    entry(
        "Token refresh",
        "JWTAuthProvider and AuthenticatedNetworkClient: requests sent together share one refresh.",
    ) {
        val demo = TokenRefreshDemo()
        action("Send 5 requests") {
            val report = demo.sendConcurrently()
            "Refreshes: ${report.refreshes}. Succeeded: ${report.succeeded} of ${report.total}."
        }
        action("Expire the access token") {
            demo.expireAccessToken()
            "The access token has expired. Send the requests again."
        }
    }

private data class DemoEvent(val number: Int)

private fun events() =
    entry("Events", "EventBus: one part of an app publishes, another one hears it.") {
        // Unconfined, so a subscriber has run by the time publish returns.
        val bus = EventBus(dispatcher = Dispatchers.Unconfined)
        val received = mutableListOf<DemoEvent>()
        val subscription = bus.subscribe(DemoEvent::class) { received += it }
        closing(AutoCloseable { subscription.cancel() })
        var published = 0
        action("Publish an event") {
            bus.publish(DemoEvent(++published))
            "The subscriber received ${received.size}; the latest is event #${received.last().number}."
        }
    }

private fun state() =
    entry("State", "StateStore: a counter changed only by actions.") {
        val counter = counterStore()
        closing(AutoCloseable { counter.dispose() })

        fun dispatch(action: CounterAction): String {
            counter.dispatch(action)
            return "Count: ${counter.state.value}"
        }

        action("Add one") { dispatch(CounterAction.INCREMENT) }
        action("Subtract one") { dispatch(CounterAction.DECREMENT) }
        action("Reset") { dispatch(CounterAction.RESET) }
    }

private fun streaming() =
    ShowcaseItem(
        "Streaming",
        "OpenAICompatibleProvider and HttpTransport: a reply that arrives word by word, and can be " +
            "cancelled.",
    ) { StreamingContent() }

@Composable
private fun StreamingContent() {
    val demo = remember { ChatDemo() }
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    var status by remember { mutableStateOf("Not run yet") }
    var text by remember { mutableStateOf("") }
    Choices(
        "Start reply" to {
            job?.cancel()
            text = ""
            status = "Streaming…"
            job =
                scope.launch {
                    status =
                        try {
                            demo.reply("Hello Syzygy").collect { text += it }
                            "Finished."
                        } catch (_: AIError) {
                            "The reply failed. Try again."
                        }
                }
        },
        "Cancel" to {
            if (job?.isActive == true) {
                job?.cancel()
                status = "Cancelled."
            }
        },
    )
    ResultText("$status\n$text".trim())
}

private fun theme() =
    ShowcaseItem(
        "Theme",
        "SyzygyThemeProvider and SyzygyTheme. Only the panel changes, not the app.",
    ) { ThemeContent() }

@Composable
private fun ThemeContent() {
    var selected by remember { mutableStateOf(PreviewTheme.SYSTEM) }
    Choices(
        "Dark" to { selected = PreviewTheme.DARK },
        "Light" to { selected = PreviewTheme.LIGHT },
        "Custom teal" to { selected = PreviewTheme.CUSTOM },
        "Follow the system" to { selected = PreviewTheme.SYSTEM },
    )
    ResultText("Panel theme: ${selected.name.lowercase()}")
    PreviewThemeProvider(selected) {
        val theme = syzygyTheme()
        Surface(modifier = Modifier.fillMaxWidth(), color = theme.colors.background) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text("Only this panel is themed", color = theme.colors.textPrimary)
                ProgressBar(progress = 0.6f)
            }
        }
    }
}
