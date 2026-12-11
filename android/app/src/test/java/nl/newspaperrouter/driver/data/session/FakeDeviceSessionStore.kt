package nl.newspaperrouter.driver.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeDeviceSessionStore(deviceSession: String? = null) : DeviceSessionStore {
    private val stored = MutableStateFlow(deviceSession)

    override val deviceSession: StateFlow<String?> = stored

    override suspend fun save(deviceSession: String) {
        stored.value = deviceSession
    }
}
