package com.syzygyhub.example.showcase

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.syzygyhub.example.R
import com.syzygyhub.ui.android.components.display.DividerLine
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider

/** One page per Syzygy library, after the page that uses them together. */
enum class ShowcasePage(
    @param:StringRes val title: Int,
) {
    TOGETHER(R.string.together_title),
    FOUNDATION(R.string.foundation_title),
    CORE(R.string.core_title),
    SERVICES(R.string.services_title),
    UI(R.string.ui_title),
    AI(R.string.ai_title),
}

@Composable
fun ShowcaseListScreen(
    onOpen: (ShowcasePage) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.showcase_title),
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
            ShowcasePage.entries.forEach { page ->
                ListRow(title = stringResource(page.title), onClick = { onOpen(page) })
                DividerLine()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ShowcaseListScreenPreview() {
    SyzygyThemeProvider {
        ShowcaseListScreen(onOpen = {}, onBack = {})
    }
}
