package com.syzygyhub.example.features.activity.data

import com.syzygyhub.example.features.activity.domain.ActivityItem
import com.syzygyhub.example.features.activity.domain.ActivityRepositoryProtocol
import com.syzygyhub.example.network.getJson
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.primitives.pagination.Page
import com.syzygyhub.foundation.primitives.pagination.PaginationRequest
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import org.json.JSONObject
import java.time.OffsetDateTime

/** Reads `GET {base}/items`. [client] adds the access token. */
class ActivityRepository(
    private val baseUrl: String,
    private val client: NetworkClientProtocol,
) : ActivityRepositoryProtocol {
    override suspend fun page(request: PaginationRequest): Page<ActivityItem> =
        client.getJson("$baseUrl/items?page=${request.pageNumber}&page_size=${request.pageSize}") { json ->
            val items = json.getJSONArray("items")
            Page(
                items = List(items.length()) { item(items.getJSONObject(it)) },
                totalCount = json.getInt("total"),
                pageNumber = json.getInt("page"),
                pageSize = json.getInt("page_size"),
            )
        }

    private fun item(json: JSONObject): ActivityItem {
        val createdAt = OffsetDateTime.parse(json.getString("created_at")).toInstant()
        return ActivityItem(json.getString("id"), json.getString("title"), SyzygyTimestamp(createdAt.toEpochMilli()))
    }
}
