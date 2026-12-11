package nl.newspaperrouter.driver.data.driver

import java.io.IOException

/** Source of the driver code this phone joined as. */
interface DriverRepository {
    /** Fetches the driver code, or `null` when the backend can't be reached. */
    suspend fun fetchDriverCode(): DriverCode?
}

/** [DriverRepository] that asks the backend through [apiClient]. */
class NetworkDriverRepository(private val apiClient: DriverApiClient) : DriverRepository {
    override suspend fun fetchDriverCode(): DriverCode? = try {
        apiClient.fetchDriverCode()
    } catch (_: IOException) {
        null
    }
}
