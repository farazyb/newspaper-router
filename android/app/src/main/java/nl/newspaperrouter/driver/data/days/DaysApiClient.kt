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
import java.util.concurrent.TimeUnit

private const val NOT_A_ROUTE_LIST = "not_a_route_list"
private const val DISTRICT_NOT_FOUND = "district_not_found"
private const val ADDRESS_LOOKUP_UNAVAILABLE = "address_lookup_unavailable"
private const val UPLOAD_WAIT_MINUTES = 2L

@Serializable
internal data class DeliveryPointAnswer(
    @SerialName("bag_address_id") val bagAddressId: String,
    val street: String,
    val number: Int,
    val letter: String,
    val addition: String,
    val postcode: String,
    val city: String,
)

@Serializable
private data class TitleAnswer(val code: String, val count: Int?, val days: String, val name: String)

@Serializable
private data class StopAnswer(
    val street: String,
    val number: String,
    val titles: List<TitleAnswer>,
    val notes: List<String>,
    @SerialName("new_subscriber") val newSubscriber: Boolean,
    @SerialName("delivery_point") val deliveryPoint: DeliveryPointAnswer? = null,
)

@Serializable
private data class DayAnswer(
    val id: Long,
    @SerialName("district_code") val districtCode: String,
    @SerialName("district_name") val districtName: String,
    @SerialName("delivery_date") val deliveryDate: String,
    val stops: List<StopAnswer>,
    val mutations: List<String>,
)

/** The server refused the uploaded route list with error [code], saving nothing. */
class RefusedUploadException(val code: String) : Exception("The server refused the route list: $code")

/** Calls `GET /api/days` and `POST /api/days` on the backend at [baseUrl], e.g. `http://localhost:8000`. */
class DaysApiClient(private val httpClient: OkHttpClient, private val baseUrl: String) {
    private val uploadClient = httpClient.newBuilder().readTimeout(UPLOAD_WAIT_MINUTES, TimeUnit.MINUTES).build()

    /** Fetches the days. Blocks the calling thread; throws [IOException] when the call fails. */
    fun fetchDays(): List<Day> {
        val request = Request.Builder().url("$baseUrl/api/days").build()
        return httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Days call failed with HTTP ${response.code}")
            parseDays(response.body.string())
        }
    }

    /**
     * Sends [pdf] as the body of the upload and returns the saved day. It waits up to two minutes, as the server
     * looks up the addresses of a district's new stops. Blocks the calling thread. Throws [RefusedUploadException]
     * when the server refuses the file as not a route list, its district as not found or cannot look up the
     * addresses, [IOException] when the call fails otherwise.
     */
    fun upload(pdf: ByteArray): Day {
        val body = pdf.toRequestBody("application/pdf".toMediaType())
        val request = Request.Builder().url("$baseUrl/api/days").post(body).build()
        uploadClient.newCall(request).execute().use { response ->
            if (response.isSuccessful) return parseDay(response.body.string())
            val code = parseErrorCode(response.body.string())
            if (code in REFUSALS) throw RefusedUploadException(checkNotNull(code))
            throw IOException("Upload failed with HTTP ${response.code}")
        }
    }
}

private val REFUSALS = setOf(NOT_A_ROUTE_LIST, DISTRICT_NOT_FOUND, ADDRESS_LOOKUP_UNAVAILABLE)

/** Upload result the server's refusal [code] stands for. */
fun uploadResultOf(code: String) = when (code) {
    DISTRICT_NOT_FOUND -> UploadResult.DistrictNotFound
    ADDRESS_LOOKUP_UNAVAILABLE -> UploadResult.AddressesUnavailable
    else -> UploadResult.NotARouteList
}

internal fun toDeliveryPoint(answer: DeliveryPointAnswer) =
    DeliveryPoint(answer.street, answer.number, answer.letter, answer.addition, answer.postcode, answer.city)

private fun toStop(answer: StopAnswer) = Stop(
    street = answer.street,
    number = answer.number,
    titles = answer.titles.map { Title(it.code, it.count, it.days, it.name) },
    deliveryPoint = answer.deliveryPoint?.let(::toDeliveryPoint),
    notes = answer.notes,
    newSubscriber = answer.newSubscriber,
)

private fun toDay(answer: DayAnswer) = Day(
    districtCode = answer.districtCode,
    districtName = answer.districtName,
    deliveryDate = LocalDate.parse(answer.deliveryDate),
    stops = answer.stops.map(::toStop),
    id = answer.id,
    mutations = answer.mutations,
)

private fun parseDays(text: String): List<Day> =
    parse { lenientJson.decodeFromString<List<DayAnswer>>(text).map(::toDay) }

/** The day in a reply to a write; throws [IOException] when [text] is not one. */
internal fun parseDay(text: String): Day = parse { toDay(lenientJson.decodeFromString<DayAnswer>(text)) }

private fun <T> parse(read: () -> T): T = try {
    read()
} catch (e: SerializationException) {
    throw IOException("Days reply is not in the expected shape", e)
} catch (e: DateTimeParseException) {
    throw IOException("Days reply has a date that is not a date", e)
}
