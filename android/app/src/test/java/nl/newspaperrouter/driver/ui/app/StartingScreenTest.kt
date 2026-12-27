package nl.newspaperrouter.driver.ui.app

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The captain's rule that every wait for loading shows a spinner. */
@RunWith(RobolectricTestRunner::class)
class StartingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shows a spinner while the app reads whether this phone joined`() {
        composeRule.setContent { DriverTheme { StartingScreen() } }

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
    }
}
