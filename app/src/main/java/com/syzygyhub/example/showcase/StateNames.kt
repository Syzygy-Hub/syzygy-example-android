package com.syzygyhub.example.showcase

import com.syzygyhub.foundation.contracts.auth.AuthState
import com.syzygyhub.foundation.contracts.websocket.WebSocketConnectionState
import com.syzygyhub.foundation.primitives.state.LoadState

// Written out, because release builds rename classes and would show names such as "a1".

internal fun nameOf(state: LoadState<*>): String =
    when (state) {
        is LoadState.Loading -> "Loading"
        is LoadState.Loaded -> "Loaded"
        LoadState.Empty -> "Empty"
        is LoadState.Failed -> "Failed"
    }

internal fun nameOf(state: AuthState): String =
    when (state) {
        AuthState.Unauthenticated -> "Unauthenticated"
        is AuthState.Authenticated -> "Authenticated"
        is AuthState.Expired -> "Expired"
        AuthState.Refreshing -> "Refreshing"
    }

internal fun nameOf(state: WebSocketConnectionState): String =
    when (state) {
        is WebSocketConnectionState.Disconnected -> "Disconnected"
        WebSocketConnectionState.Connecting -> "Connecting"
        WebSocketConnectionState.Connected -> "Connected"
    }
