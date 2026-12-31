package com.syzygyhub.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.syzygy.ai.transport.HttpRequest
import com.syzygy.ai.transport.HttpResponsePart
import com.syzygy.ai.transport.HttpTransport
import com.syzygy.services.networking.NetworkError
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.config.AppConfig
import com.syzygyhub.example.demo.DemoBackend
import com.syzygyhub.example.di.AppPlatform
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityProvider
import com.syzygyhub.foundation.contracts.connectivity.ConnectivityState
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.network.NetworkResponse
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.primitives.time.SystemTimeProvider
import com.syzygyhub.foundation.primitives.time.TimeProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

const val BASE = "https://api.example.test"
const val DEMO_EMAIL = "demo@syzygy.dev"
const val DEMO_PASSWORD = "demo1234"

/** A real server whose answers each test chooses. */
class FakeTransport(
    var offline: Boolean = false,
    var loginStatus: Int = 200,
    var refreshStatus: Int = 200,
) : NetworkClientProtocol {
    val requests = mutableListOf<NetworkRequest>()

    override suspend fun execute(request: NetworkRequest): NetworkResponse {
        requests.add(request)
        if (offline) throw NetworkError(SyzygyErrorCode.networkUnavailable, "Request failed")
        val status =
            when (request.url.removePrefix(BASE)) {
                "/auth/login" -> loginStatus
                "/auth/refresh" -> refreshStatus
                "/auth/logout" -> 204
                else -> 401
            }
        val body =
            if (status == 200) """{"access_token":"access","refresh_token":"refresh","expires_in":3600}""" else ""
        return NetworkResponse(status, body.toByteArray(), emptyMap())
    }

    override fun dispose() = Unit
}

/** An AI service that answers each request with the next of [answers], a status and a body. */
class FakeAiTransport(vararg answers: Pair<Int, String>) : HttpTransport {
    private val answers = answers.toMutableList()
    val requests = mutableListOf<HttpRequest>()

    override fun execute(request: HttpRequest): Flow<HttpResponsePart> =
        flow {
            requests.add(request)
            val (status, body) = answers.removeAt(0)
            emit(HttpResponsePart.Head(status))
            emit(HttpResponsePart.Body(body.toByteArray()))
        }
}

class FakeConnectivity : ConnectivityProvider {
    override val state: StateFlow<ConnectivityState> = MutableStateFlow(ConnectivityState.CONNECTED)
    override val isConnected: Boolean = true

    override fun dispose() = Unit
}

/** Storage that writes what happens to it to [log], and can be made to fail. */
class RecordingStorage(
    private val name: String,
    private val log: MutableList<String>,
) : StorageProvider {
    private val values = InMemoryStorageProvider()
    var failing = false

    override suspend fun <T : Any> get(key: StorageKey<T>): T? {
        check(!failing) { "storage failed" }
        return values.get(key)
    }

    override suspend fun <T : Any> set(
        value: T,
        key: StorageKey<T>,
    ) {
        check(!failing) { "storage failed" }
        values.set(value, key)
        log("$name set ${key.identifier}")
    }

    override suspend fun <T : Any> remove(key: StorageKey<T>) {
        values.remove(key)
        log("$name remove ${key.identifier}")
    }

    override suspend fun clear() {
        values.clear()
        log("$name clear")
    }

    private fun log(line: String) = synchronized(log) { log.add(line) }
}

/** The app's platform with nothing real in it. */
fun fakePlatform(
    baseUrl: String = "",
    storage: StorageProvider = InMemoryStorageProvider(),
    secureStorage: StorageProvider = InMemoryStorageProvider(),
    demoStorage: StorageProvider = InMemoryStorageProvider(),
    keyStorage: StorageProvider = InMemoryStorageProvider(),
    aiTransport: FakeAiTransport = FakeAiTransport(),
    transport: FakeTransport = FakeTransport(),
    clock: TimeProvider = SystemTimeProvider(),
    mainScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
) = AppPlatform(
    context = ApplicationProvider.getApplicationContext<Context>(),
    config = AppConfig(baseUrl, "test", allowHttp = false),
    storage = storage,
    secureStorage = secureStorage,
    demoStorage = demoStorage,
    keyStorage = keyStorage,
    aiTransport = aiTransport,
    connectivity = FakeConnectivity(),
    transport = transport,
    clock = clock,
    demoBackend = { DemoBackend(clock, latencyMs = 0) },
    mainScope = mainScope,
)

/** Waits for [expected], for state that other threads change. */
suspend fun <T> StateFlow<T>.await(expected: (T) -> Boolean): T = withTimeout(5_000) { first(expected) }
