package nl.newspaperrouter.driver.data.address

import kotlinx.coroutines.CompletableDeferred
import nl.newspaperrouter.driver.data.days.DeliveryPoint
import nl.newspaperrouter.driver.data.days.vouwwijk

/** The addresses closest to the printed line `DRUKKERSLN 5` of [vouwwijk], all invented. */
val drukkerslaan = listOf(
    suggestion("0000200000000005", 5, ""),
    suggestion("0000200000000015", 5, "A"),
    suggestion("0000200000000007", 7, ""),
)

val drukkerslaanStop = CheckedStop(1, "DRUKKERSLN", "5", listOf("HP"))

/** [vouwwijk] after the first of [drukkerslaan] was saved for its line. */
val vouwwijkWithDrukkerslaan = vouwwijk.copy(
    stops = vouwwijk.stops.map {
        if (it.street == drukkerslaanStop.street) it.copy(deliveryPoint = drukkerslaan.first().address) else it
    },
)

private fun suggestion(bagAddressId: String, number: Int, letter: String) =
    Suggestion(bagAddressId, DeliveryPoint("Drukkerslaan", number, letter, "", "0123EF", "Voorbeeldstad"))

/**
 * Answers each search with the next of [searchResults] and each save with the next of [saveResults], the last one
 * again when there are no more, and remembers what was asked. A `null` answer never arrives.
 */
class FakeAddressRepository(
    private val searchResults: MutableList<SearchResult?> =
        mutableListOf(SearchResult.Found(drukkerslaan)),
    private val saveResults: MutableList<SaveResult?> = mutableListOf(SaveResult.Saved(vouwwijkWithDrukkerslaan)),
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
