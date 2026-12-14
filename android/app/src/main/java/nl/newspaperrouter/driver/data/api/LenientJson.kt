package nl.newspaperrouter.driver.data.api

import kotlinx.serialization.json.Json

/** Reads server answers and skips fields this app does not use yet. */
val lenientJson = Json { ignoreUnknownKeys = true }
