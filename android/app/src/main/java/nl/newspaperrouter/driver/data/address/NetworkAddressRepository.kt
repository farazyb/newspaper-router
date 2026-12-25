package nl.newspaperrouter.driver.data.address

import java.io.IOException

/** [AddressRepository] that talks to the backend through [apiClient]. */
class NetworkAddressRepository(private val apiClient: AddressApiClient) : AddressRepository {
    override suspend fun search(stop: CheckedStop, text: String): SearchResult = try {
        SearchResult.Found(apiClient.search(stop.dayId, text))
    } catch (_: IOException) {
        SearchResult.Failed
    }

    override suspend fun save(stop: CheckedStop, suggestion: Suggestion): SaveResult = try {
        apiClient.save(stop, suggestion.bagAddressId)
        SaveResult.SAVED
    } catch (_: IOException) {
        SaveResult.FAILED
    }
}
