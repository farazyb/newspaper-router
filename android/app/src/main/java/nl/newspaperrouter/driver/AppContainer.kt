package nl.newspaperrouter.driver

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.address.AddressApiClient
import nl.newspaperrouter.driver.data.address.NetworkAddressRepository
import nl.newspaperrouter.driver.data.api.ApiHeaderInterceptor
import nl.newspaperrouter.driver.data.api.AppTooOldInterceptor
import nl.newspaperrouter.driver.data.api.DeviceSessionAuthenticator
import nl.newspaperrouter.driver.data.api.buildUserAgent
import nl.newspaperrouter.driver.data.days.DaysApiClient
import nl.newspaperrouter.driver.data.days.MAX_PDF_BYTES
import nl.newspaperrouter.driver.data.days.NetworkDaysRepository
import nl.newspaperrouter.driver.data.days.readUpTo
import nl.newspaperrouter.driver.data.driver.DriverApiClient
import nl.newspaperrouter.driver.data.driver.NetworkDriverRepository
import nl.newspaperrouter.driver.data.join.JoinApiClient
import nl.newspaperrouter.driver.data.join.NetworkJoinRepository
import nl.newspaperrouter.driver.data.session.DEVICE_SESSION_FILE
import nl.newspaperrouter.driver.data.session.DataStoreDeviceSessionRepository
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository
import nl.newspaperrouter.driver.data.version.AppVersionRepository
import nl.newspaperrouter.driver.ui.address.AddressViewModel
import nl.newspaperrouter.driver.ui.app.AppViewModel
import nl.newspaperrouter.driver.ui.days.DaysViewModel
import nl.newspaperrouter.driver.ui.join.JoinViewModel
import okhttp3.OkHttpClient

/** Builds the app's objects by hand: one instance per app process, files in [context]. */
class AppContainer(context: Context) {
    private val deviceSessionRepository: DeviceSessionRepository =
        DataStoreDeviceSessionRepository(
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile(DEVICE_SESSION_FILE) },
        )

    private val userAgent = buildUserAgent(BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.MODEL)

    private val appVersionRepository = AppVersionRepository()

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(ApiHeaderInterceptor(BuildConfig.VERSION_CODE, userAgent, deviceSessionRepository))
        .addInterceptor(AppTooOldInterceptor(appVersionRepository))
        .authenticator(DeviceSessionAuthenticator(deviceSessionRepository))
        .build()

    private val driverRepository = NetworkDriverRepository(DriverApiClient(httpClient, BuildConfig.API_BASE_URL))

    private val joinRepository =
        NetworkJoinRepository(JoinApiClient(httpClient, BuildConfig.API_BASE_URL), deviceSessionRepository)

    /** Creates the view model that picks the app's screen. */
    fun createAppViewModel(): AppViewModel = AppViewModel(appVersionRepository, deviceSessionRepository)

    /** Creates the view model of the Join screen. */
    fun createJoinViewModel(): JoinViewModel = JoinViewModel(joinRepository, Dispatchers.IO)

    private val daysRepository = NetworkDaysRepository(DaysApiClient(httpClient, BuildConfig.API_BASE_URL))

    private val addressRepository = NetworkAddressRepository(AddressApiClient(httpClient, BuildConfig.API_BASE_URL))

    /** Creates the view model of the Check address screen. */
    fun createAddressViewModel(): AddressViewModel = AddressViewModel(addressRepository, Dispatchers.IO)

    private val contentResolver = context.contentResolver

    /** Creates the view model of the Route lists screen. */
    fun createDaysViewModel(): DaysViewModel = DaysViewModel(
        daysRepository,
        driverRepository,
        { file -> contentResolver.openInputStream(file)?.use { it.readUpTo(MAX_PDF_BYTES) } },
        Dispatchers.IO,
    )
}
