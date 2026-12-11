package nl.newspaperrouter.driver.data.join

import nl.newspaperrouter.driver.data.session.DeviceSessionStore
import java.io.IOException

private val REFUSALS =
    mapOf(
        "link_invalid" to JoinProblem.LINK_INVALID,
        "link_used" to JoinProblem.LINK_USED,
        "link_expired" to JoinProblem.LINK_EXPIRED,
    )

/** Joins this phone as a driver. */
interface JoinRepository {
    /** Swaps [inviteCode] for a device session and stores it. */
    suspend fun join(inviteCode: String): JoinResult
}

/** [JoinRepository] that asks the backend through [apiClient] and keeps the device session in [deviceSessionStore]. */
class NetworkJoinRepository(private val apiClient: JoinApiClient, private val deviceSessionStore: DeviceSessionStore) :
    JoinRepository {
    override suspend fun join(inviteCode: String): JoinResult = try {
        deviceSessionStore.save(apiClient.join(inviteCode))
        JoinResult.Joined
    } catch (e: JoinRefusedException) {
        JoinResult.Refused(REFUSALS[e.code] ?: JoinProblem.FAILED)
    } catch (_: IOException) {
        JoinResult.Refused(JoinProblem.NO_CONNECTION)
    }
}
