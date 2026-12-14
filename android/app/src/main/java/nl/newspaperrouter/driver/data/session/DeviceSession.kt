package nl.newspaperrouter.driver.data.session

import kotlinx.serialization.Serializable

/** Secret the server gave this phone when it joined; sent as a bearer token on every call. */
@Serializable
@JvmInline
value class DeviceSession(val value: String)
