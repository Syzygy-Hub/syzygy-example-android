package com.syzygyhub.example.features.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.syzygyhub.example.features.home.domain.Profile
import com.syzygyhub.example.features.home.domain.ProfileRepositoryProtocol
import com.syzygyhub.example.network.DataError
import com.syzygyhub.foundation.primitives.state.LoadState
import com.syzygyhub.foundation.primitives.state.succeed
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Loads the user's name for the greeting. */
class HomeViewModel(
    private val profiles: ProfileRepositoryProtocol,
) : ViewModel() {
    private val state = MutableStateFlow(LoadState.initial<Profile>())
    val profile: StateFlow<LoadState<Profile>> = state.asStateFlow()

    private var job: Job? = null

    init {
        load()
    }

    fun load() {
        if (job?.isActive == true) return
        state.update { it.startLoading() }
        job =
            viewModelScope.launch {
                try {
                    val profile = profiles.profile()
                    state.update { it.succeed(profile) }
                } catch (e: DataError) {
                    state.update { it.fail(e) }
                }
            }
    }
}
