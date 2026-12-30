package com.syzygyhub.example.showcase.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import com.syzygyhub.example.showcase.Choices
import com.syzygyhub.example.showcase.ResultText
import com.syzygyhub.ui.android.components.buttons.IconButton
import com.syzygyhub.ui.android.components.cards.CardView
import com.syzygyhub.ui.android.components.display.ListRow
import com.syzygyhub.ui.android.components.display.PageControl
import com.syzygyhub.ui.android.components.navigation.AppBar
import com.syzygyhub.ui.android.components.navigation.BackButton
import com.syzygyhub.ui.android.components.navigation.Breadcrumbs
import com.syzygyhub.ui.android.components.navigation.FloatingTabBar
import com.syzygyhub.ui.android.components.navigation.PagerView
import com.syzygyhub.ui.android.components.navigation.SideMenu
import com.syzygyhub.ui.android.components.navigation.StepIndicator
import com.syzygyhub.ui.android.components.navigation.TabBar
import com.syzygyhub.ui.android.components.navigation.TabBarItem
import com.syzygyhub.ui.android.tokens.Spacing
import com.syzygyhub.ui.android.transitions.NavigationTransitions

private val Steps = listOf("Cart", "Address", "Payment")
private val Tabs =
    listOf(
        TabBarItem("home", Icons.Filled.Home, "Home"),
        TabBarItem("search", Icons.Filled.Search, "Search"),
        TabBarItem("profile", Icons.Filled.Person, "Profile"),
    )

private enum class Transition(
    val label: String,
    val transform: () -> ContentTransform,
) {
    SLIDE("Slide", {
        NavigationTransitions.slideTransition(NavigationTransitions.HorizontalDirection.LEFT_TO_RIGHT)
    }),
    RISE("Rise", {
        NavigationTransitions.slideVerticalTransition(NavigationTransitions.VerticalDirection.BOTTOM_TO_TOP)
    }),
    CROSS_FADE("Cross-fade", NavigationTransitions::crossFadeTransition),
    SCALE("Scale", NavigationTransitions::scaleTransition),
}

@Composable
internal fun NavigationContent() {
    var step by remember { mutableIntStateOf(0) }
    var tab by remember { mutableStateOf("home") }
    var lastTapped by remember { mutableStateOf("none") }
    Choices("Next step" to { step = (step + 1) % Steps.size })
    ResultText("Step: ${Steps[step]}, tab: $tab, last tapped: $lastTapped")
    StepIndicator(steps = Steps, currentStep = step, modifier = Modifier.fillMaxWidth())
    AppBar(title = "AppBar", navigationIcon = { BackButton(onClick = { lastTapped = "Back" }) })
    Breadcrumbs(items = listOf("Shop", "Shoes", "Trainers").map { name -> name to { lastTapped = name } })
    TabBar(items = Tabs, selection = tab, onSelectionChange = { tab = it })
    FloatingTabBar(items = Tabs, selection = tab, onSelectionChange = { tab = it })
    Pages()
    Transitions()
    MenuPanel(onChosen = { lastTapped = "Side menu" })
}

@Composable
private fun Pages() {
    val pages = rememberPagerState { Steps.size }
    CardView(modifier = Modifier.fillMaxWidth()) {
        PagerView(state = pages, modifier = Modifier.height(80.dp)) { page ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("PagerView: swipe, page ${page + 1}")
            }
        }
    }
    PageControl(pageCount = Steps.size, currentPage = pages.currentPage)
}

@Composable
private fun Transitions() {
    var count by remember { mutableIntStateOf(1) }
    var transition by remember { mutableStateOf(Transition.SLIDE) }
    Choices(
        *Transition.entries
            .map { choice ->
                choice.label to {
                    count++
                    transition = choice
                }
            }.toTypedArray(),
    )
    CardView(modifier = Modifier.fillMaxWidth()) {
        AnimatedContent(targetState = count, transitionSpec = { transition.transform() }, label = "transition") {
            Text(
                "NavigationTransitions: ${transition.label}, screen $it",
                modifier = Modifier.fillMaxWidth().padding(Spacing.md),
            )
        }
    }
}

@Composable
private fun MenuPanel(onChosen: () -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    CardView(modifier = Modifier.fillMaxWidth()) {
        SideMenu(
            isOpen = isOpen,
            onClose = { isOpen = false },
            modifier = Modifier.height(160.dp).clipToBounds(),
            drawerContent = {
                ListRow(
                    title = "Choose this",
                    onClick = {
                        isOpen = false
                        onChosen()
                    },
                )
            },
        ) {
            IconButton(Icons.Filled.Menu, "Open the side menu", { isOpen = true })
        }
    }
}
