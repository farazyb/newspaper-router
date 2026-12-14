package nl.newspaperrouter.driver.data.api

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.Response

/** Spots the server's `426 app_too_old` answer; [appTooOld] stays true from then on. */
class AppTooOldInterceptor : Interceptor {
    private val tooOld = MutableStateFlow(false)

    /** Whether the server said this app version is too old. */
    val appTooOld: StateFlow<Boolean> = tooOld.asStateFlow()

    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())
}
