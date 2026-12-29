package com.syzygyhub.example.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.syzygy.services.networking.NetworkError
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.BASE
import com.syzygyhub.example.DEMO_EMAIL
import com.syzygyhub.example.DEMO_PASSWORD
import com.syzygyhub.example.FakeAiTransport
import com.syzygyhub.example.FakeTransport
import com.syzygyhub.example.RecordingStorage
import com.syzygyhub.example.await
import com.syzygyhub.example.fakePlatform
import com.syzygyhub.example.features.activity.domain.ActivityRepositoryProtocol
import com.syzygyhub.example.features.assistant.data.AssistantConfiguration
import com.syzygyhub.example.features.assistant.domain.AiSettings
import com.syzygyhub.example.features.assistant.domain.AssistantProvider
import com.syzygyhub.example.features.assistant.domain.SetThemeTool
import com.syzygyhub.example.features.assistant.presentation.AssistantViewModel
import com.syzygyhub.example.features.auth.domain.AuthRepositoryProtocol
import com.syzygyhub.example.features.auth.domain.LoginError
import com.syzygyhub.example.features.auth.domain.Session
import com.syzygyhub.example.features.home.domain.ProfileRepositoryProtocol
import com.syzygyhub.example.navigation.Navigator
import com.syzygyhub.example.navigation.Routes
import com.syzygyhub.example.navigation.ScreenStore
import com.syzygyhub.example.navigation.SessionGate
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.primitives.pagination.PaginationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.isActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val ACCESS_TOKEN = StorageKey.string("auth.access_token")
private val DEMO_MODE = StorageKey.boolean("demo_mode")

