package com.syzygyhub.example.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.syzygyhub.example.R
import com.syzygyhub.example.showcase.ai.aiItems
import com.syzygyhub.example.showcase.core.coreItems
import com.syzygyhub.example.showcase.foundation.foundationItems
import com.syzygyhub.example.showcase.services.servicesItems
import com.syzygyhub.example.showcase.together.togetherItems
import com.syzygyhub.example.showcase.ui.uiItems
import com.syzygyhub.ui.android.components.display.DividerLine
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import com.syzygyhub.ui.android.tokens.Spacing

/**
 * The parts of the showcase: a mix of libraries, then one page per library.
 *
 * @property items Everything the page shows, in order. A new entry is added to its layer's list.
 */
enum class ShowcasePage(
    val title: String,
    val items: List<ShowcaseItem>,
) {
    TOGETHER("Together", togetherItems),
    FOUNDATION("Foundation", foundationItems),
    CORE("Core", coreItems),
    SERVICES("Services", servicesItems),
    UI("UI", uiItems),
    AI("AI", aiItems),
}

/** The list of showcase pages. */
@Composable
fun ShowcaseScreen(
    onOpen: (ShowcasePage) -> Unit,
    onBack: () -> Unit,
) {
    ShowcaseFrame(stringResource(R.string.showcase_title), onBack) {
        ShowcasePage.entries.forEach { page ->
            ListRow(title = page.title, onClick = { onOpen(page) })
            DividerLine()
        }
    }
}

/** The entries of one page. */
@Composable
fun ShowcasePageScreen(
    page: ShowcasePage,
    onOpen: (ShowcaseItem) -> Unit,
    onBack: () -> Unit,
) {
    ShowcaseFrame(page.title, onBack) {
        page.items.forEach { item ->
            ListRow(title = item.title, subtitle = item.detail, onClick = { onOpen(item) })
            DividerLine()
        }
    }
}

/** One entry. */
@Composable
fun ShowcaseItemScreen(
    item: ShowcaseItem,
    onBack: () -> Unit,
) {
    ShowcaseFrame(item.title, onBack) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(item.detail, style = MaterialTheme.typography.bodyMedium)
            item.content()
        }
    }
}

/** The bar and the scrolling column of every showcase screen. */
@Composable
private fun ShowcaseFrame(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = { AppBar(title = title, navigationIcon = { BackButton(onClick = onBack) }) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
        ) {
            content()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ShowcaseScreenPreview() {
    SyzygyThemeProvider {
        ShowcaseScreen(onOpen = {}, onBack = {})
    }
}
