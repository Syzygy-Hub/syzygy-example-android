package com.syzygyhub.example.showcase.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.syzygyhub.foundation.primitives.pagination.Page
import com.syzygyhub.foundation.primitives.pagination.appendPage
import com.syzygyhub.foundation.primitives.state.LoadState
import com.syzygyhub.foundation.primitives.state.succeed
import com.syzygyhub.ui.android.components.inputs.validationMessages
import kotlinx.coroutines.delay

private const val PAGE_SIZE = 8
private const val TOTAL_ITEMS = 24
private const val PAUSE_MS = 600L

/** The email form: what is typed, whether it was submitted, and the outcome. */
internal class FormDemo {
    val rules =
        listOf(
            Check("Enter an email address") { it.isNotBlank() },
            Check("An email address needs an @") { "@" in it },
        )
    var email by mutableStateOf("")
        private set
    var submitted by mutableStateOf(false)
        private set
    var result by mutableStateOf("Not submitted")
        private set

    fun type(value: String) {
        email = value
    }

    fun submit() {
        submitted = true
        val problems = validationMessages(email, rules)
        result = if (problems.isEmpty()) "Sent to the demo" else "Problems: ${problems.joinToString()}"
    }
}

/** One screen's [LoadState], moved along by hand. */
internal class ScreenDemo {
    var state by mutableStateOf(LoadState.initial<String>())
        private set
    private var loads = 0

    fun load() {
        state = state.startLoading()
    }

    fun succeed() {
        state = state.succeed("Profile, version ${++loads}")
    }

    fun empty() {
        state = state.succeed("", isEmpty = true)
    }

    fun fail() {
        state = state.fail(timeoutError)
    }

    /** What the retry button does: load again, then succeed. */
    suspend fun retry(pauseMs: Long = PAUSE_MS) {
        load()
        delay(pauseMs)
        succeed()
    }
}

/** A list served three pages at a time, which can be told to fail once. */
internal class FeedDemo(
    private val pauseMs: Long = PAUSE_MS,
) {
    var state by mutableStateOf(LoadState.initial<Page<String>>())
        private set
    var requests by mutableIntStateOf(0)
        private set
    var failNext by mutableStateOf(false)

    /** The first page, or the one after what is held. */
    suspend fun loadNext() {
        val number = (state.value?.pageNumber ?: 0) + 1
        requests++
        state = state.startLoading()
        delay(pauseMs)
        state =
            if (failNext) {
                failNext = false
                state.fail(timeoutError)
            } else {
                appendPage(state, page(number))
            }
    }

    fun restart() {
        state = LoadState.initial()
        requests = 0
    }

    private fun page(number: Int): Page<String> {
        val first = (number - 1) * PAGE_SIZE
        val items = (first until minOf(first + PAGE_SIZE, TOTAL_ITEMS)).map { "Item ${it + 1}" }
        return Page(items, TOTAL_ITEMS, number, PAGE_SIZE)
    }
}
