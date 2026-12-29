package com.syzygyhub.example.features.activity.domain

import com.syzygyhub.foundation.primitives.pagination.Page
import com.syzygyhub.foundation.primitives.pagination.PaginationRequest
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp

data class ActivityItem(
    val id: String,
    val title: String,
    val createdAt: SyzygyTimestamp,
)

/** Domain-layer contract for the activity list, newest first. */
fun interface ActivityRepositoryProtocol {
    /** Fails with a `DataError`. */
    suspend fun page(request: PaginationRequest): Page<ActivityItem>
}
