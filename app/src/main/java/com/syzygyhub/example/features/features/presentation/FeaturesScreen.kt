package com.syzygyhub.example.features.features.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.syzygyhub.example.R
import com.syzygyhub.example.features.features.domain.CounterAction
import com.syzygyhub.example.features.features.domain.NetworkState
import com.syzygyhub.example.theme.ThemeChoice
import com.syzygyhub.example.theme.ThemeSettings
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.cards.CardView
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.tokens.Spacing

/** One card per Syzygy feature. Everything runs inside the app, so it works offline. */
@Composable
fun FeaturesScreen(
    viewModel: FeaturesViewModel,
    themeSettings: ThemeSettings,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.features_title),
                navigationIcon = { BackButton(onClick = onBack) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            NetworkCard(viewModel)
            RefreshCard(viewModel)
            EventsCard(viewModel)
            CounterCard(viewModel)
            StreamCard(viewModel)
            ThemeCard(themeSettings)
        }
    }
}

@Composable
private fun NetworkCard(viewModel: FeaturesViewModel) {
    val state by viewModel.network.collectAsStateWithLifecycle()
    val loading = state == NetworkState.Loading
    DemoCard(R.string.network_title) {
        Result(
            when (val current = state) {
                NetworkState.Idle -> stringResource(R.string.not_run)
                NetworkState.Loading -> stringResource(R.string.network_loading)
                is NetworkState.Success -> stringResource(R.string.network_success, current.items.joinToString())
                is NetworkState.Failure ->
                    current.status?.let { stringResource(R.string.network_http_error, it) }
                        ?: stringResource(R.string.network_no_response)
            },
            isError = state is NetworkState.Failure,
        )
        if (state is NetworkState.Failure) {
            Action(R.string.network_retry) { viewModel.load() }
        } else {
            Action(R.string.network_load, !loading) { viewModel.load() }
        }
        Secondary(R.string.network_fail, !loading) { viewModel.load(fail = true) }
    }
}

@Composable
private fun RefreshCard(viewModel: FeaturesViewModel) {
    val state by viewModel.refresh.collectAsStateWithLifecycle()
    DemoCard(R.string.refresh_title) {
        val report = state.report
        Result(
            when {
                state.running -> stringResource(R.string.refresh_running)
                report != null ->
                    stringResource(R.string.refresh_report, report.refreshes, report.succeeded, report.total)
                state.expired -> stringResource(R.string.refresh_expired)
                else -> stringResource(R.string.not_run)
            },
        )
        Secondary(R.string.refresh_expire, !state.running) { viewModel.expireToken() }
        Action(R.string.refresh_send, !state.running) { viewModel.sendRequests() }
    }
}

@Composable
private fun EventsCard(viewModel: FeaturesViewModel) {
    val events by viewModel.events.collectAsStateWithLifecycle()
    DemoCard(R.string.events_title) {
        Result(
            if (events.isEmpty()) {
                stringResource(R.string.events_none)
            } else {
                stringResource(R.string.events_received, events.size, events.last().number)
            },
        )
        Action(R.string.events_publish) { viewModel.publishEvent() }
    }
}

@Composable
private fun CounterCard(viewModel: FeaturesViewModel) {
    val count by viewModel.count.collectAsStateWithLifecycle()
    DemoCard(R.string.state_title) {
        Result(stringResource(R.string.state_count, count))
        Action(R.string.state_increment) { viewModel.dispatch(CounterAction.INCREMENT) }
        Secondary(R.string.state_decrement) { viewModel.dispatch(CounterAction.DECREMENT) }
        Secondary(R.string.state_reset) { viewModel.dispatch(CounterAction.RESET) }
    }
}

@Composable
private fun StreamCard(viewModel: FeaturesViewModel) {
    val state by viewModel.stream.collectAsStateWithLifecycle()
    val streaming = state.status == StreamStatus.STREAMING
    DemoCard(R.string.stream_title) {
        if (state.text.isNotEmpty()) {
            Text(text = state.text, style = MaterialTheme.typography.bodyLarge)
        }
        Result(
            stringResource(
                when (state.status) {
                    StreamStatus.IDLE -> R.string.not_run
                    StreamStatus.STREAMING -> R.string.stream_running
                    StreamStatus.DONE -> R.string.stream_done
                    StreamStatus.CANCELLED -> R.string.stream_cancelled
                    StreamStatus.FAILED -> R.string.stream_failed
                },
            ),
            isError = state.status == StreamStatus.FAILED,
        )
        Action(R.string.stream_start, !streaming) { viewModel.startStream() }
        Secondary(R.string.stream_cancel, streaming) { viewModel.cancelStream() }
    }
}

@Composable
private fun ThemeCard(settings: ThemeSettings) {
    val selected by settings.choice.collectAsStateWithLifecycle()
    DemoCard(R.string.theme_title) {
        ThemeChoice.entries.forEach { choice ->
            val label =
                when (choice) {
                    ThemeChoice.SYSTEM -> R.string.theme_system
                    ThemeChoice.LIGHT -> R.string.theme_light
                    ThemeChoice.DARK -> R.string.theme_dark
                    ThemeChoice.CUSTOM -> R.string.theme_custom
                }
            if (choice == selected) {
                Action(label) { settings.select(choice) }
            } else {
                Secondary(label) { settings.select(choice) }
            }
        }
    }
}

@Composable
private fun DemoCard(
    title: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    CardView(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun Result(
    text: String,
    isError: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Action(
    label: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    PrimaryButton(stringResource(label), onClick, Modifier.fillMaxWidth(), enabled)
}

@Composable
private fun Secondary(
    label: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    SecondaryButton(stringResource(label), onClick, Modifier.fillMaxWidth(), enabled)
}
