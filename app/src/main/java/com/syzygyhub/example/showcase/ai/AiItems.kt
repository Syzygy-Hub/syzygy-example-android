package com.syzygyhub.example.showcase.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.syzygy.ai.contracts.AIErrorCode
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.example.showcase.ShowcaseItem
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.feedback.ErrorStateView
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.theme.SyzygyTheme
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Every public AI feature, in the order shown. No real server and no key. */
internal val aiItems: List<ShowcaseItem> =
    listOf(
        ShowcaseItem(
            "Chat",
            "FakeLLMProvider, LLMRequest, LLMStreamEvent and ToolCall: a streamed demo reply. \"dark mode\" or " +
                "\"light mode\" changes the chat panel through a tool call.",
        ) { ChatContent() },
        ShowcaseItem(
            "Errors",
            "AIError and AIFoundationError in the UI library's error view. Retry is offered when it is worth it.",
        ) { ErrorsContent() },
        memoryEntry(),
        searchEntry(),
        openAiEntry(),
        claudeEntry(),
        customEntry(),
        agentEntry(),
    )

@Composable
private fun ChatContent() {
    val chat = remember { AiChat() }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("dark mode") }
    var job by remember { mutableStateOf<Job?>(null) }
    if (chat.busy) {
        PrimaryButton(text = "Stop", onClick = { job?.cancel() })
    } else {
        PrimaryButton(
            text = "Send",
            onClick = {
                val message = text
                text = ""
                job = scope.launch { chat.send(message) }
            },
            enabled = text.isNotBlank(),
        )
    }
    TextInput(label = "Message", value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth())
    val panelTheme =
        when (chat.theme) {
            "dark" -> SyzygyTheme.dark
            "light" -> SyzygyTheme.default
            else -> syzygyTheme()
        }
    SyzygyThemeProvider(theme = panelTheme) {
        val theme = syzygyTheme()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = theme.colors.background,
            contentColor = theme.colors.textPrimary,
            shape = RoundedCornerShape(theme.radius.md),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                chat.lines.forEach { Text(it) }
                ResultText("Panel theme: ${chat.theme ?: "as the app"}, lines: ${chat.lines.size}")
            }
        }
    }
}

@Composable
private fun ErrorsContent() {
    val failure = remember { AiFailure() }
    val scope = rememberCoroutineScope()
    val fail: (String) -> Unit = { scope.launch { failure.fail(it) } }
    Choices(
        "Bad key" to { fail(AIErrorCode.AUTHENTICATION) },
        "Rate limited" to { fail(AIErrorCode.RATE_LIMITED) },
        "No network" to { fail(AIErrorCode.NETWORK) },
        "Timeout" to { fail(AIErrorCode.TIMEOUT) },
    )
    ResultText(failure.text)
    failure.error?.let { error ->
        ErrorStateView(error = error, onRetryClick = { scope.launch { failure.retry() } })
    }
}
