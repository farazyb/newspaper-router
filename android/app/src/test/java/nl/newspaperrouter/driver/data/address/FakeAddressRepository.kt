package nl.newspaperrouter.driver.data.address

import kotlinx.coroutines.CompletableDeferred
import nl.newspaperrouter.driver.data.days.DeliveryPoint

/** The real addresses closest to the printed line `AUDRE LORDESTR 1`, which no address matches exactly. */
val audreLordestraat = listOf(
    suggestion("0034200000111452", 1, "A"),
    suggestion("0034200000114753", 1, "B"),
    suggestion("0034200000112343", 5, ""),
)

val audreLordestraatStop = CheckedStop(1, "AUDRE LORDESTR", "1", listOf("NRC"))

private fun suggestion(bagAddressId: String, number: Int, letter: String) =
    Suggestion(bagAddressId, DeliveryPoint("Audre Lordestraat", number, letter, "", "1349NC", "Almere"))

/**
 * Answers each search with the next of [searchResults] and each save with the next of [saveResults], the last one
 * again when there are no more, and remembers what was asked. A `null` answer never arrives.
 */
class FakeAddressRepository(
    private val searchResults: MutableList<SearchResult?> =
        mutableListOf(SearchResult.Found(audreLordestraat)),
    private val saveResults: MutableList<SaveResult?> = mutableListOf(SaveResult.SAVED),
) : AddressRepository {
    val searches = mutableListOf<Pair<CheckedStop, String>>()
    val saves = mutableListOf<Pair<CheckedStop, Suggestion>>()

    override suspend fun search(stop: CheckedStop, text: String): SearchResult {
        searches += stop to text
        return next(searchResults)
    }

    override suspend fun save(stop: CheckedStop, suggestion: Suggestion): SaveResult {
        saves += stop to suggestion
        return next(saveResults)
    }

    private suspend fun <T> next(results: MutableList<T?>): T {
        val result = if (results.size > 1) results.removeAt(0) else results.first()
        return result ?: CompletableDeferred<T>().await()
    }
}
