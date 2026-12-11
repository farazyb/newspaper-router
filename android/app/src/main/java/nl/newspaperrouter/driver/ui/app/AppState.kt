package nl.newspaperrouter.driver.ui.app

/** Which screen the app shows. */
enum class AppState {
    /** The stored device session is still being read. */
    STARTING,

    /** No device session: the phone must join with an invite link. */
    JOIN,

    /** The phone joined. */
    HOME,
}
