package com.syzygyhub.example.demo

import com.syzygyhub.example.DEMO_EMAIL
import com.syzygyhub.example.DEMO_PASSWORD
import com.syzygyhub.example.showcase.core.HandClock
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.contracts.network.NetworkResponse
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant

private const val HOUR = 3_600_000L

@RunWith(RobolectricTestRunner::class)
class DemoBackendTest {
    private val clock = HandClock(1_800_000_000_000)
    private val backend = DemoBackend(clock, latencyMs = 0)

    private suspend fun post(
        path: String,
        body: String = "",
    ) = backend.execute(
        NetworkRequest("$DEMO_BASE_URL$path", NetworkMethod.POST, emptyMap(), body.toByteArray()),
    )

    private suspend fun get(
        path: String,
        token: String? = null,
        base: String = DEMO_BASE_URL,
    ): NetworkResponse = backend.execute(request(path, token, base = base))

    private fun request(
        path: String,
        token: String?,
        method: NetworkMethod = NetworkMethod.GET,
        base: String = DEMO_BASE_URL,
    ) = NetworkRequest("$base$path", method, token?.let { mapOf("Authorization" to "Bearer $it") }.orEmpty())

    private suspend fun login(
        email: String = DEMO_EMAIL,
        password: String = DEMO_PASSWORD,
    ) = post("/auth/login", """{"email":"$email","password":"$password"}""")

    private fun NetworkResponse.json() = JSONObject(data.decodeToString())

    private suspend fun accessToken() = login().json().getString("access_token")

    @Test
    fun `only the demo account signs in`() =
        runBlocking {
            val tokens = login().json()
            val session = tokens.getString("refresh_token").removePrefix("demo-refresh.")
            assertEquals("demo-access.$session.${clock.millis + HOUR}", tokens.getString("access_token"))
            assertEquals(3600, tokens.getInt("expires_in"))

            assertEquals(401, login(password = "demo12345").statusCode)
            assertEquals(401, login(email = "Demo@syzygy.dev").statusCode)
            assertEquals(401, post("/auth/login", "not JSON").statusCode)
        }

    @Test
    fun `only its own refresh token is accepted`() =
        runBlocking {
            val tokens = login().json()
            clock.millis += 1
            val refreshed =
                post("/auth/refresh", "grant_type=refresh_token&refresh_token=${tokens.getString("refresh_token")}")
            assertEquals(200, refreshed.statusCode)
            assertNotEquals(tokens.getString("access_token"), refreshed.json().getString("access_token"))

            assertEquals(401, post("/auth/refresh", "grant_type=refresh_token&refresh_token=demo-refresh").statusCode)
            assertEquals(401, post("/auth/refresh").statusCode)
        }

    @Test
    fun `me and items need a demo access token that has not expired`() =
        runBlocking {
            val token = accessToken()
            assertEquals("""{"name":"Demo User","email":"demo@syzygy.dev"}""", get("/me", token).data.decodeToString())
            listOf("/me", "/items").forEach { path ->
                assertEquals(path, 200, get(path, token).statusCode)
                listOf(null, "access", "demo-access..${clock.millis + 1}", "demo-access.x").forEach {
                    assertEquals("$path $it", 401, get(path, it).statusCode)
                }
            }

            clock.millis += HOUR - 1
            assertEquals(200, get("/me", token).statusCode)
            clock.millis += 1
            assertEquals(401, get("/me", token).statusCode)
        }

    @Test
    fun `a session that signed out is refused, and a restart keeps the others`() =
        runBlocking {
            val tokens = login().json()
            val token = tokens.getString("access_token")
            assertEquals(200, DemoBackend(clock, latencyMs = 0).execute(request("/me", token)).statusCode)

            backend.execute(request("/auth/logout", token, NetworkMethod.POST))
            assertEquals(401, get("/me", token).statusCode)
            val refresh = "refresh_token=${tokens.getString("refresh_token")}"
            assertEquals(401, post("/auth/refresh", refresh).statusCode)
        }

    @Test
    fun `there are 45 items, each an hour older than the one before`() =
        runBlocking {
            val token = accessToken()
            val pages = (1..4).map { get("/items?page=$it&page_size=20", token).json() }
            assertEquals(listOf(20, 20, 5, 0), pages.map { it.getJSONArray("items").length() })
            assertEquals(listOf(1, 2, 3, 4), pages.map { it.getInt("page") })
            assertTrue(pages.all { it.getInt("total") == 45 && it.getInt("page_size") == 20 })

            val items =
                pages.flatMap {
                        page ->
                    page.getJSONArray("items").let { all -> List(all.length(), all::getJSONObject) }
                }
            assertEquals((1..45).map { "Activity $it" }, items.map { it.getString("title") })
            assertEquals(45, items.map { it.getString("id") }.distinct().size)
            val dates = items.map { Instant.parse(it.getString("created_at")) }
            assertEquals(Duration.ofMinutes(5), Duration.between(dates.first(), clock.now().toInstant()))
            assertTrue(dates.zipWithNext().all { (newer, older) -> Duration.between(older, newer).toHours() == 1L })
        }

    @Test
    fun `anything else is not found`() =
        runBlocking {
            val token = accessToken()
            assertEquals(204, post("/auth/logout").statusCode)
            assertEquals(404, get("/other", token).statusCode)
            assertEquals(404, get("/auth/login", token).statusCode)
            assertEquals(404, get("/me", token, base = "https://api.example.test").statusCode)
            assertEquals(404, get("/me", token, base = "https://demo.invalid.example.test").statusCode)
            assertEquals(404, get("/a b", token).statusCode)
        }
}
