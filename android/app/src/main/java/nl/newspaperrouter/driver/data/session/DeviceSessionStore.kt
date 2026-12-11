package nl.newspaperrouter.driver.data.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow

/** Name of the DataStore file that holds the device session; left out of backup and device transfer. */
const val DEVICE_SESSION_FILE = "device_session"

/** Keeps the device session this phone got when it joined. */
interface DeviceSessionStore {
    /** The stored device session, or `null` before this phone joined. */
    val deviceSession: Flow<String?>

    /** Stores [deviceSession], replacing any earlier one. */
    suspend fun save(deviceSession: String)
}

/** [DeviceSessionStore] in the app-private Preferences [dataStore]. */
class DataStoreDeviceSessionStore(private val dataStore: DataStore<Preferences>) : DeviceSessionStore {
    override val deviceSession: Flow<String?>
        get() = TODO()

    override suspend fun save(deviceSession: String): Unit = TODO()
}
