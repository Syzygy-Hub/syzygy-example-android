package com.syzygyhub.example.showcase.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.syzygyhub.example.R
import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.ShowcaseScreen
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider

/** Every public Foundation feature, in the order shown. */
fun foundationEntries(): List<ShowcaseEntry> = valueEntries() + contractEntries()

/** One card per Foundation feature. Testing-support mocks are left out: they are for tests only. */
@Composable
fun FoundationShowcaseScreen(onBack: () -> Unit) {
    val entries = remember { foundationEntries() }
    ShowcaseScreen(stringResource(R.string.foundation_title), entries, onBack)
}

@Preview(showBackground = true)
@Composable
private fun FoundationShowcaseScreenPreview() {
    SyzygyThemeProvider {
        FoundationShowcaseScreen(onBack = {})
    }
}
