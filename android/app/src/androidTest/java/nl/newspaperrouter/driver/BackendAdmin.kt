package nl.newspaperrouter.driver

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nl.newspaperrouter.driver.data.api.lenientJson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
data class DriverInviteLink(val code: String, @SerialName("invite_link") val inviteLink: String)

@Serializable
private data class DriverDevices(val code: String, val devices: List<Device>)

@Serializable
private data class Device(val id: Int)

/**
 * Admin calls to the real backend on port 8000, reached via `adb reverse tcp:8000 tcp:8000`.
 * Logs in as admin with the instrumentation argument `adminPassword`, from env `DEVICE_TEST_ADMIN_PASSWORD`.
 */
class BackendAdmin {
    private val httpClient = OkHttpClient()

    private val adminCookie by lazy { logIn() }

    fun createDriver(name: String): DriverInviteLink =
        call(buildRequest("/api/admin/drivers").post(jsonBody("""{"name":"$name"}"""))) {
            lenientJson.decodeFromString(it)
        }

    fun newInviteLink(driverCode: String): DriverInviteLink =
        call(buildRequest("/api/admin/drivers/$driverCode/invite-link").post(jsonBody(""))) {
            lenientJson.decodeFromString(it)
        }

    fun revokeDevices(driverCode: String) {
        val drivers = call(buildRequest("/api/admin/drivers")) { lenientJson.decodeFromString<List<DriverDevices>>(it) }
        drivers.single { it.code == driverCode }.devices.forEach {
            call(buildRequest("/api/admin/drivers/$driverCode/devices/${it.id}").delete()) {}
        }
    }

    fun deleteDriver(driverCode: String) {
        call(buildRequest("/api/admin/drivers/$driverCode").delete()) {}
    }

    private fun logIn(): String {
        val password = InstrumentationRegistry.getArguments().getString("adminPassword").orEmpty()
        val body = jsonBody(Json.encodeToString(mapOf("password" to password)))
        val login = buildRequest("/api/admin/login").post(body)
        return httpClient.newCall(login.build()).execute().use { response ->
            check(response.isSuccessful) { "Admin login failed: set DEVICE_TEST_ADMIN_PASSWORD" }
            response.header("Set-Cookie").orEmpty().substringBefore(';')
        }
    }

    private fun <T> call(request: Request.Builder, read: (String) -> T): T =
        httpClient.newCall(request.header("Cookie", adminCookie).build()).execute().use { response ->
            check(response.isSuccessful) { "Admin call failed: ${response.code}" }
            read(response.body.string())
        }

    private fun buildRequest(path: String) = Request.Builder().url("${BuildConfig.API_BASE_URL}$path")

    private fun jsonBody(json: String) = json.toRequestBody("application/json".toMediaType())
}
