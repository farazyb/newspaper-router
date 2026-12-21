package nl.newspaperrouter.driver.data.days

import okhttp3.OkHttpClient

/** The server says the uploaded file is not a route list. */
class NotARouteListException : Exception("The file is not a route list")

/** Calls `GET /api/days` and `POST /api/days` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class DaysApiClient(private val httpClient: OkHttpClient, private val baseUrl: String) {
    /** Fetches the days. Blocks the calling thread; throws [java.io.IOException] when the call fails. */
    fun fetchDays(): List<Day> = TODO()

    /**
     * Sends [pdf] as the body of the upload. Blocks the calling thread.
     * Throws [NotARouteListException] when the server refuses the file, [java.io.IOException] when the call fails.
     */
    fun upload(pdf: ByteArray): Unit = TODO()
}
