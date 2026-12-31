package com.syzygyhub.example.showcase.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.badges.Badge
import com.syzygyhub.ui.android.components.badges.BadgeVariant
import com.syzygyhub.ui.android.components.cards.CardView
import com.syzygyhub.ui.android.components.display.Accordion
import com.syzygyhub.ui.android.components.display.AccordionSection
import com.syzygyhub.ui.android.components.display.Avatar
import com.syzygyhub.ui.android.components.display.AvatarGroup
import com.syzygyhub.ui.android.components.display.AvatarSize
import com.syzygyhub.ui.android.components.display.Chip
import com.syzygyhub.ui.android.components.display.ColorSwatch
import com.syzygyhub.ui.android.components.display.ColorSwatchShape
import com.syzygyhub.ui.android.components.display.CountBadge
import com.syzygyhub.ui.android.components.display.DividerLine
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.display.SectionHeader
import com.syzygyhub.ui.android.components.display.StarRatingView
import com.syzygyhub.ui.android.components.display.StatsCard
import com.syzygyhub.ui.android.components.display.Timeline
import com.syzygyhub.ui.android.components.display.TimelineItem
import com.syzygyhub.ui.android.components.display.TimelineItemAlignment
import com.syzygyhub.ui.android.components.display.Trend
import com.syzygyhub.ui.android.components.layout.FlowLayout
import com.syzygyhub.ui.android.theme.syzygyTheme
import com.syzygyhub.ui.android.tokens.Spacing

private val Languages = listOf("Swift", "Kotlin", "Dart")

@Composable
internal fun DisplayContent() {
    var unread by remember { mutableIntStateOf(3) }
    var rating by remember { mutableIntStateOf(3) }
    Choices("Add unread messages" to { unread += 40 })
    ResultText("Unread: $unread, rating: $rating")
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CountBadge(count = unread)
        CountBadge()
    }
    StarRatingView(rating = rating, onRatingChanged = { rating = it })
    People()
    Labels()
    Statistics()
    Lists()
}

@Composable
private fun People() {
    FlowLayout {
        AvatarSize.entries.forEach { size -> Avatar(initials = "AS", size = size) }
        AvatarGroup(avatars = listOf("AB", "CD", "EF", "GH", "IJ"), max = 3)
    }
}

@Composable
private fun Labels() {
    var chips by remember { mutableStateOf(Languages) }
    var selected by remember { mutableIntStateOf(0) }
    FlowLayout {
        BadgeVariant.entries.forEach { Badge(it.name.lowercase().replaceFirstChar(Char::uppercase), it) }
    }
    SectionHeader("SectionHeader", actionLabel = "Reset the chips", onActionClick = { chips = Languages })
    FlowLayout {
        Chip("Chip")
        chips.forEach { chip -> Chip(chip, onRemove = { chips = chips - chip }) }
    }
    val colors = syzygyTheme().colors
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        listOf(colors.primary, colors.success, colors.warning).forEachIndexed { index, color ->
            ColorSwatch(
                color = color,
                label = "Color ${index + 1}",
                shape = if (index == 1) ColorSwatchShape.SQUARE else ColorSwatchShape.CIRCLE,
                isSelected = selected == index,
                modifier =
                    Modifier
                        .selectable(selected == index, role = Role.RadioButton) { selected = index }
                        .padding(Spacing.sm),
            )
        }
    }
}

@Composable
private fun Statistics() {
    FlowLayout {
        StatsCard(label = "Sales", value = "1,204", trend = Trend.UP, trendValue = "12%")
        StatsCard(label = "Returns", value = "31", trend = Trend.DOWN, trendValue = "4%")
        StatsCard(label = "Stock", value = "88", trend = Trend.NEUTRAL, trendValue = "0%")
    }
}

@Composable
private fun Lists() {
    CardView(modifier = Modifier.fillMaxWidth()) {
        Text("CardView", modifier = Modifier.padding(Spacing.md))
    }
    ListRow(
        title = "ListRow",
        subtitle = "With an icon and a badge",
        icon = Icons.Filled.Star,
        trailing = { Badge("New", BadgeVariant.PRIMARY) },
    )
    DividerLine()
    Accordion(
        sections =
            listOf(
                AccordionSection("Accordion: first section") { Text("The first section's text") },
                AccordionSection("Accordion: second section") { Text("The second section's text") },
            ),
        initiallyOpenIndices = setOf(0),
    )
    val steps =
        listOf(
            TimelineItem("Ordered", subtitle = "Paid by card", timestamp = "09:00"),
            TimelineItem("Shipped", timestamp = "12:30", icon = Icons.Filled.ShoppingCart),
        )
    TimelineItemAlignment.entries.forEach { Timeline(items = steps, alignment = it) }
}