/** Demo mode, sign-in and sign-out through the app's real wiring. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppHostTest {
    private val log = mutableListOf<String>()
    private val storage = RecordingStorage("plain", log)
    private val demoStorage = RecordingStorage("demo", log)
    private val secureStorage = InMemoryStorageProvider()
    private val transport = FakeTransport()
    private val keyStorage = InMemoryStorageProvider()
    private val aiTransport = FakeAiTransport()
    private val clock = HandClock(1_800_000_000_000)

    @Before
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** A launch of the app on the same device. */
    private suspend fun launchApp(baseUrl: String = ""): AppHost =
        AppHost(
            fakePlatform(baseUrl, storage, secureStorage, demoStorage, keyStorage, aiTransport, transport, clock),
        ).apply { start() }

    private val AppHost.app: AppModule get() = checkNotNull(module.value)

    private suspend fun AppHost.auth() = app.container.resolve(AuthRepositoryProtocol::class)

    private suspend fun AppHost.awaitSession(expected: Session) {
        app.container.resolve(SessionGate::class).session.await { it == expected }
    }

    private suspend fun AppHost.signIn() {
        assertNull(auth().login(DEMO_EMAIL, DEMO_PASSWORD))
        awaitSession(Session.SIGNED_IN)
    }

    @Test
    fun `the first start is in Demo mode, signed out`() =
        runBlocking {
            val host = launchApp()
            assertTrue(host.app.isDemoMode)
            host.awaitSession(Session.SIGNED_OUT)
        }

    @Test
    fun `an unreadable setting means Demo mode is on`() =
        runBlocking {
            storage.failing = true
            assertTrue(launchApp().app.isDemoMode)
        }

    @Test
    fun `the demo account signs in and stays signed in after a restart`() =
        runBlocking {
            launchApp().signIn()
            val restarted = launchApp()
            restarted.awaitSession(Session.SIGNED_IN)
            assertEquals("Demo User", restarted.app.container.resolve(ProfileRepositoryProtocol::class).profile().name)
        }

    @Test
    fun `a wrong password is refused`() =
        runBlocking {
            val host = launchApp()
            assertEquals(LoginError.WRONG_CREDENTIALS, host.auth().login(DEMO_EMAIL, "wrong"))
            host.awaitSession(Session.SIGNED_OUT)
        }

    @Test
    fun `an expired demo token is refreshed by the next request`() =
        runBlocking {
            val host = launchApp()
            host.signIn()
            val before = demoStorage.get(ACCESS_TOKEN)
            clock.millis += 2 * 3_600_000

            assertEquals("Demo User", host.app.container.resolve(ProfileRepositoryProtocol::class).profile().name)
            assertNotNull(demoStorage.get(ACCESS_TOKEN))
            assertFalse(before == demoStorage.get(ACCESS_TOKEN))
        }

    @Test
    fun `nothing leaves the demo backend, also with a real address set`() =
        runBlocking {
            val host = launchApp(BASE)
            host.signIn()
            val container = host.app.container
            container.resolve(ProfileRepositoryProtocol::class).profile()
            container.resolve(ActivityRepositoryProtocol::class).page(PaginationRequest())
            val client = container.resolve(NetworkClientProtocol::class)
            listOf("$BASE/me", "https://demo.invalid/unknown").forEach { url ->
                val error = runCatching { client.execute(NetworkRequest(url, NetworkMethod.GET)) }.exceptionOrNull()
                assertEquals(404, (error as NetworkError).statusCode)
            }
            host.auth().logout()
            host.awaitSession(Session.SIGNED_OUT)

            assertTrue(transport.requests.isEmpty())
        }

    @Test
    fun `turning Demo mode off clears the demo session before it saves the setting`() =
        runBlocking {
            val host = launchApp(BASE)
            host.signIn()
            val old = host.app
            log.clear()
            host.setDemoMode(false).join()

            assertFalse(host.app.isDemoMode)
            assertTrue(host.app !== old)
            host.awaitSession(Session.SIGNED_OUT)
            assertNull(demoStorage.get(ACCESS_TOKEN))
            assertEquals(false, storage.get(DEMO_MODE))
            assertEquals("demo remove auth.access_token", log.first())
            assertEquals(listOf("demo clear", "plain set demo_mode"), log.takeLast(2))
            assertFalse(launchApp(BASE).app.isDemoMode)

            // The demo account is now a matter for the real server.
            transport.loginStatus = 401
            assertEquals(LoginError.WRONG_CREDENTIALS, host.auth().login(DEMO_EMAIL, DEMO_PASSWORD))
            assertEquals("$BASE/auth/login", transport.requests.single().url)
        }

    @Test
    fun `turning Demo mode on removes a leftover demo session first`() =
        runBlocking {
            val host = launchApp()
            host.setDemoMode(false).join()
            demoStorage.set("demo-access.left.9999999999999", ACCESS_TOKEN)

            host.setDemoMode(true).join()
            host.awaitSession(Session.SIGNED_OUT)
            assertNull(demoStorage.get(ACCESS_TOKEN))
        }

    @Test
    fun `a real session is kept while Demo mode is on`() =
        runBlocking {
            val host = launchApp(BASE)
            host.setDemoMode(false).join()
            assertNull(host.auth().login("a@b.co", "secret"))
            host.awaitSession(Session.SIGNED_IN)

            host.setDemoMode(true).join()
            host.awaitSession(Session.SIGNED_OUT)
            assertEquals("access", secureStorage.get(ACCESS_TOKEN))
            host.signIn()
            assertEquals("access", secureStorage.get(ACCESS_TOKEN))

            host.setDemoMode(false).join()
            host.awaitSession(Session.SIGNED_IN)
            assertEquals(listOf("$BASE/auth/login"), transport.requests.map { it.url })
        }

    @Test
    fun `with Demo mode off and no address nobody signs in`() =
        runBlocking {
            val host = launchApp()
            host.setDemoMode(false).join()
            host.awaitSession(Session.SIGNED_OUT)
            assertEquals(LoginError.NOT_CONFIGURED, host.auth().login(DEMO_EMAIL, DEMO_PASSWORD))
            assertTrue(transport.requests.isEmpty())
        }

    @Test
    fun `if the setting cannot be saved the app stays in Demo mode, signed out`() =
        runBlocking {
            val host = launchApp()
            host.signIn()
            storage.failing = true
            host.setDemoMode(false).join()

            assertTrue(host.app.isDemoMode)
            assertTrue(host.demoModeFailed.value)
            host.awaitSession(Session.SIGNED_OUT)

            host.dismissFailure()
            storage.failing = false
            host.setDemoMode(false).join()
            assertFalse(host.app.isDemoMode)
            assertFalse(host.demoModeFailed.value)
        }

    @Test
    fun `the assistant is the demo one in Demo mode, and its key outlives the mode and the session`() =
        runBlocking {
            val host = launchApp(BASE)
            host.signIn()

            suspend fun assistant() = host.app.container.resolve(AssistantConfiguration::class)
            assistant().saveKey(AssistantProvider.CLAUDE, "made-up-key")
            assistant().saveSettings(AiSettings(AssistantProvider.CLAUDE))
            val chat = AssistantViewModel(assistant(), SetThemeTool {})
            chat.onInputChanged("Hello")
            chat.send()
            chat.uiState.await { !it.isReplying }
            assertEquals(AssistantProvider.DEMO, assistant().state.value.choice.provider)
            assertTrue(aiTransport.requests.isEmpty())

            host.auth().logout()
            host.awaitSession(Session.SIGNED_OUT)
            host.setDemoMode(false).join()
            assertEquals(AssistantProvider.CLAUDE, assistant().state.value.choice.provider)
        }

    @Test
    fun `changing the mode stops the work of the old screens`() =
        runBlocking {
            val host = launchApp()
            host.signIn()
            val screen = host.app.keepScreen()
            host.setDemoMode(false).join()
            assertFalse(screen.viewModelScope.isActive)
        }

    @Test
    fun `signing out clears every screen and goes back to the start`() =
        runBlocking {
            val host = launchApp()
            host.signIn()
            val navigator = host.app.container.resolve(Navigator::class)
            navigator.go(Routes.SETTINGS)
            val screen = host.app.keepScreen()

            host.auth().logout()
            host.awaitSession(Session.SIGNED_OUT)

            assertFalse(screen.viewModelScope.isActive)
            assertEquals(Routes.START, navigator.destination.value.route)
            assertTrue(host.app.keepScreen() !== screen)
        }

    private class AnyScreen : ViewModel()

    /** The view model the shell would keep for a screen. */
    private suspend fun AppModule.keepScreen(): AnyScreen {
        val factory = viewModelFactory { initializer { AnyScreen() } }
        return ViewModelProvider(container.resolve(ScreenStore::class), factory)[AnyScreen::class.java]
    }
}
