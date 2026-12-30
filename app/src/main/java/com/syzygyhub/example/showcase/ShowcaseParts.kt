package com.syzygyhub.example.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.layout.FlowLayout
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing

/** The tag of every [ResultText], for tests. */
internal const val RESULT_TAG = "showcase-result"

/** A row of buttons that wraps. */
@Composable
internal fun Choices(vararg choices: Pair<String, () -> Unit>) {
    FlowLayout {
        choices.forEach { (label, run) -> SecondaryButton(text = label, onClick = run) }
    }
}

/** What a control led to. */
@Composable
internal fun ResultText(text: String) {
    val theme = syzygyTheme()
    Text(
        text = text,
        color = theme.colors.textPrimary,
        style = MaterialTheme.typography.bodyLarge,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(theme.colors.surface, RoundedCornerShape(theme.radius.md))
                .padding(Spacing.sm)
                .testTag(RESULT_TAG)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
