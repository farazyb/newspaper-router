package nl.newspaperrouter.driver.data.health

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/** Calls `GET /api/health` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class HealthApiClient(
    private val httpClient: OkHttpClient,
    private val baseUrl: String,
) {
    /** Fetches the current [Health]. Blocks the calling thread; throws [IOException] when the call fails. */
    fun fetchHealth(): Health {
        val request = Request.Builder().url("$baseUrl/api/health").build()
        return httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Health call failed with HTTP ${response.code}")
            try {
                Json.decodeFromString(response.body.string())
            } catch (e: SerializationException) {
                throw IOException("Health reply is not health JSON", e)
            }
        }
    }
}
