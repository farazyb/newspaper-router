package nl.newspaperrouter.driver.ui.address

import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.address.Suggestion

/** Where the lookup or the save of the Check address screen stands. */
enum class AddressStatus {
    LOOKING,
    LOOKED_UP,
    SAVING,
}

/** Why the lookup offers no addresses. */
enum class LookupProblem { NONE_FOUND, ADDRESSES_UNAVAILABLE, FAILED }

/** Why the picked address was not saved. */
enum class SaveProblem { ADDRESSES_UNAVAILABLE, FAILED }

/** How the Check address screen ended on its own. */
enum class AddressOutcome { SAVED, ALREADY_RESOLVED, STOP_GONE }

/** What the Check address screen shows for [stop]; [outcome] is set once the screen has nothing left to do. */
data class AddressUiState(
    val stop: CheckedStop,
    val typed: String = "",
    val status: AddressStatus = AddressStatus.LOOKING,
    val suggestions: List<Suggestion> = emptyList(),
    val selected: Suggestion? = null,
    val lookupProblem: LookupProblem? = null,
    val saveProblem: SaveProblem? = null,
    val outcome: AddressOutcome? = null,
    val position: Int = 1,
    val total: Int = 1,
) {
    /** Whether the typed address can be looked up now. */
    val canSearch: Boolean get() = status == AddressStatus.LOOKED_UP && typed.isNotBlank()

    /** Whether the lookup failed in a way that repeating it may help. */
    val canRetry: Boolean
        get() = status == AddressStatus.LOOKED_UP &&
            (lookupProblem == LookupProblem.ADDRESSES_UNAVAILABLE || lookupProblem == LookupProblem.FAILED)
}
