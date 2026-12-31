package com.syzygyhub.example.showcase.foundation

import com.syzygyhub.example.showcase.ShowcaseItem
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.example.showcase.nameOf
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.SyzygyStorageError
import com.syzygyhub.foundation.contracts.websocket.WebSocketError
import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.isRetryable
import com.syzygyhub.foundation.primitives.id.SyzygyID
import com.syzygyhub.foundation.primitives.pagination.Page
import com.syzygyhub.foundation.primitives.pagination.PaginationRequest
import com.syzygyhub.foundation.primitives.pagination.appendPage
import com.syzygyhub.foundation.primitives.state.LoadState
import com.syzygyhub.foundation.primitives.state.succeed
import com.syzygyhub.foundation.primitives.time.SystemTimeProvider
import com.syzygyhub.foundation.primitives.time.SyzygyDateStyle
import com.syzygyhub.foundation.primitives.time.SyzygyDuration
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import com.syzygyhub.foundation.primitives.validation.ValidationResult
import com.syzygyhub.foundation.primitives.validation.ValidationRule
import com.syzygyhub.foundation.sharedtypes.SyzygyBuildInfo
import com.syzygyhub.foundation.sharedtypes.SyzygyConfiguration
import com.syzygyhub.foundation.sharedtypes.SyzygyEnvironment
import com.syzygyhub.foundation.sharedtypes.SyzygyFoundationError
import com.syzygyhub.foundation.sharedtypes.SyzygyVersion

/** Every public Foundation feature, in the order shown. */
internal val foundationItems: List<ShowcaseItem> =
    listOf(
        idEntry(),
        timeEntry(),
        durationEntry(),
        versionEntry(),
        configurationEntry(),
        foundationErrorEntry(),
        retryableEntry(),
        loadStateEntry(),
        appendPageEntry(),
        dateEntry(),
        loggerEntry(),
        analyticsEntry(),
        storageEntry(),
        networkEntry(),
        webSocketEntry(),
        authEntry(),
        connectivityEntry(),
        validationEntry(),
    )

private fun loadStateEntry() =
    entry(
        "Load state",
        "LoadState: the state of a screen's data. A refresh or a failure keeps the last value.",
    ) {
        var state = LoadState.initial<String>()

        fun show(next: LoadState<String>): String {
            state = next
            val name = nameOf(next)
            val error = next.error?.let { ", error: ${it.message}" }.orEmpty()
            val length = next.map { it.length }.value
            return "$name, value: ${next.value ?: "none"} (length ${length ?: 0})$error"
        }

        action("Start loading") { show(state.startLoading()) }
        action("Succeed") { show(state.succeed("Three fruits")) }
        action("Succeed with nothing") { show(state.succeed("", isEmpty = true)) }
        action("Fail") { show(state.fail(SyzygyFoundationError.Timeout)) }
    }

private fun appendPageEntry() =
    entry(
        "Paging",
        "Page, PaginationRequest and appendPage: joins the next page onto what is loaded, ignoring repeats.",
    ) {
        var state = LoadState.initial<Page<String>>()

        fun load(number: Int): String {
            val request = PaginationRequest(pageNumber = number, pageSize = 2)
            val items = (1..request.pageSize).map { "item ${(request.pageNumber - 1) * request.pageSize + it}" }
            state = appendPage(state, Page(items, totalCount = 6, request.pageNumber, request.pageSize))
            val page = state.value ?: return "No items"
            return "Page ${page.pageNumber} of ${page.totalPages}, more: ${page.hasNextPage}\n" +
                page.items.joinToString()
        }

        action("Load next page") { load(minOf((state.value?.pageNumber ?: 0) + 1, 3)) }
        action("Repeat this page") { load(state.value?.pageNumber ?: 1) }
        action("Refresh from page 1") { load(1) }
    }

private fun describe(error: SyzygyError): String =
    "${error.code.rawValue}, ${error.severity}: ${error.message}\nRetry may help: ${error.isRetryable}"

private fun retryableEntry() =
    entry(
        "Retryable errors",
        "isRetryable on SyzygyError and SyzygyErrorCode: whether trying again may help.",
    ) {
        action("Timeout") { describe(SyzygyFoundationError.Timeout) }
        action("Not found") { describe(SyzygyFoundationError.NotFound) }
        action("Server error code") {
            "${SyzygyErrorCode.serverError.rawValue}: retry may help: ${SyzygyErrorCode.serverError.isRetryable}"
        }
    }

