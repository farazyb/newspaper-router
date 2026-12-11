package nl.newspaperrouter.driver.data.driver

import kotlinx.serialization.Serializable

/** Code of a driver, e.g. `D001`. */
@Serializable
@JvmInline
value class DriverCode(val value: String)
