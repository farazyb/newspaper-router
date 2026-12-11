package nl.newspaperrouter.driver.data.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Name of the DataStore file that holds the device session; left out of backup and device transfer. */
const val DEVICE_SESSION_FILE = "device_session"

private val DEVICE_SESSION_KEY = stringPreferencesKey("device_session")

/** Keeps the device session this phone got when it joined. */
interface DeviceSessionRepository {
    /** The stored device session, or `null` before this phone joined. */
    val deviceSession: Flow<DeviceSession?>

    /** Stores [deviceSession], replacing any earlier one. */
    suspend fun save(deviceSession: DeviceSession)

    /** Forgets the stored device session, e.g. once the server no longer accepts it. */
    suspend fun clear()
}

/** [DeviceSessionRepository] in the app-private Preferences [dataStore]. */
class DataStoreDeviceSessionRepository(private val dataStore: DataStore<Preferences>) : DeviceSessionRepository {
    override val deviceSession: Flow<DeviceSession?> =
        dataStore.data.map { preferences -> preferences[DEVICE_SESSION_KEY]?.let(::DeviceSession) }

    override suspend fun save(deviceSession: DeviceSession) {
        dataStore.edit { it[DEVICE_SESSION_KEY] = deviceSession.value }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(DEVICE_SESSION_KEY) }
    }
}
