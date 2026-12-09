package nl.newspaperrouter.driver.ui.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.newspaperrouter.driver.data.health.HealthRepository

/** Holds the Server status screen state; fetches health from [repository] on [dispatcher]. */
class StatusViewModel(
    private val repository: HealthRepository,
    private val dispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<StatusUiState>(StatusUiState.Loading)

    /** Current screen state. */
    val uiState: StateFlow<StatusUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    /** Fetches the health again, showing [StatusUiState.Loading] while it waits. */
    fun retry() {
        mutableUiState.value = StatusUiState.Loading
        load()
    }

    private fun load() {
        viewModelScope.launch(dispatcher) {
            val health = repository.fetchHealth()
            mutableUiState.value = if (health == null) StatusUiState.Unreachable else StatusUiState.Loaded(health)
        }
    }
}
