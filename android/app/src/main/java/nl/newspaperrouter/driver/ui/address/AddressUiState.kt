package nl.newspaperrouter.driver.ui.address

import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.address.Suggestion
import nl.newspaperrouter.driver.data.days.Day

/** Where the lookup or the save of the Check address screen stands. */
enum class AddressStatus {
    LOOKING,
    LOOKED_UP,
    SAVING,
}

/** What started the running lookup: opening the stop, the search button or Try again. */
enum class LookupFrom { OPENING, SEARCH, RETRY }

/** Why the lookup offers no addresses. */
enum class LookupProblem { NONE_FOUND, ADDRESSES_UNAVAILABLE, FAILED }

/** Why the picked address was not saved. */
enum class SaveProblem { ADDRESSES_UNAVAILABLE, FAILED }

/** How the check of a stop ended on its own. */
enum class AddressOutcome { SAVED, ALREADY_RESOLVED, STOP_GONE }

/**
 * What the Check address screen shows for [stop], number [position] of the [total] stops being checked; [outcome]
 * is set once the check of this stop has nothing left to do, with [savedDay] when it saved an address.
 */
data class AddressUiState(
    val stop: CheckedStop,
    val typed: String = "",
    val status: AddressStatus = AddressStatus.LOOKING,
    val suggestions: List<Suggestion> = emptyList(),
    val selected: Suggestion? = null,
    val lookupProblem: LookupProblem? = null,
    val saveProblem: SaveProblem? = null,
    val outcome: AddressOutcome? = null,
    val lookupFrom: LookupFrom = LookupFrom.OPENING,
    val savedDay: Day? = null,
    val position: Int = 1,
    val total: Int = 1,
    /** How the check of the stop before this one ended, when the driver still has to hear it. */
    val notice: AddressOutcome? = null,
) {
    /** Whether the typed address can be looked up now. */
    val canSearch: Boolean get() = status == AddressStatus.LOOKED_UP && typed.isNotBlank()

    /** Whether the lookup failed in a way that repeating it may help. */
    val canRetry: Boolean
        get() = status == AddressStatus.LOOKED_UP &&
            (lookupProblem == LookupProblem.ADDRESSES_UNAVAILABLE || lookupProblem == LookupProblem.FAILED)

    /** Whether another stop comes after this one. */
    val canSkip: Boolean get() = position < total
}
