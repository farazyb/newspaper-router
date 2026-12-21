package nl.newspaperrouter.driver

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import nl.newspaperrouter.driver.data.session.DEVICE_SESSION_FILE
import org.junit.Rule
import org.junit.Test
import java.io.File

private const val WAIT_MILLIS = 30_000L

/**
 * Shares a small route list PDF to the joined real app and sees its district and stops on Route lists,
 * against the real backend, see [BackendAdmin].
 */
class ShareRouteListTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val backend = BackendAdmin()

    @Test
    fun sharedRouteListShowsItsDistrictAndStopsOnRouteLists() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.preferencesDataStoreFile(DEVICE_SESSION_FILE).delete()
        val driver = backend.createDriver("Share test")
        try {
            ActivityScenario.launch(MainActivity::class.java).use { join(driver) }

            ActivityScenario.launch<MainActivity>(sharePdf()).use {
                waitForText("1315 900 Almere Poort")
                composeRule.onNodeWithText("Saturday 23 May 2026").assertIsDisplayed()
                composeRule.onNodeWithText("2 stops").assertIsDisplayed()
                composeRule.onNodeWithText("TESTSTRAAT").assertIsDisplayed()
                composeRule.onNodeWithText("307 · NRC").assertIsDisplayed()
                composeRule.onNodeWithText("317 · HFD, HP").assertIsDisplayed()
            }
        } finally {
            backend.deleteDriver(driver.code)
        }
    }

    private fun sharePdf(): Intent {
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "route-list.pdf")
        InstrumentationRegistry.getInstrumentation().context.assets.open("route-list.pdf").use { input ->
            file.outputStream().use { input.copyTo(it) }
        }
        return Intent(Intent.ACTION_SEND)
            .setClassName("nl.newspaperrouter.driver", MainActivity::class.java.name)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, Uri.fromFile(file))
    }

    private fun join(driver: DriverInviteLink) {
        waitForText("Paste your invite link")
        composeRule.onNodeWithText("Paste your invite link").performTextInput(driver.inviteLink)
        composeRule.onNodeWithText("Join").performClick()
        waitForText("Joined as ${driver.code}")
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(WAIT_MILLIS) { composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
