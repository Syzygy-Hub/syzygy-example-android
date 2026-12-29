package com.syzygyhub.example.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import com.syzygyhub.ui.android.theme.SyzygyTheme
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class Appearance { SYSTEM, LIGHT, DARK }

private val APPEARANCE_KEY = StorageKey.string("appearance")

/** The Appearance setting, kept in [storage] across restarts. */
class AppearanceSettings(
    private val storage: StorageProvider,
    private val scope: CoroutineScope,
) {
    private val writing = Mutex()
    private val state = MutableStateFlow(Appearance.SYSTEM)
    val current: StateFlow<Appearance> = state.asStateFlow()

    /** Reads the stored choice. Anything unreadable means [Appearance.SYSTEM]. */
    suspend fun load() {
        val stored =
            try {
                storage.get(APPEARANCE_KEY)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        state.value = Appearance.entries.find { it.name == stored } ?: Appearance.SYSTEM
    }

    /** Applies [appearance] at once and stores it. If storing fails it lasts until the app ends. */
    fun select(appearance: Appearance) {
        state.value = appearance
        scope.launch {
            writing.withLock {
                try {
                    storage.set(state.value.name, APPEARANCE_KEY)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Still applied for this run.
                }
            }
        }
    }
}

/** Whether [appearance] shows dark colors right now. */
@Composable
fun isDark(appearance: Appearance): Boolean =
    when (appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }

/** One provider call for every choice, so switching keeps the screen's state. */
@Composable
fun AppTheme(
    appearance: Appearance,
    content: @Composable () -> Unit,
) {
    SyzygyThemeProvider(
        theme =
            when (appearance) {
                Appearance.SYSTEM -> null
                Appearance.LIGHT -> SyzygyTheme.default
                Appearance.DARK -> SyzygyTheme.dark
            },
        content = content,
    )
}
