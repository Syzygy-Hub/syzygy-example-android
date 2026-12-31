package com.syzygyhub.example.features.assistant.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.syzygyhub.example.R
import com.syzygyhub.example.features.assistant.domain.AssistantChoice
import com.syzygyhub.example.features.assistant.domain.AssistantProvider

/** Says which provider is in use. */
@Composable
fun ChoiceText(
    choice: AssistantChoice,
    modifier: Modifier = Modifier,
) {
    Text(
        text =
            if (choice.provider == AssistantProvider.DEMO) {
                stringResource(R.string.assistant_using_demo)
            } else {
                stringResource(R.string.assistant_using, choice.provider.title, choice.values.model)
            },
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}
