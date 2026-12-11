package nl.newspaperrouter.driver.data.join

/** Outcome of joining this phone with an invite code. */
sealed interface JoinResult {
    /** The phone joined; its device session is stored. */
    data object Joined : JoinResult

    /** The phone did not join, for [problem]. */
    data class Refused(val problem: JoinProblem) : JoinResult
}

/** Why the phone did not join. */
enum class JoinProblem {
    /** The pasted text has no invite code after `#`. */
    NOT_AN_INVITE,

    /** The server does not know the invite code, or its driver was deleted. */
    LINK_INVALID,

    /** The invite link joined a device before. */
    LINK_USED,

    /** The invite link is older than its lifetime. */
    LINK_EXPIRED,

    /** The server can't be reached. */
    NO_CONNECTION,

    /** The server answered with another error. */
    FAILED,
}
