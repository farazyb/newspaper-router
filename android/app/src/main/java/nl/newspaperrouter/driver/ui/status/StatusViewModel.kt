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
        viewModelScope.launch(dispatcher) {
            mutableUiState.value = StatusUiState.Loaded(checkNotNull(repository.fetchHealth()))
        }
    }

    /** Fetches the health again. */
    fun retry() = Unit
}
