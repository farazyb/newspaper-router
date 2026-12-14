package nl.newspaperrouter.driver.ui.join

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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
import nl.newspaperrouter.driver.ui.theme.Spacing
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

internal const val INVITE_LINK = "http://localhost:4200/join#abc"

private const val COLOUR_TOLERANCE = 2 / 255f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JoinScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shows joining while the server answers`() {
        joinWhileTheServerWaits()

        composeRule.onNodeWithText("Joining…").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `fills the waiting join button with the alt colour`() {
        joinWhileTheServerWaits()

        val button = composeRule.onNodeWithText("Joining…").captureToImage().toPixelMap()

        assertNearlyEquals(Color(0xFFEBE9E3), button[button.height / 2, button.height / 2])
    }

    @Test
    fun `shows why the phone did not join right above the join button`() {
        val viewModel = JoinViewModel(FakeJoinRepository(JoinResult.Joined), Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = false) } }

        composeRule.onNodeWithText("Join").performClick()

        val message = composeRule.onNodeWithText("This is not an invite link.").getUnclippedBoundsInRoot()
        val button = composeRule.onNodeWithText("Join").getUnclippedBoundsInRoot()
        assertEquals(Spacing.s24.value, (button.top - message.bottom).value, 0.5f)
    }

    @Test
    fun `tells the driver this phone lost access`() {
        val viewModel = JoinViewModel(FakeJoinRepository(JoinResult.Joined), Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = true) } }

        composeRule
            .onNodeWithText("This phone has no access anymore. Ask your admin for a new link.")
            .assertIsDisplayed()
    }

    private fun assertNearlyEquals(expected: Color, actual: Color) {
        assertEquals(expected.red, actual.red, COLOUR_TOLERANCE)
        assertEquals(expected.green, actual.green, COLOUR_TOLERANCE)
        assertEquals(expected.blue, actual.blue, COLOUR_TOLERANCE)
    }

    private fun joinWhileTheServerWaits() {
        val waitingRepository =
            object : JoinRepository {
                override suspend fun join(inviteCode: InviteCode): JoinResult = awaitCancellation()
            }
        val viewModel = JoinViewModel(waitingRepository, Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = false) } }

        composeRule.onNodeWithText("Paste your invite link").performTextInput(INVITE_LINK)
        composeRule.onNodeWithText("Join").performClick()
    }
}
