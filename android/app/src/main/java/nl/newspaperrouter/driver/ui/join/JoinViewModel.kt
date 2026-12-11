package nl.newspaperrouter.driver.ui.join

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.newspaperrouter.driver.data.join.JoinRepository

/** Holds the Join screen state; joins through [repository] on [dispatcher]. */
class JoinViewModel(private val repository: JoinRepository, private val dispatcher: CoroutineDispatcher) :
    ViewModel() {
    private val mutableUiState = MutableStateFlow<JoinUiState>(JoinUiState.Ready)

    /** Current screen state. */
    val uiState: StateFlow<JoinUiState> = mutableUiState.asStateFlow()

    /** Joins with the invite link in [pastedText]. */
    fun join(pastedText: String) {
        mutableUiState.value = JoinUiState.Ready
    }
}
