package nl.newspaperrouter.driver.data.api

import nl.newspaperrouter.driver.data.version.AppVersionRepository
import okhttp3.Interceptor
import okhttp3.Response

private const val UPGRADE_REQUIRED = 426
private const val APP_TOO_OLD = "app_too_old"
private const val MAX_ERROR_BYTES = 4096L

/** Spots the server's `426 app_too_old` answer and records it in [appVersionRepository]. */
class AppTooOldInterceptor(private val appVersionRepository: AppVersionRepository) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == UPGRADE_REQUIRED && readErrorCode(response) == APP_TOO_OLD) {
            appVersionRepository.markTooOld()
        }
        return response
    }
}

private fun readErrorCode(response: Response): String? = parseErrorCode(response.peekBody(MAX_ERROR_BYTES).string())
