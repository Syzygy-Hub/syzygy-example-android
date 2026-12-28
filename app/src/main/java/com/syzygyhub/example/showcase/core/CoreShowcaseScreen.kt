package com.syzygyhub.example.showcase.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.syzygyhub.example.R
import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.ShowcaseScreen
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider

/** Every public Core feature, in the order shown. */
fun coreEntries(): List<ShowcaseEntry> = serviceEntries() + appEntries()

/** One card per Core feature. */
@Composable
fun CoreShowcaseScreen(onBack: () -> Unit) {
    val entries = remember { coreEntries() }
    ShowcaseScreen(stringResource(R.string.core_title), entries, onBack)
}

@Preview(showBackground = true)
@Composable
private fun CoreShowcaseScreenPreview() {
    SyzygyThemeProvider {
        CoreShowcaseScreen(onBack = {})
    }
}
