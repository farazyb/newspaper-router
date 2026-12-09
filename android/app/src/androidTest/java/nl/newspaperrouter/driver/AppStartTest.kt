package nl.newspaperrouter.driver

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Rule
import org.junit.Test

/** Runs the real app against the backend on port 8000, reached via `adb reverse tcp:8000 tcp:8000`. */
class AppStartTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStartShowsServerOk() {
        composeRule.waitUntil(timeoutMillis = 30_000) { serverRowReadsRunning() }
    }

    private fun serverRowReadsRunning(): Boolean {
        val server = composeRule.onAllNodesWithText("Server").fetchSemanticsNodes().singleOrNull() ?: return false
        return composeRule
            .onAllNodesWithText("Running")
            .fetchSemanticsNodes()
            .any { it.boundsInRoot.top == server.boundsInRoot.top }
    }
}
