package com.syzygyhub.example.di

import com.syzygyhub.core.configuration.ConfigRegistry
import com.syzygyhub.example.BASE
import com.syzygyhub.example.FakeTransport
import com.syzygyhub.example.await
import com.syzygyhub.example.config.API_BASE_URL
import com.syzygyhub.example.fakePlatform
import com.syzygyhub.example.features.auth.domain.Session
import com.syzygyhub.example.navigation.Navigator
import com.syzygyhub.example.navigation.Routes
import com.syzygyhub.example.navigation.SessionGate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DIGraphTest {
    private val transport = FakeTransport()

    @Test
    fun `every registered type resolves, in Demo mode and with and without a base URL`() =
        runBlocking {
            listOf(true to "", false to "", false to BASE).forEach { (isDemoMode, baseUrl) ->
                val module = AppModule(fakePlatform(baseUrl), isDemoMode)
                assertTrue(module.registeredTypes.isNotEmpty())
                module.registeredTypes.forEach { type ->
                    assertTrue(type.simpleName, type.isInstance(module.container.resolve(type)))
                }
            }
        }

    @Test
    fun `start opens the start screen signed out and sends nothing`() =
        runBlocking {
            val module = AppModule(fakePlatform(BASE, transport = transport), isDemoMode = false)
            module.start()

            module.container.resolve(SessionGate::class).session.await { it == Session.SIGNED_OUT }
            assertEquals(Routes.START, module.container.resolve(Navigator::class).destination.value.route)
            assertEquals(BASE, module.container.resolve(ConfigRegistry::class).get(API_BASE_URL))
            assertTrue(transport.requests.isEmpty())
        }
}
