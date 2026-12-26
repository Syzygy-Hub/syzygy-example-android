package com.syzygyhub.example.features.features.domain

import com.syzygyhub.core.state.StateStore

enum class CounterAction { INCREMENT, DECREMENT, RESET }

/** A Core state store holding one number. */
fun counterStore(): StateStore<Int, CounterAction> =
    StateStore(0) { count, action ->
        when (action) {
            CounterAction.INCREMENT -> count + 1
            CounterAction.DECREMENT -> count - 1
            CounterAction.RESET -> 0
        }
    }
