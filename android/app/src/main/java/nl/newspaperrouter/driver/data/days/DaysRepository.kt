package nl.newspaperrouter.driver.data.days

/** Source of the driver's route lists, and where a shared route list PDF goes. */
interface DaysRepository {
    /** Fetches the driver's days, newest date first, or `null` when they can't be loaded. */
    suspend fun fetchDays(): List<Day>?

    /** Uploads a route list [pdf]. */
    suspend fun upload(pdf: ByteArray): UploadResult
}

/** Outcome of uploading a route list PDF. */
sealed interface UploadResult {
    /** The server saved the [day] and answered with it. */
    data class Uploaded(val day: Day) : UploadResult

    /** The server says the file is not a route list; nothing was saved. */
    data object NotARouteList : UploadResult

    /** The server finds no district by the route list's district name; nothing was saved. */
    data object DistrictNotFound : UploadResult

    /** The server could not reach the address register; nothing was saved. */
    data object AddressesUnavailable : UploadResult

    /** The upload failed: no connection, timeout or a server error. */
    data object Failed : UploadResult
}
