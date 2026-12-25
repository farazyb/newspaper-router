package nl.newspaperrouter.driver.data.address

import okhttp3.OkHttpClient

/** Calls the address routes of one day on the backend at [baseUrl]. */
class AddressApiClient(val httpClient: OkHttpClient, val baseUrl: String)
