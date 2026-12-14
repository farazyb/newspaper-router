package nl.newspaperrouter.driver.ui.status

import nl.newspaperrouter.driver.data.driver.DriverCode
import nl.newspaperrouter.driver.data.health.Health

/** What the Server status screen shows. */
sealed interface StatusUiState {
    /** Health is being fetched. */
    data object Loading : StatusUiState

    /** Health arrived from the backend, with the [driverCode] this phone joined as, when known. */
    data class Loaded(val health: Health, val driverCode: DriverCode?) : StatusUiState

    /** The backend can't be reached. */
    data object Unreachable : StatusUiState
}
