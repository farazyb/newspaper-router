package nl.newspaperrouter.driver.ui.join

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import nl.newspaperrouter.driver.data.join.FakeJoinRepository
import nl.newspaperrouter.driver.data.join.InviteCode
import nl.newspaperrouter.driver.data.join.JoinRepository
import nl.newspaperrouter.driver.data.join.JoinResult
import nl.newspaperrouter.driver.data.join.parseInviteCode
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Spacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

internal const val INVITE_LINK = "http://localhost:4200/join#abc"

private const val COLOUR_TOLERANCE = 2 / 255f

private val MIDDLE_OF_SCREEN = 380.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h760dp")
class JoinScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shows a spinner inside the join button while the server answers`() {
        joinWhileTheServerWaits()

        composeRule
            .onNodeWithText("Joining…")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .assert(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
    }

    @Test
    fun `fills the waiting join button with the soft colour of the dark bar`() {
        joinWhileTheServerWaits()

        val button = composeRule.onNodeWithText("Joining…").captureToImage().toPixelMap()

        assertNearlyEquals(Color(0xFF363532), button[button.height / 2, button.height / 2])
    }

    @Test
    fun `shows why the phone did not join in the bar above the join button`() {
        showScreen(FakeJoinRepository(JoinResult.Joined))

        composeRule.onNodeWithText("Join").performClick()

        val message = composeRule.onNodeWithText("This is not an invite link.").getUnclippedBoundsInRoot()
        val button = composeRule.onNodeWithText("Join").getUnclippedBoundsInRoot()
        assertEquals(Spacing.s16.value, (button.top - message.bottom).value, 0.5f)
    }

    @Test
    fun `tells the driver this phone lost access`() {
        val viewModel = JoinViewModel(FakeJoinRepository(JoinResult.Joined), Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = true) } }

        composeRule
            .onNodeWithText("This phone has no access anymore. Ask your admin for a new link.")
            .assertIsDisplayed()
    }

    @Test
    fun `explains where the link comes from at the bottom of the screen`() {
        showScreen(FakeJoinRepository(JoinResult.Joined))

        val title = composeRule.onNodeWithText("Join this phone").getUnclippedBoundsInRoot()

        composeRule
            .onNodeWithText("Your admin sends you an invite link. Copy it, then paste it here.")
            .assertIsDisplayed()
        assertTrue("title at ${title.top}", title.top > MIDDLE_OF_SCREEN)
    }

    @Test
    fun `paste puts the copied invite link in the field`() {
        ApplicationProvider
            .getApplicationContext<Context>()
            .getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("link", INVITE_LINK))
        val repository = FakeJoinRepository(JoinResult.Joined)
        showScreen(repository)

        composeRule.onNodeWithText("Paste").performClick()
        composeRule.onNodeWithText("Join").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(parseInviteCode(INVITE_LINK)), repository.inviteCodes)
    }

    private fun assertNearlyEquals(expected: Color, actual: Color) {
        assertEquals(expected.red, actual.red, COLOUR_TOLERANCE)
        assertEquals(expected.green, actual.green, COLOUR_TOLERANCE)
        assertEquals(expected.blue, actual.blue, COLOUR_TOLERANCE)
    }

    private fun showScreen(repository: JoinRepository) {
        val viewModel = JoinViewModel(repository, Dispatchers.Unconfined)
        composeRule.setContent { DriverTheme { JoinScreen(viewModel, hasLostAccess = false) } }
    }

    private fun joinWhileTheServerWaits() {
        showScreen(
            object : JoinRepository {
                override suspend fun join(inviteCode: InviteCode): JoinResult = awaitCancellation()
            },
        )

        composeRule.onNodeWithText("Invite link").performTextInput(INVITE_LINK)
        composeRule.onNodeWithText("Join").performClick()
    }
}
