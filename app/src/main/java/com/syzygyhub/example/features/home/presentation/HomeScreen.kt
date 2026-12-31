package com.syzygyhub.example.features.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.syzygyhub.example.R
import com.syzygyhub.example.features.home.domain.Profile
import com.syzygyhub.foundation.primitives.state.LoadState
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.display.DividerLine
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.feedback.InlineAlert
import com.syzygyhub.ui.android.components.feedback.InlineAlertVariant
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import com.syzygyhub.ui.android.tokens.Spacing

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenActivity: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenShowcase: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    HomeContent(profile, viewModel::load, onOpenActivity, onOpenAssistant, onOpenShowcase, onOpenSettings)
}

@Composable
private fun HomeContent(
    profile: LoadState<Profile>,
    onRetry: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenShowcase: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(topBar = { AppBar(title = stringResource(R.string.home_title)) }) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text =
                        profile.value?.let { stringResource(R.string.home_greeting, it.name) }
                            ?: stringResource(R.string.home_greeting_no_name),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                profile.error?.let { error ->
                    InlineAlert(error.message, InlineAlertVariant.ERROR, Modifier.fillMaxWidth())
                    SecondaryButton(text = stringResource(R.string.retry), onClick = onRetry)
                }
            }
            ListRow(title = stringResource(R.string.activity_title), onClick = onOpenActivity)
            DividerLine()
            ListRow(title = stringResource(R.string.assistant_title), onClick = onOpenAssistant)
            DividerLine()
            ListRow(title = stringResource(R.string.showcase_title), onClick = onOpenShowcase)
            DividerLine()
            ListRow(title = stringResource(R.string.settings_title), onClick = onOpenSettings)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    SyzygyThemeProvider {
        HomeContent(LoadState.Loaded(Profile("Demo User", "demo@syzygy.dev")), {}, {}, {}, {}, {})
    }
}
