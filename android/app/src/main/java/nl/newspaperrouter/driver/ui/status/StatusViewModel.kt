package nl.newspaperrouter.driver.ui.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.newspaperrouter.driver.data.driver.DriverRepository
import nl.newspaperrouter.driver.data.health.HealthRepository

/**
 * Holds the Server status screen state; fetches health from [repository]
 * and the driver code from [driverRepository] on [dispatcher].
 */
class StatusViewModel(
    private val repository: HealthRepository,
    private val driverRepository: DriverRepository,
    private val dispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<StatusUiState>(StatusUiState.Loading)

    /** Current screen state. */
    val uiState: StateFlow<StatusUiState> = mutableUiState.asStateFlow()

    /** Fetches the health and then the driver code, showing [StatusUiState.Loading] while it waits. */
    fun refresh() {
        mutableUiState.value = StatusUiState.Loading
        viewModelScope.launch(dispatcher) {
            val health = repository.fetchHealth()
            mutableUiState.value =
                if (health == null) {
                    StatusUiState.Unreachable
                } else {
                    StatusUiState.Loaded(health, driverRepository.fetchDriverCode())
                }
        }
    }
}
