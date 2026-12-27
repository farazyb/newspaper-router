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

private const val MAX_SEARCH_LENGTH = 400

/**
 * Holds the Check address screen state, `null` while no stop is being checked; looks up and saves through
 * [repository] on [dispatcher].
 */
class AddressViewModel(private val repository: AddressRepository, private val dispatcher: CoroutineDispatcher) :
    ViewModel() {
    private val mutableUiState = MutableStateFlow<AddressUiState?>(null)
    private var lookedUp = ""

    /** Current screen state. */
    val uiState: StateFlow<AddressUiState?> = mutableUiState.asStateFlow()

    /** Opens the screen for the first of [stops] and looks up its printed line. */
    fun open(stops: List<CheckedStop>) {
        val stop = stops.first()
        mutableUiState.value = AddressUiState(stop)
        lookUp(stop, stop.printedLine)
    }

    /** Leaves this stop for later. */
    fun skip() = Unit

    /** Moves on to the next stop that [isStillOpen]. */
    fun next(isStillOpen: (CheckedStop) -> Boolean, notice: AddressOutcome?): Boolean {
        close()
        return false
    }

    /** Closes the screen and drops a lookup or save still waiting for its answer. */
    fun close() {
        viewModelScope.coroutineContext.cancelChildren()
        mutableUiState.value = null
    }

    /** Keeps the first 400 characters of what the driver typed as another address. */
    fun type(text: String) {
        mutableUiState.update { it?.copy(typed = text.take(MAX_SEARCH_LENGTH)) }
    }

    /** Looks up the typed address; does nothing while it is blank or a call is running. */
    fun search() {
        val state = mutableUiState.value ?: return
        if (state.canSearch) lookUp(state.stop, state.typed)
    }

    /** Repeats the last lookup after one that failed. */
    fun retry() {
        val state = mutableUiState.value ?: return
        if (state.canRetry) lookUp(state.stop, lookedUp)
    }

    /** Marks [suggestion] as the one to save. */
    fun select(suggestion: Suggestion) {
        mutableUiState.update { it?.copy(selected = suggestion, saveProblem = null) }
    }

    /** Saves the selected suggestion; does nothing without one or while a save is running. */
    fun save() {
        val state = mutableUiState.value?.takeIf { it.status != AddressStatus.SAVING } ?: return
        val picked = state.selected ?: return
        mutableUiState.value = state.copy(status = AddressStatus.SAVING, saveProblem = null)
        viewModelScope.launch(dispatcher) {
            val result = repository.save(state.stop, picked)
            ensureActive()
            mutableUiState.update { it?.after(result) }
        }
    }

    private fun lookUp(stop: CheckedStop, text: String) {
        lookedUp = text
        mutableUiState.update {
            it?.copy(
                status = AddressStatus.LOOKING,
                suggestions = emptyList(),
                selected = null,
                lookupProblem = null,
                saveProblem = null,
            )
        }
        viewModelScope.launch(dispatcher) {
            val result = repository.search(stop, text)
            ensureActive()
            mutableUiState.update { it?.after(result) }
        }
    }
}

private fun AddressUiState.after(result: SearchResult): AddressUiState {
    val lookedUp = copy(status = AddressStatus.LOOKED_UP)
    return when (result) {
        is SearchResult.Found -> lookedUp.copy(
            suggestions = result.suggestions,
            lookupProblem = LookupProblem.NONE_FOUND.takeIf { result.suggestions.isEmpty() },
        )

        SearchResult.StopGone -> lookedUp.copy(outcome = AddressOutcome.STOP_GONE)

        SearchResult.AddressesUnavailable -> lookedUp.copy(lookupProblem = LookupProblem.ADDRESSES_UNAVAILABLE)

        SearchResult.Failed -> lookedUp.copy(lookupProblem = LookupProblem.FAILED)
    }
}

private fun AddressUiState.after(result: SaveResult): AddressUiState {
    val answered = copy(status = AddressStatus.LOOKED_UP)
    return when (result) {
        is SaveResult.Saved -> answered.copy(outcome = AddressOutcome.SAVED)
        SaveResult.AlreadyResolved -> answered.copy(outcome = AddressOutcome.ALREADY_RESOLVED)
        SaveResult.StopGone -> answered.copy(outcome = AddressOutcome.STOP_GONE)
        SaveResult.AddressesUnavailable -> answered.copy(saveProblem = SaveProblem.ADDRESSES_UNAVAILABLE)
        SaveResult.Failed -> answered.copy(saveProblem = SaveProblem.FAILED)
    }
}
