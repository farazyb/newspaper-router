package nl.newspaperrouter.driver.data.address

import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.DeliveryPoint

/** One BAG address the server offers for a stop, named by its [bagAddressId]. */
data class Suggestion(val bagAddressId: String, val address: DeliveryPoint)

/** A stop of the day [dayId], named by its [street] and [number] as printed; [titles] go there. */
data class CheckedStop(val dayId: Long, val street: String, val number: String, val titles: List<String>) {
    /** The line as printed on the route list, e.g. `AUDRE LORDESTR 1`. */
    val printedLine: String get() = "$street $number"
}

/** Looks up and saves the address of a stop the server could not resolve. */
interface AddressRepository {
    /** Returns the closest addresses for [text] in the municipality of the stop's day. */
    suspend fun search(stop: CheckedStop, text: String): SearchResult

    /** Saves [suggestion] as the address of the stop's printed line. */
    suspend fun save(stop: CheckedStop, suggestion: Suggestion): SaveResult
}

/** Outcome of looking up addresses. */
sealed interface SearchResult {
    /** The server answered, possibly with no [suggestions]. */
    data class Found(val suggestions: List<Suggestion>) : SearchResult

    /** The driver's route lists no longer have the stop. */
    data object StopGone : SearchResult

    /** The server could not reach the address register. */
    data object AddressesUnavailable : SearchResult

    /** The call failed: no connection, timeout or a server error. */
    data object Failed : SearchResult
}

/** Outcome of saving a picked address. */
sealed interface SaveResult {
    /** The stop has the picked address; the server answered with its [day]. */
    data class Saved(val day: Day) : SaveResult

    /** The line was given another address first; that one stays. */
    data object AlreadyResolved : SaveResult

    /** The driver's route lists no longer have the stop. */
    data object StopGone : SaveResult

    /** The server could not reach the address register; nothing was saved. */
    data object AddressesUnavailable : SaveResult

    /** The call failed: no connection, timeout or a server error. */
    data object Failed : SaveResult
}
