package nl.newspaperrouter.driver.data.health

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

/** Calls `GET /api/health` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class HealthApiClient(
    private val httpClient: OkHttpClient,
    private val baseUrl: String,
) {
    /** Fetches the current [Health]. Blocks the calling thread. */
    fun fetchHealth(): Health {
        val request = Request.Builder().url("$baseUrl/api/health").build()
        return httpClient.newCall(request).execute().use { response ->
            Json.decodeFromString(response.body.string())
        }
    }
}
