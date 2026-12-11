package nl.newspaperrouter.driver.ui.join

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import nl.newspaperrouter.driver.data.join.FakeJoinRepository
import nl.newspaperrouter.driver.data.join.InviteCode
import nl.newspaperrouter.driver.data.join.JoinRepository
import nl.newspaperrouter.driver.data.join.JoinResult
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

internal const val INVITE_LINK = "http://localhost:4200/join#abc"

@RunWith(RobolectricTestRunner::class)
class JoinScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shows joining while the server answers`() {
        val waitingRepository =
            object : JoinRepository {
                override suspend fun join(inviteCode: InviteCode): JoinResult = awaitCancellation()
            }
        val viewModel = JoinViewModel(waitingRepository, Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = false) } }

        composeRule.onNodeWithText("Paste your invite link").performTextInput(INVITE_LINK)
        composeRule.onNodeWithText("Join").performClick()

        composeRule.onNodeWithText("Joining…").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `tells the driver this phone lost access`() {
        val viewModel = JoinViewModel(FakeJoinRepository(JoinResult.Joined), Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = true) } }

        composeRule
            .onNodeWithText("This phone has no access anymore. Ask your admin for a new link.")
            .assertIsDisplayed()
    }
}
