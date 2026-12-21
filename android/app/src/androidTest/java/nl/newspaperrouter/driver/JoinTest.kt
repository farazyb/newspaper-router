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
import nl.newspaperrouter.driver.data.session.DEVICE_SESSION_FILE
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

private const val WAIT_MILLIS = 30_000L

private const val NO_ACCESS = "This phone has no access anymore. Ask your admin for a new link."

/** Joins the real app with a fresh invite from the backend, see [BackendAdmin]. */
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

    private val backend = BackendAdmin()

    @Test
    fun joinShowsTheDriverCodeOnRouteListsAndARevokedPhoneJoinsAgainWithANewLink() {
        val driver = backend.createDriver("Device test")
        try {
            join(driver)
            composeRule.onNodeWithText("Route lists").assertIsDisplayed()
            composeRule.onNodeWithText("Joined as ${driver.code}").assertIsDisplayed()

            backend.revokeDevices(driver.code)
            composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED).moveToState(Lifecycle.State.RESUMED)
            composeRule.waitUntil(WAIT_MILLIS) { isShown(NO_ACCESS) }

            join(backend.newInviteLink(driver.code))
            composeRule.onNodeWithText("Joined as ${driver.code}").assertIsDisplayed()
        } finally {
            backend.deleteDriver(driver.code)
        }
    }

    private fun join(driver: DriverInviteLink) {
        composeRule.waitUntil(WAIT_MILLIS) { isShown("Paste your invite link") }
        composeRule.onNodeWithText("Paste your invite link").performTextInput(driver.inviteLink)
        composeRule.onNodeWithText("Join").performClick()
        composeRule.waitUntil(WAIT_MILLIS) { isShown("Joined as ${driver.code}") }
    }

    private fun isShown(text: String): Boolean = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
}
