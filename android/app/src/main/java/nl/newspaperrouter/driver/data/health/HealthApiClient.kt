package nl.newspaperrouter.driver.data.health

import okhttp3.OkHttpClient

/** Calls `GET /api/health` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class HealthApiClient(
    private val httpClient: OkHttpClient,
    private val baseUrl: String,
) {
    /** Fetches the current [Health]. Blocks the calling thread. */
    fun fetchHealth(): Health = TODO()
}
