package com.syzygyhub.example.navigation

import com.syzygyhub.example.features.auth.domain.AuthRepositoryProtocol
import com.syzygyhub.example.features.auth.domain.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The session as the shell shows it. When a session ends, for whatever reason, the screens'
 * data is cleared before "Sign in" appears.
 */
class SessionGate(
    private val auth: AuthRepositoryProtocol,
    private val navigator: Navigator,
    private val screens: ScreenStore,
    private val clearShowcase: suspend () -> Unit,
) {
    private val shown = MutableStateFlow(Session.LOADING)
    val session: StateFlow<Session> = shown.asStateFlow()

    /** Follows the session until cancelled. Runs on the main thread. */
    suspend fun follow() {
        auth.session.collect { next ->
            val hasEnded = shown.value == Session.SIGNED_IN && next != Session.SIGNED_IN
            if (hasEnded) {
                screens.clear()
                navigator.backToStart()
            }
            shown.value = next
            if (hasEnded) clearShowcase()
        }
    }
}
