package nl.newspaperrouter.driver.data.api

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import okhttp3.Interceptor
import okhttp3.Response

private const val UPGRADE_REQUIRED = 426
private const val APP_TOO_OLD = "app_too_old"
private const val MAX_ERROR_BYTES = 4096L

/** Spots the server's `426 app_too_old` answer; [appTooOld] stays true from then on. */
class AppTooOldInterceptor : Interceptor {
    private val tooOld = MutableStateFlow(false)

    /** Whether the server said this app version is too old. */
    val appTooOld: StateFlow<Boolean> = tooOld.asStateFlow()

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == UPGRADE_REQUIRED && readErrorCode(response) == APP_TOO_OLD) tooOld.value = true
        return response
    }
}

@Serializable
private data class ErrorCode(val code: String)

private fun readErrorCode(response: Response): String? =
    runCatching { lenientJson.decodeFromString<ErrorCode>(response.peekBody(MAX_ERROR_BYTES).string()).code }
        .getOrNull()
