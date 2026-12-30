package com.syzygyhub.example.navigation

import com.syzygyhub.core.navigation.SimpleRoute
import com.syzygyhub.example.showcase.ShowcaseItem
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

    /** One page of the showcase, with its page as a parameter. */
    fun showcasePage(page: ShowcasePage) = SimpleRoute(SHOWCASE_PAGE, mapOf("page" to page.name))

    fun showcaseItem(
        page: ShowcasePage,
        item: ShowcaseItem,
    ) = SimpleRoute(SHOWCASE_ITEM, mapOf("page" to page.name, "title" to item.title))

    const val SHOWCASE_PAGE = "showcase/page"
    const val SHOWCASE_ITEM = "showcase/item"
}

/** Leaves every screen above the start screen. */
fun Navigator.backToStart() {
    while (destination.value.depth > 1) back()
}
