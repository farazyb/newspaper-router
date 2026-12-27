package nl.newspaperrouter.driver.ui.address

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.address.FakeAddressRepository
import nl.newspaperrouter.driver.data.address.SaveResult
import nl.newspaperrouter.driver.data.address.SearchResult
import nl.newspaperrouter.driver.data.address.drukkerslaan
import nl.newspaperrouter.driver.data.address.drukkerslaanStop
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SECOND = "Drukkerslaan 5A, 0123EF Voorbeeldstad"
private const val REGISTER_DOWN = "Could not look up the addresses. Nothing was saved. Try again later."
private const val COUNTS = "This address counts for every driver. The app cannot undo it."
private const val LOOKING = "Looking up addresses…"
private const val OTHER = "Type another address"

private val spinning = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

/** The address check of issue #84, in the design NER-19 approved, with a spinner for every wait. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AddressScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val outcomes = mutableListOf<AddressOutcome?>()

    @Test
    fun `shows the printed line and the closest addresses, with save off until one is picked`() {
        showScreen(FakeAddressRepository())

        composeRule.onNodeWithText("Check address").assertIsDisplayed()
        composeRule.onNodeWithText("On the route list").assertIsDisplayed()
        composeRule.onNodeWithText("DRUKKERSLN 5").assertIsDisplayed()
        composeRule.onNodeWithText("HP").assertIsDisplayed()
        composeRule.onNodeWithText("Closest addresses").assertIsDisplayed()
        composeRule.onNodeWithText(COUNTS).assertIsDisplayed()
        composeRule.onNodeWithText("Save address").assertIsNotEnabled()

        composeRule.onNodeWithText(SECOND).performScrollTo().performClick()

        composeRule.onNodeWithText(SECOND).assertIsSelected()
        composeRule.onNodeWithText("Save address").assertIsEnabled()
    }

    @Test
    fun `save address sends the picked suggestion and closes as saved`() {
        val repository = FakeAddressRepository()
        showScreen(repository)

        composeRule.onNodeWithText(SECOND).performScrollTo().performClick()
        composeRule.onNodeWithText("Save address").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(drukkerslaanStop to drukkerslaan[1]), repository.saves)
        assertEquals(listOf<AddressOutcome?>(AddressOutcome.SAVED), outcomes)
    }

    @Test
    fun `spins inside save address while saving`() {
        showScreen(FakeAddressRepository(saveResults = mutableListOf(null)))

        composeRule.onNodeWithText(SECOND).performScrollTo().performClick()
        composeRule.onNodeWithText("Save address").performClick()

        composeRule.onNodeWithText("Saving address…").assertIsNotEnabled().assert(spinning)
    }

    @Test
    fun `has search inside the field, under its label, off until an address is typed`() {
        val found = SearchResult.Found(drukkerslaan.drop(2))
        showScreen(FakeAddressRepository(mutableListOf(SearchResult.Found(drukkerslaan.take(2)), found)))
        composeRule.onNodeWithContentDescription("Search").assertIsNotEnabled()
        val label = composeRule.onNodeWithText(OTHER).getUnclippedBoundsInRoot()
        val field = composeRule.onNodeWithContentDescription(OTHER).getUnclippedBoundsInRoot()
        val search = composeRule.onNodeWithContentDescription("Search").getUnclippedBoundsInRoot()
        assertTrue("label above the field", label.bottom <= field.top)
        assertTrue("search inside the field", search.right < field.right && search.top >= field.top)

        composeRule.onNodeWithContentDescription(OTHER).performScrollTo().performTextInput("Drukerslaan 7")
        composeRule.onNodeWithContentDescription("Search").assertIsEnabled().performClick()

        composeRule.onNodeWithText("Drukkerslaan 7, 0123EF Voorbeeldstad").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(SECOND).assertDoesNotExist()
        composeRule.onNodeWithText("Save address").assertIsNotEnabled()
    }

    @Test
    fun `spins beside looking up while the printed line is looked up`() {
        showScreen(FakeAddressRepository(mutableListOf(null)))

        composeRule.onNodeWithText(LOOKING).assertIsDisplayed()
        composeRule.onNode(spinning).assertIsDisplayed()
        composeRule.onAllNodesWithText("Save address").assertCountEquals(0)
    }

    @Test
    fun `spins inside search while a typed address is looked up`() {
        showScreen(FakeAddressRepository(mutableListOf(SearchResult.Found(drukkerslaan), null)))
        composeRule.onNodeWithContentDescription(OTHER).performScrollTo().performTextInput("Drukerslaan 7")

        composeRule.onNodeWithContentDescription("Search").performClick()

        composeRule.onNodeWithContentDescription("Search").assertIsNotEnabled().assert(spinning)
        composeRule.onNodeWithText(LOOKING).assertIsDisplayed()
    }

    @Test
    fun `spins inside try again while a failed lookup is repeated`() {
        showScreen(FakeAddressRepository(mutableListOf(SearchResult.Failed, null)))

        composeRule.onNodeWithText("Try again").performClick()

        composeRule.onNodeWithText("Try again").assertIsNotEnabled().assert(spinning)
        composeRule.onNodeWithText(LOOKING).assertIsDisplayed()
    }

    @Test
    fun `says when no address matches, keeping the field to type another`() {
        showScreen(FakeAddressRepository(mutableListOf(SearchResult.Found(emptyList()))))

        composeRule.onNodeWithText("No addresses found. Type another address.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(OTHER).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Closest addresses").assertDoesNotExist()
        composeRule.onNodeWithText("Save address").assertDoesNotExist()
    }

    @Test
    fun `an address register that is down says so and offers to try again`() {
        showLookupThatFails(SearchResult.AddressesUnavailable)

        composeRule.onNodeWithText(REGISTER_DOWN).assertIsDisplayed()
        composeRule.onNodeWithText("Save address").assertDoesNotExist()
        composeRule.onNodeWithText("Try again").assertIsEnabled().performClick()

        composeRule.onNodeWithText(SECOND).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(REGISTER_DOWN).assertDoesNotExist()
    }

    @Test
    fun `a lookup that fails offers to try again`() {
        showLookupThatFails(SearchResult.Failed)

        composeRule.onNodeWithText("Could not load the addresses. Try again.").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()

        composeRule.onNodeWithText(SECOND).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a save that fails says so and save address tries again`() {
        val repository = FakeAddressRepository(
            saveResults = mutableListOf(SaveResult.Failed, SaveResult.AlreadyResolved),
        )
        showScreen(repository)
        composeRule.onNodeWithText(SECOND).performScrollTo().performClick()

        composeRule.onNodeWithText("Save address").performClick()

        composeRule.onNodeWithText("Could not save the address. Try again.").assertIsDisplayed()
        composeRule.onNodeWithText("Save address").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(listOf<AddressOutcome?>(AddressOutcome.ALREADY_RESOLVED), outcomes)
    }

    @Test
    fun `a save while the address register is down says nothing was saved`() {
        showScreen(FakeAddressRepository(saveResults = mutableListOf(SaveResult.AddressesUnavailable)))
        composeRule.onNodeWithText(SECOND).performScrollTo().performClick()

        composeRule.onNodeWithText("Save address").performClick()

        composeRule.onNodeWithText(REGISTER_DOWN).assertIsDisplayed()
        composeRule.onNodeWithText("Save address").assertIsEnabled()
        composeRule.onNodeWithText(SECOND).assertIsSelected()
    }

    @Test
    fun `counts the stops of a walk and offers to skip all but the last`() {
        showScreen(FakeAddressRepository(), listOf(drukkerslaanStop, CheckedStop(1, "KOPPENWG", "41", listOf("NRC"))))
        composeRule.onNodeWithText("Stop 1 of 2").assertIsDisplayed()

        composeRule.onNodeWithText("Skip this stop").performClick()

        composeRule.onNodeWithText("Stop 2 of 2").assertIsDisplayed()
        composeRule.onNodeWithText("KOPPENWG 41").assertIsDisplayed()
        composeRule.onNodeWithText("Skip this stop").assertDoesNotExist()
    }

    @Test
    fun `shows no walk count or skip for a single stop`() {
        showScreen(FakeAddressRepository())

        composeRule.onNodeWithText("Stop 1 of 1").assertDoesNotExist()
        composeRule.onNodeWithText("Skip this stop").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h420dp")
    fun `scrolls the field clear of the bar on a screen as short as with the keyboard open`() {
        showScreen(FakeAddressRepository())

        composeRule.onNodeWithContentDescription(OTHER).performScrollTo()

        val field = composeRule.onNodeWithContentDescription(OTHER).getUnclippedBoundsInRoot()
        val message = composeRule.onNodeWithText(COUNTS).getUnclippedBoundsInRoot()
        assertTrue("field behind the bar", field.bottom <= message.top)
    }

    private fun showLookupThatFails(failure: SearchResult) {
        showScreen(FakeAddressRepository(mutableListOf(failure, SearchResult.Found(drukkerslaan))))
    }

    private fun showScreen(repository: FakeAddressRepository, stops: List<CheckedStop> = listOf(drukkerslaanStop)) {
        val viewModel = AddressViewModel(repository, Dispatchers.Unconfined)
        viewModel.open(stops)
        composeRule.setContent { DriverTheme { AddressScreen(viewModel) { outcomes += it.outcome } } }
    }
}
