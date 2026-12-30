package com.syzygyhub.example.showcase.services

import com.syzygy.services.auth.AndroidBiometricAuthenticator
import com.syzygy.services.auth.AuthError
import com.syzygy.services.auth.JWTAuthProvider
import com.syzygy.services.auth.TokenRefreshConfig
import com.syzygy.services.auth.TokenRefreshEncoding
import com.syzygy.services.filemanagement.FileProvider
import com.syzygy.services.filemanagement.JavaFileProvider
import com.syzygy.services.networking.AuthenticatedNetworkClient
import com.syzygy.services.networking.BackoffClock
import com.syzygy.services.networking.ExponentialBackoffClock
import com.syzygy.services.networking.NetworkError
import com.syzygy.services.networking.OkHttpNetworkClient
import com.syzygy.services.networking.RequestInterceptor
import com.syzygy.services.networking.TimeoutConfiguration
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.showcase.ShowcaseItem
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.example.showcase.nameOf
import com.syzygyhub.example.showcase.together.DEMO_SERVER_URL
import com.syzygyhub.example.showcase.together.DemoServer
import com.syzygyhub.foundation.contracts.auth.AuthToken
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import com.syzygyhub.foundation.contracts.storage.SyzygyStorageError
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import java.io.File
import java.net.URI

/** One entry per Services module, plus redaction and online/offline, in the order shown. */
internal val servicesItems: List<ShowcaseItem> =
    listOf(
        networkingEntry(),
        authEntry(),
        persistenceEntry(),
        fileEntry(),
        remoteConfigEntry(),
        webSocketEntry(),
        pushEntry(),
        analyticsEntry(),
        crashEntry(),
        deviceEntry(),
        redactionEntry(),
        connectivityEntry(),
    )

/** Adds a header to every request. */
private class LanguageInterceptor : RequestInterceptor {
    override fun intercept(request: NetworkRequest) =
        request.copy(headers = request.headers + ("Accept-Language" to "en"))
}

internal fun networkingEntry() =
    entry(
        "Networking",
        "OkHttpNetworkClient, RequestInterceptor, TimeoutConfiguration, BackoffClock and NetworkError, " +
            "with a server inside the app.",
    ) {
        val server = DemoServer()
        val log = RecordingLogger()
        // Waits up to 50 ms before the retry, instead of the usual 500.
        val backoff: BackoffClock = ExponentialBackoffClock(baseMs = 50)
        val client =
            closing(
                OkHttpNetworkClient(
                    timeouts = TimeoutConfiguration(connectSeconds = 5, readSeconds = 5, writeSeconds = 5),
                    interceptors = listOf(LanguageInterceptor()),
                    maxRetries = 1,
                    logger = log,
                    backoffClock = backoff,
                    client = server.client(),
                ),
            )

        suspend fun get(path: String): String =
            try {
                val response = client.execute(NetworkRequest("$DEMO_SERVER_URL$path", NetworkMethod.GET))
                "${response.statusCode}: ${response.data.decodeToString()}"
            } catch (e: NetworkError) {
                "NetworkError ${e.code.rawValue}: ${e.message}"
            }

        action("Get") { get("/items") }
        action("Fail once, retry") {
            server.failNextItemsRequest()
            get("/items")
        }
        action("Not found") { get("/missing") }
        action("Show the interceptor's header") {
            get("/items")
            "Sent with Accept-Language: ${log.entries.firstNotNullOf { it.metadata["header.Accept-Language"] }}"
        }
    }

internal fun persistenceEntry() =
    entry(
        "Storage",
        "SharedPreferencesStorageProvider for plain values, SecureStorageProvider for secrets, " +
            "InMemoryStorageProvider for tests.",
    ) {
        val storage = ShowcaseStorage(context)
        val memory = InMemoryStorageProvider()
        val key = StorageKey.string("note")
        var saved = 0

        suspend fun roundTrip(provider: StorageProvider): String =
            try {
                provider.set("note ${++saved}", key)
                "Stored and read back: ${provider.get(key)}"
            } catch (e: SyzygyStorageError) {
                e.message.orEmpty()
            }

        action("Save plain") { roundTrip(storage.plain) }
        action("Save secret") { roundTrip(storage.secure) }
        action("Save in memory") { roundTrip(memory) }
        action("Clear") {
            storage.clear()
            memory.clear()
            "Left in plain storage: ${storage.plain.get(key) ?: "nothing"}"
        }
    }

private const val TOKEN_LIFE_MS = 60_000L

internal fun authEntry() =
    entry(
        "Authentication",
        "JWTAuthProvider, AuthenticatedNetworkClient, AuthError and BiometricAuthenticator. A biometric " +
            "check is only yes or no: it does not protect the stored token.",
    ) {
        val clock = HandClock(millis = 1_000_000)
        val server = DemoServer()
        val transport = OkHttpNetworkClient(maxRetries = 0, client = server.client())
        val biometrics = FakeBiometrics()
        val auth =
            JWTAuthProvider(
                timeProvider = clock,
                storage = InMemoryStorageProvider(),
                refreshConfig =
                    TokenRefreshConfig(
                        "$DEMO_SERVER_URL/auth/refresh",
                        encoding = TokenRefreshEncoding.JSON,
                    ),
                refreshClient = transport,
                biometricAuthenticator = biometrics,
            )
        val api = AuthenticatedNetworkClient(transport, auth, listOf(URI(DEMO_SERVER_URL).host))

        fun show(): String {
            val state = auth.state.value
            return "${nameOf(state)}, token: ${state.token?.accessToken ?: "none"}, " +
                "refreshes: ${server.refreshCount}"
        }

        action("Sign in") {
            auth.authenticate(
                AuthToken(
                    "${DemoServer.ACCESS_PREFIX}first",
                    "demo-refresh",
                    SyzygyTimestamp(clock.millis + TOKEN_LIFE_MS),
                ),
            )
            auth.awaitPendingWrites()
            show()
        }
        action("Let it expire, then call API") {
            clock.millis += TOKEN_LIFE_MS * 2
            val status =
                try {
                    api.execute(NetworkRequest("$DEMO_SERVER_URL/profile", NetworkMethod.GET)).statusCode
                } catch (e: NetworkError) {
                    e.statusCode
                }
            "Profile: $status. ${show()}"
        }
        action("Fingerprint unlock") {
            "Available: ${auth.canUseBiometric()}, unlocked: ${auth.authenticateWithBiometric("Unlock")}"
        }
        action("Refresh by hand") {
            try {
                auth.refresh()
                show()
            } catch (e: AuthError) {
                "AuthError ${e.code.rawValue}: ${e.message}"
            }
        }
        action("Is this device ready for biometrics?") {
            "Available on this device: ${AndroidBiometricAuthenticator(context).isAvailable()}"
        }
        action("Sign out") {
            auth.signOut()
            show()
        }
    }

internal fun fileEntry() =
    entry(
        "Files",
        "FileProvider and JavaFileProvider, in this app's cache folder.",
    ) {
        val files: FileProvider = JavaFileProvider()
        val folder = ShowcaseStorage(context).folder
        val note = File(folder, "note.txt").path
        val copy = File(folder, "copy.txt").path

        fun show() = "note: ${files.exists(note)}, copy: ${files.exists(copy)}"

        action("Write and read") {
            files.write(note, "Hello from Syzygy".toByteArray())
            files.read(note).decodeToString()
        }
        action("Copy") {
            if (files.exists(note)) files.copy(note, copy)
            show()
        }
        action("Delete folder") {
            files.deleteDirectory(folder.path)
            show()
        }
    }
