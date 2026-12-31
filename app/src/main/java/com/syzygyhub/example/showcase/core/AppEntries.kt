package com.syzygyhub.example.showcase.core

import com.syzygyhub.core.eventbus.SubscriptionToken
import com.syzygyhub.core.lifecycle.AppLifecycleObserver
import com.syzygyhub.core.lifecycle.AppLifecycleState
import com.syzygyhub.core.lifecycle.AppLifecycleTracker
import com.syzygyhub.core.lifecycle.android.bindToProcessLifecycle
import com.syzygyhub.core.logging.ConsoleLogDestination
import com.syzygyhub.core.logging.LogDestination
import com.syzygyhub.core.logging.Logger
import com.syzygyhub.core.navigation.DeepLinkParser
import com.syzygyhub.core.navigation.Route
import com.syzygyhub.core.navigation.RouteGuard
import com.syzygyhub.core.navigation.Router
import com.syzygyhub.core.navigation.SimpleRoute
import com.syzygyhub.core.scheduling.CancellableTask
import com.syzygyhub.core.scheduling.CoroutineScheduler
import com.syzygyhub.core.scheduling.Debouncer
import com.syzygyhub.core.scheduling.Scheduler
import com.syzygyhub.core.scheduling.Throttler
import com.syzygyhub.core.state.StateReducer
import com.syzygyhub.core.state.StateStore
import com.syzygyhub.core.validation.EmailValidator
import com.syzygyhub.core.validation.MaxLengthValidator
import com.syzygyhub.core.validation.MinLengthValidator
import com.syzygyhub.core.validation.RegexValidator
import com.syzygyhub.core.validation.RequiredValidator
import com.syzygyhub.core.validation.ValidationMode
import com.syzygyhub.core.validation.ValidationPipeline
import com.syzygyhub.core.version.CoreVersion
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.contracts.logging.LogLevel
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import com.syzygyhub.foundation.primitives.validation.ValidationResult
import com.syzygyhub.foundation.sharedtypes.SyzygyVersion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

internal fun lifecycleEntry() =
    entry(
        "Lifecycle",
        "AppLifecycleTracker, AppLifecycleObserver and bindToProcessLifecycle: moved by hand or by this app.",
    ) {
        val tracker = AppLifecycleTracker()
        val seen = mutableListOf<AppLifecycleState>()
        tracker.addObserver(
            object : AppLifecycleObserver {
                override fun onLifecycleChange(state: AppLifecycleState) {
                    seen += state
                }
            },
        )
        var binding: SubscriptionToken? = null
        closing(AutoCloseable { binding?.cancel() })

        fun show() = "Now ${tracker.currentState}, changes: ${seen.takeLast(3).joinToString().ifEmpty { "none" }}"

        action("Background") {
            tracker.transition(AppLifecycleState.BACKGROUND)
            show()
        }
        action("Active") {
            tracker.transition(AppLifecycleState.ACTIVE)
            show()
        }
        action("Follow this app") {
            if (binding == null) binding = tracker.bindToProcessLifecycle()
            show()
        }
        action("Stop following") {
            binding?.cancel()
            binding = null
            show()
        }
    }

internal fun loggingEntry() =
    entry(
        "Logging",
        "Logger, LogDestination and ConsoleLogDestination: routed by level, stamped by a hand-set clock.",
    ) {
        val clock = HandClock()
        val logger = Logger(clock)
        val lines = mutableListOf<String>()
        logger.addDestination(
            object : LogDestination {
                override fun write(
                    level: LogLevel,
                    message: String,
                    metadata: Map<String, String>,
                    timestamp: SyzygyTimestamp,
                    error: Throwable?,
                ) {
                    lines += "$level at ${timestamp.millisecondsSinceEpoch} ms: $message"
                }
            },
        )
        logger.addDestination(ConsoleLogDestination(), minLevel = LogLevel.ERROR)

        fun show() = lines.takeLast(3).joinToString("\n").ifEmpty { "Nothing logged" }

        action("Log info") {
            clock.millis += 1_000
            logger.info("Screen opened")
            show()
        }
        action("Log error") {
            clock.millis += 1_000
            logger.error("Save failed")
            show()
        }
    }

