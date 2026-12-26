package com.syzygyhub.example.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.syzygyhub.ui.android.theme.SyzygyColors
import com.syzygyhub.ui.android.theme.SyzygyTheme
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeChoice { SYSTEM, LIGHT, DARK, CUSTOM }

/** The chosen theme, kept while the app process lives. */
class ThemeSettings {
    private val state = MutableStateFlow(ThemeChoice.SYSTEM)
    val choice: StateFlow<ThemeChoice> = state.asStateFlow()

    fun select(choice: ThemeChoice) {
        state.value = choice
    }
}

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

/** Whether [choice] shows dark colors right now. */
@Composable
fun isDark(choice: ThemeChoice): Boolean =
    when (choice) {
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
        ThemeChoice.SYSTEM, ThemeChoice.CUSTOM -> isSystemInDarkTheme()
    }

/** One provider call for every choice, so switching keeps the screen's state. */
@Composable
fun AppTheme(
    choice: ThemeChoice,
    content: @Composable () -> Unit,
) {
    SyzygyThemeProvider(
        theme =
            when (choice) {
                ThemeChoice.LIGHT -> SyzygyTheme.default
                ThemeChoice.DARK -> SyzygyTheme.dark
                ThemeChoice.SYSTEM, ThemeChoice.CUSTOM -> null
            },
        lightTheme = TealLight.takeIf { choice == ThemeChoice.CUSTOM },
        darkTheme = TealDark.takeIf { choice == ThemeChoice.CUSTOM },
        content = content,
    )
}
