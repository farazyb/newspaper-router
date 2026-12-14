package nl.newspaperrouter.driver.data.api

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Answers a `401` for the device session stored in [deviceSessionRepository] by dropping it; a `401` for an older
 * device session leaves the stored one. Never retries the call.
 * Runs on the calling thread: calls must run off the main thread.
 */
class DeviceSessionAuthenticator(private val deviceSessionRepository: DeviceSessionRepository) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val sentBearer = response.request.header("Authorization")
        runBlocking {
            val stored = deviceSessionRepository.deviceSession.first()
            if (stored != null && sentBearer == formatBearer(stored)) deviceSessionRepository.clear()
        }
        return null
    }
}
