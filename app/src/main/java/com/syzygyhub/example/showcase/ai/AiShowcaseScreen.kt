package com.syzygyhub.example.showcase.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.syzygy.ai.contracts.AIErrorCode
import com.syzygyhub.example.R
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.cards.CardView
import com.syzygyhub.ui.android.components.feedback.ErrorStateView
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.theme.SyzygyTheme
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import com.syzygyhub.ui.android.tokens.Spacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** One card per AI feature. A `set_theme` call from the chat changes this page's theme. */
@Composable
fun AiShowcaseScreen(onBack: () -> Unit) {
    val chat = remember { AiChat() }
    val failure = remember { AiFailure() }
    val knowledge = remember { AiKnowledge() }
    // The screen's scope, so a reply goes on when its card is scrolled away.
    val scope = rememberCoroutineScope()
    val theme =
        when (chat.theme) {
            "dark" -> SyzygyTheme.dark
            "light" -> SyzygyTheme.default
            else -> null
        }
    SyzygyThemeProvider(theme = theme) {
        Scaffold(
            topBar = {
                AppBar(
                    title = stringResource(R.string.ai_title),
                    navigationIcon = { BackButton(onClick = onBack) },
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentPadding = PaddingValues(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item { AiCard("Chat", "A fake model that streams. Try dark mode or light mode.") { Chat(chat, scope) } }
                item { AiCard("Errors", "A chosen AI error in the UI error view.") { Errors(failure, scope) } }
                item { AiCard("Memory and search", "Three notes, ranked by shared words.") { Ask(knowledge, scope) } }
                item { AiCard("Connectors", "A made-up server reply inside the app. No key.") { Connectors(scope) } }
            }
        }
    }
}

@Composable
private fun AiCard(
    title: String,
    summary: String,
    content: @Composable () -> Unit,
) {
    CardView(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(summary, style = MaterialTheme.typography.bodyMedium)
            content()
        }
    }
}

/** A row of buttons that wraps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(vararg choices: Pair<String, () -> Unit>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        choices.forEach { (label, run) -> SecondaryButton(text = label, onClick = run) }
    }
}

@Composable
private fun Chat(
    chat: AiChat,
    scope: CoroutineScope,
) {
    var text by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<Job?>(null) }
    val send: (String) -> Unit = { message ->
        if (!chat.busy && message.isNotBlank()) {
            text = ""
            job = scope.launch { chat.send(message) }
        }
    }
    chat.lines.forEach { Text(it) }
    TextInput(label = "Message", value = text, onValueChange = { text = it })
    PrimaryButton(text = "Send", onClick = { send(text) }, trackingName = null)
    Choices(
        "Say hello" to { send("Hello") },
        "Ask for dark mode" to { send("Turn on dark mode") },
        "Ask for light mode" to { send("Turn on light mode") },
        "Stop" to { job?.cancel() },
    )
}

@Composable
private fun Errors(
    failure: AiFailure,
    scope: CoroutineScope,
) {
    val fail: (String) -> Unit = { scope.launch { failure.fail(it) } }
    Choices(
        "Rate limited" to { fail(AIErrorCode.RATE_LIMITED) },
        "Bad key" to { fail(AIErrorCode.AUTHENTICATION) },
        "No network" to { fail(AIErrorCode.NETWORK) },
    )
    failure.error?.let { error ->
        ErrorStateView(error = error, onRetryClick = { scope.launch { failure.retry() } })
        Text("AI code: ${failure.code}, tried ${failure.attempts} times")
    }
}

@Composable
private fun Ask(
    knowledge: AiKnowledge,
    scope: CoroutineScope,
) {
    var query by remember { mutableStateOf("dark theme") }
    var result by remember { mutableStateOf("Not asked") }
    TextInput(label = "Query", value = query, onValueChange = { query = it })
    Choices("Find" to { scope.launch { result = knowledge.ask(query) } })
    Text(result)
}

@Composable
private fun Connectors(scope: CoroutineScope) {
    var result by remember { mutableStateOf("Not run") }
    Choices(
        *Connector.entries
            .map { connector ->
                connector.label to { scope.launch { result = AiConnectors.run(connector) }.let {} }
            }.toTypedArray(),
    )
    Text(result)
}
