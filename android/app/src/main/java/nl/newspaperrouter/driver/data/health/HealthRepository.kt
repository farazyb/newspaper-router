package nl.newspaperrouter.driver.data.health

/** Source of the backend and agent [Health]. */
interface HealthRepository {
    /** Fetches the current [Health], or `null` when the backend can't be reached. */
    suspend fun fetchHealth(): Health?
}

/** [HealthRepository] that asks the backend through [apiClient]. */
class NetworkHealthRepository(
    private val apiClient: HealthApiClient,
) : HealthRepository {
    override suspend fun fetchHealth(): Health? = apiClient.fetchHealth()
}
