package nl.newspaperrouter.driver.data.driver

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

private val lenientJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class CurrentDriver(@SerialName("driver_code") val driverCode: String)

/** Calls `GET /api/me` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class DriverApiClient(private val httpClient: OkHttpClient, private val baseUrl: String) {
    /** Fetches the driver code of the caller. Blocks the calling thread; throws [IOException] when the call fails. */
    fun fetchDriverCode(): String {
        val request = Request.Builder().url("$baseUrl/api/me").build()
        return httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Who am I call failed with HTTP ${response.code}")
            try {
                lenientJson.decodeFromString<CurrentDriver>(response.body.string()).driverCode
            } catch (e: SerializationException) {
                throw IOException("Who am I reply has no driver code", e)
            }
        }
    }
}
