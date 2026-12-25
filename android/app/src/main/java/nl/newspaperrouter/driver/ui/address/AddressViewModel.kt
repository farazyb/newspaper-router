package nl.newspaperrouter.driver.ui.address

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.newspaperrouter.driver.data.address.AddressRepository
import nl.newspaperrouter.driver.data.address.CheckedStop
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
    fun open(stop: CheckedStop) = Unit

    /** Marks [suggestion] as the one to save. */
    fun select(suggestion: Suggestion) = Unit

    /** Saves the selected suggestion. */
    fun save() = Unit
}
