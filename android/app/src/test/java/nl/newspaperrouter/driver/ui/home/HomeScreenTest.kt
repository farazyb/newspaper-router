package nl.newspaperrouter.driver.ui.home

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.address.FakeAddressRepository
import nl.newspaperrouter.driver.data.address.SaveResult
import nl.newspaperrouter.driver.data.address.SearchResult
import nl.newspaperrouter.driver.data.days.FakeDaysRepository
import nl.newspaperrouter.driver.data.days.almerePoortWithAddresses
import nl.newspaperrouter.driver.data.driver.DriverCode
import nl.newspaperrouter.driver.data.driver.FakeDriverRepository
import nl.newspaperrouter.driver.ui.address.AddressViewModel
import nl.newspaperrouter.driver.ui.days.DaysViewModel
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val ALREADY_RESOLVED = "This line already has an address. The saved address is shown."
private const val STOP_GONE = "This stop is no longer on your route list."
private const val SECOND = "Audre Lordestraat 1B, 1349NC Almere"

private val resolvedDay = almerePoortWithAddresses.copy(
    stops = almerePoortWithAddresses.stops.filter { it.deliveryPoint != null },
)

/** Four days without anything to check, then one with an unresolved stop, so that one is below the fold. */
private val days = (1..4).map { resolvedDay.copy(districtCode = "1315 90$it", id = it.toLong()) } +
    almerePoortWithAddresses.copy(districtCode = "1315 909", id = 9)

/** The address check of issue #84: going to it from the route lists and back. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val daysRepository = FakeDaysRepository(days)

    private var sharedFile by mutableStateOf<Uri?>(null)

    @Test
    fun `says on route lists that the line already had an address, with the days loaded again`() {
        showScreen(FakeAddressRepository(saveResults = mutableListOf(SaveResult.ALREADY_RESOLVED)))

        openCheck()
        composeRule.onNodeWithText(SECOND).performScrollTo().performClick()
        composeRule.onNodeWithText("Save address").performClick()

        composeRule.onNodeWithText("Check 1 address").assertIsDisplayed()
        composeRule.onNodeWithText(ALREADY_RESOLVED).assertIsDisplayed()
        composeRule.waitForIdle()
        assertEquals(2, daysRepository.fetches)
    }

    @Test
    fun `says on route lists that the stop is gone, until another check is opened`() {
        showScreen(FakeAddressRepository(mutableListOf(SearchResult.StopGone, SearchResult.Found(emptyList()))))

        openCheck()

        composeRule.onNodeWithText(STOP_GONE).assertIsDisplayed()
        openCheck()
        composeRule.onNodeWithText("Back").performClick()
        composeRule.onNodeWithText("Check 1 address").assertIsDisplayed()
        composeRule.onNodeWithText(STOP_GONE).assertDoesNotExist()
    }

    @Test
    fun `Back and the system Back return to the route lists where the driver was`() {
        showScreen(FakeAddressRepository())

        openCheck()
        composeRule.onNodeWithText("Back").performClick()

        composeRule.onNodeWithText("Check address").assertIsDisplayed()
        composeRule.onNodeWithText("1315 901 Almere Poort").assertDoesNotExist()
        composeRule.onNodeWithText("Check address").performClick()
        composeRule.onNodeWithText("On the route list").assertIsDisplayed()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("Check 1 address").assertIsDisplayed()
        composeRule.onNodeWithText("Check address").assertIsDisplayed()
    }

    @Test
    fun `a PDF shared while checking returns to the route lists and uploads it`() {
        showScreen(FakeAddressRepository())
        openCheck()

        sharedFile = Uri.parse("content://shared/wijk-900.pdf")

        composeRule.onNodeWithText("Check 1 address").assertIsDisplayed()
        composeRule.waitForIdle()
        assertEquals(listOf(listOf<Byte>(7, 8)), daysRepository.uploads)
        assertEquals(null, sharedFile)
    }

    private fun openCheck() {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Check address"))
        composeRule.onNodeWithText("Check address").performClick()
    }

    private fun showScreen(addressRepository: FakeAddressRepository) {
        val daysViewModel = DaysViewModel(
            daysRepository,
            FakeDriverRepository(DriverCode("D001")),
            { byteArrayOf(7, 8) },
            Dispatchers.Unconfined,
        )
        val addressViewModel = AddressViewModel(addressRepository, Dispatchers.Unconfined)
        composeRule.setContent {
            DriverTheme {
                HomeScreen(daysViewModel, addressViewModel, sharedFile, { sharedFile = null }, onPick = {})
            }
        }
    }
}
