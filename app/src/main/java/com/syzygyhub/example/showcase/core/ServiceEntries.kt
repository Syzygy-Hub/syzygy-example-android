package com.syzygyhub.example.showcase.core

import com.syzygyhub.core.configuration.ConfigKey
import com.syzygyhub.core.configuration.ConfigRegistry
import com.syzygyhub.core.di.Container
import com.syzygyhub.core.di.Lifetime
import com.syzygyhub.core.di.register
import com.syzygyhub.core.di.resolve
import com.syzygyhub.core.eventbus.EventBus
import com.syzygyhub.core.eventbus.SubscriptionToken
import com.syzygyhub.core.featureflags.FeatureFlag
import com.syzygyhub.core.featureflags.FeatureFlagProvider
import com.syzygyhub.core.featureflags.InMemoryFeatureFlagProvider
import com.syzygyhub.example.showcase.ShowcaseItem
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.isRetryable
import com.syzygyhub.foundation.sharedtypes.SyzygyEnvironment
import kotlinx.coroutines.Dispatchers

/** Every public Core feature, in the order shown. */
internal val coreItems: List<ShowcaseItem> =
    listOf(
        errorEntry(),
        configurationEntry(),
        containerEntry(),
        eventBusEntry(),
        featureFlagEntry(),
        lifecycleEntry(),
        loggingEntry(),
        navigationEntry(),
        schedulingEntry(),
        stateEntry(),
        validationEntry(),
        versionEntry(),
    )

private fun describe(error: Throwable): String {
    val syzygy = error as? SyzygyError ?: return error.message.orEmpty()
    return "${syzygy.code.rawValue} (${syzygy.severity}, retryable: ${syzygy.isRetryable})\n${syzygy.message}"
}

private suspend fun failureOf(block: suspend () -> Any?): String =
    try {
        block()
        "No error"
    } catch (error: ClassCastException) {
        describe(error)
    } catch (error: IllegalStateException) {
        describe(error)
    }

private fun errorEntry() =
    entry(
        "Errors",
        "What Core throws is the usual exception and also a SyzygyError with a code.",
    ) {
        action("Wrong config type") {
            val config = ConfigRegistry()
            config.set(ConfigKey("limit", "ten"), "ten")
            failureOf { config.get(ConfigKey("limit", 1)) }
        }
        action("Wrong flag type") {
            val flags = InMemoryFeatureFlagProvider()
            flags.setValue(FeatureFlag("dark", "yes"), "yes")
            failureOf { flags.value(FeatureFlag("dark", false)) }
        }
        action("Not registered") { failureOf { Container().resolve<String>() } }
        action("Circular dependency") {
            val container = Container()
            container.register(Lifetime.SINGLETON) { it.resolve<String>() }
            failureOf { container.resolve<String>() }
        }
    }

private fun configurationEntry() =
    entry(
        "Configuration",
        "ConfigRegistry and ConfigKey: typed settings, for one environment or all of them.",
    ) {
        val config = ConfigRegistry(SyzygyEnvironment.PRODUCTION)
        val timeout = ConfigKey("timeout", 30)

        fun show() = "${config.environment}: timeout ${config.get(timeout)}"

        action("Set everywhere") {
            config.set(timeout, 10)
            show()
        }
        action("Set for debug") {
            config.set(timeout, 5, forEnvironment = SyzygyEnvironment.DEBUG)
            show()
        }
        action("Switch environment") {
            val next =
                if (config.environment == SyzygyEnvironment.DEBUG) {
                    SyzygyEnvironment.PRODUCTION
                } else {
                    SyzygyEnvironment.DEBUG
                }
            config.switchEnvironment(next)
            show()
        }
    }

private class Ticket(val number: Int)

private fun containerEntry() =
    entry(
        "Dependency injection",
        "Container and Lifetime. Resolves twice from a container and once from its child.",
    ) {
        var issued = 0
        var container = Container()

        fun create(lifetime: Lifetime) {
            container = Container()
            issued = 0
            container.register(lifetime) { Ticket(++issued) }
        }

        suspend fun resolveIn(lifetime: Lifetime): String {
            create(lifetime)
            val child = container.createChildContainer()
            val tickets =
                listOf(
                    container.resolve<Ticket>(),
                    container.resolve<Ticket>(),
                    child.resolve<Ticket>(),
                )
            child.dispose()
            return "parent, parent, child: ${tickets.joinToString { "#${it.number}" }}"
        }

        action("Singleton") { resolveIn(Lifetime.SINGLETON) }
        action("Scoped") { resolveIn(Lifetime.SCOPED) }
        action("Transient") { resolveIn(Lifetime.TRANSIENT) }
        action("Dispose") {
            create(Lifetime.SINGLETON)
            container.dispose()
            failureOf { container.resolve<Ticket>() }
        }
    }

private fun eventBusEntry() =
    entry(
        "Event bus",
        "EventBus and SubscriptionToken: only subscribers get an event.",
    ) {
        // Unconfined, so a handler has run by the time publish returns.
        val bus = EventBus(dispatcher = Dispatchers.Unconfined)
        val received = mutableListOf<String>()
        var token: SubscriptionToken? = null
        var published = 0

        fun show() =
            "Subscribed: ${token != null}, published: $published, " +
                "received: ${received.takeLast(3).joinToString()}"

        action("Subscribe") {
            if (token == null) token = bus.subscribe<String> { received += it }
            show()
        }
        action("Publish") {
            published++
            bus.publish("event $published")
            show()
        }
        action("Cancel") {
            token?.cancel()
            token = null
            show()
        }
    }

private fun featureFlagEntry() =
    entry(
        "Feature flags",
        "FeatureFlag, FeatureFlagProvider and InMemoryFeatureFlagProvider. An override beats the base " +
            "value, which beats the default.",
    ) {
        val flags = InMemoryFeatureFlagProvider()
        val newHome = FeatureFlag("new_home", false, "Shows the new home screen")

        // What an app's screens would be given: they read flags and cannot change them.
        val reader: FeatureFlagProvider = flags

        fun show() = "${newHome.key}: ${reader.value(newHome)}"

        action("Read") { show() }
        action("Set base on") {
            flags.setValue(newHome, true)
            show()
        }
        action("Override off") {
            flags.setOverride(newHome, false)
            show()
        }
        action("Clear override") {
            flags.clearOverride(newHome)
            show()
        }
    }
