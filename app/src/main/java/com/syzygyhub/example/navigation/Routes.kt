package com.syzygyhub.example.navigation

import com.syzygyhub.core.navigation.SimpleRoute
import com.syzygyhub.example.showcase.ShowcasePage

/** Every destination of the app. Add one per screen. */
object Routes {
    /** "Home", or "Sign in" when nobody is signed in. */
    val START = SimpleRoute("start")
    val ACTIVITY = SimpleRoute("activity")
    val ASSISTANT = SimpleRoute("assistant")
    val SETTINGS = SimpleRoute("settings")
    val AI_SETTINGS = SimpleRoute("settings/ai")
    val SHOWCASE = SimpleRoute("showcase")

    fun showcase(page: ShowcasePage) = SimpleRoute("showcase/${page.name.lowercase()}")
}

/** Leaves every screen above the start screen. */
fun Navigator.backToStart() {
    while (destination.value.depth > 1) back()
}
