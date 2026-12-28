package com.syzygyhub.example.showcase.ui

import androidx.compose.runtime.mutableStateListOf
import com.syzygyhub.foundation.contracts.analytics.AnalyticsEvent
import com.syzygyhub.foundation.contracts.analytics.AnalyticsProvider
import com.syzygyhub.foundation.contracts.analytics.AnalyticsValue
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityProvider
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.contracts.logging.LogEntry
import com.syzygyhub.foundation.contracts.logging.LoggerProtocol
import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.SyzygyErrorSeverity
import com.syzygyhub.foundation.primitives.validation.ValidationResult
import com.syzygyhub.foundation.primitives.validation.ValidationRule
import kotlinx.coroutines.flow.MutableStateFlow

private const val KEPT_LINES = 4

/** Shows what the library logged and tracked, as text the screen redraws. */
internal class Recorder :
    LoggerProtocol,
    AnalyticsProvider {
    private val lines = mutableStateListOf<String>()

    override fun log(entry: LogEntry) = add("Log ${entry.level}: ${entry.message} ${entry.metadata}")

    override fun track(event: AnalyticsEvent) =
        add("Event ${event.name} ${event.properties.mapValues { (_, value) -> text(value) }}")

    override fun identify(
        userId: String,
        traits: Map<String, AnalyticsValue>,
    ) = Unit

    override fun reset() = lines.clear()

    fun show(): String = lines.joinToString("\n").ifEmpty { "Nothing recorded" }

    private fun add(line: String) {
        lines += line
        while (lines.size > KEPT_LINES) lines.removeAt(0)
    }

    private fun text(value: AnalyticsValue) = (value as? AnalyticsValue.StringValue)?.value ?: value.toString()
}

/** A detector the screen switches by hand, in place of a real one. */
internal class SwitchableConnectivity : ConnectivityProvider {
    override val state = MutableStateFlow(ConnectivityState.CONNECTED)
    override val isConnected: Boolean get() = state.value.isConnected

    fun report(next: ConnectivityState) {
        state.value = next
    }

    override fun dispose() = Unit
}

internal class DemoError(
    override val code: SyzygyErrorCode,
    override val message: String,
) : SyzygyError {
    override val severity = SyzygyErrorSeverity.ERROR
    override val underlyingError: Throwable? = null
}

internal val timeoutError = DemoError(SyzygyErrorCode.timeout, "The demo server took too long.")
internal val forbiddenError = DemoError(SyzygyErrorCode.forbidden, "The demo server said no.")

/** The app's own rule; UI accepts any Foundation [ValidationRule]. */
internal class Check(
    private val message: String,
    private val passes: (String) -> Boolean,
) : ValidationRule<String> {
    override fun validate(value: String): ValidationResult =
        if (passes(value)) ValidationResult.Valid else ValidationResult.Invalid(listOf(message))
}
