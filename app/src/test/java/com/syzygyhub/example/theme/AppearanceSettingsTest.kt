package com.syzygyhub.example.theme

import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.RecordingStorage
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceSettingsTest {
    private fun settings(storage: StorageProvider) = AppearanceSettings(storage, CoroutineScope(Dispatchers.Unconfined))

    @Test
    fun `the choice is kept across restarts`() =
        runBlocking {
            val storage = InMemoryStorageProvider()
            settings(storage).select(Appearance.DARK)
            val restarted = settings(storage)
            assertEquals(Appearance.SYSTEM, restarted.current.value)
            restarted.load()
            assertEquals(Appearance.DARK, restarted.current.value)
        }

    @Test
    fun `an unknown or unreadable value follows the system`() =
        runBlocking {
            val storage = RecordingStorage("plain", mutableListOf())
            storage.set("SEPIA", StorageKey.string("appearance"))
            val settings = settings(storage)
            settings.load()
            assertEquals(Appearance.SYSTEM, settings.current.value)

            storage.failing = true
            settings.load()
            assertEquals(Appearance.SYSTEM, settings.current.value)
            settings.select(Appearance.LIGHT)
            assertEquals(Appearance.LIGHT, settings.current.value)
        }
}
