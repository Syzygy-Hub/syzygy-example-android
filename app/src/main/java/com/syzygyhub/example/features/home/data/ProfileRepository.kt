package com.syzygyhub.example.features.home.data

import com.syzygyhub.example.features.home.domain.Profile
import com.syzygyhub.example.features.home.domain.ProfileRepositoryProtocol
import com.syzygyhub.example.network.getJson
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol

/** Reads `GET {base}/me`. [client] adds the access token. */
class ProfileRepository(
    private val baseUrl: String,
    private val client: NetworkClientProtocol,
) : ProfileRepositoryProtocol {
    override suspend fun profile(): Profile =
        client.getJson("$baseUrl/me") { Profile(it.getString("name"), it.getString("email")) }
}
