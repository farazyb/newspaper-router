package nl.newspaperrouter.driver.ui.status

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import nl.newspaperrouter.driver.data.health.HealthRepository

/** Holds the Server status screen state; fetches health from [repository] on [dispatcher]. */
class StatusViewModel(
    private val repository: HealthRepository,
    private val dispatcher: CoroutineDispatcher,
) : ViewModel() {
    /** Current screen state. */
    val uiState: StateFlow<StatusUiState> = MutableStateFlow(StatusUiState.Loading)
}
