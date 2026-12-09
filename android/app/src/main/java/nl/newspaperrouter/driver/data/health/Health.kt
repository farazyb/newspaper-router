package nl.newspaperrouter.driver.data.health

import kotlinx.serialization.Serializable

/** State of the backend and the agent, as `GET /api/health` reports it. */
@Serializable
data class Health(
    val backend: String,
    val agent: String,
)
