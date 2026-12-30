package com.syzygyhub.example.di

import com.syzygy.ai.contracts.llm.LLMProvider
import com.syzygy.ai.contracts.memory.NamespacedMemoryManager
import com.syzygy.ai.memory.InMemoryMemoryManager
import com.syzygy.ai.providers.FakeLLMProvider
import com.syzygy.services.auth.JWTAuthProvider
import com.syzygy.services.auth.TokenRefreshConfig
import com.syzygy.services.crashreporting.CrashReporter
import com.syzygy.services.networking.AuthenticatedNetworkClient
import com.syzygy.services.networking.OkHttpNetworkClient
import com.syzygy.services.testing.ConsoleAnalyticsProvider
import com.syzygyhub.core.configuration.ConfigRegistry
import com.syzygyhub.core.di.Container
import com.syzygyhub.core.di.Lifetime
import com.syzygyhub.core.eventbus.EventBus
import com.syzygyhub.core.featureflags.FeatureFlagProvider
import com.syzygyhub.core.featureflags.InMemoryFeatureFlagProvider
import com.syzygyhub.core.lifecycle.AppLifecycleTracker
import com.syzygyhub.core.logging.ConsoleLogDestination
import com.syzygyhub.core.logging.Logger
import com.syzygyhub.core.navigation.Router
import com.syzygyhub.core.scheduling.CoroutineScheduler
import com.syzygyhub.core.scheduling.Scheduler
import com.syzygyhub.example.BuildConfig
import com.syzygyhub.example.config.API_BASE_URL
import com.syzygyhub.example.config.AppConfig
import com.syzygyhub.example.demo.DEMO_BASE_URL
import com.syzygyhub.example.features.activity.data.ActivityRepository
import com.syzygyhub.example.features.activity.domain.ActivityRepositoryProtocol
import com.syzygyhub.example.features.assistant.data.AiSettingsStore
import com.syzygyhub.example.features.assistant.data.AssistantConfiguration
import com.syzygyhub.example.features.auth.data.AuthRepository
import com.syzygyhub.example.features.auth.domain.AuthRepositoryProtocol
import com.syzygyhub.example.features.home.data.ProfileRepository
import com.syzygyhub.example.features.home.domain.ProfileRepositoryProtocol
import com.syzygyhub.example.navigation.Navigator
import com.syzygyhub.example.navigation.Routes
import com.syzygyhub.example.navigation.ScreenStore
import com.syzygyhub.example.navigation.SessionGate
import com.syzygyhub.example.storage.SecureStore
import com.syzygyhub.foundation.contracts.analytics.AnalyticsProvider
import com.syzygyhub.foundation.contracts.auth.AuthProvider
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityProvider
import com.syzygyhub.foundation.contracts.logging.LogLevel
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import com.syzygyhub.foundation.sharedtypes.SyzygyEnvironment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import kotlin.reflect.KClass

/**
 * The composition root: the app's only registration list, on Core's [Container]. Entries are
 * registered in dependency order and [start] resolves them in that same order. Creating them
 * sends nothing over the network.
 *
 * [AppHost] builds a new one when Demo mode changes.
 */
