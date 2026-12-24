package nl.newspaperrouter.driver.data.days

/** Source of the driver's route lists, and where a shared route list PDF goes. */
interface DaysRepository {
    /** Fetches the driver's days, newest date first, or `null` when they can't be loaded. */
    suspend fun fetchDays(): List<Day>?

    /** Uploads a route list [pdf]. */
    suspend fun upload(pdf: ByteArray): UploadResult
}

/** Outcome of uploading a route list PDF. */
enum class UploadResult {
    /** The server saved the day. */
    UPLOADED,

    /** The server says the file is not a route list; nothing was saved. */
    NOT_A_ROUTE_LIST,

    /** The server finds no district by the route list's district name; nothing was saved. */
    DISTRICT_NOT_FOUND,

    /** The server could not reach the address register; nothing was saved. */
    ADDRESSES_UNAVAILABLE,

    /** The upload failed: no connection, timeout or a server error. */
    FAILED,
}
