package nl.newspaperrouter.driver.ui.join

import nl.newspaperrouter.driver.data.join.JoinProblem

/** What the Join screen shows. */
sealed interface JoinUiState {
    /** Waiting for the driver to paste an invite link. */
    data object Ready : JoinUiState

    /** The server is asked to join this phone. */
    data object Joining : JoinUiState

    /** The phone did not join, for [problem]. */
    data class Refused(val problem: JoinProblem) : JoinUiState
}
