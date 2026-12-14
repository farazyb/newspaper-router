package nl.newspaperrouter.driver.ui.join

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.join.FakeJoinRepository
import nl.newspaperrouter.driver.data.join.JoinProblem
import nl.newspaperrouter.driver.data.join.JoinResult
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

@RunWith(ParameterizedRobolectricTestRunner::class)
class JoinScreenMessageTest(
    private val pastedText: String,
    private val result: JoinResult,
    private val message: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shows why the phone did not join`() {
        val viewModel = JoinViewModel(FakeJoinRepository(result), Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = false) } }

        composeRule.onNodeWithText("Paste your invite link").performTextInput(pastedText)
        composeRule.onNodeWithText("Join").performClick()

        composeRule.onNodeWithText(message).assertIsDisplayed()
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{2}")
        fun messages(): List<Array<Any>> = listOf(
            arrayOf("https://example.com/join", JoinResult.Joined, "This is not an invite link."),
            arrayOf(INVITE_LINK, refused(JoinProblem.LINK_INVALID), "Link not valid. Ask your admin for a new link."),
            arrayOf(INVITE_LINK, refused(JoinProblem.LINK_USED), "Link already used. Ask your admin for a new link."),
            arrayOf(INVITE_LINK, refused(JoinProblem.LINK_EXPIRED), "Link expired. Ask your admin for a new link."),
            arrayOf(INVITE_LINK, refused(JoinProblem.NO_CONNECTION), "No connection to the server. Try again."),
            arrayOf(INVITE_LINK, refused(JoinProblem.FAILED), "Could not join. Try again."),
        )

        private fun refused(problem: JoinProblem) = JoinResult.Refused(problem)
    }
}
