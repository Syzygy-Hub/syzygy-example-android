package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.feedback.AppSnackbar
import com.syzygyhub.ui.android.components.feedback.CircularProgress
import com.syzygyhub.ui.android.components.feedback.EmptyStateView
import com.syzygyhub.ui.android.components.feedback.InlineAlert
import com.syzygyhub.ui.android.components.feedback.InlineAlertVariant
import com.syzygyhub.ui.android.components.feedback.LoadingView
import com.syzygyhub.ui.android.components.feedback.ProgressBar
import com.syzygyhub.ui.android.components.feedback.PullToRefresh
import com.syzygyhub.ui.android.components.feedback.SkeletonShape
import com.syzygyhub.ui.android.components.feedback.SkeletonView
import com.syzygyhub.ui.android.components.feedback.ToastVariant
import com.syzygyhub.ui.android.components.feedback.ToastView
import com.syzygyhub.ui.android.tokens.Spacing
import kotlinx.coroutines.delay

private const val REFRESH_MS = 800L

@Composable
internal fun FeedbackContent() {
    var progress by remember { mutableFloatStateOf(0.25f) }
    var lastAction by remember { mutableStateOf("none") }
    var refreshes by remember { mutableIntStateOf(0) }
    Choices("Add progress" to { progress = if (progress >= 1f) 0f else progress + 0.25f })
    ResultText("Progress: ${(progress * 100).toInt()}%, last action: $lastAction, refreshes: $refreshes")
    ProgressBar(progress = progress, modifier = Modifier.fillMaxWidth())
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgress(progress = progress)
        CircularProgress()
    }
    LoadingView(message = "LoadingView")
    Messages()
    Placeholder(onAdd = { lastAction = "add" })
    RefreshPanel(onRefreshed = { refreshes++ })
}

@Composable
private fun Messages() {
    var toast by remember { mutableStateOf(ToastVariant.SUCCESS) }
    var showsSnackbar by remember { mutableStateOf(false) }
    ToastView(message = "ToastView: ${toast.name.lowercase()}", variant = toast)
    Choices(
        "Next toast style" to { toast = ToastVariant.entries[(toast.ordinal + 1) % ToastVariant.entries.size] },
        "Show the snackbar" to { showsSnackbar = true },
    )
    AppSnackbar(message = "AppSnackbar", isVisible = showsSnackbar, onDismiss = { showsSnackbar = false })
    InlineAlertVariant.entries.forEach { variant ->
        InlineAlert("InlineAlert: ${variant.name.lowercase()}", variant, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Placeholder(onAdd: () -> Unit) {
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = "SkeletonView, a placeholder while loading" },
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonView(width = 44.dp, height = 44.dp, shape = SkeletonShape.CIRCLE)
        SkeletonView(width = 160.dp, shape = SkeletonShape.RECTANGLE)
    }
    EmptyStateView(
        icon = Icons.Filled.Email,
        title = "EmptyStateView",
        subtitle = "With an action.",
        ctaLabel = "Add something",
        onCtaClick = onAdd,
    )
}

@Composable
private fun RefreshPanel(onRefreshed: () -> Unit) {
    var isRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(REFRESH_MS)
            onRefreshed()
            isRefreshing = false
        }
    }
    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = { isRefreshing = true },
        modifier = Modifier.height(140.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
        ) {
            Text("PullToRefresh: pull this panel down")
        }
    }
}
