package nl.newspaperrouter.driver.data.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException

@Serializable
private data class ErrorAnswer(val code: String)

/** Returns the `code` of a server error answer, or `null` when [text] is not one. */
fun parseErrorCode(text: String): String? = try {
    lenientJson.decodeFromString<ErrorAnswer>(text).code
} catch (_: SerializationException) {
    null
}
