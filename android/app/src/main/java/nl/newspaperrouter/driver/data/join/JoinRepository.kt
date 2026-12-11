package nl.newspaperrouter.driver.data.join

import nl.newspaperrouter.driver.data.session.DeviceSession
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository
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
    suspend fun join(inviteCode: InviteCode): JoinResult
}

/** [JoinRepository] that asks the backend through [apiClient] and keeps the device session it gets. */
class NetworkJoinRepository(
    private val apiClient: JoinApiClient,
    private val deviceSessionRepository: DeviceSessionRepository,
) : JoinRepository {
    override suspend fun join(inviteCode: InviteCode): JoinResult = try {
        saveDeviceSession(apiClient.join(inviteCode))
    } catch (e: JoinRefusedException) {
        JoinResult.Refused(REFUSALS[e.code] ?: JoinProblem.FAILED)
    } catch (_: IOException) {
        JoinResult.Refused(JoinProblem.NO_CONNECTION)
    }

    private suspend fun saveDeviceSession(deviceSession: DeviceSession): JoinResult = try {
        deviceSessionRepository.save(deviceSession)
        JoinResult.Joined
    } catch (_: IOException) {
        JoinResult.Refused(JoinProblem.FAILED)
    }
}
