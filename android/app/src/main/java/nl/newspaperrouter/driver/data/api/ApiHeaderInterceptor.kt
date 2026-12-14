package nl.newspaperrouter.driver.data.api

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.newspaperrouter.driver.data.session.DeviceSession
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository
import okhttp3.Interceptor
import okhttp3.Response

/**
 * User agent of the driver app, e.g. `NewspaperRouter/0.1.0 (Android 16; Pixel 9)`.
 * Characters a header can't carry become `?`.
 */
fun buildUserAgent(versionName: String, androidRelease: String, model: String): String {
    val userAgent = "NewspaperRouter/$versionName (Android $androidRelease; $model)"
    return userAgent.map { if (it in ' '..'~') it else '?' }.joinToString("")
}

/** `Authorization` header value that carries [deviceSession]. */
fun formatBearer(deviceSession: DeviceSession): String = "Bearer ${deviceSession.value}"

/**
 * Adds [appVersion] (the app's version code) and [userAgent] to every call and, once this phone joined, its device
 * session as a bearer token.
 * Reads the stored device session on the calling thread, so calls must run off the main thread.
 */
class ApiHeaderInterceptor(
    private val appVersion: Int,
    private val userAgent: String,
    private val deviceSessionRepository: DeviceSessionRepository,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("X-App-Version", appVersion.toString())
            .header("User-Agent", userAgent)
        runBlocking { deviceSessionRepository.deviceSession.first() }?.let {
            request.header("Authorization", formatBearer(it))
        }
        return chain.proceed(request.build())
    }
}
