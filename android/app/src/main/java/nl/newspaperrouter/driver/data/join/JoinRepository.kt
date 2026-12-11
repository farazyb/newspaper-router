package nl.newspaperrouter.driver.data.join

import nl.newspaperrouter.driver.data.session.DeviceSessionStore

/** Joins this phone as a driver. */
interface JoinRepository {
    /** Swaps [inviteCode] for a device session and stores it. */
    suspend fun join(inviteCode: String): JoinResult
}

/** [JoinRepository] that asks the backend through [apiClient] and keeps the device session in [deviceSessionStore]. */
class NetworkJoinRepository(private val apiClient: JoinApiClient, private val deviceSessionStore: DeviceSessionStore) :
    JoinRepository {
    override suspend fun join(inviteCode: String): JoinResult = TODO()
}
