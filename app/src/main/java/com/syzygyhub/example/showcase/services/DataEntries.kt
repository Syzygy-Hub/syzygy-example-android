package com.syzygyhub.example.showcase.services

import android.content.Context
import com.syzygy.services.auth.JWTAuthProvider
import com.syzygy.services.auth.TokenRefreshConfig
import com.syzygy.services.filemanagement.JavaFileProvider
import com.syzygy.services.networking.AuthenticatedNetworkClient
import com.syzygy.services.networking.NetworkError
import com.syzygy.services.networking.OkHttpNetworkClient
import com.syzygy.services.persistence.SecureStorageProvider
import com.syzygy.services.persistence.SharedPreferencesStorageProvider
import com.syzygy.services.testing.InMemoryStorageProvider
import com.syzygyhub.example.features.features.data.DEMO_SERVER_URL
import com.syzygyhub.example.features.features.data.DemoServer
import com.syzygyhub.example.showcase.ShowcaseEntry
import com.syzygyhub.example.showcase.action
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.example.showcase.entry
import com.syzygyhub.foundation.contracts.auth.AuthToken
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.storage.StorageKey
import com.syzygyhub.foundation.contracts.storage.StorageProvider
import com.syzygyhub.foundation.contracts.storage.SyzygyStorageError
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import java.io.File
import java.net.URI

/** Networking, persistence, auth and files. */
internal fun networkingEntry(register: (AutoCloseable) -> Unit): ShowcaseEntry {
    val server = DemoServer()
    val client = OkHttpNetworkClient(maxRetries = 1, client = server.client()).also(register)

    suspend fun get(path: String): String =
        try {
            val response = client.execute(NetworkRequest("$DEMO_SERVER_URL$path", NetworkMethod.GET))
            "${response.statusCode}: ${response.data.decodeToString()}"
        } catch (e: NetworkError) {
            "NetworkError ${e.code.rawValue}: ${e.message}"
        }

    return entry(
        "OkHttpNetworkClient, NetworkError",
        "Requests with retries, answered by a fake server inside the app.",
        action("Get") { get("/items") },
        action("Fail once, retry") {
            server.failNextItemsRequest()
            get("/items")
        },
        action("Not found") { get("/missing") },
    )
}

internal fun persistenceEntry(context: Context): ShowcaseEntry {
    val plain = SharedPreferencesStorageProvider(context, "showcase.storage")
    val secure = SecureStorageProvider(context, "showcase.secure")
    val key = StorageKey.string("note")
    var saved = 0

    suspend fun roundTrip(storage: StorageProvider): String =
        try {
            storage.set("note ${++saved}", key)
            "Stored and read back: ${storage.get(key)}"
        } catch (e: SyzygyStorageError) {
            e.message.orEmpty()
        }

    return entry(
        "SharedPreferencesStorageProvider, SecureStorageProvider",
        "Plain values, and secrets encrypted with a Keystore key.",
        action("Save plain") { roundTrip(plain) },
        action("Save secret") { roundTrip(secure) },
        action("Clear") {
            plain.clear()
            try {
                secure.clear()
                "Cleared"
            } catch (e: SyzygyStorageError) {
                e.message.orEmpty()
            }
        },
    )
}

private const val TOKEN_LIFE_MS = 60_000L

internal fun authEntry(): ShowcaseEntry {
    val clock = HandClock(millis = 1_000_000)
    val server = DemoServer()
    val transport = OkHttpNetworkClient(maxRetries = 0, client = server.client())
    val biometrics = FakeBiometrics()
    val auth =
        JWTAuthProvider(
            timeProvider = clock,
            storage = InMemoryStorageProvider(),
            refreshConfig = TokenRefreshConfig("$DEMO_SERVER_URL/auth/refresh"),
            refreshClient = transport,
            biometricAuthenticator = biometrics,
        )
    val api = AuthenticatedNetworkClient(transport, auth, listOf(URI(DEMO_SERVER_URL).host))

    fun show(): String {
        val state = auth.state.value
        return "${state.javaClass.simpleName}, token: ${state.token?.accessToken ?: "none"}, " +
            "refreshes: ${server.refreshCount}"
    }

    return entry(
        "JWTAuthProvider, AuthenticatedNetworkClient, BiometricAuthenticator",
        "Token sign-in and refresh with a fake server, clock and fingerprint. A biometric check is only " +
            "yes or no: it does not protect the stored token.",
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
        },
        action("Let it expire, then call API") {
            clock.millis += TOKEN_LIFE_MS * 2
            val status =
                try {
                    api.execute(NetworkRequest("$DEMO_SERVER_URL/profile", NetworkMethod.GET)).statusCode
                } catch (e: NetworkError) {
                    e.statusCode
                }
            "Profile: $status. ${show()}"
        },
        action("Fingerprint unlock") {
            "Available: ${auth.canUseBiometric()}, unlocked: ${auth.authenticateWithBiometric("Unlock")}"
        },
        action("Sign out") {
            auth.signOut()
            show()
        },
    )
}

internal fun fileEntry(context: Context): ShowcaseEntry {
    val files = JavaFileProvider()
    val folder = File(context.cacheDir, "showcase")
    val note = File(folder, "note.txt").path
    val copy = File(folder, "copy.txt").path

    fun show() = "note: ${files.exists(note)}, copy: ${files.exists(copy)}"

    return entry(
        "FileProvider, JavaFileProvider",
        "Files in this app's cache folder.",
        action("Write and read") {
            files.write(note, "Hello from Syzygy".toByteArray())
            files.read(note).decodeToString()
        },
        action("Copy") {
            if (files.exists(note)) files.copy(note, copy)
            show()
        },
        action("Delete folder") {
            files.deleteDirectory(folder.path)
            show()
        },
    )
}
