package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.syzygyhub.example.R
import com.syzygyhub.ui.android.components.cards.CardView
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.tokens.Spacing

/** One public feature: what it is, and the working control with its visible result. */
internal class UiEntry(
    val title: String,
    val summary: String,
    val content: @Composable () -> Unit,
)

/** One entry per UI 3.5.7 feature. [close] stops the image server. */
internal class UiShowcase : AutoCloseable {
    private val form = FormDemo()
    private val screen = ScreenDemo()
    private val feed = FeedDemo()
    private val connectivity = SwitchableConnectivity()
    private val taps = Recorder()
    private val images = Recorder()
    private val server = lazy { LoopbackImageServer() }

    val entries: List<UiEntry> =
        listOf(
            UiEntry("FormField rules", "Messages from the app's own rules, after a change or on submit.") {
                FormContent(form)
            },
            UiEntry("ErrorStateView", "An error's message, with retry only if trying again may help.") {
                ErrorContent()
            },
            UiEntry("NetworkStatusBanner", "Follows a detector. This one is a fake you switch.") {
                BannerContent(connectivity)
            },
            UiEntry("LoadStateView", "Loading, empty, failed and loaded from one LoadState.") {
                ScreenStateContent(screen)
            },
            UiEntry("SyzygyDateFormatter, DatePickerField, FormattedDateText", "Dates in a chosen locale.") {
                DateContent()
            },
            UiEntry("PagedList", "Asks a fake source for the next page when the last row shows.") {
                FeedContent(feed)
            },
            UiEntry("Button tracking", "A tap is logged and tracked only with a tracking name.") {
                TrackingContent(taps)
            },
            UiEntry("LazyImageView", "Pictures from a fake server inside the app; failures are reported.") {
                ImageContent(server.value, images)
            },
            UiEntry("PhoneInput, formatPhoneNumber", "A number grouped the way the chosen country writes it.") {
                PhoneContent()
            },
        )

    override fun close() {
        if (server.isInitialized()) server.value.close()
    }
}

/** One card per UI feature. */
@Composable
fun UiShowcaseScreen(onBack: () -> Unit) {
    val showcase = remember { UiShowcase() }
    DisposableEffect(showcase) { onDispose { showcase.close() } }
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.ui_title),
                navigationIcon = { BackButton(onClick = onBack) },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            items(showcase.entries, key = { it.title }) { EntryCard(it) }
        }
    }
}

@Composable
private fun EntryCard(entry: UiEntry) {
    CardView(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                entry.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(entry.summary, style = MaterialTheme.typography.bodyMedium)
            entry.content()
        }
    }
}
