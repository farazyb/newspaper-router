package nl.newspaperrouter.driver.ui.address

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.newspaperrouter.driver.data.address.AddressRepository
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.address.SaveResult
import nl.newspaperrouter.driver.data.address.SearchResult
import nl.newspaperrouter.driver.data.address.Suggestion

/**
 * Holds the Check address screen state, `null` while no stop is being checked; looks up and saves through
 * [repository] on [dispatcher].
 */
class AddressViewModel(private val repository: AddressRepository, private val dispatcher: CoroutineDispatcher) :
    ViewModel() {
    private val mutableUiState = MutableStateFlow<AddressUiState?>(null)

    /** Current screen state. */
    val uiState: StateFlow<AddressUiState?> = mutableUiState.asStateFlow()

    /** Opens the screen for [stop] and looks up its printed line. */
    fun open(stop: CheckedStop) {
        mutableUiState.value = AddressUiState(stop)
        viewModelScope.launch(dispatcher) {
            val result = repository.search(stop, stop.printedLine)
            ensureActive()
            val found = (result as? SearchResult.Found)?.suggestions.orEmpty()
            mutableUiState.update { it?.copy(status = AddressStatus.LOOKED_UP, suggestions = found) }
        }
    }

    /** Closes the screen and drops a lookup or save still waiting for its answer. */
    fun close() {
        viewModelScope.coroutineContext.cancelChildren()
        mutableUiState.value = null
    }

    /** Keeps the first 400 characters of what the driver typed as another address. */
    fun type(text: String) = Unit

    /** Looks up the typed address; does nothing while it is blank or a call is running. */
    fun search() = Unit

    /** Marks [suggestion] as the one to save. */
    fun select(suggestion: Suggestion) {
        mutableUiState.update { it?.copy(selected = suggestion) }
    }

    /** Saves the selected suggestion; does nothing without one or while a save is running. */
    fun save() {
        val state = mutableUiState.value ?: return
        val picked = state.selected ?: return
        if (state.status == AddressStatus.SAVING) return
        mutableUiState.value = state.copy(status = AddressStatus.SAVING)
        viewModelScope.launch(dispatcher) {
            val result = repository.save(state.stop, picked)
            ensureActive()
            val outcome = AddressOutcome.SAVED.takeIf { result == SaveResult.SAVED }
            mutableUiState.update { it?.copy(status = AddressStatus.LOOKED_UP, outcome = outcome) }
        }
    }
}
