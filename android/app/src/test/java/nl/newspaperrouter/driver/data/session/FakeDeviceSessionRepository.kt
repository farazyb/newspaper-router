package nl.newspaperrouter.driver.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeDeviceSessionRepository(deviceSession: DeviceSession? = null) : DeviceSessionRepository {
    private val stored = MutableStateFlow(deviceSession)

    override val deviceSession: StateFlow<DeviceSession?> = stored

    override suspend fun save(deviceSession: DeviceSession) {
        stored.value = deviceSession
    }

    override suspend fun clear() {
        stored.value = null
    }
}
