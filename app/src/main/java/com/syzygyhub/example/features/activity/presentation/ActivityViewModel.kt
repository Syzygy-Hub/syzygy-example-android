package com.syzygyhub.example.features.activity.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.syzygyhub.example.features.activity.domain.ActivityItem
import com.syzygyhub.example.features.activity.domain.ActivityRepositoryProtocol
import com.syzygyhub.example.network.DataError
import com.syzygyhub.foundation.primitives.pagination.Page
import com.syzygyhub.foundation.primitives.pagination.PaginationRequest
import com.syzygyhub.foundation.primitives.pagination.appendPage
import com.syzygyhub.foundation.primitives.state.LoadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** @property refreshError Set when a refresh failed. The rows that were there stay. */
data class ActivityUiState(
    val pages: LoadState<Page<ActivityItem>> = LoadState.initial(),
    val isRefreshing: Boolean = false,
    val refreshError: DataError? = null,
)

/** Loads the activity list page by page. */
class ActivityViewModel(
    private val activity: ActivityRepositoryProtocol,
) : ViewModel() {
    private val state = MutableStateFlow(ActivityUiState())
    val uiState: StateFlow<ActivityUiState> = state.asStateFlow()

    private var job: Job? = null

    init {
        loadNext()
    }

    /** Loads the page after the last one, also to try again after a failure. */
    fun loadNext() =
        enqueue {
            val last = state.value.pages.value
            if (last == null || last.hasNextPage) {
                state.update { it.copy(pages = it.pages.startLoading()) }
                try {
                    val page = page((last?.pageNumber ?: 0) + 1)
                    state.update { it.copy(pages = appendPage(it.pages, page)) }
                } catch (e: DataError) {
                    state.update { it.copy(pages = it.pages.fail(e)) }
                }
            }
        }

    /** Starts again from the first page. The rows stay until it has arrived. */
    fun refresh() {
        if (state.value.isRefreshing) return
        state.update { it.copy(isRefreshing = true) }
        enqueue {
            try {
                val page = page(1)
                state.update { ActivityUiState(appendPage(it.pages, page)) }
            } catch (e: DataError) {
                state.update {
                    if (it.pages.value == null) {
                        ActivityUiState(it.pages.fail(e))
                    } else {
                        it.copy(isRefreshing = false, refreshError = e)
                    }
                }
            }
        }
    }

    /** Runs one request after the other, so that a refresh and a next page cannot mix. */
    private fun enqueue(work: suspend () -> Unit) {
        val previous = job
        job =
            viewModelScope.launch {
                previous?.join()
                work()
            }
    }

    private suspend fun page(number: Int) = activity.page(PaginationRequest(pageNumber = number, pageSize = PAGE_SIZE))

    private companion object {
        const val PAGE_SIZE = 20
    }
}
