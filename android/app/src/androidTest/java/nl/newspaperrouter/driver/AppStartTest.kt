package nl.newspaperrouter.driver

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

/** Runs the real app against the backend on port 8000, reached via `adb reverse tcp:8000 tcp:8000`. */
class AppStartTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStartShowsServerOk() {
        composeRule.waitUntilAtLeastOneExists(hasText("Running"), timeoutMillis = 10_000)
        composeRule.onNodeWithText("Server").assertIsDisplayed()
    }
}
