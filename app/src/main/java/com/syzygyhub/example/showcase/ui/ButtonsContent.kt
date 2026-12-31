package com.syzygyhub.example.showcase.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.buttons.AppFloatingActionButton
import com.syzygyhub.ui.android.components.buttons.DestructiveButton
import com.syzygyhub.ui.android.components.buttons.GhostButton
import com.syzygyhub.ui.android.components.buttons.IconButton
import com.syzygyhub.ui.android.components.buttons.PrimaryButton
import com.syzygyhub.ui.android.components.buttons.SecondaryButton
import com.syzygyhub.ui.android.components.inputs.ToggleSwitch
import com.syzygyhub.ui.android.components.layout.FlowLayout

@Composable
internal fun ButtonsContent() {
    var lastTapped by remember { mutableStateOf("none") }
    var isEnabled by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    FlowLayout {
        PrimaryButton("Primary", { lastTapped = "Primary" }, enabled = isEnabled, isLoading = isLoading)
        SecondaryButton("Secondary", { lastTapped = "Secondary" }, enabled = isEnabled)
        GhostButton("Ghost", { lastTapped = "Ghost" }, enabled = isEnabled)
        DestructiveButton("Destructive", { lastTapped = "Destructive" }, enabled = isEnabled)
        IconButton(Icons.Filled.Favorite, "Icon button", { lastTapped = "Icon" }, enabled = isEnabled)
        AppFloatingActionButton(Icons.Filled.Add, "Floating button", { lastTapped = "Floating" })
    }
    ResultText("Last tapped: $lastTapped")
    ToggleSwitch(label = "Enabled", checked = isEnabled, onCheckedChange = { isEnabled = it })
    ToggleSwitch(label = "Primary is loading", checked = isLoading, onCheckedChange = { isLoading = it })
}
