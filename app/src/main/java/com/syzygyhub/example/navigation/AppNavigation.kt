package com.syzygyhub.example.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.syzygyhub.core.di.Container
import com.syzygyhub.core.eventbus.EventBus
import com.syzygyhub.core.navigation.Route
import com.syzygyhub.example.config.AppConfig
import com.syzygyhub.example.demo.DemoAccount
import com.syzygyhub.example.demo.DemoFrame
import com.syzygyhub.example.di.AppHost
import com.syzygyhub.example.features.activity.domain.ActivityRepositoryProtocol
import com.syzygyhub.example.features.activity.presentation.ActivityScreen
import com.syzygyhub.example.features.activity.presentation.ActivityViewModel
import com.syzygyhub.example.features.auth.domain.AuthRepositoryProtocol
import com.syzygyhub.example.features.auth.domain.Session
import com.syzygyhub.example.features.auth.presentation.LoginScreen
import com.syzygyhub.example.features.auth.presentation.LoginViewModel
import com.syzygyhub.example.features.home.domain.ProfileRepositoryProtocol
import com.syzygyhub.example.features.home.presentation.HomeScreen
import com.syzygyhub.example.features.home.presentation.HomeViewModel
import com.syzygyhub.example.features.settings.presentation.SettingsScreen
import com.syzygyhub.example.showcase.ShowcaseListScreen
import com.syzygyhub.example.showcase.ShowcasePage
import com.syzygyhub.example.showcase.ai.AiShowcaseScreen
import com.syzygyhub.example.showcase.core.CoreShowcaseScreen
import com.syzygyhub.example.showcase.foundation.FoundationShowcaseScreen
import com.syzygyhub.example.showcase.services.ServicesShowcaseScreen
import com.syzygyhub.example.showcase.together.TogetherScreen
import com.syzygyhub.example.showcase.together.TogetherViewModel
import com.syzygyhub.example.showcase.ui.UiShowcaseScreen
import com.syzygyhub.ui.android.components.feedback.LoadingView

/** What the screens need, taken from the container once. */
private class Dependencies(
    val config: AppConfig,
    val navigator: Navigator,
    val gate: SessionGate,
    val screens: ScreenStore,
    val auth: AuthRepositoryProtocol,
    val profiles: ProfileRepositoryProtocol,
    val activity: ActivityRepositoryProtocol,
    val eventBus: EventBus,
)

private suspend fun Container.dependencies() =
    Dependencies(
        resolve(AppConfig::class),
        resolve(Navigator::class),
        resolve(SessionGate::class),
        resolve(ScreenStore::class),
        resolve(AuthRepositoryProtocol::class),
        resolve(ProfileRepositoryProtocol::class),
        resolve(ActivityRepositoryProtocol::class),
        resolve(EventBus::class),
    )

/** The navigation shell: shows the screen of the current route and handles the back button. */
@Composable
fun AppNavigation(host: AppHost) {
    val current by host.module.collectAsStateWithLifecycle()
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val module = current ?: return@Surface LoadingView()
        // A new module means new dependencies, so nothing of the old screens is kept.
        key(module) {
            val dependencies by produceState<Dependencies?>(null) { value = module.container.dependencies() }
            DemoFrame(module.isDemoMode) {
                dependencies?.let { Shell(host, module.isDemoMode, it) } ?: LoadingView()
            }
        }
    }
}

@Composable
private fun Shell(
    host: AppHost,
    isDemoMode: Boolean,
    dependencies: Dependencies,
) {
    val navigator = dependencies.navigator
    val destination by navigator.destination.collectAsStateWithLifecycle()
    val session by dependencies.gate.session.collectAsStateWithLifecycle()
    BackHandler(enabled = destination.depth > 1) { navigator.back() }

    when (destination.route.path) {
        Routes.START.path -> StartScreen(session, isDemoMode, dependencies)
        Routes.ACTIVITY.path ->
            ActivityScreen(
                viewModel = viewModel(dependencies.screens) { ActivityViewModel(dependencies.activity) },
                onBack = navigator::back,
            )
        Routes.SETTINGS.path -> {
            val appearance by host.appearance.current.collectAsStateWithLifecycle()
            SettingsScreen(
                config = dependencies.config,
                isDemoMode = isDemoMode,
                appearance = appearance,
                onDemoModeChanged = { host.setDemoMode(it) },
                onAppearanceChanged = host.appearance::select,
                onBack = navigator::back,
                onSignOut = dependencies.auth::logout.takeIf { session == Session.SIGNED_IN },
            )
        }
        Routes.SHOWCASE.path ->
            ShowcaseListScreen(
                onOpen = { navigator.go(Routes.showcase(it)) },
                onBack = navigator::back,
            )
        else -> ShowcaseRoute(destination.route, dependencies)
    }
}

/** The first screen depends on the session. */
@Composable
private fun StartScreen(
    session: Session,
    isDemoMode: Boolean,
    dependencies: Dependencies,
) {
    val navigator = dependencies.navigator
    when (session) {
        Session.LOADING -> LoadingView()
        Session.SIGNED_OUT ->
            LoginScreen(
                viewModel =
                    viewModel(dependencies.screens) {
                        LoginViewModel(dependencies.auth, DemoAccount().takeIf { isDemoMode })
                    },
                onOpenSettings = { navigator.go(Routes.SETTINGS) },
            )
        Session.SIGNED_IN ->
            HomeScreen(
                viewModel = viewModel(dependencies.screens) { HomeViewModel(dependencies.profiles) },
                onOpenActivity = { navigator.go(Routes.ACTIVITY) },
                onOpenShowcase = { navigator.go(Routes.SHOWCASE) },
                onOpenSettings = { navigator.go(Routes.SETTINGS) },
            )
    }
}

@Composable
private fun ShowcaseRoute(
    route: Route,
    dependencies: Dependencies,
) {
    val onBack = dependencies.navigator::back
    when (ShowcasePage.entries.first { Routes.showcase(it).path == route.path }) {
        ShowcasePage.TOGETHER ->
            TogetherScreen(
                viewModel = viewModel(dependencies.screens) { TogetherViewModel(dependencies.eventBus) },
                onBack = onBack,
            )
        ShowcasePage.FOUNDATION -> FoundationShowcaseScreen(onBack)
        ShowcasePage.CORE -> CoreShowcaseScreen(onBack)
        ShowcasePage.SERVICES -> ServicesShowcaseScreen(onBack)
        ShowcasePage.UI -> UiShowcaseScreen(onBack)
        ShowcasePage.AI -> AiShowcaseScreen(onBack)
    }
}
