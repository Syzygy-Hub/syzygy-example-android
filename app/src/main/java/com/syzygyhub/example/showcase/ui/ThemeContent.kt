package com.syzygyhub.example.showcase.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.display.ColorSwatch
import com.syzygyhub.ui.android.components.display.SectionHeader
import com.syzygyhub.ui.android.theme.LocalSyzygyTheme
import com.syzygyhub.ui.android.theme.SyzygyAnimation
import com.syzygyhub.ui.android.theme.SyzygyColors
import com.syzygyhub.ui.android.theme.SyzygyElevation
import com.syzygyhub.ui.android.theme.SyzygyRadius
import com.syzygyhub.ui.android.theme.SyzygySpacing
import com.syzygyhub.ui.android.theme.SyzygyStrings
import com.syzygyhub.ui.android.theme.SyzygyTheme
import com.syzygyhub.ui.android.theme.SyzygyThemeProvider
import com.syzygyhub.ui.android.theme.SyzygyTypography
import com.syzygyhub.ui.android.tokens.Animation
import com.syzygyhub.ui.android.tokens.AppTypography.largeTitle
import com.syzygyhub.ui.android.tokens.BorderWidth
import com.syzygyhub.ui.android.tokens.Colors.success
import com.syzygyhub.ui.android.tokens.Elevation
import com.syzygyhub.ui.android.tokens.IconSize
import com.syzygyhub.ui.android.tokens.Opacity
import com.syzygyhub.ui.android.tokens.Radius
import com.syzygyhub.ui.android.tokens.Spacing

/** Every part of a theme can be replaced on its own. */
private val CustomTheme =
    SyzygyTheme(
        colors = SyzygyColors.default.copy(primary = Color(0xFF00696E), primaryMuted = Color(0xFFCCEEF0)),
        radius = SyzygyRadius.sharp,
        typography = SyzygyTypography.default.let { it.copy(title = it.title.copy(fontWeight = FontWeight.Black)) },
        spacing = SyzygySpacing.default.copy(md = 20.dp),
        elevation = SyzygyElevation.default.copy(md = 12.dp),
        animation = SyzygyAnimation(durationSlow = 1_500),
        strings = SyzygyStrings(retry = "Once more"),
    )

private enum class Choice(
    val label: String,
    val theme: SyzygyTheme,
) {
    LIGHT("Light", SyzygyTheme.default),
    DARK("Dark", SyzygyTheme.dark),
    HIGH_CONTRAST("High contrast", SyzygyTheme.highContrast),
    CUSTOM("Custom", CustomTheme),
}

@Composable
internal fun ThemeContent() {
    var choice by remember { mutableStateOf<Choice?>(null) }
    Choices(*Choice.entries.map { it.label to { choice = it } }.toTypedArray())
    ResultText("Panel theme: ${choice?.label ?: "the app's own"}")
    SyzygyThemeProvider(theme = choice?.theme ?: LocalSyzygyTheme.current) { ThemePanel() }
    FixedTokens()
}

@Composable
private fun ThemePanel() {
    val theme = LocalSyzygyTheme.current
    var isWide by remember { mutableStateOf(false) }
    val width by animateDpAsState(
        targetValue = if (isWide) 240.dp else 80.dp,
        animationSpec = tween(theme.animation.durationSlow),
        label = "width",
    )
    Surface(
        color = theme.colors.background,
        contentColor = theme.colors.textPrimary,
        shape = RoundedCornerShape(theme.radius.lg),
        border = BorderStroke(BorderWidth.regular, theme.colors.primary),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.md),
        ) {
            Text("Title", style = theme.typography.title)
            Text("Body text", style = theme.typography.body)
            Text("Caption", style = theme.typography.caption, color = theme.colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
                with(theme.colors) { listOf(primary, success, warning, destructive) }.forEach { ColorSwatch(it) }
            }
            Choices("Animate" to { isWide = !isWide })
            Surface(
                modifier = Modifier.width(width).height(44.dp),
                color = theme.colors.primaryMuted,
                shape = RoundedCornerShape(theme.radius.md),
                shadowElevation = theme.elevation.md,
            ) {}
            Text("The word for retry: ${theme.strings.retry}")
        }
    }
}

/** The fixed token values, for use where no theme is at hand. */
@Composable
private fun FixedTokens() {
    SectionHeader("Fixed tokens")
    Text("AppTypography: large title", style = MaterialTheme.typography.largeTitle)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(IconSize.lg),
            tint = MaterialTheme.colorScheme.success,
        )
        Text("IconSize and Colors")
    }
    Text("Opacity: secondary", modifier = Modifier.alpha(Opacity.secondary))
    Surface(shape = RoundedCornerShape(Radius.md), shadowElevation = Elevation.md) {
        Box(
            Modifier
                .background(MaterialTheme.colorScheme.surface)
                .border(BorderWidth.thick, MaterialTheme.colorScheme.outline, RoundedCornerShape(Radius.md))
                .padding(Spacing.md),
        ) {
            Text("BorderWidth, Radius, Elevation and Spacing")
        }
    }
    Text("Animation: normal is ${Animation.Duration.normal} ms")
}
