package com.syzygyhub.example.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.syzygyhub.example.R
import com.syzygyhub.ui.android.components.badges.Badge
import com.syzygyhub.ui.android.components.badges.BadgeVariant
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing

/** Shows the "Demo" badge in a strip of its own above [content], so it never covers a control. */
@Composable
fun DemoFrame(
    isDemoMode: Boolean,
    content: @Composable () -> Unit,
) {
    if (!isDemoMode) return content()

    val label = stringResource(R.string.demo_badge_label)
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    Column(modifier = Modifier.fillMaxSize().background(syzygyTheme().colors.background)) {
        Box(
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(top).padding(vertical = Spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Badge(
                text = stringResource(R.string.demo_badge),
                variant = BadgeVariant.WARNING,
                modifier = Modifier.clearAndSetSemantics { contentDescription = label },
            )
        }
        // The strip already keeps clear of the status bar.
        Box(modifier = Modifier.weight(1f).consumeWindowInsets(top)) { content() }
    }
}
