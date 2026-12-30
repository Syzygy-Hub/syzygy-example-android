package com.syzygyhub.example.di

import android.content.Context
import com.syzygy.ai.transport.HttpTransport
import com.syzygy.ai.transport.HttpUrlConnectionTransport
import com.syzygy.services.connectivity.AndroidConnectivityProvider
import com.syzygy.services.crashreporting.CrashReporter
import com.syzygy.services.persistence.SecureStorageProvider
import com.syzygy.services.persistence.SharedPreferencesStorageProvider
import com.syzygyhub.core.lifecycle.AppLifecycleTracker
import com.syzygyhub.example.BuildConfig
import com.syzygyhub.example.config.AppConfig
import com.syzygyhub.example.crash.NoOpCrashReporter
import com.syzygyhub.example.demo.DemoBackend
import com.syzygyhub.example.showcase.services.ShowcaseStorage
import com.syzygyhub.example.theme.AppearanceSettings
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityProvider
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import com.syzygyhub.foundation.primitives.time.SystemTimeProvider
import com.syzygyhub.foundation.primitives.time.TimeProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope

/**
 * What lives as long as the app, whether Demo mode is on or off. Everything else is in
 * [AppModule], which is built again when Demo mode changes.
 *
 * The parameters exist so that tests can replace platform and network pieces.
 *
 * @param secureStorage Holds the real session. The demo session is kept apart, in [demoStorage].
 * @param keyStorage Holds the API keys of "AI Settings", which neither sign-out nor Demo mode clears.
 * @param aiTransport How the assistant reaches a real provider. Never used in Demo mode.
 * @param clearShowcase Forgets what was saved in the showcase. Called at sign-out.
 * @param transport Replaces the real network client. Never used in Demo mode.
 */
class AppPlatform(
    context: Context,
    val config: AppConfig = AppConfig(BuildConfig.API_BASE_URL, BuildConfig.ENVIRONMENT),
    val storage: StorageProvider = SharedPreferencesStorageProvider(context.applicationContext),
    val secureStorage: StorageProvider = SecureStorageProvider(context.applicationContext),
    val demoStorage: StorageProvider = SecureStorageProvider(context.applicationContext, DEMO_STORAGE_NAME),
    val keyStorage: StorageProvider = SecureStorageProvider(context.applicationContext, KEY_STORAGE_NAME),
    val aiTransport: HttpTransport = HttpUrlConnectionTransport(),
    val connectivity: ConnectivityProvider = AndroidConnectivityProvider(context.applicationContext),
    val transport: NetworkClientProtocol? = null,
    val clock: TimeProvider = SystemTimeProvider(),
    val demoBackend: () -> DemoBackend = { DemoBackend(clock) },
    val clearShowcase: suspend () -> Unit = { ShowcaseStorage(context.applicationContext).clear() },
    val mainScope: CoroutineScope = MainScope(),
) {
    val crashReporter: CrashReporter = NoOpCrashReporter()
    val lifecycle = AppLifecycleTracker()
    val appearance = AppearanceSettings(storage, mainScope)

    /** Secure storage files. `data_extraction_rules.xml` keeps each of them out of backups and transfers. */
    companion object {
        const val DEMO_STORAGE_NAME = "com.syzygyhub.example.demo"
        const val KEY_STORAGE_NAME = "com.syzygyhub.example.ai"
    }
}
