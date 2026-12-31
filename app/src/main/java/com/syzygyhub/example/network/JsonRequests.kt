package com.syzygyhub.example.network

import com.syzygy.services.networking.NetworkError
import com.syzygyhub.foundation.contracts.network.NetworkClientProtocol
import com.syzygyhub.foundation.contracts.network.NetworkMethod
import com.syzygyhub.foundation.contracts.network.NetworkRequest
import com.syzygyhub.foundation.errors.SyzygyError
import com.syzygyhub.foundation.errors.SyzygyErrorCode
import com.syzygyhub.foundation.errors.SyzygyErrorSeverity
import org.json.JSONException
import org.json.JSONObject
import java.time.format.DateTimeParseException

/** Why loading data failed, in words fit for the screen. */
class DataError private constructor(
    override val code: SyzygyErrorCode,
    override val message: String,
    override val underlyingError: Throwable,
) : Exception(message, underlyingError),
    SyzygyError {
    override val severity = SyzygyErrorSeverity.ERROR

    companion object {
        fun from(error: NetworkError): DataError =
            when (error.code) {
                SyzygyErrorCode.networkUnavailable ->
                    DataError(error.code, "You appear to be offline. Check your connection and try again.", error)
                SyzygyErrorCode.timeout ->
                    DataError(error.code, "The server took too long to answer. Please try again.", error)
                SyzygyErrorCode.unauthenticated ->
                    DataError(error.code, "Your session has ended. Please sign in again.", error)
                else ->
                    DataError(
                        SyzygyErrorCode.serverError,
                        "The server had a problem. Please try again later.",
                        error,
                    )
            }

        fun unreadable(cause: Exception) =
            DataError(SyzygyErrorCode.decodingFailed, "The server's answer could not be read.", cause)
    }
}

/** Sends a GET and reads the JSON answer with [read]. Every failure is a [DataError]. */
suspend fun <T> NetworkClientProtocol.getJson(
    url: String,
    read: (JSONObject) -> T,
): T =
    try {
        val response = execute(NetworkRequest(url, NetworkMethod.GET, mapOf("Accept" to "application/json")))
        read(JSONObject(response.data.decodeToString()))
    } catch (e: NetworkError) {
        throw DataError.from(e)
    } catch (e: JSONException) {
        throw DataError.unreadable(e)
    } catch (e: DateTimeParseException) {
        throw DataError.unreadable(e)
    }
