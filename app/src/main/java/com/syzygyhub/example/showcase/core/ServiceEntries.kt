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
import com.syzygyhub.core.featureflags.InMemoryFeatureFlagProvider
import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.action
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.isRetryable
import com.syzygyhub.foundation.sharedtypes.SyzygyEnvironment
import kotlinx.coroutines.Dispatchers

/** Errors, configuration, dependency injection, events and feature flags. */
internal fun serviceEntries(): List<ShowcaseEntry> =
    listOf(
        errorEntry(),
        configurationEntry(),
        containerEntry(),
        eventBusEntry(),
        featureFlagEntry(),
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

private fun errorEntry(): ShowcaseEntry =
    entry(
        "Errors",
        "What Core throws is the usual exception and also a SyzygyError with a code.",
        action("Wrong config type") {
            val config = ConfigRegistry()
            config.set(ConfigKey("limit", "ten"), "ten")
            failureOf { config.get(ConfigKey("limit", 1)) }
        },
        action("Wrong flag type") {
            val flags = InMemoryFeatureFlagProvider()
            flags.setValue(FeatureFlag("dark", "yes"), "yes")
            failureOf { flags.value(FeatureFlag("dark", false)) }
        },
        action("Not registered") { failureOf { Container().resolve<String>() } },
        action("Circular dependency") {
            val container = Container()
            container.register(Lifetime.SINGLETON) { it.resolve<String>() }
            failureOf { container.resolve<String>() }
        },
    )

private fun configurationEntry(): ShowcaseEntry {
    val config = ConfigRegistry(SyzygyEnvironment.PRODUCTION)
    val timeout = ConfigKey("timeout", 30)

    fun show() = "${config.environment}: timeout ${config.get(timeout)}"

    return entry(
        "ConfigRegistry, ConfigKey",
        "Typed settings, with values for one environment or all of them.",
        action("Set everywhere") {
            config.set(timeout, 10)
            show()
        },
        action("Set for debug") {
            config.set(timeout, 5, forEnvironment = SyzygyEnvironment.DEBUG)
            show()
        },
        action("Switch environment") {
            val next =
                if (config.environment == SyzygyEnvironment.DEBUG) {
                    SyzygyEnvironment.PRODUCTION
                } else {
                    SyzygyEnvironment.DEBUG
                }
            config.switchEnvironment(next)
            show()
        },
    )
}

private class Ticket(val number: Int)

private fun containerEntry(): ShowcaseEntry {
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

    return entry(
        "Container, Lifetime",
        "Dependency injection. Resolves twice from a container and once from its child.",
        action("Singleton") { resolveIn(Lifetime.SINGLETON) },
        action("Scoped") { resolveIn(Lifetime.SCOPED) },
        action("Transient") { resolveIn(Lifetime.TRANSIENT) },
        action("Dispose") {
            create(Lifetime.SINGLETON)
            container.dispose()
            failureOf { container.resolve<Ticket>() }
        },
    )
}

private fun eventBusEntry(): ShowcaseEntry {
    // Unconfined, so a handler has run by the time publish returns.
    val bus = EventBus(dispatcher = Dispatchers.Unconfined)
    val received = mutableListOf<String>()
    var token: SubscriptionToken? = null
    var published = 0

    fun show() = "Subscribed: ${token != null}, published: $published, received: ${received.takeLast(3).joinToString()}"

    return entry(
        "EventBus, SubscriptionToken",
        "Typed publish and subscribe. Only subscribers get an event.",
        action("Subscribe") {
            if (token == null) token = bus.subscribe<String> { received += it }
            show()
        },
        action("Publish") {
            published++
            bus.publish("event $published")
            show()
        },
        action("Cancel") {
            token?.cancel()
            token = null
            show()
        },
    )
}

private fun featureFlagEntry(): ShowcaseEntry {
    val flags = InMemoryFeatureFlagProvider()
    val newHome = FeatureFlag("new_home", false, "Shows the new home screen")

    fun show() = "${newHome.key}: ${flags.value(newHome)}"

    return entry(
        "FeatureFlag, InMemoryFeatureFlagProvider",
        "Typed flags. An override beats the base value, which beats the default.",
        action("Read") { show() },
        action("Set base on") {
            flags.setValue(newHome, true)
            show()
        },
        action("Override off") {
            flags.setOverride(newHome, false)
            show()
        },
        action("Clear override") {
            flags.clearOverride(newHome)
            show()
        },
    )
}
