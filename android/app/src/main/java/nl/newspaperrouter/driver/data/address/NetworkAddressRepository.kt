package nl.newspaperrouter.driver.data.address

import nl.newspaperrouter.driver.data.days.Day
import java.io.IOException
import java.time.LocalDate

private const val STOP_NOT_FOUND = "stop_not_found"
private const val LOOKUP_UNAVAILABLE = "address_lookup_unavailable"
private const val ALREADY_RESOLVED = "line_already_resolved"

/** [AddressRepository] that talks to the backend through [apiClient]. */
class NetworkAddressRepository(private val apiClient: AddressApiClient) : AddressRepository {
    override suspend fun search(stop: CheckedStop, text: String): SearchResult = try {
        SearchResult.Found(apiClient.search(stop.dayId, text))
    } catch (e: AddressRefusedException) {
        when (e.code) {
            STOP_NOT_FOUND -> SearchResult.StopGone
            LOOKUP_UNAVAILABLE -> SearchResult.AddressesUnavailable
            else -> SearchResult.Failed
        }
    } catch (_: IOException) {
        SearchResult.Failed
    }

    override suspend fun save(stop: CheckedStop, suggestion: Suggestion): SaveResult = try {
        apiClient.save(stop, suggestion.bagAddressId)
        SaveResult.Saved(Day("", "", LocalDate.MIN, emptyList(), 0))
    } catch (e: AddressRefusedException) {
        when (e.code) {
            ALREADY_RESOLVED -> SaveResult.AlreadyResolved
            STOP_NOT_FOUND -> SaveResult.StopGone
            LOOKUP_UNAVAILABLE -> SaveResult.AddressesUnavailable
            else -> SaveResult.Failed
        }
    } catch (_: IOException) {
        SaveResult.Failed
    }
}
