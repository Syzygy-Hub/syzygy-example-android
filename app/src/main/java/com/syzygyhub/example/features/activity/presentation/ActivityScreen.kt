package com.syzygyhub.example.features.activity.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.syzygyhub.example.R
import com.syzygyhub.foundation.primitives.time.SyzygyDateStyle
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.display.PagedList
import com.syzygyhub.ui.android.components.feedback.InlineAlert
import com.syzygyhub.ui.android.components.feedback.InlineAlertVariant
import com.syzygyhub.ui.android.components.feedback.PullToRefresh
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.dates.SyzygyDateFormatter
import com.syzygyhub.ui.android.tokens.Spacing

@Composable
fun ActivityScreen(
    viewModel: ActivityViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(R.string.activity_title),
                navigationIcon = { BackButton(onClick = onBack) },
            )
        },
    ) { innerPadding ->
        PullToRefresh(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(innerPadding),
        ) {
            ActivityList(uiState, viewModel)
        }
    }
}

@Composable
private fun ActivityList(
    uiState: ActivityUiState,
    viewModel: ActivityViewModel,
) {
    val dates = remember { SyzygyDateFormatter() }
    val pages = uiState.pages
    val now = remember(pages) { SyzygyTimestamp.now() }
    Column(modifier = Modifier.fillMaxSize()) {
        uiState.refreshError?.let { error ->
            InlineAlert(
                error.message,
                InlineAlertVariant.ERROR,
                Modifier.fillMaxWidth().padding(Spacing.md),
            )
        }
        PagedList(
            state = pages,
            loadNext = viewModel::loadNext,
            retry = viewModel::loadNext,
            // Without rows nothing scrolls by itself, and pull to refresh needs something that does.
            modifier =
                if (pages.value == null) {
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxSize()
                },
        ) { item ->
            ListRow(
                title = item.title,
                subtitle = dates.format(item.createdAt, SyzygyDateStyle.RELATIVE, now),
            )
        }
    }
}
