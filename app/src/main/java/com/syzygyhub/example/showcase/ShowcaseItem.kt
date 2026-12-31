package com.syzygyhub.example.showcase

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.syzygyhub.ui.android.tokens.Spacing
import kotlinx.coroutines.launch

/** One entry of the showcase: a title, a line that names what it shows, then its controls and result. */
open class ShowcaseItem(
    val title: String,
    val detail: String,
    val content: @Composable () -> Unit,
)

/** An entry made of buttons, each of which leads to a line of text. */
internal class ControlsItem(
    title: String,
    detail: String,
    val build: Controls.() -> Unit,
) : ShowcaseItem(title, detail, { ControlsContent(build) })

internal fun entry(
    title: String,
    detail: String,
    build: Controls.() -> Unit,
) = ControlsItem(title, detail, build)

/** A button. [run] returns the text to show as the result. */
internal class ShowcaseAction(
    val label: String,
    val run: suspend () -> String,
)

/** What an entry is made of. Built when the entry opens, so each visit starts afresh, and closed when it is left. */
internal class Controls(val context: Context) : AutoCloseable {
    private val resources = mutableListOf<AutoCloseable>()
    val actions = mutableListOf<ShowcaseAction>()

    fun action(
        label: String,
        run: suspend () -> String,
    ) {
        actions += ShowcaseAction(label, run)
    }

    /** Closes [resource] when the entry is left. */
    fun <T : AutoCloseable> closing(resource: T): T = resource.also(resources::add)

    override fun close() = resources.forEach { it.close() }
}

@Composable
private fun ControlsContent(build: Controls.() -> Unit) {
    val context = LocalContext.current.applicationContext
    val controls = remember { Controls(context).apply(build) }
    DisposableEffect(controls) { onDispose { controls.close() } }

    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("Not run yet") }
    var isRunning by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        val choices =
            controls.actions.map { action ->
                action.label to {
                    // One at a time, so a result always belongs to the last button used.
                    if (!isRunning) {
                        isRunning = true
                        scope.launch {
                            result = action.run()
                            isRunning = false
                        }
                    }
                }
            }
        Choices(*choices.toTypedArray())
        ResultText(result)
    }
}
