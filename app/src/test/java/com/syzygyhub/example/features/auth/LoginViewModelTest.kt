package com.syzygyhub.example.features.auth

import com.syzygyhub.example.demo.DemoAccount
import com.syzygyhub.example.features.auth.domain.AuthRepositoryProtocol
import com.syzygyhub.example.features.auth.domain.LoginError
import com.syzygyhub.example.features.auth.domain.Session
import com.syzygyhub.example.features.auth.presentation.LoginViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private class FakeAuth : AuthRepositoryProtocol {
        var result: LoginError? = null
        var email = ""
        override var isConfigured = true
        override val session = MutableStateFlow(Session.SIGNED_OUT)

        override suspend fun login(
            email: String,
            password: String,
        ): LoginError? {
            this.email = email
            return result
        }

        override fun logout() = Unit
    }

    private val auth = FakeAuth()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun submit(): LoginViewModel =
        LoginViewModel(auth).apply {
            onEmailChanged(" a@b.co ")
            onPasswordChanged("secret")
            onLoginClicked()
        }

    @Test
    fun `failure is shown and the input is kept`() {
        auth.result = LoginError.OFFLINE
        val state = submit().uiState.value
        assertEquals(LoginError.OFFLINE, state.error)
        assertEquals("secret", state.password)
        assertEquals("a@b.co", auth.email)
    }

    @Test
    fun `the demo account is offered only in Demo mode and fills in its details`() {
        assertEquals(false, LoginViewModel(auth).uiState.value.hasDemoAccount)

        val viewModel = LoginViewModel(auth, DemoAccount())
        assertEquals(true, viewModel.uiState.value.hasDemoAccount)
        viewModel.onDemoAccountClicked()
        assertEquals("demo@syzygy.dev", viewModel.uiState.value.email)
        assertEquals("demo1234", viewModel.uiState.value.password)
        viewModel.onLoginClicked()
        assertEquals("demo@syzygy.dev", auth.email)
    }

    @Test
    fun `a missing server address is said at once and while typing`() {
        auth.isConfigured = false
        val viewModel = LoginViewModel(auth)
        assertEquals(LoginError.NOT_CONFIGURED, viewModel.uiState.value.error)
        viewModel.onEmailChanged("a@b.co")
        assertEquals(LoginError.NOT_CONFIGURED, viewModel.uiState.value.error)
    }

    @Test
    fun `success clears the password`() {
        assertEquals("", submit().uiState.value.password)
    }
}