private fun dateEntry() =
    entry(
        "Date formatting",
        "DateFormatting and SyzygyDateStyle: a contract. This entry supplies its own formatter.",
    ) {
        val formatter = ShowcaseDateFormatter()

        fun format(style: SyzygyDateStyle): String {
            val now = SyzygyTimestamp.now()
            val fiveMinutesAgo = SyzygyTimestamp(now.millisecondsSinceEpoch - 5 * 60_000)
            return "Five minutes ago, $style: ${formatter.format(fiveMinutesAgo, style, now)}"
        }

        SyzygyDateStyle.entries.forEach { style ->
            action(style.name.lowercase().replaceFirstChar(Char::uppercase)) { format(style) }
        }
    }

private fun foundationErrorEntry() =
    entry(
        "Errors",
        "SyzygyError, SyzygyErrorSeverity, SyzygyFoundationError, SyzygyStorageError and WebSocketError.",
    ) {
        action("Network") { describe(SyzygyFoundationError.Network()) }
        action("Authentication") { describe(SyzygyFoundationError.Authentication()) }
        action("Cancelled") { describe(SyzygyFoundationError.Cancelled) }
        action("Unknown") { describe(SyzygyFoundationError.Unknown()) }
        action("Storage decoding") {
            try {
                "Read ${StorageKey.int("count").decode("not a number")}"
            } catch (error: SyzygyStorageError) {
                describe(error)
            }
        }
        action("WebSocket") { describe(WebSocketError("Not connected")) }
    }

private fun timeEntry() =
    entry(
        "Time",
        "SyzygyTimestamp, TimeProvider and SystemTimeProvider: instants, and a clock that tests can replace.",
    ) {
        val clock = SystemTimeProvider()
        val opened = clock.now()

        action("Time since opening") { "%.1f seconds".format(clock.since(opened).seconds) }
        action("Now") { clock.now().toInstant().toString() }
    }

private fun durationEntry() =
    entry("Duration", "SyzygyDuration: a span of time in any unit.") {
        action("Convert 90 minutes") {
            val span = SyzygyDuration.minutes(90.0)
            "${span.hours} hours, ${span.seconds} seconds, ${span.milliseconds} ms"
        }
    }

private class Note

private fun idEntry() =
    entry(
        "IDs",
        "SyzygyID: an identifier typed to what it identifies, so IDs cannot be mixed up.",
    ) {
        action("Generate") { SyzygyID.generate<Note>().rawValue }
    }

private object NotBlank : ValidationRule<String> {
    override fun validate(value: String): ValidationResult =
        if (value.isNotBlank()) ValidationResult.Valid else ValidationResult.Invalid(listOf("Enter a name"))
}

private fun validationEntry() =
    entry(
        "Validation contract",
        "ValidationRule and ValidationResult: apps bring their own rules.",
    ) {
        fun check(value: String): String {
            val result = NotBlank.validate(value)
            return if (result.isValid) "\"$value\" is valid" else result.errorMessages.joinToString()
        }

        action("Check \"Asha\"") { check("Asha") }
        action("Check an empty name") { check("") }
    }

private fun versionEntry() =
    entry(
        "Version",
        "SyzygyVersion: a semantic version that can be compared.",
    ) {
        action("Compare with 3.5.0") {
            val current = SyzygyVersion.current
            "Foundation $current is newer than 3.5.0: ${current > SyzygyVersion(3, 5, 0)}"
        }
    }

private class ShowcaseConfiguration(
    override val environment: SyzygyEnvironment,
) : SyzygyConfiguration {
    override val baseURL = "https://example.invalid"
    override val buildInfo = SyzygyBuildInfo("Syzygy Example", "com.syzygyhub.example", "1", "1.0")
    override val version = SyzygyVersion.current
}

private fun configurationEntry() =
    entry(
        "Configuration",
        "SyzygyConfiguration, SyzygyEnvironment and SyzygyBuildInfo: what an app tells the libraries. " +
            "Sample values.",
    ) {
        fun show(environment: SyzygyEnvironment): String {
            val config = ShowcaseConfiguration(environment)
            return "${config.buildInfo.appName} ${config.buildInfo.version} (${config.environment}), " +
                "Foundation ${config.version}, production: ${config.environment.isProduction}"
        }

        action("Debug") { show(SyzygyEnvironment.DEBUG) }
        action("Production") { show(SyzygyEnvironment.PRODUCTION) }
    }
