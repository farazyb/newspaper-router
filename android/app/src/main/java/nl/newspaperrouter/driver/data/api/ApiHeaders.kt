package nl.newspaperrouter.driver.data.api

import nl.newspaperrouter.driver.data.session.DeviceSessionStore
import okhttp3.Interceptor
import okhttp3.Response

/** User agent of the driver app, e.g. `NewspaperRouter/0.1.0 (Android 16; Pixel 9)`. */
fun userAgentOf(versionName: String, androidRelease: String, model: String): String = TODO()

/** Adds [userAgent] to every call and, once this phone joined, its device session as a bearer token. */
class ApiHeaders(private val userAgent: String, private val deviceSessionStore: DeviceSessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = TODO()
}
