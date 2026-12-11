package nl.newspaperrouter.driver

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.api.ApiHeaders
import nl.newspaperrouter.driver.data.api.userAgentOf
import nl.newspaperrouter.driver.data.driver.DriverApiClient
import nl.newspaperrouter.driver.data.driver.NetworkDriverRepository
import nl.newspaperrouter.driver.data.health.HealthApiClient
import nl.newspaperrouter.driver.data.health.NetworkHealthRepository
import nl.newspaperrouter.driver.data.join.JoinApiClient
import nl.newspaperrouter.driver.data.join.NetworkJoinRepository
import nl.newspaperrouter.driver.data.session.DEVICE_SESSION_FILE
import nl.newspaperrouter.driver.data.session.DataStoreDeviceSessionStore
import nl.newspaperrouter.driver.data.session.DeviceSessionStore
import nl.newspaperrouter.driver.ui.app.AppViewModel
import nl.newspaperrouter.driver.ui.join.JoinViewModel
import nl.newspaperrouter.driver.ui.status.StatusViewModel
import okhttp3.OkHttpClient

/** Builds the app's objects by hand: one instance per app process, files in [context]. */
class AppContainer(context: Context) {
    private val deviceSessionStore: DeviceSessionStore =
        DataStoreDeviceSessionStore(
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(DEVICE_SESSION_FILE) },
        )

    private val userAgent = userAgentOf(BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.MODEL)

    private val httpClient = OkHttpClient.Builder().addInterceptor(ApiHeaders(userAgent, deviceSessionStore)).build()

    private val healthRepository = NetworkHealthRepository(HealthApiClient(httpClient, BuildConfig.API_BASE_URL))

    private val driverRepository = NetworkDriverRepository(DriverApiClient(httpClient, BuildConfig.API_BASE_URL))

    private val joinRepository =
        NetworkJoinRepository(JoinApiClient(httpClient, BuildConfig.API_BASE_URL), deviceSessionStore)

    /** Creates the view model that picks the app's screen. */
    fun createAppViewModel(): AppViewModel = AppViewModel(deviceSessionStore)

    /** Creates the view model of the Join screen. */
    fun createJoinViewModel(): JoinViewModel = JoinViewModel(joinRepository, Dispatchers.IO)

    /** Creates the view model of the Server status screen. */
    fun createStatusViewModel(): StatusViewModel = StatusViewModel(healthRepository, driverRepository, Dispatchers.IO)
}
