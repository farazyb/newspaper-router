package nl.newspaperrouter.driver.ui.address

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.address.FakeAddressRepository
import nl.newspaperrouter.driver.data.address.SearchResult
import nl.newspaperrouter.driver.data.address.audreLordestraat
import nl.newspaperrouter.driver.data.address.audreLordestraatStop
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val SECOND = "Audre Lordestraat 1B, 1349NC Almere"

/** The address check of issue #84. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AddressScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val outcomes = mutableListOf<AddressOutcome>()

    @Test
    fun `shows the printed line and the closest addresses, with save off until one is picked`() {
        showScreen(FakeAddressRepository())

        composeRule.onNodeWithText("Check address").assertIsDisplayed()
        composeRule.onNodeWithText("On the route list").assertIsDisplayed()
        composeRule.onNodeWithText("AUDRE LORDESTR 1 · NRC").assertIsDisplayed()
        composeRule.onNodeWithText("Closest addresses").assertIsDisplayed()
        composeRule.onNodeWithText("Audre Lordestraat 1A, 1349NC Almere").assertIsDisplayed()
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

        assertEquals(listOf(audreLordestraatStop to audreLordestraat[1]), repository.saves)
        assertEquals(listOf(AddressOutcome.SAVED), outcomes)
    }

    @Test
    fun `turns save off while saving`() {
        showScreen(FakeAddressRepository(saveResults = mutableListOf(null)))

        composeRule.onNodeWithText(SECOND).performScrollTo().performClick()
        composeRule.onNodeWithText("Save address").performClick()

        composeRule.onNodeWithText("Saving address…").assertIsNotEnabled()
    }

    @Test
    fun `search is off until an address is typed and shows what it finds`() {
        val found = SearchResult.Found(audreLordestraat.drop(2))
        showScreen(FakeAddressRepository(mutableListOf(SearchResult.Found(audreLordestraat.take(2)), found)))
        composeRule.onNodeWithText("Search").performScrollTo().assertIsNotEnabled()

        composeRule.onNodeWithText("Type another address").performScrollTo().performTextInput("Audre Lordstraat 5")
        composeRule.onNodeWithText("Search").performScrollTo().assertIsEnabled().performClick()

        composeRule.onNodeWithText("Audre Lordestraat 5, 1349NC Almere").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Closest addresses").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(SECOND).assertDoesNotExist()
        composeRule.onNodeWithText("Save address").assertIsNotEnabled()
    }

    @Test
    fun `says it is looking up addresses, with search and save off, while a lookup runs`() {
        showScreen(FakeAddressRepository(mutableListOf(null)))

        composeRule.onNodeWithText("Looking up addresses…").assertIsDisplayed()
        composeRule.onNodeWithText("Type another address").performScrollTo().performTextInput("Audre Lordstraat 5")
        composeRule.onNodeWithText("Search").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText("Save address").assertIsNotEnabled()
    }

    private fun showScreen(repository: FakeAddressRepository): AddressViewModel {
        val viewModel = AddressViewModel(repository, Dispatchers.Unconfined)
        viewModel.open(audreLordestraatStop)
        composeRule.setContent { DriverTheme { AddressScreen(viewModel) { outcomes += it } } }
        return viewModel
    }
}
