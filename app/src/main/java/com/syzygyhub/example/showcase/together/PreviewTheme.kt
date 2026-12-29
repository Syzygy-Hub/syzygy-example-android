package com.syzygyhub.example.showcase.together

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.syzygyhub.ui.android.theme.SyzygyColors
import com.syzygyhub.ui.android.theme.SyzygyTheme
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider

/** The themes of the "Theme" card's preview panel. The app's own Appearance is not changed. */
enum class PreviewTheme { SYSTEM, LIGHT, DARK, CUSTOM }

/** The custom theme: a teal brand with its own light and dark colors. */
private val TealLight =
    SyzygyTheme.default.copy(
        colors =
            SyzygyColors.default.copy(
                primary = Color(0xFF00696E),
                onPrimary = Color(0xFFFFFFFF),
                primaryMuted = Color(0xFFCCEEF0),
                background = Color(0xFFEAF6F6),
                surface = Color(0xFFFFFFFF),
            ),
    )

private val TealDark =
    SyzygyTheme.dark.copy(
        colors =
            SyzygyColors.dark.copy(
                primary = Color(0xFF6FD8DF),
                onPrimary = Color(0xFF00363A),
                primaryMuted = Color(0xFF004F54),
                background = Color(0xFF031516),
                surface = Color(0xFF0D2628),
            ),
    )

/** One provider call for every choice, so switching keeps the panel's state. */
@Composable
fun PreviewThemeProvider(
    choice: PreviewTheme,
    content: @Composable () -> Unit,
) {
    SyzygyThemeProvider(
        theme =
            when (choice) {
                PreviewTheme.LIGHT -> SyzygyTheme.default
                PreviewTheme.DARK -> SyzygyTheme.dark
                PreviewTheme.SYSTEM, PreviewTheme.CUSTOM -> null
            },
        lightTheme = TealLight.takeIf { choice == PreviewTheme.CUSTOM },
        darkTheme = TealDark.takeIf { choice == PreviewTheme.CUSTOM },
        content = content,
    )
}
