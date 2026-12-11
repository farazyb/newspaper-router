package nl.newspaperrouter.driver

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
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

@Serializable
private data class CreatedDriver(val code: String, val name: String, @SerialName("invite_link") val inviteLink: String)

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

    @Test
    fun joinWithAnInviteLinkShowsTheDriverCodeAndTheServerStatus() {
        val driver = createDriver()
        composeRule.waitUntil(WAIT_MILLIS) { isShown("Paste your invite link") }

        composeRule.onNodeWithText("Paste your invite link").performTextInput(driver.inviteLink)
        composeRule.onNodeWithText("Join").performClick()

        composeRule.waitUntil(WAIT_MILLIS) { isShown("Joined as ${driver.code}") }
        composeRule.onNodeWithText("Joined as ${driver.code}").assertIsDisplayed()
        composeRule.waitUntil(WAIT_MILLIS) { serverRowReadsRunning() }
    }

    private fun isShown(text: String): Boolean = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun serverRowReadsRunning(): Boolean {
        val server = composeRule.onAllNodesWithText("Server").fetchSemanticsNodes().singleOrNull() ?: return false
        return composeRule
            .onAllNodesWithText("Running")
            .fetchSemanticsNodes()
            .any { it.boundsInRoot.top == server.boundsInRoot.top }
    }

    private fun createDriver(): CreatedDriver {
        val httpClient = OkHttpClient()
        val password = InstrumentationRegistry.getArguments().getString("adminPassword").orEmpty()
        val login = post("/api/admin/login", Json.encodeToString(mapOf("password" to password)))
        val adminCookie =
            httpClient.newCall(login.build()).execute().use { response ->
                check(response.isSuccessful) { "Admin login failed (HTTP ${response.code}): set DEVICE_TEST_ADMIN_PASSWORD" }
                response.header("Set-Cookie").orEmpty().substringBefore(';')
            }
        val create = post("/api/admin/drivers", """{"name":"Device test"}""").header("Cookie", adminCookie)
        return httpClient.newCall(create.build()).execute().use { Json.decodeFromString(it.body.string()) }
    }

    private fun post(path: String, json: String) = Request
        .Builder()
        .url("${BuildConfig.API_BASE_URL}$path")
        .post(json.toRequestBody("application/json".toMediaType()))
}
