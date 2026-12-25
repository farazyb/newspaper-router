package nl.newspaperrouter.driver.data.address

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import nl.newspaperrouter.driver.data.api.lenientJson
import nl.newspaperrouter.driver.data.api.parseErrorCode
import nl.newspaperrouter.driver.data.days.DeliveryPoint
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val ADDRESS_WAIT_SECONDS = 15L

@Serializable
private data class SuggestionAnswer(
    @SerialName("bag_address_id") val bagAddressId: String,
    val street: String,
    val number: Int,
    val letter: String,
    val addition: String,
    val postcode: String,
    val city: String,
)

@Serializable
private data class PickedAddress(
    val street: String,
    val number: String,
    @SerialName("bag_address_id") val bagAddressId: String,
)

/** The server answered an address call with error [code], saving nothing. */
class AddressRefusedException(val code: String?) : IOException("The server refused the address call: $code")

/**
 * Calls the address routes of one day on the backend at [baseUrl], e.g. `http://localhost:8000`.
 *
 * It waits 15 s for an answer: the server gives PDOK 10 s, and a shorter or equal wait would hide its
 * "address register is down" answer.
 */
class AddressApiClient(httpClient: OkHttpClient, private val baseUrl: String) {
    private val client = httpClient.newBuilder().readTimeout(ADDRESS_WAIT_SECONDS, TimeUnit.SECONDS).build()

    /**
     * Fetches the addresses closest to [text] in the municipality of the day [dayId]. Blocks the calling thread;
     * throws [AddressRefusedException] when the server answers with an error, [IOException] when the call fails.
     */
    fun search(dayId: Long, text: String): List<Suggestion> {
        val url = addressesUrl(dayId).newBuilder().addQueryParameter("q", text).build()
        val answer = execute(Request.Builder().url(url).build())
        return try {
            lenientJson.decodeFromString<List<SuggestionAnswer>>(answer).map(::toSuggestion)
        } catch (e: SerializationException) {
            throw IOException("Addresses reply is not a list of addresses", e)
        }
    }

    /**
     * Saves the address [bagAddressId] for the line of [stop]. Blocks the calling thread; throws
     * [AddressRefusedException] when the server answers with an error, [IOException] when the call fails.
     */
    fun save(stop: CheckedStop, bagAddressId: String) {
        val picked = PickedAddress(stop.street, stop.number, bagAddressId)
        val body = Json.encodeToString(picked).toRequestBody("application/json".toMediaType())
        execute(Request.Builder().url(addressesUrl(stop.dayId)).post(body).build())
    }

    private fun addressesUrl(dayId: Long): HttpUrl = "$baseUrl/api/days/$dayId/addresses".toHttpUrl()

    private fun execute(request: Request): String = client.newCall(request).execute().use { response ->
        val text = response.body.string()
        if (!response.isSuccessful) throw AddressRefusedException(parseErrorCode(text))
        text
    }
}

private fun toSuggestion(answer: SuggestionAnswer) = Suggestion(
    answer.bagAddressId,
    DeliveryPoint(answer.street, answer.number, answer.letter, answer.addition, answer.postcode, answer.city),
)