class AppModule(
    private val platform: AppPlatform,
    val isDemoMode: Boolean,
) {
    val container = Container()

    private val types = mutableListOf<KClass<*>>()

    /** Every registered type, in registration order. */
    val registeredTypes: List<KClass<*>> get() = types

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var following: Job? = null

    /** In Demo mode the server is the demo backend, whatever address is set. */
    private val config =
        if (isDemoMode) AppConfig(DEMO_BASE_URL, platform.config.environment) else platform.config

    // Shared by sign-in, token refresh and the API client.
    private val network: NetworkClientProtocol by lazy {
        when {
            isDemoMode -> platform.demoBackend()
            else -> platform.transport ?: realNetwork()
        }
    }

    init {
        // Logging, configuration, crash reporting and analytics.
        register(Logger::class) {
            Logger().apply {
                // Release builds have no destination, so nothing is logged.
                if (BuildConfig.DEBUG) addDestination(ConsoleLogDestination(), LogLevel.DEBUG)
            }
        }
        register(AppConfig::class) { config }
        register(ConfigRegistry::class) {
            val environment = if (BuildConfig.DEBUG) SyzygyEnvironment.DEBUG else SyzygyEnvironment.PRODUCTION
            ConfigRegistry(environment).apply { set(API_BASE_URL, config.baseUrl.orEmpty()) }
        }
        register(CrashReporter::class) { platform.crashReporter }
        register(AnalyticsProvider::class) { ConsoleAnalyticsProvider(debugLogging = BuildConfig.DEBUG) }

        // Core pieces.
        register(EventBus::class) { EventBus() }
        register(InMemoryFeatureFlagProvider::class) { InMemoryFeatureFlagProvider() }
        register(FeatureFlagProvider::class) { it.resolve(InMemoryFeatureFlagProvider::class) }
        register(Scheduler::class) { CoroutineScheduler(appScope) }
        register(AppLifecycleTracker::class) { platform.lifecycle }
        register(Router::class) { Router() }
        register(Navigator::class) { Navigator(it.resolve(Router::class), Routes.START) }

        // Storage and network.
        register(StorageProvider::class) { platform.storage }
        register(SecureStore::class) {
            SecureStore(if (isDemoMode) platform.demoStorage else platform.secureStorage)
        }
        register(ConnectivityProvider::class) { platform.connectivity }
        register(JWTAuthProvider::class) {
            JWTAuthProvider(
                timeProvider = platform.clock,
                storage = it.resolve(SecureStore::class),
                // Without an https base URL there is nothing to refresh against.
                refreshConfig = config.secureBaseUrl?.let { url -> TokenRefreshConfig("$url/auth/refresh") },
                refreshClient = network,
                logger = it.resolve(Logger::class),
            )
        }
        register(AuthProvider::class) { it.resolve(JWTAuthProvider::class) }
        register(NetworkClientProtocol::class) {
            AuthenticatedNetworkClient(
                base = network,
                auth = it.resolve(AuthProvider::class),
                allowedHosts = listOfNotNull(config.apiHost),
            )
        }

        // AI. The fake provider needs no key or network.
        register(LLMProvider::class) { FakeLLMProvider() }
        register(NamespacedMemoryManager::class) { InMemoryMemoryManager() }

        // Features.
        register(AuthRepository::class) {
            AuthRepository(config.baseUrl, network, it.resolve(JWTAuthProvider::class), appScope, platform.clock)
        }
        register(AuthRepositoryProtocol::class) { it.resolve(AuthRepository::class) }
        register(ProfileRepositoryProtocol::class) {
            ProfileRepository(config.baseUrl.orEmpty(), it.resolve(NetworkClientProtocol::class))
        }
        register(ActivityRepositoryProtocol::class) {
            ActivityRepository(config.baseUrl.orEmpty(), it.resolve(NetworkClientProtocol::class))
        }

        register(AssistantConfiguration::class) {
            AssistantConfiguration(
                isDemoMode = isDemoMode,
                store = AiSettingsStore(platform.storage, platform.keyStorage),
                demoProvider = it.resolve(LLMProvider::class),
                transport = platform.aiTransport,
            ).apply { load() }
        }

        // The shell.
        register(ScreenStore::class) { ScreenStore() }
        register(SessionGate::class) {
            SessionGate(
                it.resolve(AuthRepositoryProtocol::class),
                it.resolve(Navigator::class),
                it.resolve(ScreenStore::class),
                platform.clearShowcase,
            )
        }
    }

    /** Resolves everything in registration order, so that a wiring mistake shows at launch, and restores the session. */
    suspend fun start() {
        registeredTypes.forEach { container.resolve(it) }
        val gate = container.resolve(SessionGate::class)
        following = platform.mainScope.launch { gate.follow() }
        container.resolve(AuthRepository::class).restore()
        container.resolve(Logger::class).info("App started")
    }

    /** Stops all work. A demo session is signed out; a real one stays stored. */
    suspend fun stop() {
        following?.cancel()
        container.resolve(ScreenStore::class).clear()
        container.resolve(NetworkClientProtocol::class).dispose()
        appScope.cancel()
        if (isDemoMode) container.resolve(AuthRepository::class).signOutOnDevice()
        network.dispose()
    }

    // A redirect could carry credentials to another host.
    private fun realNetwork() =
        OkHttpNetworkClient(
            client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build(),
        )

    private fun <T : Any> register(
        type: KClass<T>,
        factory: suspend (Container) -> T,
    ) {
        types.add(type)
        container.register(type, Lifetime.SINGLETON, factory)
    }
}
