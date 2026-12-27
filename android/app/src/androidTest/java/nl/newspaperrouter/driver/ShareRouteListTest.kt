package nl.newspaperrouter.driver

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

private const val WAIT_MILLIS = 30_000L

private const val PICKED = "Audre Lordestraat 1A, 1349NC Almere"

/**
 * Shares a small route list PDF to the joined real app and sees its stops with their newspaper lines, BAG address,
 * note and new subscriber flag, and its mutations, on Route lists, against the real backend, see [BackendAdmin],
 * which looks the addresses up in PDOK.
 */
class ShareRouteListTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val backend = BackendAdmin()

    @Test
    fun sharedRouteListShowsItsStopsDetailsAndMutationsOnRouteLists() {
        val driver = backend.createDriver("Share test")
        try {
            ActivityScenario.launch(MainActivity::class.java).use { join(driver) }

            ActivityScenario.launch<MainActivity>(sharePdf("route-list.pdf")).use {
                waitForText("1315 900 Almere Poort")
                listOf(
                    "Saturday 23 May 2026",
                    "3 stops",
                    "Mutations",
                    "XX · 23-05-2026 · TEL · 1 · ZA · Testlaan 8, ALMERE · Smit",
                    "AUDRE LORDESTR",
                    "1 A · TEL · ZA · Bakker",
                    "Audre Lordestraat 1A, 1349NC Almere",
                    "New subscriber",
                    "3 · NRC · DO-ZA · De Boer",
                    "3 · HP ×3 · Winkel Voorbeeld",
                    "3 · TEL ×2",
                    "achter het hek",
                    "VOORBEELDWEG",
                    "26 · TEL · ZA · Jansen",
                ).forEach { composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
                composeRule.onAllNodesWithText("Address not found").assertCountEquals(2)
            }
        } finally {
            backend.deleteDriver(driver.code)
        }
    }

    /**
     * The line `AUDRE LORDESTR 1` matches no address exactly. The backend remembers the pick for every driver, so
     * this needs one that has not saved that line before.
     */
    @Test
    fun aPickedSuggestionGivesTheUnresolvedStopItsAddress() {
        val driver = backend.createDriver("Address test")
        try {
            ActivityScenario.launch(MainActivity::class.java).use { join(driver) }

            ActivityScenario.launch<MainActivity>(sharePdf("unresolved-route-list.pdf")).use {
                waitForText("Check address")
                composeRule.onNodeWithText("Check address").performClick()
                waitForText(PICKED)
                composeRule.onNodeWithText(PICKED).performClick()
                composeRule.onNodeWithText("Save address").performClick()

                composeRule.waitUntil(WAIT_MILLIS) { !isShown("Check address") && isShown(PICKED) }
                composeRule.onNodeWithText("Route lists").assertIsDisplayed()
                composeRule.onNodeWithText("Address not found").assertDoesNotExist()
            }
        } finally {
            backend.deleteDriver(driver.code)
        }
    }

    private fun sharePdf(asset: String): Intent {
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, asset)
        InstrumentationRegistry.getInstrumentation().context.assets.open(asset).use { input ->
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
        composeRule.waitUntil(WAIT_MILLIS) { isShown(text) }
    }

    private fun isShown(text: String): Boolean = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
}
