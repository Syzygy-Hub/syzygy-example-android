package com.syzygyhub.example.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.syzygyhub.core.eventbus.EventBus
import com.syzygyhub.example.config.AppConfig
import com.syzygyhub.example.di.AppModule
import com.syzygyhub.example.features.auth.domain.AuthRepositoryProtocol
import com.syzygyhub.example.features.auth.domain.Session
import com.syzygyhub.example.features.auth.presentation.LoginScreen
import com.syzygyhub.example.features.auth.presentation.LoginViewModel
import com.syzygyhub.example.features.features.presentation.FeaturesScreen
import com.syzygyhub.example.features.features.presentation.FeaturesViewModel
import com.syzygyhub.example.features.home.presentation.HomeScreen
import com.syzygyhub.example.features.settings.SettingsScreen
import com.syzygyhub.example.showcase.FoundationShowcaseScreen
import com.syzygyhub.example.showcase.ai.AiShowcaseScreen
import com.syzygyhub.example.showcase.core.CoreShowcaseScreen
import com.syzygyhub.example.showcase.services.ServicesShowcaseScreen
import com.syzygyhub.example.showcase.ui.UiShowcaseScreen
import com.syzygyhub.ui.android.components.feedback.LoadingView
import kotlinx.coroutines.launch

private data class Dependencies(
    val auth: AuthRepositoryProtocol,
    val config: AppConfig,
    val eventBus: EventBus,
)

private enum class Destination { HOME, SETTINGS, FEATURES, FOUNDATION, CORE, SERVICES, UI, AI }

/** Shows the screen that matches the auth state. */
@Composable
fun AppNavigation(appModule: AppModule) {
    val dependencies by produceState<Dependencies?>(null, appModule) {
        value =
            Dependencies(
                appModule.container.resolve(AuthRepositoryProtocol::class),
                appModule.container.resolve(AppConfig::class),
                appModule.container.resolve(EventBus::class),
            )
    }
    val resolved = dependencies ?: return LoadingView()
    val session by resolved.auth.session.collectAsStateWithLifecycle()

    when (session) {
        Session.LOADING -> LoadingView()
        Session.SIGNED_OUT -> {
            val loginViewModel = viewModel { LoginViewModel(resolved.auth) }
            LoginScreen(loginViewModel)
        }
        Session.SIGNED_IN -> SignedInContent(appModule, resolved)
    }
}

@Composable
private fun SignedInContent(
    appModule: AppModule,
    dependencies: Dependencies,
) {
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    val scope = rememberCoroutineScope()
    val goHome = { destination = Destination.HOME }

    if (destination != Destination.HOME) BackHandler(onBack = goHome)

    when (destination) {
        Destination.HOME ->
            HomeScreen(
                onOpenFeatures = { destination = Destination.FEATURES },
                onOpenSettings = { destination = Destination.SETTINGS },
                onOpenFoundation = { destination = Destination.FOUNDATION },
                onOpenCore = { destination = Destination.CORE },
                onOpenServices = { destination = Destination.SERVICES },
                onOpenUi = { destination = Destination.UI },
                onOpenAi = { destination = Destination.AI },
            )
        Destination.SETTINGS ->
            SettingsScreen(
                config = dependencies.config,
                isDemoMode = dependencies.auth.isDemoMode,
                onBack = goHome,
                onLogout = { scope.launch { dependencies.auth.logout() } },
            )
        Destination.FEATURES ->
            FeaturesScreen(
                viewModel = viewModel { FeaturesViewModel(dependencies.eventBus) },
                themeSettings = appModule.themeSettings,
                onBack = goHome,
            )
        Destination.FOUNDATION -> FoundationShowcaseScreen(onBack = goHome)
        Destination.CORE -> CoreShowcaseScreen(onBack = goHome)
        Destination.SERVICES -> ServicesShowcaseScreen(onBack = goHome)
        Destination.UI -> UiShowcaseScreen(onBack = goHome)
        Destination.AI -> AiShowcaseScreen(onBack = goHome)
    }
}
