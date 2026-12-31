package com.syzygyhub.example.di

import com.syzygyhub.foundation.contracts.storage.StorageKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val DEMO_MODE_KEY = StorageKey.boolean("demo_mode", defaultValue = true)

/** Keeps the Demo mode setting and builds the [AppModule] that fits it. */
class AppHost(private val platform: AppPlatform) {
    private val switching = Mutex()
    private val current = MutableStateFlow<AppModule?>(null)

    /** The app's dependencies, or `null` while they are being built. */
    val module: StateFlow<AppModule?> = current.asStateFlow()

    private val changeFailed = MutableStateFlow(false)

    /** `true` once a change of Demo mode could not be saved, until [dismissFailure]. */
    val demoModeFailed: StateFlow<Boolean> = changeFailed.asStateFlow()

    val appearance = platform.appearance

    /** Reads the settings and starts the app in the mode they ask for. */
    suspend fun start() =
        switching.withLock {
            platform.appearance.load()
            open(readDemoMode())
        }

    /** Runs to the end even if the screen that asked for it goes away. */
    fun setDemoMode(on: Boolean): Job =
        platform.mainScope.launch {
            switching.withLock {
                val old = current.value
                if (old != null && old.isDemoMode != on) change(old, on)
            }
        }

    fun dismissFailure() {
        changeFailed.value = false
    }

    // The demo session is gone before the setting is saved, so stopping part-way never leaves
    // one that can be used with Demo mode off. A real session stays stored.
    private suspend fun change(
        old: AppModule,
        on: Boolean,
    ) {
        current.value = null
        old.stop()
        platform.clearShowcase()
        clearDemoStorage()
        val saved = saveDemoMode(on)
        open(if (saved) on else old.isDemoMode)
        changeFailed.value = !saved
    }

    // Also before Demo mode is turned on, in case this failed when it was turned off.
    private suspend fun clearDemoStorage() {
        try {
            platform.demoStorage.clear()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Whatever is left works only with the demo backend.
        }
    }

    private suspend fun open(isDemoMode: Boolean) {
        val module = AppModule(platform, isDemoMode)
        module.start()
        current.value = module
    }

    private suspend fun readDemoMode(): Boolean =
        try {
            platform.storage.get(DEMO_MODE_KEY) ?: true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            true
        }

    private suspend fun saveDemoMode(on: Boolean): Boolean =
        try {
            platform.storage.set(on, DEMO_MODE_KEY)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
}
