package nl.newspaperrouter.driver.data.session

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DataStoreDeviceSessionRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `has no device session before the phone joined`() = runTest {
        withRepository { assertNull(it.deviceSession.first()) }
    }

    @Test
    fun `a device session stored before a restart is read back after it`() = runTest {
        withRepository { it.save(DeviceSession("session-1")) }

        withRepository { assertEquals(DeviceSession("session-1"), it.deviceSession.first()) }
    }

    @Test
    fun `a dropped device session stays gone after a restart`() = runTest {
        withRepository {
            it.save(DeviceSession("session-1"))
            it.clear()
        }

        withRepository { assertNull(it.deviceSession.first()) }
    }

    private suspend fun withRepository(use: suspend (DeviceSessionRepository) -> Unit) {
        val job = Job()
        val dataStore =
            PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) {
                File(folder.root, "$DEVICE_SESSION_FILE.preferences_pb")
            }
        try {
            use(DataStoreDeviceSessionRepository(dataStore))
        } finally {
            job.cancelAndJoin()
        }
    }
}
