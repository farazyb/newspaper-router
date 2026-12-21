package nl.newspaperrouter.driver.data.days

import java.io.IOException

/** [DaysRepository] that talks to the backend through [apiClient]. */
class NetworkDaysRepository(private val apiClient: DaysApiClient) : DaysRepository {
    override suspend fun fetchDays(): List<Day>? = try {
        apiClient.fetchDays()
    } catch (_: IOException) {
        null
    }

    override suspend fun upload(pdf: ByteArray): UploadResult = try {
        apiClient.upload(pdf)
        UploadResult.UPLOADED
    } catch (_: NotARouteListException) {
        UploadResult.NOT_A_ROUTE_LIST
    } catch (_: IOException) {
        UploadResult.FAILED
    }
}
