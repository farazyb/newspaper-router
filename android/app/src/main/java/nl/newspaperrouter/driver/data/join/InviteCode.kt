package nl.newspaperrouter.driver.data.join

import kotlinx.serialization.Serializable

/** One-time code of an invite link: the part after `#`. */
@Serializable
@JvmInline
value class InviteCode(val value: String)
