package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.example.showcase.nameOf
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
import com.syzygyhub.ui.android.components.feedback.NetworkBannerAlignment
import com.syzygyhub.ui.android.components.feedback.NetworkStatusBanner
import com.syzygyhub.ui.android.components.inputs.DatePickerField
import com.syzygyhub.ui.android.components.inputs.DefaultPhoneCountries
import com.syzygyhub.ui.android.components.inputs.FormField
import com.syzygyhub.ui.android.components.inputs.PhoneCountry
import com.syzygyhub.ui.android.components.inputs.PhoneInput
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.inputs.ToggleSwitch
import com.syzygyhub.ui.android.components.inputs.formatPhoneNumber
import com.syzygyhub.ui.android.components.inputs.sanitizePhoneNumber
import com.syzygyhub.ui.android.dates.SyzygyDateFormatter
import com.syzygyhub.ui.android.theme.LocalSyzygyStateStrings
import com.syzygyhub.ui.android.theme.SyzygyStateStrings
import com.syzygyhub.ui.android.tokens.Spacing
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

private const val FIVE_MINUTES_MS = 5 * 60 * 1_000L

@Composable
internal fun ScreenStateContent() {
    val demo = remember { ScreenDemo() }
    val scope = rememberCoroutineScope()
    var ownWords by remember { mutableStateOf(false) }
    Choices("Succeed" to demo::succeed, "Load" to demo::load, "Empty" to demo::empty, "Fail" to demo::fail)
    ResultText("State: ${nameOf(demo.state).lowercase()}, value: ${demo.state.value ?: "none"}")
    ToggleSwitch(label = "The app's own words for \"empty\"", checked = ownWords, onCheckedChange = { ownWords = it })
    val words =
        if (ownWords) {
            SyzygyStateStrings(
                emptyTitle = "No profile",
                emptyMessage = "Add one first."
            )
        } else {
            SyzygyStateStrings()
        }
    CompositionLocalProvider(LocalSyzygyStateStrings provides words) {
        LoadStateView(demo.state, retry = { scope.launch { demo.retry() } }) { Text(it) }
    }
}

@Composable
internal fun ErrorContent() {
    var error by remember { mutableStateOf(timeoutError) }
    var retries by remember { mutableIntStateOf(0) }
    Choices("Forbidden" to { error = forbiddenError }, "Timeout" to { error = timeoutError })
    ResultText("Error: ${error.code.rawValue}, retried $retries times")
    ErrorStateView(error = error, onRetryClick = { retries++ })
}

@Composable
internal fun FormContent() {
    val demo = remember { FormDemo() }
    Choices("Submit" to demo::submit)
    ResultText(demo.result)
    FormField("Email", demo.email, demo.rules, showErrors = demo.submitted) {
        TextInput(label = "Email", value = demo.email, onValueChange = demo::type, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
internal fun DateContent() {
    var locale by remember { mutableStateOf(Locale.US) }
    var date by remember { mutableStateOf(LocalDate.of(2026, 1, 2)) }
    val formatter = remember(locale) { SyzygyDateFormatter(locale) }
    val now = remember { SyzygyTimestamp.now() }
    val fiveMinutesAgo = SyzygyTimestamp(now.millisecondsSinceEpoch - FIVE_MINUTES_MS)
    Choices(
        "German" to { locale = Locale.GERMANY },
        "Japanese" to { locale = Locale.JAPAN },
        "English" to { locale = Locale.US },
    )
    ResultText("${locale.displayLanguage}: ${formatter.format(fiveMinutesAgo, SyzygyDateStyle.RELATIVE, now)}")
    DatePickerField("Birthday", date, { date = it }, formatter = formatter, modifier = Modifier.fillMaxWidth())
    SyzygyDateStyle.entries.forEach { style ->
        val moment = if (style == SyzygyDateStyle.RELATIVE) fiveMinutesAgo else now
        Text(style.name.lowercase())
        FormattedDateText(moment, formatter = formatter, style = style, now = now)
    }
}

@Composable
internal fun ImageContent() {
    val server = remember { LoopbackImageServer() }
    DisposableEffect(server) { onDispose { server.close() } }
    val recorder = remember { Recorder() }
    var address by remember { mutableStateOf("${server.base}/picture.png") }
    Choices(
        "A refused address" to { address = "file:///etc/hosts" },
        "A missing picture" to { address = "${server.base}/missing.png" },
        "Too large" to { address = "${server.base}/huge.png" },
        "A picture" to { address = "${server.base}/picture.png" },
    )
    ResultText(recorder.show())
    LazyImageView(
        url = address,
        logger = recorder,
        analytics = recorder,
        modifier = Modifier.size(120.dp),
        contentDescription = "Demo picture",
    )
}

@Composable
internal fun PhoneContent() {
    var country: PhoneCountry by remember { mutableStateOf(DefaultPhoneCountries.first()) }
    var number by remember { mutableStateOf("") }
    Choices(
        "Paste \"(987) 654-3210\"" to { number = sanitizePhoneNumber("(987) 654-3210") },
        "Clear" to { number = "" },
    )
    ResultText(
        "${country.name} ${country.dialCode}: ${formatPhoneNumber(number, country.dialCode).ifEmpty { "nothing yet" }}"
    )
    PhoneInput(country, number, { country = it }, { number = it }, modifier = Modifier.fillMaxWidth())
}

@Composable
internal fun FeedContent() {
    val demo = remember { FeedDemo() }
    val scope = rememberCoroutineScope()
    val load: () -> Unit = { scope.launch { demo.loadNext() } }
    // The first page, also after a restart.
    LaunchedEffect(demo.state.value == null) {
        if (demo.state.value == null) demo.loadNext()
    }
    Choices("Start over" to demo::restart)
    ResultText("Pages asked for: ${demo.requests}, rows: ${demo.state.value?.items?.size ?: 0}")
    ToggleSwitch(label = "Fail the next page", checked = demo.failNext, onCheckedChange = { demo.failNext = it })
    PagedList(demo.state, loadNext = load, retry = load, modifier = Modifier.height(240.dp)) {
        Text(it, Modifier.padding(Spacing.sm))
    }
}

@Composable
internal fun BannerContent() {
    val connectivity = remember { SwitchableConnectivity() }
    val state by connectivity.state.collectAsState()
    var alignment by remember { mutableStateOf(NetworkBannerAlignment.TOP) }
    Choices(
        "Offline" to { connectivity.report(ConnectivityState.DISCONNECTED) },
        "Online" to { connectivity.report(ConnectivityState.CONNECTED) },
        "Not known" to { connectivity.report(ConnectivityState.UNKNOWN) },
        "Move the banner" to {
            alignment =
                NetworkBannerAlignment.entries.first { it != alignment }
        },
    )
    ResultText("Detector: ${state.name.lowercase()}, banner at the ${alignment.name.lowercase()}")
    NetworkStatusBanner(provider = connectivity, alignment = alignment)
}

@Composable
internal fun TrackingContent() {
    val recorder = remember { Recorder() }
    PrimaryButton(
        text = "Save, tracked",
        onClick = {},
        trackingName = "save_profile",
        logger = recorder,
        analytics = recorder,
    )
    SecondaryButton(text = "Cancel, no tracking name", onClick = {}, trackingName = null, logger = recorder)
    ResultText(recorder.show())
}
