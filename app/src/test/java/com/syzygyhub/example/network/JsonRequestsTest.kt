package com.syzygyhub.example.network

import com.syzygy.services.networking.NetworkError
import com.syzygyhub.example.features.activity.data.ActivityRepository
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.network.NetworkResponse
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.primitives.pagination.PaginationRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class JsonRequestsTest {
    /** The items of a server that gives this [answer]. */
    private suspend fun items(answer: () -> String) =
        ActivityRepository(
            "https://api.example.test",
            object : NetworkClientProtocol {
                override suspend fun execute(request: NetworkRequest) =
                    NetworkResponse(200, answer().toByteArray(), emptyMap())

                override fun dispose() = Unit
            },
        ).page(PaginationRequest()).items

    private suspend fun messageFor(answer: () -> String): String? =
        runCatching { items(answer) }.exceptionOrNull()?.let { (it as DataError).message }

    private fun item(createdAt: String) =
        """{"items":[{"id":"1","title":"A","created_at":"$createdAt"}],"page":1,"page_size":20,"total":1}"""

    @Test
    fun `dates are read with and without fractions of a second`() =
        runBlocking {
            assertEquals(1_000L, items { item("1970-01-01T00:00:01Z") }.single().createdAt.millisecondsSinceEpoch)
            assertEquals(1_250L, items { item("1970-01-01T00:00:01.250Z") }.single().createdAt.millisecondsSinceEpoch)
        }

    @Test
    fun `failures are told in words for the screen`() =
        runBlocking {
            fun failing(code: SyzygyErrorCode): () -> String = { throw NetworkError(code, "technical") }

            assertEquals(
                "You appear to be offline. Check your connection and try again.",
                messageFor(failing(SyzygyErrorCode.networkUnavailable)),
            )
            assertEquals(
                "The server took too long to answer. Please try again.",
                messageFor(failing(SyzygyErrorCode.timeout)),
            )
            assertEquals(
                "Your session has ended. Please sign in again.",
                messageFor(failing(SyzygyErrorCode.unauthenticated)),
            )
            assertEquals(
                "The server had a problem. Please try again later.",
                messageFor(failing(SyzygyErrorCode.notFound)),
            )
            listOf("not JSON", "{}", item("yesterday")).forEach { answer ->
                assertEquals("The server's answer could not be read.", messageFor { answer })
            }
        }
}
