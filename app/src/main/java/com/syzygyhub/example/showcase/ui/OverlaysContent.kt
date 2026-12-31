package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.buttons.IconButton
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.feedback.ConfirmDialog
import com.syzygyhub.ui.android.components.overlay.ActionSheet
import com.syzygyhub.ui.android.components.overlay.ActionSheetAction
import com.syzygyhub.ui.android.components.overlay.BottomSheet
import com.syzygyhub.ui.android.components.overlay.ModalDialog
import com.syzygyhub.ui.android.components.overlay.Popover
import com.syzygyhub.ui.android.components.overlay.Tooltip
import com.syzygyhub.ui.android.tokens.Spacing

private enum class Overlay(val label: String) {
    DIALOG("Dialog"),
    CONFIRM("Confirm"),
    SHEET("Bottom sheet"),
    ACTIONS("Action sheet"),
    POPOVER("Popover"),
}

/** Each overlay closes with a button, a tap outside or the back button. */
@Composable
internal fun OverlaysContent() {
    var open by remember { mutableStateOf<Overlay?>(null) }
    var result by remember { mutableStateOf("Nothing opened yet") }
    val close = { open = null }
    Choices(
        *Overlay.entries
            .map { overlay ->
                overlay.label to {
                    open = overlay
                    result = "${overlay.label}: opened"
                }
            }.toTypedArray(),
    )
    ResultText(result)
    when (open) {
        Overlay.DIALOG -> ModalDialog(onDismissRequest = close) { Panel("ModalDialog", close) }
        Overlay.CONFIRM ->
            ConfirmDialog(
                title = "Delete the draft?",
                message = "This is only a demo.",
                confirmLabel = "Delete",
                isDestructive = true,
                onConfirm = {
                    result = "Confirm: confirmed"
                    close()
                },
                onCancel = close,
            )
        Overlay.SHEET -> BottomSheet(onDismissRequest = close) { Panel("BottomSheet", close) }
        Overlay.ACTIONS ->
            ActionSheet(
                actions =
                    listOf(
                        ActionSheetAction("Share") { result = "Action sheet: share" },
                        ActionSheetAction("Delete", isDestructive = true) { result = "Action sheet: delete" },
                    ),
                onDismissRequest = close,
            )
        Overlay.POPOVER, null -> Unit
    }
    Box {
        Tooltip(text = "Tooltip: a short hint") {
            IconButton(
                Icons.Filled.Info,
                "Touch and hold for a tooltip",
                { result = "Touch and hold the icon instead" }
            )
        }
        Popover(isVisible = open == Overlay.POPOVER, onDismissRequest = close) { Panel("Popover", close) }
    }
}

@Composable
private fun Panel(
    name: String,
    onClose: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text(name)
        PrimaryButton(text = "Close", onClick = onClose)
    }
}
