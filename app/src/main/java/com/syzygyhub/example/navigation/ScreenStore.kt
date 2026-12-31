package com.syzygyhub.example.navigation

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

/**
 * Holds every screen's view model. It outlives the activity, so a rotation keeps them, and
 * [clear] stops their work and forgets their data in one go.
 */
class ScreenStore : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()

    /** Call on the main thread. */
    fun clear() = viewModelStore.clear()
}
