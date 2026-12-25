package nl.newspaperrouter.driver.data.address

import java.io.IOException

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
        SaveResult.SAVED
    } catch (e: AddressRefusedException) {
        when (e.code) {
            ALREADY_RESOLVED -> SaveResult.ALREADY_RESOLVED
            STOP_NOT_FOUND -> SaveResult.STOP_GONE
            LOOKUP_UNAVAILABLE -> SaveResult.ADDRESSES_UNAVAILABLE
            else -> SaveResult.FAILED
        }
    } catch (_: IOException) {
        SaveResult.FAILED
    }
}
