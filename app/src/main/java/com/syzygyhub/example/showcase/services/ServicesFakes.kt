package com.syzygyhub.example.showcase.services

import com.syzygy.services.auth.BiometricAuthenticator
import com.syzygyhub.foundation.contracts.logging.LogEntry
import com.syzygyhub.foundation.contracts.logging.LoggerProtocol
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.network.NetworkResponse

/** Keeps what the library logs, so the showcase can show it. */
internal class RecordingLogger : LoggerProtocol {
    val entries = mutableListOf<LogEntry>()

    @Synchronized
    override fun log(entry: LogEntry) {
        entries += entry
    }
}

/** Stands in for the biometric hardware: the answer is whatever [accepts] says. */
internal class FakeBiometrics : BiometricAuthenticator {
    var accepts = true

    override fun isAvailable(): Boolean = true

    override suspend fun authenticate(reason: String): Boolean = accepts
}

/** A config endpoint inside the app. Each request gets a higher number. */
internal class FakeConfigServer : NetworkClientProtocol {
    var requests = 0
        private set

    override suspend fun execute(request: NetworkRequest): NetworkResponse {
        requests++
        val body = """{"max_items":${requests * 10},"new_home":true}"""
        return NetworkResponse(200, body.toByteArray(Charsets.UTF_8), emptyMap())
    }

    override fun dispose() = Unit
}
