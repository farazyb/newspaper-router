package nl.newspaperrouter.driver.ui.update

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val MIDDLE_OF_SCREEN = 320.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UpdateScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `tells the driver on a small phone that the app is too old, with no button`() {
        composeRule.setContent { DriverTheme { UpdateScreen() } }

        composeRule.onNodeWithText("Update needed").assertIsDisplayed()
        composeRule.onNodeWithText("This app is too old. Ask your admin for the new app.").assertIsDisplayed()
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `puts the words at the bottom of the screen`() {
        composeRule.setContent { DriverTheme { UpdateScreen() } }

        val title = composeRule.onNodeWithText("Update needed").getUnclippedBoundsInRoot()

        assertTrue("title at ${title.top}", title.top > MIDDLE_OF_SCREEN)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-night")
    fun `uses the dark ground when the phone is in dark mode`() {
        composeRule.setContent { DriverTheme { UpdateScreen() } }

        assertEquals(Color(0xFF121211), composeRule.onRoot().captureToImage().toPixelMap()[1, 1])
    }
}
