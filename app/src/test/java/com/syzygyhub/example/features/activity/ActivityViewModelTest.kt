package com.syzygyhub.example.features.activity

import com.syzygy.services.networking.NetworkError
import com.syzygyhub.example.features.activity.domain.ActivityItem
import com.syzygyhub.example.features.activity.presentation.ActivityViewModel
import com.syzygyhub.example.network.DataError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.primitives.pagination.Page
import com.syzygyhub.foundation.primitives.pagination.PaginationRequest
import com.syzygyhub.foundation.primitives.state.LoadState
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModelTest {
    private val requests = mutableListOf<PaginationRequest>()
    private val error = DataError.from(NetworkError(SyzygyErrorCode.serverError, "HTTP 500"))
    private var total = 45
    private var failing = false
    private var gate: CompletableDeferred<Unit>? = null

    private suspend fun answer(request: PaginationRequest): Page<ActivityItem> {
        requests.add(request)
        gate?.await()
        if (failing) throw error
        val numbers = (1..total).drop((request.pageNumber - 1) * request.pageSize).take(request.pageSize)
        val items = numbers.map { ActivityItem("$it", "Activity $it", SyzygyTimestamp(0)) }
        return Page(items, total, request.pageNumber, request.pageSize)
    }

    private fun viewModel() = ActivityViewModel(::answer)

    private val ActivityViewModel.pages get() = uiState.value.pages
    private val ActivityViewModel.count get() = pages.value?.items?.size

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `pages of 20 are joined until there are no more`() {
        val viewModel = viewModel()
        assertEquals(20, viewModel.count)
        repeat(4) { viewModel.loadNext() }

        assertEquals((1..45).map { "$it" }, viewModel.pages.value?.items?.map { it.id })
        assertEquals((1..3).map { PaginationRequest(it, 20) }, requests)
    }

    @Test
    fun `no items is the empty state`() {
        total = 0
        assertEquals(LoadState.Empty, viewModel().pages)
    }

    @Test
    fun `a first load that fails can be retried`() {
        failing = true
        val viewModel = viewModel()
        assertEquals(LoadState.Failed<Page<ActivityItem>>(error), viewModel.pages)

        failing = false
        viewModel.loadNext()
        assertEquals(20, viewModel.count)
    }

    @Test
    fun `a next page that fails keeps the rows and is asked for again`() {
        val viewModel = viewModel()
        failing = true
        viewModel.loadNext()
        assertTrue(viewModel.pages is LoadState.Failed)
        assertEquals(20, viewModel.count)

        failing = false
        viewModel.loadNext()
        assertEquals(40, viewModel.count)
        assertEquals(listOf(1, 2, 2), requests.map { it.pageNumber })
    }

    @Test
    fun `a refresh keeps the rows until the first page arrives, and a next page waits for it`() {
        val viewModel = viewModel()
        viewModel.loadNext()
        val answer = CompletableDeferred<Unit>().also { gate = it }
        viewModel.refresh()
        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(40, viewModel.count)
        viewModel.loadNext()
        assertEquals(listOf(1, 2, 1), requests.map { it.pageNumber })

        answer.complete(Unit)
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals((1..40).map { "$it" }, viewModel.pages.value?.items?.map { it.id })
        assertEquals(listOf(1, 2, 1, 2), requests.map { it.pageNumber })
    }

    @Test
    fun `a refresh that fails keeps the rows and says so until one works`() {
        val viewModel = viewModel()
        failing = true
        viewModel.refresh()
        assertEquals(error, viewModel.uiState.value.refreshError)
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(20, viewModel.count)

        failing = false
        viewModel.refresh()
        assertNull(viewModel.uiState.value.refreshError)
    }

    @Test
    fun `an empty list can be refreshed`() {
        total = 0
        val viewModel = viewModel()
        total = 3
        viewModel.refresh()
        assertEquals(3, viewModel.count)
    }
}
