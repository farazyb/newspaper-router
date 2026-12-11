package nl.newspaperrouter.driver.ui.join

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.newspaperrouter.driver.data.join.JoinProblem
import nl.newspaperrouter.driver.data.join.JoinRepository
import nl.newspaperrouter.driver.data.join.JoinResult
import nl.newspaperrouter.driver.data.join.parseInviteCode

/** Holds the Join screen state; joins through [repository] on [dispatcher]. */
class JoinViewModel(private val repository: JoinRepository, private val dispatcher: CoroutineDispatcher) :
    ViewModel() {
    private val mutableUiState = MutableStateFlow<JoinUiState>(JoinUiState.Ready)

    /** Current screen state. */
    val uiState: StateFlow<JoinUiState> = mutableUiState.asStateFlow()

    /**
     * Joins with the invite link in [pastedText], showing [JoinUiState.Joining] while the server answers;
     * ready again once joined, for when the phone loses access later.
     * Text without an invite code is refused without asking the server.
     */
    fun join(pastedText: String) {
        val inviteCode = parseInviteCode(pastedText)
        if (inviteCode == null) {
            mutableUiState.value = JoinUiState.Refused(JoinProblem.NOT_AN_INVITE)
            return
        }
        mutableUiState.value = JoinUiState.Joining
        viewModelScope.launch(dispatcher) {
            mutableUiState.value =
                when (val result = repository.join(inviteCode)) {
                    JoinResult.Joined -> JoinUiState.Ready
                    is JoinResult.Refused -> JoinUiState.Refused(result.problem)
                }
        }
    }
}
