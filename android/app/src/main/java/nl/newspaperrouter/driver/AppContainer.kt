package nl.newspaperrouter.driver

import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.driver.DriverApiClient
import nl.newspaperrouter.driver.data.driver.NetworkDriverRepository
import nl.newspaperrouter.driver.data.health.HealthApiClient
import nl.newspaperrouter.driver.data.health.HealthRepository
import nl.newspaperrouter.driver.data.health.NetworkHealthRepository
import nl.newspaperrouter.driver.ui.status.StatusViewModel
import okhttp3.OkHttpClient

/** Builds the app's objects by hand: one instance per app process. */
class AppContainer {
    private val healthRepository: HealthRepository =
        NetworkHealthRepository(HealthApiClient(OkHttpClient(), BuildConfig.API_BASE_URL))

    /** Creates the view model of the Server status screen. */
    fun createStatusViewModel(): StatusViewModel = StatusViewModel(
        healthRepository,
        NetworkDriverRepository(DriverApiClient(OkHttpClient(), BuildConfig.API_BASE_URL)),
        Dispatchers.IO,
    )
}
