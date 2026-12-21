package nl.newspaperrouter.driver.data.days

/** [DaysRepository] that talks to the backend through [apiClient]. */
class NetworkDaysRepository(private val apiClient: DaysApiClient) : DaysRepository {
    override suspend fun fetchDays(): List<Day>? = TODO()

    override suspend fun upload(pdf: ByteArray): UploadResult = TODO()
}
