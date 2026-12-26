package com.syzygyhub.example.features.features.domain

import com.syzygy.services.networking.NetworkError
import com.syzygy.services.networking.OkHttpNetworkClient
import com.syzygyhub.example.features.features.data.DEMO_SERVER_URL
import com.syzygyhub.example.features.features.data.DemoServer
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import org.json.JSONObject

/** Outcome of the networking demo. */
sealed interface NetworkState {
    data object Idle : NetworkState

    data object Loading : NetworkState

    data class Success(val items: List<String>) : NetworkState

    /** @property status HTTP status, or `null` when there was no response. */
    data class Failure(val status: Int?) : NetworkState
}

/** A GET through the Services network client. Retries are left to the user. */
class NetworkDemo(private val server: DemoServer = DemoServer()) {
    private val client = OkHttpNetworkClient(maxRetries = 0, client = server.client())

    /** @param fail Makes the server answer this request with an error. */
    suspend fun load(fail: Boolean = false): NetworkState {
        if (fail) server.failNextItemsRequest()
        return try {
            val response = client.execute(NetworkRequest("$DEMO_SERVER_URL/items", NetworkMethod.GET))
            val items = JSONObject(response.data.decodeToString()).getJSONArray("items")
            NetworkState.Success(List(items.length()) { items.getString(it) })
        } catch (e: NetworkError) {
            NetworkState.Failure(e.statusCode)
        }
    }
}