internal fun navigationEntry() =
    entry(
        "Navigation and deep links",
        "Router, Route, RouteGuard and DeepLinkParser: a stack with guards, and URLs turned into routes.",
    ) {
        val router = Router()
        router.addGuard(
            object : RouteGuard {
                override fun canNavigate(to: Route) = to.path != "/admin"
            },
        )
        val parser = DeepLinkParser(ignoredHosts = listOf("open"))
        parser.register("/user/:id") { SimpleRoute("/user/${it["id"]}", it) }
        var user = 0

        fun show() = "Top: ${router.currentRoute?.path ?: "none"}, depth: ${router.stackDepth}"

        action("Push") {
            user++
            router.push(SimpleRoute("/user/$user"))
            show()
        }
        action("Push guarded page") {
            val allowed = router.push(SimpleRoute("/admin"))
            "Allowed: $allowed. ${show()}"
        }
        action("Replace") {
            router.replace(SimpleRoute("/settings"))
            show()
        }
        action("Pop") {
            router.pop()
            show()
        }
        action("Pop to root") {
            router.popToRoot()
            show()
        }
        action("Open deep link") {
            val route = parser.parse("myapp://open/user/42?ref=mail")
            route?.let(router::push)
            "Parsed ${route?.path}, id ${route?.parameters?.get("id")}. ${show()}"
        }
    }

private const val WAIT_MS = 100L

internal fun schedulingEntry() =
    entry(
        "Scheduling",
        "Scheduler, CoroutineScheduler, CancellableTask, Debouncer and Throttler.",
    ) {
        action("Schedule") {
            coroutineScope {
                val done = CompletableDeferred<Unit>()
                val scheduler: Scheduler = CoroutineScheduler(this)
                val cancelled: CancellableTask =
                    scheduler.schedule(
                        WAIT_MS
                    ) { done.completeExceptionally(AssertionError()) }
                cancelled.cancel()
                scheduler.schedule(WAIT_MS) { done.complete(Unit) }
                done.await()
                "Ran after $WAIT_MS ms. The cancelled task did not run: ${cancelled.isCancelled}"
            }
        }
        action("Debounce 3 calls") {
            val runs = mutableListOf<Int>()
            coroutineScope {
                val debouncer = Debouncer(WAIT_MS, this)
                repeat(3) { call -> debouncer.debounce { runs += call + 1 } }
            }
            "Ran for call ${runs.joinToString()} only"
        }
        action("Throttle 3 calls") {
            val runs = mutableListOf<Int>()
            coroutineScope {
                val throttler = Throttler(WAIT_MS, this)
                repeat(3) { call -> throttler.throttle { runs += call + 1 } }
            }
            "Ran for call ${runs.joinToString()} only"
        }
        action("Use a hand-set clock") {
            val clock = HandClock()
            var ran = false
            coroutineScope {
                CoroutineScheduler(this, clock).schedule(WAIT_MS) { ran = true }
                delay(WAIT_MS * 2)
                val early = ran
                clock.millis = WAIT_MS
                "Before the clock moved, ran: $early"
            } + ". After it moved, ran: $ran"
        }
    }

internal fun stateEntry() =
    entry(
        "State",
        "StateStore and StateReducer: state changed only by actions, with derived values.",
    ) {
        fun newStore() = StateStore(0, StateReducer<Int, Int> { count, amount -> count + amount })

        var store = newStore()

        suspend fun show() = "count: ${store.state.value}, large: ${store.select { it > 5 }.first()}"

        action("Add 3") {
            store.dispatch(3)
            show()
        }
        action("Dispose") {
            store.dispose()
            "Disposed; later actions are ignored. ${show()}"
        }
        action("Reset") {
            store = newStore()
            show()
        }
    }

private fun describe(
    input: String,
    result: ValidationResult,
): String {
    val outcome = if (result is ValidationResult.Invalid) result.messages.joinToString() else "valid"
    return "\"$input\": $outcome"
}

internal fun validationEntry() =
    entry(
        "Validation",
        "ValidationPipeline, ValidationMode and the ready-made validators, alone or chained.",
    ) {
        fun pipeline(mode: ValidationMode) =
            ValidationPipeline(
                listOf(
                    MinLengthValidator(8),
                    EmailValidator(),
                    RegexValidator(".+@example\\.com", "Use a work address")
                ),
                mode,
            )

        action("Required") { describe("  ", RequiredValidator().validate("  ")) }
        action("Length") { describe("Syzygy", MaxLengthValidator(3).validate("Syzygy")) }
        action("Strict email") { describe("a..b@c.co", EmailValidator(strict = true).validate("a..b@c.co")) }
        action("First failure") { describe("a@b", pipeline(ValidationMode.SHORT_CIRCUIT).validate("a@b")) }
        action("All failures") { describe("a@b", pipeline(ValidationMode.COLLECT_ALL).validate("a@b")) }
    }

internal fun versionEntry() =
    entry("Version", "CoreVersion: the version of the Core library this app was built with.") {
        action("Read") { "Core ${CoreVersion.current}" }
        action("Compare with 3.5.0") {
            "Core ${CoreVersion.current} is newer than 3.5.0: ${CoreVersion.current > SyzygyVersion(3, 5, 0)}"
        }
    }
