package nl.newspaperrouter.driver.ui.days

import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.DaysRepository
import nl.newspaperrouter.driver.data.days.FakeDaysRepository
import nl.newspaperrouter.driver.data.days.UploadResult
import nl.newspaperrouter.driver.data.days.inkthaven
import nl.newspaperrouter.driver.data.days.vouwwijk
import nl.newspaperrouter.driver.data.days.vouwwijkEarlier
import nl.newspaperrouter.driver.data.driver.DriverCode
import nl.newspaperrouter.driver.data.driver.FakeDriverRepository
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FIRST_ADDRESS = "Vouwpad 1, 0123AB Voorbeeldstad"

/** The day screen of NER-19's approved design. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1600dp")
class DaysScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `heads the newest day with its date and the driver this phone joined as`() {
        showScreen(listOf(vouwwijkEarlier, vouwwijk))

        composeRule.onNodeWithText("Thursday 24 December").assertIsDisplayed()
        composeRule.onNodeWithText("Route lists").assertIsDisplayed()
        composeRule.onNodeWithText("Joined as D001").assertIsDisplayed()
    }

    @Test
    fun `shows an older day from its date chip, which counts the stops left to check`() {
        showScreen(listOf(vouwwijk, vouwwijkEarlier))
        composeRule.onNodeWithText("Thu 24 · 2 to check").assertIsSelected()

        composeRule.onNodeWithText("Tue 22").performClick()

        composeRule.onNodeWithText("Tuesday 22 December").assertIsDisplayed()
        composeRule.onAllNodesWithText("Drukkerslaan").assertCountEquals(0)
    }

    @Test
    fun `counts the stops of each district and those left to check`() {
        showScreen(listOf(inkthaven, vouwwijk))

        val tops = listOf("9901 100 Vouwwijk", "3 stops · 2 to check", "9901 200 Inkthaven", "1 stop")
            .map { composeRule.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot().top }

        assertEquals(tops.sortedBy { it.value }, tops)
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp")
    fun `jumps to a district from the district card`() {
        val long = vouwwijk.copy(stops = List(30) { vouwwijk.stops[0].copy(number = "${it + 1}") })
        showScreen(listOf(long, inkthaven))

        composeRule.onNodeWithText("9901 200 Inkthaven").performClick()

        composeRule.onNodeWithText("Letterkade").assertIsDisplayed()
    }

    @Test
    fun `heads each street by its official name once a stop has one, else as printed`() {
        showScreen(listOf(vouwwijk))

        composeRule.onNodeWithText("Vouwpad").assertIsDisplayed()
        composeRule.onNodeWithText("DRUKKERSLN").assertIsDisplayed()
    }

    @Test
    fun `shows the number apart and each newspaper with its count, days and name`() {
        showScreen(listOf(vouwwijk))

        composeRule.onNodeWithText("3").assertIsDisplayed()
        composeRule.onNodeWithText("NRC").assertIsDisplayed()
        composeRule.onNodeWithText("DO-ZA").assertIsDisplayed()
        composeRule.onNodeWithText("AD ×3").assertIsDisplayed()
        composeRule.onNodeWithText("Kiosk Vouwpad").assertIsDisplayed()
        composeRule.onNodeWithText("ZA · Jansma").assertIsDisplayed()
        composeRule.onNodeWithText("HP ×1").assertIsDisplayed()
    }

    @Test
    fun `shows the full address of a stop only while its row is tapped open`() {
        showScreen(listOf(vouwwijk))
        composeRule.onAllNodesWithText(FIRST_ADDRESS).assertCountEquals(0)

        composeRule.onNodeWithText("ZA · Jansma").performClick()
        composeRule.onNodeWithText(FIRST_ADDRESS).assertIsDisplayed()

        composeRule.onNodeWithText("ZA · Jansma").performClick()
        composeRule.onAllNodesWithText(FIRST_ADDRESS).assertCountEquals(0)
    }

    @Test
    fun `offers to check the address on an unresolved stop's row`() {
        showScreen(listOf(vouwwijk.copy(stops = vouwwijk.stops.take(2))))

        composeRule.onNodeWithText("Address not found").assertIsDisplayed()
        composeRule.onNodeWithText("Check address").performClick()

        assertEquals(listOf(listOf(CheckedStop(1, "VOUWPAD", "3", listOf("NRC", "AD")))), checked)
    }

    @Test
    fun `shows a stop's newspapers, notes and new subscriber flag in that order`() {
        val stop = vouwwijk.stops[0].copy(notes = listOf("achter het hek", "eerst bellen"), newSubscriber = true)
        showScreen(listOf(vouwwijk.copy(stops = listOf(stop))))

        val tops = listOf("TEL", "achter het hek", "eerst bellen", "New subscriber")
            .map { composeRule.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot().top }

        assertEquals(tops.sortedBy { it.value }, tops)
    }

    @Test
    fun `flags only the stop that has a new subscriber`() {
        val stops = listOf(vouwwijk.stops[0], vouwwijk.stops[1].copy(newSubscriber = true))
        showScreen(listOf(vouwwijk.copy(stops = stops)))

        composeRule.onAllNodesWithText("New subscriber").assertCountEquals(1)
    }

    @Test
    fun `lists a district's mutations before its first street`() {
        val line = "XX · 24-12-2026 · TEL · 1 · ZA · Vouwpad 9, VOORBEELDSTAD · Visser"
        showScreen(listOf(vouwwijk.copy(mutations = listOf(line))))

        val tops = listOf("Vouwwijk", "Mutations", line, "Vouwpad")
            .map { composeRule.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot().top }

        assertEquals(tops.sortedBy { it.value }, tops)
    }

    @Test
    fun `shows no mutations heading when the sheet left none`() {
        showScreen(listOf(vouwwijk))

        composeRule.onAllNodesWithText("Mutations").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp")
    fun `opens the uploaded day from its top`() {
        val long = vouwwijk.copy(stops = List(30) { vouwwijk.stops[0].copy(number = "${it + 1}") })
        val uploaded = UploadResult.Uploaded(vouwwijkEarlier.copy(stops = long.stops))
        val viewModel = showScreen(FakeDaysRepository(listOf(long), mutableListOf(uploaded)))
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(20)

        viewModel.upload(Uri.parse("content://shared/wijk-900.pdf"))

        composeRule.onNodeWithText("Tuesday 22 December").assertIsDisplayed()
    }

    private val checked = mutableListOf<List<CheckedStop>>()

    private fun showScreen(days: List<Day>) {
        showScreen(FakeDaysRepository(days))
    }

    private fun showScreen(repository: DaysRepository): DaysViewModel {
        val viewModel = DaysViewModel(
            repository,
            FakeDriverRepository(DriverCode("D001")),
            { byteArrayOf(7, 8) },
            Dispatchers.Unconfined,
        )
        composeRule.setContent {
            DriverTheme { DaysScreen(viewModel, onPick = {}, onCheck = { checked += it }) }
        }
        return viewModel
    }
}
