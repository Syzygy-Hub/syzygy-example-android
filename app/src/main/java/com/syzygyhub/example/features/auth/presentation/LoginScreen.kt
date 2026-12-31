package com.syzygyhub.example.features.auth.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.syzygyhub.example.R
import com.syzygyhub.example.features.auth.domain.LoginError
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.feedback.InlineAlert
import com.syzygyhub.ui.android.components.feedback.InlineAlertVariant
import com.syzygyhub.ui.android.components.inputs.SecureInput
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.layout.KeyboardAvoidingScrollView
import com.syzygyhub.ui.android.components.layout.SafeAreaWrapper
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import com.syzygyhub.ui.android.tokens.Spacing

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onOpenSettings: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContent(
        uiState = uiState,
        onEmailChanged = viewModel::onEmailChanged,
        onPasswordChanged = viewModel::onPasswordChanged,
        onDemoAccountClicked = viewModel::onDemoAccountClicked,
        onLoginClicked = viewModel::onLoginClicked,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
private fun LoginContent(
    uiState: LoginUiState,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onDemoAccountClicked: () -> Unit,
    onLoginClicked: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val focus = LocalFocusManager.current
    Surface(color = MaterialTheme.colorScheme.background) {
        SafeAreaWrapper(modifier = Modifier.fillMaxSize()) {
            KeyboardAvoidingScrollView {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        stringResource(R.string.sign_in),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    TextInput(
                        label = stringResource(R.string.email),
                        value = uiState.email,
                        onValueChange = onEmailChanged,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isLoading,
                    )
                    SecureInput(
                        label = stringResource(R.string.password),
                        value = uiState.password,
                        onValueChange = onPasswordChanged,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isLoading,
                    )
                    PrimaryButton(
                        text = stringResource(R.string.sign_in),
                        onClick = {
                            // Closes the keyboard, which could cover an error.
                            focus.clearFocus()
                            onLoginClicked()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.isSubmitEnabled,
                        isLoading = uiState.isLoading,
                    )
                    uiState.error?.let {
                        InlineAlert(stringResource(it.messageRes), InlineAlertVariant.ERROR, Modifier.fillMaxWidth())
                    }
                    if (uiState.hasDemoAccount) {
                        SecondaryButton(
                            text = stringResource(R.string.use_demo_account),
                            onClick = onDemoAccountClicked,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.isLoading,
                        )
                    }
                    SecondaryButton(
                        text = stringResource(R.string.settings_title),
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@get:StringRes
private val LoginError.messageRes: Int
    get() =
        when (this) {
            LoginError.NOT_CONFIGURED -> R.string.error_not_configured
            LoginError.WRONG_CREDENTIALS -> R.string.error_wrong_credentials
            LoginError.OFFLINE -> R.string.error_offline
            LoginError.SERVER -> R.string.error_server
        }

@Preview(showBackground = true)
@Composable
private fun LoginContentPreview() {
    SyzygyThemeProvider {
        LoginContent(
            uiState = LoginUiState(email = "user@example.com", hasDemoAccount = true),
            onEmailChanged = {},
            onPasswordChanged = {},
            onDemoAccountClicked = {},
            onLoginClicked = {},
            onOpenSettings = {},
        )
    }
}
