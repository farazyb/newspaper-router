package nl.newspaperrouter.driver.ui.days

import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.driver.DriverCode

/** Whether the days could be loaded. */
enum class LoadState { LOADING, LOADED, FAILED }

/** How the last upload went. */
enum class UploadState { IDLE, UPLOADING, NOT_A_ROUTE_LIST, DISTRICT_NOT_FOUND, ADDRESSES_UNAVAILABLE, FAILED }

/** What the address check of a stop ended with that the driver still has to hear. */
enum class CheckNotice { LINE_ALREADY_RESOLVED, STOP_GONE }

/** What the Route lists screen shows. */
data class DaysUiState(
    val load: LoadState = LoadState.LOADING,
    val days: List<Day> = emptyList(),
    val upload: UploadState = UploadState.IDLE,
    val driverCode: DriverCode? = null,
    val checkNotice: CheckNotice? = null,
)
