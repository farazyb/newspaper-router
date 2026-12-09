package nl.newspaperrouter.driver.ui.status

import nl.newspaperrouter.driver.data.health.Health

/** What the Server status screen shows. */
sealed interface StatusUiState {
    /** Health is being fetched. */
    data object Loading : StatusUiState

    /** Health arrived from the backend. */
    data class Loaded(
        val health: Health,
    ) : StatusUiState

    /** The backend can't be reached. */
    data object Unreachable : StatusUiState
}
