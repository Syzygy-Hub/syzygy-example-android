package com.syzygyhub.example.features.home.domain

/** The signed-in user. */
data class Profile(
    val name: String,
    val email: String,
)

/** Domain-layer contract for the signed-in user's details. */
fun interface ProfileRepositoryProtocol {
    /** Fails with a `DataError`. */
    suspend fun profile(): Profile
}
