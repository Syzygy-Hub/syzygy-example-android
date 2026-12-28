package com.syzygyhub.example.showcase.services

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.syzygyhub.example.R
import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.ShowcaseScreen

/**
 * One entry per Services module, plus redaction and online/offline, in the order shown.
 * [close] releases the sockets and system callbacks the entries hold.
 */
class ServicesShowcase(context: Context) : AutoCloseable {
    private val resources = mutableListOf<AutoCloseable>()

    val entries: List<ShowcaseEntry> =
        buildList {
            val app = context.applicationContext
            add(networkingEntry(resources::add))
            add(persistenceEntry(app))
            add(authEntry())
            add(fileEntry(app))
            add(pushEntry())
            add(deviceEntry(app))
            add(remoteConfigEntry())
            add(webSocketEntry(resources::add))
            add(crashEntry())
            add(testingEntry())
            add(redactionEntry(resources::add))
            add(connectivityEntry(app, resources::add))
        }

    override fun close() = resources.forEach { it.close() }
}

/** One card per Services feature. */
@Composable
fun ServicesShowcaseScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val showcase = remember { ServicesShowcase(context) }
    DisposableEffect(showcase) { onDispose { showcase.close() } }
    ShowcaseScreen(stringResource(R.string.services_title), showcase.entries, onBack)
}
