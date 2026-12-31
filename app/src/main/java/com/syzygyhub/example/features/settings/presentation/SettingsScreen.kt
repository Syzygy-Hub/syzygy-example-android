package com.syzygyhub.example.features.settings.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.syzygyhub.example.BuildConfig
import com.syzygyhub.example.R
import com.syzygyhub.example.config.AppConfig
import com.syzygyhub.example.theme.Appearance
import com.syzygyhub.foundation.sharedtypes.SyzygyEnvironment
import com.syzygyhub.ui.android.components.buttons.DestructiveButton
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.display.SectionHeader
import com.syzygyhub.ui.android.components.feedback.ConfirmDialog
import com.syzygyhub.ui.android.components.inputs.SegmentedControl
import com.syzygyhub.ui.android.components.inputs.ToggleSwitch
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import com.syzygyhub.ui.android.tokens.Spacing

/** @param onSignOut `null` when nobody is signed in. */
@Composable
fun SettingsScreen(
    config: AppConfig,
    environment: SyzygyEnvironment,
    isDemoMode: Boolean,
    appearance: Appearance,
    onDemoModeChanged: (Boolean) -> Unit,
    onAppearanceChanged: (Appearance) -> Unit,
    onOpenAiSettings: () -> Unit,
    onBack: () -> Unit,
    onSignOut: (() -> Unit)?,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.settings_title),
                navigationIcon = { BackButton(onClick = onBack) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
        ) {
            DemoModeSwitch(isDemoMode, onDemoModeChanged)
            AppearanceControl(appearance, onAppearanceChanged)
            ListRow(title = stringResource(R.string.ai_settings_title), onClick = onOpenAiSettings)
            AboutRows(config, environment, isDemoMode)
            if (onSignOut != null) {
                DestructiveButton(
                    text = stringResource(R.string.sign_out),
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                )
            }
        }
    }
}

/** Turning Demo mode off signs the demo user out, so it asks first. */
@Composable
private fun DemoModeSwitch(
    isOn: Boolean,
    onChanged: (Boolean) -> Unit,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    ToggleSwitch(
        label = stringResource(R.string.demo_mode),
        checked = isOn,
        onCheckedChange = { on -> if (on) onChanged(true) else asking = true },
        modifier = Modifier.padding(horizontal = Spacing.md),
    )
    if (asking) {
        ConfirmDialog(
            title = stringResource(R.string.demo_off_title),
            message = stringResource(R.string.demo_off_message),
            confirmLabel = stringResource(R.string.demo_off_confirm),
            cancelLabel = stringResource(R.string.cancel),
            isDestructive = true,
            onConfirm = {
                asking = false
                onChanged(false)
            },
            onCancel = { asking = false },
        )
    }
}

@Composable
private fun AppearanceControl(
    selected: Appearance,
    onChanged: (Appearance) -> Unit,
) {
    SectionHeader(title = stringResource(R.string.appearance))
    val labels = Appearance.entries.associateWith { stringResource(it.label) }
    SegmentedControl(
        options = Appearance.entries,
        selection = selected,
        onSelectionChange = onChanged,
        optionTitle = labels::getValue,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
    )
}

@Composable
private fun AboutRows(
    config: AppConfig,
    environment: SyzygyEnvironment,
    isDemoMode: Boolean,
) {
    ListRow(title = stringResource(R.string.version), subtitle = BuildConfig.VERSION_NAME)
    ListRow(
        title = stringResource(R.string.environment),
        subtitle = environment.toString().replaceFirstChar(Char::uppercase)
    )
    ListRow(
        title = stringResource(R.string.server),
        subtitle =
            if (isDemoMode) {
                stringResource(R.string.server_demo)
            } else {
                config.baseUrl ?: stringResource(R.string.server_not_configured)
            },
    )
}

@get:StringRes
private val Appearance.label: Int
    get() =
        when (this) {
            Appearance.SYSTEM -> R.string.appearance_system
            Appearance.LIGHT -> R.string.appearance_light
            Appearance.DARK -> R.string.appearance_dark
        }

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    SyzygyThemeProvider {
        SettingsScreen(AppConfig("", "dev"), SyzygyEnvironment.DEBUG, true, Appearance.SYSTEM, {}, {}, {}, {}, {})
    }
}
