package com.syzygyhub.example.features.assistant.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.syzygyhub.example.R
import com.syzygyhub.example.features.assistant.domain.AssistantChoice
import com.syzygyhub.ui.android.components.buttons.GhostButton
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.feedback.ErrorStateView
import com.syzygyhub.ui.android.components.feedback.LoadingView
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing

@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel,
    choice: AssistantChoice,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.assistant_title),
                navigationIcon = { BackButton(onClick = onBack) },
                actions = {
                    GhostButton(
                        text = stringResource(R.string.assistant_clear),
                        onClick = viewModel::clear,
                        enabled = uiState.messages.isNotEmpty(),
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .padding(horizontal = Spacing.md),
        ) {
            ChoiceText(choice, Modifier.padding(vertical = Spacing.sm))
            Conversation(uiState, viewModel::retry, Modifier.weight(1f))
            InputBar(uiState, viewModel)
        }
    }
}

@Composable
private fun Conversation(
    uiState: AssistantUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // The end is its own last row, so that a long reply is followed too.
    LaunchedEffect(uiState.messages, uiState.isReplying, uiState.error) {
        listState.scrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (uiState.messages.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.assistant_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xl),
                )
            }
        }
        items(uiState.messages, key = { it.id }) { MessageBubble(it) }
        if (uiState.isReplying && uiState.messages.lastOrNull()?.isFromUser == true) {
            item { LoadingView() }
        }
        uiState.error?.let { error ->
            item { ErrorStateView(error = error, onRetryClick = onRetry) }
        }
        item { Spacer(Modifier.height(Spacing.xs)) }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val theme = syzygyTheme()
    val spoken =
        stringResource(
            if (message.isFromUser) R.string.assistant_from_you else R.string.assistant_from_assistant,
            message.text,
        )
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = if (message.isFromUser) Spacing.xl else 0.dp,
                    end = if (message.isFromUser) 0.dp else Spacing.xl,
                ),
        contentAlignment = if (message.isFromUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(
            text = message.text,
            color = theme.colors.textPrimary,
            style = MaterialTheme.typography.bodyLarge,
            modifier =
                Modifier
                    .background(
                        if (message.isFromUser) theme.colors.primaryMuted else theme.colors.surface,
                        RoundedCornerShape(theme.radius.md),
                    ).padding(Spacing.sm)
                    .semantics { contentDescription = spoken },
        )
    }
}

@Composable
private fun InputBar(
    uiState: AssistantUiState,
    viewModel: AssistantViewModel,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextInput(
            label = stringResource(R.string.assistant_message),
            value = uiState.input,
            onValueChange = viewModel::onInputChanged,
            modifier = Modifier.weight(1f),
        )
        if (uiState.isReplying) {
            SecondaryButton(text = stringResource(R.string.assistant_stop), onClick = viewModel::stop)
        } else {
            PrimaryButton(
                text = stringResource(R.string.assistant_send),
                onClick = viewModel::send,
                enabled = uiState.canSend,
            )
        }
    }
}
