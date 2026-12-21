package nl.newspaperrouter.driver.data.days

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import nl.newspaperrouter.driver.data.api.lenientJson
import nl.newspaperrouter.driver.data.api.parseErrorCode
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeParseException

private const val NOT_A_ROUTE_LIST = "not_a_route_list"

@Serializable
private data class StopAnswer(val street: String, val number: String, val titles: List<String>)

@Serializable
private data class DayAnswer(
    @SerialName("district_code") val districtCode: String,
    @SerialName("district_name") val districtName: String,
    @SerialName("delivery_date") val deliveryDate: String,
    val stops: List<StopAnswer>,
)

/** The server says the uploaded file is not a route list. */
class NotARouteListException : Exception("The file is not a route list")

/** Calls `GET /api/days` and `POST /api/days` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class DaysApiClient(private val httpClient: OkHttpClient, private val baseUrl: String) {
    /** Fetches the days. Blocks the calling thread; throws [IOException] when the call fails. */
    fun fetchDays(): List<Day> {
        val request = Request.Builder().url("$baseUrl/api/days").build()
        return httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Days call failed with HTTP ${response.code}")
            parseDays(response.body.string())
        }
    }

    /**
     * Sends [pdf] as the body of the upload. Blocks the calling thread.
     * Throws [NotARouteListException] when the server refuses the file, [IOException] when the call fails.
     */
    fun upload(pdf: ByteArray) {
        val body = pdf.toRequestBody("application/pdf".toMediaType())
        val request = Request.Builder().url("$baseUrl/api/days").post(body).build()
        httpClient.newCall(request).execute().use { response ->
            if (response.isSuccessful) return
            if (parseErrorCode(response.body.string()) == NOT_A_ROUTE_LIST) throw NotARouteListException()
            throw IOException("Upload failed with HTTP ${response.code}")
        }
    }
}

private fun toDay(answer: DayAnswer) = Day(
    districtCode = answer.districtCode,
    districtName = answer.districtName,
    deliveryDate = LocalDate.parse(answer.deliveryDate),
    stops = answer.stops.map { Stop(it.street, it.number, it.titles) },
)

private fun parseDays(text: String): List<Day> = try {
    lenientJson.decodeFromString<List<DayAnswer>>(text).map(::toDay)
} catch (e: SerializationException) {
    throw IOException("Days reply is not a list of days", e)
} catch (e: DateTimeParseException) {
    throw IOException("Days reply has a date that is not a date", e)
}
