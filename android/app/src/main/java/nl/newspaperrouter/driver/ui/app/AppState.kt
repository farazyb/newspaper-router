package nl.newspaperrouter.driver.ui.app

/** Which screen the app shows. */
enum class AppState {
    /** The stored device session is still being read. */
    STARTING,

    /** No device session: the phone must join with an invite link. */
    JOIN,

    /** The phone joined. */
    HOME,

    /** The server no longer accepted the device session, so it was dropped: the phone must join again. */
    NO_ACCESS,

    /** The server said this app version is too old: the driver must install the new app. */
    TOO_OLD,
}
