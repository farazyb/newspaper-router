package nl.newspaperrouter.driver

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

private const val WAIT_MILLIS = 30_000L

private const val PICKED = "Audre Lordestraat 1A, 1349NC Almere"

/**
 * Shares a small route list PDF to the joined real app and sees its stops with their newspaper lines, BAG address on
 * tap, note and new subscriber flag, and its mutations, on Route lists, against the real backend, see [BackendAdmin],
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
                    "Saturday 23 May",
                    "3 stops · 2 to check",
                    "Mutations",
                    "XX · 23-05-2026 · TEL · 1 · ZA · Testlaan 8, ALMERE · Smit",
                    "Audre Lordestraat",
                    "1 A",
                    "ZA · Bakker",
                    "New subscriber",
                    "DO-ZA · De Boer",
                    "HP ×3",
                    "Winkel Voorbeeld",
                    "TEL ×2",
                    "achter het hek",
                    "VOORBEELDWEG",
                    "ZA · Jansen",
                ).forEach { scrollTo(it).assertIsDisplayed() }
                composeRule.onNodeWithText("2 stops have no address yet.").assertIsDisplayed()

                scrollTo("ZA · Bakker").performClick()
                composeRule.onNodeWithText(PICKED).assertIsDisplayed()
            }
        } finally {
            backend.deleteDriver(driver.code)
        }
    }

    @Test
    fun checkingTheAddressesWalksTheUnresolvedStopsOneAfterAnotherAndReturnsToTheDay() {
        val driver = backend.createDriver("Walk test")
        try {
            ActivityScenario.launch(MainActivity::class.java).use { join(driver) }

            ActivityScenario.launch<MainActivity>(sharePdf("route-list.pdf")).use {
                waitForText("Check 2 addresses")
                composeRule.onNodeWithText("Check 2 addresses").performClick()
                waitForText("Stop 1 of 2")
                composeRule.onNodeWithText("Skip this stop").performClick()
                waitForText("Stop 2 of 2")
                composeRule.onNodeWithText("Back").performClick()

                waitForText("Check 2 addresses")
                composeRule.onNodeWithText("Route lists").assertIsDisplayed()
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

    /** Presses Join by its click action: the keyboard moves the button while it opens, so a tap can miss it. */
    private fun join(driver: DriverInviteLink) {
        waitForText("Invite link")
        composeRule.onNodeWithText("Invite link").performTextInput(driver.inviteLink)
        composeRule.onNodeWithText("Join").performSemanticsAction(SemanticsActions.OnClick)
        waitForText("Joined as ${driver.code}")
    }

    private fun scrollTo(text: String): SemanticsNodeInteraction {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        return composeRule.onNodeWithText(text)
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(WAIT_MILLIS) { isShown(text) }
    }

    private fun isShown(text: String): Boolean = composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
}
