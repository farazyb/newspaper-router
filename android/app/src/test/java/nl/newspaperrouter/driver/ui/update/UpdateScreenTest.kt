package nl.newspaperrouter.driver.ui.update

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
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
}
