package nl.newspaperrouter.driver.data.days

import java.io.IOException
import java.time.LocalDate

/** [DaysRepository] that talks to the backend through [apiClient]. */
class NetworkDaysRepository(private val apiClient: DaysApiClient) : DaysRepository {
    override suspend fun fetchDays(): List<Day>? = try {
        apiClient.fetchDays()
    } catch (_: IOException) {
        null
    }

    override suspend fun upload(pdf: ByteArray): UploadResult = try {
        apiClient.upload(pdf)
        UploadResult.Uploaded(Day("", "", LocalDate.MIN, emptyList(), 0))
    } catch (e: RefusedUploadException) {
        uploadResultOf(e.code)
    } catch (_: IOException) {
        UploadResult.Failed
    }
}
