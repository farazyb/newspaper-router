package nl.newspaperrouter.driver

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nl.newspaperrouter.driver.data.api.lenientJson
import nl.newspaperrouter.driver.data.session.DEVICE_SESSION_FILE
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

private const val WAIT_MILLIS = 30_000L

private const val NO_ACCESS = "This phone has no access anymore. Ask your admin for a new link."

@Serializable
private data class DriverInviteLink(val code: String, @SerialName("invite_link") val inviteLink: String)

@Serializable
private data class DriverDevices(val code: String, val devices: List<Device>)

@Serializable
private data class Device(val id: Int)

/**
 * Joins the real app with a fresh invite from the backend on port 8000, reached via `adb reverse tcp:8000 tcp:8000`.
 * Logs in as admin with the instrumentation argument `adminPassword`, from env `DEVICE_TEST_ADMIN_PASSWORD`.
 */
class JoinTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val noStoredDeviceSession =
        object : ExternalResource() {
            override fun before() {
                InstrumentationRegistry
                    .getInstrumentation()
                    .targetContext
                    .preferencesDataStoreFile(DEVICE_SESSION_FILE)
                    .delete()
            }
        }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(noStoredDeviceSession).around(composeRule)

    private val httpClient = OkHttpClient()

    private val adminCookie by lazy { logInAsAdmin() }

    @Test
    fun joinShowsTheDriverCodeAndARevokedPhoneJoinsAgainWithANewLink() {
        val driver = postForInviteLink("/api/admin/drivers", """{"name":"Device test"}""")
        try {
            join(driver)
            composeRule.onNodeWithText("Joined as ${driver.code}").assertIsDisplayed()
            composeRule.waitUntil(WAIT_MILLIS) { serverRowReadsRunning() }

            revokeDevices(driver.code)
            composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED).moveToState(Lifecycle.State.RESUMED)
            composeRule.waitUntil(WAIT_MILLIS) { isShown(NO_ACCESS) }

            join(postForInviteLink("/api/admin/drivers/${driver.code}/invite-link", ""))
            composeRule.onNodeWithText("Joined as ${driver.code}").assertIsDisplayed()
        } finally {
            adminCall(buildRequest("/api/admin/drivers/${driver.code}").delete()) {}
        }
    }

    private fun join(driver: DriverInviteLink) {
        composeRule.waitUntil(WAIT_MILLIS) { isShown("Paste your invite link") }
        composeRule.onNodeWithText("Paste your invite link").performTextInput(driver.inviteLink)
        composeRule.onNodeWithText("Join").performClick()
        composeRule.waitUntil(WAIT_MILLIS) { isShown("Joined as ${driver.code}") }
    }

    private fun isShown(text: String): Boolean = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun serverRowReadsRunning(): Boolean {
        val server = composeRule.onAllNodesWithText("Server").fetchSemanticsNodes().singleOrNull() ?: return false
        return composeRule
            .onAllNodesWithText("Running")
            .fetchSemanticsNodes()
            .any { it.boundsInRoot.top == server.boundsInRoot.top }
    }

    private fun logInAsAdmin(): String {
        val password = InstrumentationRegistry.getArguments().getString("adminPassword").orEmpty()
        val body = buildJsonBody(Json.encodeToString(mapOf("password" to password)))
        val login = buildRequest("/api/admin/login").post(body)
        return httpClient.newCall(login.build()).execute().use { response ->
            check(response.isSuccessful) { "Admin login failed: set DEVICE_TEST_ADMIN_PASSWORD" }
            response.header("Set-Cookie").orEmpty().substringBefore(';')
        }
    }

    private fun postForInviteLink(path: String, json: String): DriverInviteLink =
        adminCall(buildRequest(path).post(buildJsonBody(json))) { lenientJson.decodeFromString(it) }

    private fun revokeDevices(driverCode: String) {
        val listRequest = buildRequest("/api/admin/drivers")
        val drivers = adminCall(listRequest) { lenientJson.decodeFromString<List<DriverDevices>>(it) }
        drivers.single { it.code == driverCode }.devices.forEach {
            adminCall(buildRequest("/api/admin/drivers/$driverCode/devices/${it.id}").delete()) {}
        }
    }

    private fun <T> adminCall(request: Request.Builder, read: (String) -> T): T =
        httpClient.newCall(request.header("Cookie", adminCookie).build()).execute().use { response ->
            check(response.isSuccessful) { "Admin call failed: ${response.code}" }
            read(response.body.string())
        }

    private fun buildRequest(path: String) = Request.Builder().url("${BuildConfig.API_BASE_URL}$path")

    private fun buildJsonBody(json: String) = json.toRequestBody("application/json".toMediaType())
}
