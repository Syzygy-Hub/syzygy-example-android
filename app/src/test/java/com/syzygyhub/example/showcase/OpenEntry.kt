package com.syzygyhub.example.showcase

import android.content.Context
import androidx.test.core.app.ApplicationProvider

/** An open entry of [page], used through its buttons but not drawn. */
internal class OpenEntry(
    page: ShowcasePage,
    title: String,
) : AutoCloseable {
    private val item = page.items.first { it.title == title } as ControlsItem
    private val controls = Controls(ApplicationProvider.getApplicationContext<Context>()).apply(item.build)

    suspend fun tap(label: String): String = controls.actions.first { it.label == label }.run()

    override fun close() = controls.close()
}
