package com.syzygyhub.example.demo

import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.network.NetworkResponse
import com.syzygyhub.foundation.primitives.time.TimeProvider
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val DEMO_HOST = "demo.invalid"

/** The server address in Demo mode. The name can never resolve; [DemoBackend] answers instead. */
const val DEMO_BASE_URL = "https://$DEMO_HOST"

/** Sign-in details the demo backend accepts. They are not secrets. */
data class DemoAccount(
    val email: String = "demo@syzygy.dev",
    val password: String = "demo1234",
)

/** Answers every request the app makes while Demo mode is on. It has no way to reach a network. */
class DemoBackend(
    private val clock: TimeProvider,
    private val latencyMs: Long = LATENCY_MS,
) : NetworkClientProtocol {
    private val account = DemoAccount()
    private val endedSessions = ConcurrentHashMap.newKeySet<String>()

    override suspend fun execute(request: NetworkRequest): NetworkResponse {
        // A short wait, so that the loading states can be seen.
        delay(latencyMs)
        val url = runCatching { URI(request.url) }.getOrNull()
        if (url?.host != DEMO_HOST) return respond(404)
        return when ("${request.method.value} ${url.path}") {
            "POST /auth/login" -> login(request)
            "POST /auth/refresh" -> refresh(request)
            "POST /auth/logout" -> logout(request)
            "GET /me" -> signedIn(request) { me() }
            "GET /items" -> signedIn(request) { items(parameters(url.query)) }
            else -> respond(404)
        }
    }

    override fun dispose() = Unit

    private fun login(request: NetworkRequest): NetworkResponse {
        val body = runCatching { JSONObject(request.text()) }.getOrNull() ?: return respond(401)
        val accepted = body.optString("email") == account.email && body.optString("password") == account.password
        return if (accepted) tokens(session = UUID.randomUUID().toString()) else respond(401)
    }

    private fun refresh(request: NetworkRequest): NetworkResponse {
        val token = parameters(request.text())["refresh_token"].orEmpty()
        val session = session(token, "demo-refresh", partCount = 2) ?: return respond(401)
        return tokens(session)
    }

    private fun logout(request: NetworkRequest): NetworkResponse {
        authorizedSession(request)?.let(endedSessions::add)
        return respond(204)
    }

    private fun signedIn(
        request: NetworkRequest,
        answer: () -> NetworkResponse,
    ): NetworkResponse = if (authorizedSession(request) != null) answer() else respond(401)

    // A token names its session, and an access token also says when it ends. That way a stored
    // session still works after the app restarts, with nothing kept here.
    private fun tokens(session: String): NetworkResponse {
        val expiresAt = now() + TOKEN_LIFETIME.toMillis()
        return respond(
            200,
            JSONObject()
                .put("access_token", "demo-access.$session.$expiresAt")
                .put("refresh_token", "demo-refresh.$session")
                .put("expires_in", TOKEN_LIFETIME.seconds),
        )
    }

    private fun authorizedSession(request: NetworkRequest): String? {
        val token = request.headers["Authorization"].orEmpty().removePrefix("Bearer ")
        val expiresAt = token.substringAfterLast('.').toLongOrNull() ?: return null
        return session(token, "demo-access", partCount = 3).takeIf { expiresAt > now() }
    }

    /** The session a token belongs to, or `null` when it is not one of this backend's or has signed out. */
    private fun session(
        token: String,
        prefix: String,
        partCount: Int,
    ): String? {
        val parts = token.split('.')
        if (parts.size != partCount || parts[0] != prefix) return null
        return parts[1].takeIf { it.isNotEmpty() && it !in endedSessions }
    }

    private fun me() = respond(200, JSONObject().put("name", "Demo User").put("email", account.email))

    private fun items(query: Map<String, String>): NetworkResponse {
        val page = (query["page"]?.toIntOrNull() ?: 1).coerceIn(1, MAX_PAGE)
        val pageSize = (query["page_size"]?.toIntOrNull() ?: DEFAULT_PAGE_SIZE).coerceIn(1, MAX_PAGE_SIZE)
        val newest = Instant.ofEpochMilli(now()).truncatedTo(ChronoUnit.SECONDS) - Duration.ofMinutes(5)
        val items =
            (1..ITEM_COUNT).drop((page - 1) * pageSize).take(pageSize).map { number ->
                JSONObject()
                    .put("id", "$number")
                    .put("title", "Activity $number")
                    .put("created_at", (newest - Duration.ofHours(number - 1L)).toString())
            }
        return respond(
            200,
            JSONObject()
                .put("items", JSONArray(items))
                .put("page", page)
                .put("page_size", pageSize)
                .put("total", ITEM_COUNT),
        )
    }

    private fun now(): Long = clock.now().millisecondsSinceEpoch

    private fun NetworkRequest.text(): String = body?.decodeToString().orEmpty()

    /** Reads `a=1&b=2`. No value the app sends here needs decoding. */
    private fun parameters(text: String?): Map<String, String> =
        text.orEmpty().split('&').associate { it.substringBefore('=') to it.substringAfter('=', "") }

    private fun respond(
        status: Int,
        body: JSONObject? = null,
    ) = NetworkResponse(status, body?.toString().orEmpty().toByteArray(Charsets.UTF_8), emptyMap())

    private companion object {
        const val LATENCY_MS = 250L
        const val ITEM_COUNT = 45
        const val DEFAULT_PAGE_SIZE = 20
        const val MAX_PAGE_SIZE = 100
        const val MAX_PAGE = 1000
        val TOKEN_LIFETIME: Duration = Duration.ofHours(1)
    }
}
