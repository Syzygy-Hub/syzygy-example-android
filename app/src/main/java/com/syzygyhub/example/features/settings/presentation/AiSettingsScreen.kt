package com.syzygyhub.example.features.settings.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.syzygyhub.example.R
import com.syzygyhub.example.features.assistant.data.AssistantState
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.assistant.presentation.ChoiceText
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.feedback.InlineAlert
import com.syzygyhub.ui.android.components.feedback.InlineAlertVariant
import com.syzygyhub.ui.android.components.inputs.Dropdown
import com.syzygyhub.ui.android.components.inputs.SecureInput
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.layout.KeyboardAvoidingScrollView
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing

@Composable
fun AiSettingsScreen(
    viewModel: AiSettingsViewModel,
    assistant: AssistantState,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.ai_settings_title),
                navigationIcon = { BackButton(onClick = onBack) },
            )
        },
    ) { innerPadding ->
        KeyboardAvoidingScrollView(
            modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ChoiceText(assistant.choice)
                if (assistant.isDemoMode) {
                    Text(stringResource(R.string.ai_settings_demo_mode), style = MaterialTheme.typography.bodyMedium)
                }
                Dropdown(
                    label = stringResource(R.string.ai_settings_provider),
                    selection = uiState.provider,
                    options = AssistantProvider.entries,
                    onSelectionChange = viewModel::onProviderChanged,
                    optionTitle = { it.title },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (uiState.provider != AssistantProvider.DEMO) {
                    ProviderFields(uiState, viewModel)
                    KeyFields(uiState.provider in assistant.savedKeys, viewModel)
                }
                InlineAlert(
                    stringResource(R.string.ai_settings_warning),
                    InlineAlertVariant.WARNING,
                    Modifier.fillMaxWidth(),
                )
                uiState.notice?.let { NoticeAlert(it) }
                PrimaryButton(
                    text = stringResource(R.string.save),
                    onClick = {
                        // Closes the keyboard, which could cover the outcome.
                        focus.clearFocus()
                        viewModel.save()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ProviderFields(
    uiState: AiSettingsUiState,
    viewModel: AiSettingsViewModel,
) {
    if (uiState.provider.hasAddress) {
        TextInput(
            label = stringResource(uiState.provider.addressLabel),
            value = uiState.values.address,
            onValueChange = viewModel::onAddressChanged,
            modifier = Modifier.fillMaxWidth(),
            errorMessage = stringResource(R.string.ai_settings_bad_address).takeIf { uiState.isAddressInvalid },
        )
    }
    TextInput(
        label = stringResource(R.string.ai_settings_model),
        value = uiState.values.model,
        onValueChange = viewModel::onModelChanged,
        modifier = Modifier.fillMaxWidth(),
        errorMessage = stringResource(R.string.ai_settings_no_model).takeIf { uiState.isModelMissing },
    )
}

@Composable
private fun KeyFields(
    isKeySaved: Boolean,
    viewModel: AiSettingsViewModel,
) {
    val key by viewModel.key.collectAsStateWithLifecycle()
    val theme = syzygyTheme()
    // The field is made for passwords, so its button is renamed.
    val keyStrings =
        theme.strings.copy(
            showPassword = stringResource(R.string.ai_settings_show_key),
            hidePassword = stringResource(R.string.ai_settings_hide_key),
        )
    SecureInput(
        label = stringResource(R.string.ai_settings_key),
        value = key,
        onValueChange = viewModel::onKeyChanged,
        modifier = Modifier.fillMaxWidth(),
        theme = theme.copy(strings = keyStrings),
    )
    if (isKeySaved) {
        val saved = stringResource(R.string.ai_settings_key_saved)
        Column(modifier = Modifier.clearAndSetSemantics { contentDescription = saved }) {
            Text(stringResource(R.string.ai_settings_key_dots), style = MaterialTheme.typography.bodyLarge)
            Text(saved, style = MaterialTheme.typography.bodySmall)
        }
        SecondaryButton(
            text = stringResource(R.string.ai_settings_remove_key),
            onClick = viewModel::removeKey,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NoticeAlert(notice: AiSettingsNotice) {
    val message =
        when (notice) {
            AiSettingsNotice.SAVED -> R.string.ai_settings_saved
            AiSettingsNotice.KEY_NOT_SAVED -> R.string.ai_settings_key_not_saved
            AiSettingsNotice.SETTINGS_NOT_SAVED -> R.string.ai_settings_not_saved
            AiSettingsNotice.KEY_NOT_REMOVED -> R.string.ai_settings_key_not_removed
        }
    val variant = if (notice == AiSettingsNotice.SAVED) InlineAlertVariant.SUCCESS else InlineAlertVariant.ERROR
    InlineAlert(stringResource(message), variant, Modifier.fillMaxWidth())
}

@get:StringRes
private val AssistantProvider.addressLabel: Int
    get() = if (this == AssistantProvider.OPENAI) R.string.ai_settings_base_url else R.string.ai_settings_url
