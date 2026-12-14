package nl.newspaperrouter.driver.data.version

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory record of whether the server said this app version is too old. */
class AppVersionRepository {
    private val tooOld = MutableStateFlow(false)

    /** Whether the server said this app version is too old; stays true from then on. */
    val appTooOld: StateFlow<Boolean> = tooOld.asStateFlow()

    /** Records that the server said this app version is too old. */
    fun markTooOld() {
        tooOld.value = true
    }
}
