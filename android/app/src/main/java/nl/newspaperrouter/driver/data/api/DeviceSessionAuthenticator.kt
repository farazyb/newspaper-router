package nl.newspaperrouter.driver.data.api

import kotlinx.coroutines.runBlocking
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Answers every `401` by dropping the device session in [deviceSessionRepository]; never retries the call.
 * Runs on the calling thread: calls must run off the main thread.
 */
class DeviceSessionAuthenticator(private val deviceSessionRepository: DeviceSessionRepository) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        runBlocking { deviceSessionRepository.clear() }
        return null
    }
}
