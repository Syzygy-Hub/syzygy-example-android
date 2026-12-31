package com.syzygyhub.example.features.auth.domain

import kotlinx.coroutines.flow.StateFlow

/** The one auth state that drives navigation. */
enum class Session {
    /** The stored session has not been read yet. */
    LOADING,
    SIGNED_OUT,
    SIGNED_IN,
}

/** Why a login did not succeed. */
enum class LoginError {
    NOT_CONFIGURED,
    WRONG_CREDENTIALS,
    OFFLINE,
    SERVER,
}

/** Domain-layer contract for authentication. Presentation talks to this interface only. */
interface AuthRepositoryProtocol {
    val session: StateFlow<Session>

    /** `false` when there is no server address, so that no login can work. */
    val isConfigured: Boolean

    /** Returns `null` on success. */
    suspend fun login(
        email: String,
        password: String,
    ): LoginError?

    /** Signs out on the device at once, then tells the server on a best-effort basis. */
    fun logout()
}
