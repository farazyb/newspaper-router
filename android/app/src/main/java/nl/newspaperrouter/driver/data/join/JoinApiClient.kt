package nl.newspaperrouter.driver.data.join

import okhttp3.OkHttpClient

/** Calls `POST /api/app/join` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class JoinApiClient(private val httpClient: OkHttpClient, private val baseUrl: String) {
    /** Swaps [inviteCode] for a device session. Blocks the calling thread. */
    fun join(inviteCode: String): String = TODO()
}
