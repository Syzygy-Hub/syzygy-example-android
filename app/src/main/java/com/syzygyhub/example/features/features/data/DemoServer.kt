package com.syzygyhub.example.features.features.data

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.util.concurrent.atomic.AtomicInteger

/** Base URL of the in-app server. The host never resolves; [DemoServer] answers first. */
const val DEMO_SERVER_URL = "https://demo.invalid"

/**
 * A server inside the app, plugged into OkHttp as an interceptor, so the Services network
 * client runs as it would against a real one without opening a connection.
 *
 * @param latencyMs How long each answer takes.
 */
class DemoServer(private val latencyMs: Long = 250) : Interceptor {
    private val failures = AtomicInteger()
    private val refreshes = AtomicInteger()

    /** How many refresh requests have arrived. */
    val refreshCount: Int get() = refreshes.get()

    /** The next `GET /items` answers 500. */
    fun failNextItemsRequest() {
        failures.set(1)
    }

    fun client(): OkHttpClient = OkHttpClient.Builder().addInterceptor(this).build()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        Thread.sleep(latencyMs)
        return when (request.url.encodedPath) {
            "/items" -> items(request)
            "/auth/refresh" -> refresh(request)
            "/profile" -> profile(request)
            else -> respond(request, 404)
        }
    }

    private fun items(request: Request): Response =
        if (failures.getAndSet(0) > 0) {
            respond(request, 500)
        } else {
            respond(request, 200, """{"items":["Foundation","Core","Services","AI","UI"]}""")
        }

    private fun refresh(request: Request): Response {
        val number = refreshes.incrementAndGet()
        return respond(
            request,
            200,
            """{"access_token":"$ACCESS_PREFIX$number","refresh_token":"demo-refresh","expires_in":3600}""",
        )
    }

    private fun profile(request: Request): Response {
        val accepted = request.header("Authorization")?.startsWith("Bearer $ACCESS_PREFIX") == true
        return respond(request, if (accepted) 200 else 401)
    }

    private fun respond(
        request: Request,
        status: Int,
        body: String = "",
    ): Response =
        Response
            .Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(status)
            .message("Demo")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()

    companion object {
        /** Prefix of every access token the server accepts. */
        const val ACCESS_PREFIX = "demo-valid-"
    }
}
