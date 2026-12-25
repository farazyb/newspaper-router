package nl.newspaperrouter.driver.data.address

/** [AddressRepository] that talks to the backend through [apiClient]. */
class NetworkAddressRepository(private val apiClient: AddressApiClient) : AddressRepository {
    override suspend fun search(stop: CheckedStop, text: String): SearchResult = SearchResult.Failed

    override suspend fun save(stop: CheckedStop, suggestion: Suggestion): SaveResult = SaveResult.FAILED
}
