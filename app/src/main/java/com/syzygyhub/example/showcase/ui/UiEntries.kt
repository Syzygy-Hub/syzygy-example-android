package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.primitives.time.SyzygyDateStyle
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.display.FormattedDateText
import com.syzygyhub.ui.android.components.display.LazyImageView
import com.syzygyhub.ui.android.components.display.PagedList
import com.syzygyhub.ui.android.components.feedback.ErrorStateView
import com.syzygyhub.ui.android.components.feedback.LoadStateView
import com.syzygyhub.ui.android.components.feedback.NetworkStatusBanner
import com.syzygyhub.ui.android.components.inputs.DatePickerField
import com.syzygyhub.ui.android.components.inputs.DefaultPhoneCountries
import com.syzygyhub.ui.android.components.inputs.FormField
import com.syzygyhub.ui.android.components.inputs.PhoneInput
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.inputs.ToggleSwitch
import com.syzygyhub.ui.android.components.inputs.formatPhoneNumber
import com.syzygyhub.ui.android.dates.SyzygyDateFormatter
import com.syzygyhub.ui.android.tokens.Spacing
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

private const val FIVE_MINUTES_MS = 5 * 60 * 1_000L

/** A row of buttons that wraps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(vararg choices: Pair<String, () -> Unit>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        choices.forEach { (label, run) -> SecondaryButton(text = label, onClick = run) }
    }
}

@Composable
internal fun FormContent(demo: FormDemo) {
    FormField("Email", demo.email, demo.rules, showErrors = demo.submitted) {
        TextInput(label = "Email", value = demo.email, onValueChange = demo::type)
    }
    Choices("Submit" to demo::submit)
    Text(demo.result)
}

@Composable
internal fun ErrorContent() {
    var error by remember { mutableStateOf(timeoutError) }
    var retries by remember { mutableIntStateOf(0) }
    Choices("Timeout" to { error = timeoutError }, "Forbidden" to { error = forbiddenError })
    ErrorStateView(error = error, onRetryClick = { retries++ })
    Text("Retried $retries times")
}

@Composable
internal fun BannerContent(connectivity: SwitchableConnectivity) {
    val state by connectivity.state.collectAsState()
    NetworkStatusBanner(provider = connectivity)
    ToggleSwitch(
        label = "Offline",
        checked = state == ConnectivityState.DISCONNECTED,
        onCheckedChange = {
            connectivity.report(if (it) ConnectivityState.DISCONNECTED else ConnectivityState.CONNECTED)
        },
    )
    Choices("Not known yet" to { connectivity.report(ConnectivityState.UNKNOWN) })
    Text("Detector: ${state.name.lowercase()}")
}

@Composable
internal fun ScreenStateContent(demo: ScreenDemo) {
    val scope = rememberCoroutineScope()
    Choices("Load" to demo::load, "Succeed" to demo::succeed, "Empty" to demo::empty, "Fail" to demo::fail)
    LoadStateView(demo.state, retry = { scope.launch { demo.retry() } }) { Text(it) }
}

@Composable
internal fun DateContent() {
    var locale by remember { mutableStateOf(Locale.US) }
    var date by remember { mutableStateOf(LocalDate.of(2026, 1, 2)) }
    val formatter = remember(locale) { SyzygyDateFormatter(locale) }
    val now = remember { SyzygyTimestamp.now() }
    Choices(
        "English" to { locale = Locale.US },
        "German" to { locale = Locale.GERMANY },
        "Japanese" to { locale = Locale.JAPAN },
    )
    DatePickerField("Birthday", date, { date = it }, formatter = formatter)
    SyzygyDateStyle.entries.forEach { style ->
        val moment =
            if (style == SyzygyDateStyle.RELATIVE) {
                SyzygyTimestamp(now.millisecondsSinceEpoch - FIVE_MINUTES_MS)
            } else {
                now
            }
        Text(style.name.lowercase())
        FormattedDateText(moment, formatter = formatter, style = style, now = now)
    }
}

@Composable
internal fun FeedContent(demo: FeedDemo) {
    val scope = rememberCoroutineScope()
    val load: () -> Unit = { scope.launch { demo.loadNext() } }
    // The first page, also after a restart or if the screen was left while one was loading.
    LaunchedEffect(demo.state.value == null) {
        if (demo.state.value == null) demo.loadNext()
    }
    ToggleSwitch(label = "Fail the next page", checked = demo.failNext, onCheckedChange = { demo.failNext = it })
    PagedList(demo.state, loadNext = load, retry = load, modifier = Modifier.height(240.dp)) {
        Text(it, Modifier.padding(Spacing.sm))
    }
    Choices("Start over" to demo::restart)
    Text("Pages asked for: ${demo.requests}, rows: ${demo.state.value?.items?.size ?: 0}")
}

@Composable
internal fun TrackingContent(recorder: Recorder) {
    PrimaryButton(
        text = "Save, tracked",
        onClick = {},
        trackingName = "save_profile",
        logger = recorder,
        analytics = recorder,
    )
    SecondaryButton(text = "Cancel, no tracking name", onClick = {}, trackingName = null, logger = recorder)
    Text(recorder.show())
}

@Composable
internal fun ImageContent(
    server: LoopbackImageServer,
    recorder: Recorder,
) {
    var address by remember { mutableStateOf("${server.base}/picture.png") }
    Choices(
        "A picture" to { address = "${server.base}/picture.png" },
        "Missing" to { address = "${server.base}/missing.png" },
        "Too large" to { address = "${server.base}/huge.png" },
        "A file address" to { address = "file:///etc/hosts" },
    )
    LazyImageView(
        url = address,
        logger = recorder,
        analytics = recorder,
        modifier = Modifier.size(120.dp),
        contentDescription = "Demo picture",
    )
    Text(recorder.show())
}

@Composable
internal fun PhoneContent() {
    var country by remember { mutableStateOf(DefaultPhoneCountries.first()) }
    var number by remember { mutableStateOf("") }
    PhoneInput(country, number, { country = it }, { number = it })
    Choices("Fill in" to { number = "9876543210" })
    Text("Grouped for ${country.dialCode}: ${formatPhoneNumber(number, country.dialCode).ifEmpty { "nothing yet" }}")
}
