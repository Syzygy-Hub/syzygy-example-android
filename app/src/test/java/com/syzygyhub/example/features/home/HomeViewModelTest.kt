package com.syzygyhub.example.features.home

import com.syzygy.services.networking.NetworkError
import com.syzygyhub.example.features.home.domain.Profile
import com.syzygyhub.example.features.home.presentation.HomeViewModel
import com.syzygyhub.example.network.DataError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.primitives.state.LoadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a failed profile can be loaded again`() {
        val error = DataError.from(NetworkError(SyzygyErrorCode.serverError, "HTTP 500"))
        val user = Profile("Ann", "ann@example.test")
        var answer: () -> Profile = { throw error }
        val viewModel = HomeViewModel { answer() }
        assertEquals(LoadState.Failed<Profile>(error), viewModel.profile.value)

        answer = { user }
        viewModel.load()
        assertEquals(LoadState.Loaded(user), viewModel.profile.value)
    }
}
