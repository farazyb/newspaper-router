package nl.newspaperrouter.driver.data.join

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

private val lenientJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class JoinCode(val code: String)

@Serializable
private data class AppDeviceSession(@SerialName("device_session") val deviceSession: String)

@Serializable
private data class ErrorAnswer(val code: String)

/** The server refused to join; [code] is the error code of its answer, or `null` when the answer had none. */
class JoinRefusedException(val code: String?) : Exception("Join refused with code $code")

/** Calls `POST /api/app/join` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class JoinApiClient(private val httpClient: OkHttpClient, private val baseUrl: String) {
    /**
     * Swaps [inviteCode] for a device session. Blocks the calling thread.
     * Throws [JoinRefusedException] when the server refuses, [IOException] when the call fails.
     */
    fun join(inviteCode: String): String {
        val body = Json.encodeToString(JoinCode(inviteCode)).toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url("$baseUrl/api/app/join").post(body).build()
        return httpClient.newCall(request).execute().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) throw JoinRefusedException(errorCodeOf(text))
            try {
                lenientJson.decodeFromString<AppDeviceSession>(text).deviceSession
            } catch (e: SerializationException) {
                throw IOException("Join reply is not a device session", e)
            }
        }
    }

    private fun errorCodeOf(text: String): String? = try {
        lenientJson.decodeFromString<ErrorAnswer>(text).code
    } catch (_: SerializationException) {
        null
    }
}
