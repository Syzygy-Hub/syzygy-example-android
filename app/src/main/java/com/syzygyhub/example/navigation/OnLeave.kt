package com.syzygyhub.example.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.syzygyhub.core.navigation.Route

/** Runs [action] when the user leaves the screen of [route]. Turning the device is not leaving. */
@Composable
fun OnLeave(
    navigator: Navigator,
    route: Route,
    action: () -> Unit,
) {
    DisposableEffect(navigator, route) {
        onDispose { if (navigator.destination.value.route != route) action() }
    }
}
