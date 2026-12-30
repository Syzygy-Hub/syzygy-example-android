package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.cards.CardView
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.inputs.TextInput
import com.syzygyhub.ui.android.components.inputs.ToggleSwitch
import com.syzygyhub.ui.android.components.layout.AdaptiveStack
import com.syzygyhub.ui.android.components.layout.FlowLayout
import com.syzygyhub.ui.android.components.layout.KeyboardAvoidingScrollView
import com.syzygyhub.ui.android.components.layout.LabeledDivider
import com.syzygyhub.ui.android.components.layout.LabeledDividerAlignment
import com.syzygyhub.ui.android.components.layout.SafeAreaEdge
import com.syzygyhub.ui.android.components.layout.SafeAreaWrapper
import com.syzygyhub.ui.android.components.layout.StickyHeader
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing

private const val MOST_BOXES = 12

@Composable
internal fun LayoutContent() {
    var count by remember { mutableIntStateOf(4) }
    var isNarrow by remember { mutableStateOf(true) }
    var text by remember { mutableStateOf("") }
    Choices("Add a box" to { count = if (count == MOST_BOXES) 1 else count + 1 })
    ResultText("Boxes: $count, AdaptiveStack: ${if (isNarrow) "a column" else "a row"}")
    LabeledDivider("FlowLayout wraps")
    FlowLayout { repeat(count) { Box("Box ${it + 1}") } }
    LabeledDivider("AdaptiveStack", alignment = LabeledDividerAlignment.LEADING)
    ToggleSwitch(label = "Narrower than the breakpoint", checked = isNarrow, onCheckedChange = { isNarrow = it })
    AdaptiveStack(breakpoint = if (isNarrow) 2_000.dp else 1.dp) {
        Box("First")
        Box("Second")
    }
    LabeledDivider("StickyHeader stays on top", alignment = LabeledDividerAlignment.TRAILING)
    CardView(modifier = Modifier.fillMaxWidth()) {
        StickyHeader(
            modifier = Modifier.height(180.dp),
            header = {
                Text(
                    "Header",
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(syzygyTheme().colors.primaryMuted)
                            .padding(Spacing.md),
                )
            },
        ) {
            Column { repeat(10) { ListRow(title = "Row ${it + 1}") } }
        }
    }
    LabeledDivider("KeyboardAvoidingScrollView")
    KeyboardAvoidingScrollView(modifier = Modifier.height(100.dp)) {
        TextInput("Stays above the keyboard", text, { text = it }, Modifier.fillMaxWidth())
    }
    LabeledDivider("SafeAreaWrapper")
    SafeAreaWrapper(edges = setOf(SafeAreaEdge.START, SafeAreaEdge.END)) {
        Text("Keeps clear of the sides only")
    }
}

@Composable
private fun Box(name: String) {
    Text(name, modifier = Modifier.background(syzygyTheme().colors.primaryMuted).padding(Spacing.sm))
}
