package nl.newspaperrouter.driver.data.driver

import okhttp3.OkHttpClient

/** Calls `GET /api/me` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class DriverApiClient(private val httpClient: OkHttpClient, private val baseUrl: String) {
    /** Fetches the driver code of the caller. Blocks the calling thread. */
    fun fetchDriverCode(): String = TODO()
}
