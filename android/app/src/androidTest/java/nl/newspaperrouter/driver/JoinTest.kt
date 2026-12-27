package nl.newspaperrouter.driver

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 30_000L

private const val NO_ACCESS = "This phone has no access anymore. Ask your admin for a new link."

/** Joins the real app with a fresh invite from the backend, see [BackendAdmin]. */
class JoinTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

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

    /** Presses Join by its click action: the keyboard moves the button while it opens, so a tap can miss it. */
    private fun join(driver: DriverInviteLink) {
        composeRule.waitUntil(WAIT_MILLIS) { isShown("Invite link") }
        composeRule.onNodeWithText("Invite link").performTextInput(driver.inviteLink)
        composeRule.onNodeWithText("Join").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(WAIT_MILLIS) { isShown("Joined as ${driver.code}") }
    }

    private fun isShown(text: String): Boolean = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
}
