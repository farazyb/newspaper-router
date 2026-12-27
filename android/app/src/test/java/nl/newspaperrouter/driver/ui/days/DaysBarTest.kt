package nl.newspaperrouter.driver.ui.days

import android.net.Uri
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.DaysRepository
import nl.newspaperrouter.driver.data.days.FakeDaysRepository
import nl.newspaperrouter.driver.data.days.UploadResult
import nl.newspaperrouter.driver.data.days.almerePoort
import nl.newspaperrouter.driver.data.days.inkthaven
import nl.newspaperrouter.driver.data.days.vouwwijk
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

private const val EMPTY = "No route lists yet. Share a route list PDF from WhatsApp or email, or pick one."
private const val LOADING = "Loading your route lists…"
private const val LOAD_FAILED = "Could not load your route lists. Try again."
private const val UPLOADING = "Uploading route list… This can take up to 2 minutes."
private const val UPLOAD_FAILED = "Could not upload the route list. Try again."

private val spinning = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

/**
 * The bar of the day screen in NER-19's approved design: its message and its only primary button, with the
 * captain's rule that every wait shows a spinner, inside the button where a button started it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h760dp")
class DaysBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var picks = 0

    private val checked = mutableListOf<List<CheckedStop>>()

    private val file = Uri.parse("content://shared/wijk-900.pdf")

    @Test
    fun `offers to pick a route list when there are none`() {
        showScreen(FakeDaysRepository())

        composeRule.onNodeWithText("Joined as D001").assertIsDisplayed()
        composeRule.onNodeWithText(EMPTY).assertIsDisplayed()
        composeRule.onNodeWithText("Pick route list").performClick()

        assertEquals(1, picks)
    }

    @Test
    fun `offers to check every address still missing on the day`() {
        showScreen(FakeDaysRepository(listOf(vouwwijk, inkthaven)))

        composeRule.onNodeWithText("2 stops have no address yet.").assertIsDisplayed()
        composeRule.onNodeWithText("Check 2 addresses").performClick()

        val open = listOf(
            CheckedStop(1, "VOUWPAD", "3", listOf("NRC", "AD")),
            CheckedStop(1, "DRUKKERSLN", "5", listOf("HP")),
        )
        assertEquals(listOf(open), checked)
    }

    @Test
    fun `counts one missing address in the singular`() {
        showScreen(FakeDaysRepository(listOf(vouwwijk.copy(stops = vouwwijk.stops.take(2)))))

        composeRule.onNodeWithText("1 stop has no address yet.").assertIsDisplayed()
        composeRule.onNodeWithText("Check 1 address").assertIsDisplayed()
    }

    @Test
    fun `picks another file with the plus button while addresses are missing`() {
        showScreen(FakeDaysRepository(listOf(vouwwijk)))

        composeRule.onNodeWithContentDescription("Pick route list").performClick()

        assertEquals(1, picks)
    }

    @Test
    fun `says every stop has an address`() {
        val found = vouwwijk.copy(stops = vouwwijk.stops.take(1))
        showScreen(FakeDaysRepository(listOf(found, inkthaven)))

        composeRule.onNodeWithText("All 2 stops have an address.").assertIsDisplayed()
        composeRule.onNodeWithText("Pick route list").assertIsDisplayed()
    }

    @Test
    fun `shows a spinner while the days have not arrived`() {
        showScreen(SlowRepository())

        composeRule.onNodeWithText(LOADING).assertIsDisplayed()
        composeRule.onNode(spinning).assertIsDisplayed()
        composeRule.onAllNodesWithText("Pick route list").assertCountEquals(0)
    }

    @Test
    fun `keeps the day on screen with a spinner while it reloads`() {
        val repository = SlowRepository()
        repository.days.complete(listOf(vouwwijk))
        val viewModel = showScreen(repository)
        repository.days = CompletableDeferred()

        viewModel.refresh()

        composeRule.onNodeWithText(LOADING).assertIsDisplayed()
        composeRule.onNode(spinning).assertIsDisplayed()
        composeRule.onNodeWithText("Vouwpad").assertIsDisplayed()
        composeRule.onNodeWithText("Check 2 addresses").assertIsDisplayed()
    }

    @Test
    fun `spins inside try again while loading again`() {
        val repository = SlowRepository()
        repository.days.complete(null)
        showScreen(repository)
        composeRule.onNodeWithText(LOAD_FAILED).assertIsDisplayed()
        repository.days = CompletableDeferred()

        composeRule.onNodeWithText("Try again").performClick()

        composeRule.onNodeWithText("Try again").assertIsNotEnabled().assert(spinning)
        repository.days.complete(listOf(vouwwijk))
        composeRule.onNodeWithText("Thursday 24 December").assertIsDisplayed()
    }

    @Test
    fun `spins beside the words while a shared file uploads`() {
        showScreen(SlowRepository(listOf(vouwwijk))).upload(file)

        composeRule.onNodeWithText(UPLOADING).assertIsDisplayed()
        composeRule.onNode(spinning).assertIsDisplayed()
        composeRule.onAllNodesWithText("Check 2 addresses").assertCountEquals(0)
    }

    @Test
    fun `spins inside pick route list while the picked file uploads`() {
        val viewModel = showScreen(SlowRepository(emptyList()))
        composeRule.onNodeWithText("Pick route list").performClick()

        viewModel.upload(file, isPicked = true)

        composeRule.onNodeWithText("Pick route list").assertIsNotEnabled().assert(spinning)
    }

    @Test
    fun `spins inside the plus button while its picked file uploads`() {
        val viewModel = showScreen(SlowRepository(listOf(vouwwijk)))
        composeRule.onNodeWithContentDescription("Pick route list").performClick()

        viewModel.upload(file, isPicked = true)

        composeRule.onNodeWithContentDescription("Pick route list").assertIsNotEnabled().assert(spinning)
        composeRule.onNodeWithText("Check 2 addresses").assertIsNotEnabled()
    }

    @Test
    fun `spins inside try again while the failed file uploads again`() {
        val repository = SlowRepository(listOf(vouwwijk))
        repository.answer.complete(UploadResult.Failed)
        showScreen(repository).upload(file)
        composeRule.onNodeWithText(UPLOAD_FAILED).assertIsDisplayed()
        repository.answer = CompletableDeferred()

        composeRule.onNodeWithText("Try again").performClick()

        composeRule.onNodeWithText("Try again").assertIsNotEnabled().assert(spinning)
        assertEquals(2, repository.uploads)
    }

    @Test
    fun `says the file is not a route list`() {
        val repository = FakeDaysRepository(uploadResults = mutableListOf(UploadResult.NotARouteList))
        showScreen(repository).upload(file)

        composeRule
            .onNodeWithText("This file is not a route list. Share or pick a route list PDF.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Pick route list").assertIsDisplayed()
    }

    @Test
    fun `says the district was not found and offers no try again`() {
        val repository = FakeDaysRepository(uploadResults = mutableListOf(UploadResult.DistrictNotFound))
        showScreen(repository).upload(file)

        composeRule
            .onNodeWithText("The district on this route list was not found. Nothing was saved.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Try again").assertCountEquals(0)
    }

    @Test
    fun `says the addresses could not be looked up and try again sends the file again`() {
        val repository = FakeDaysRepository(
            uploadResults = mutableListOf(UploadResult.AddressesUnavailable, UploadResult.Uploaded(almerePoort)),
        )
        showScreen(repository).upload(file)
        composeRule
            .onNodeWithText("Could not look up the addresses. Nothing was saved. Try again later.")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Try again").performClick()

        assertEquals(2, repository.uploads.size)
    }

    @Test
    fun `after a failed upload the driver can still pick another file`() {
        val repository = FakeDaysRepository(uploadResults = mutableListOf(UploadResult.Failed))
        showScreen(repository).upload(file)

        composeRule.onNodeWithContentDescription("Pick route list").performClick()

        assertEquals(1, picks)
    }

    @Test
    fun `shows one try again when the upload and the load both failed`() {
        val repository = object : DaysRepository {
            override suspend fun fetchDays(): List<Day>? = null

            override suspend fun upload(pdf: ByteArray): UploadResult = UploadResult.Failed
        }
        showScreen(repository).upload(file)

        composeRule.onAllNodesWithText("Try again").assertCountEquals(1)
    }

    @Test
    fun `keeps showing the stops it has when a reload fails`() {
        val repository = SlowRepository()
        repository.days.complete(listOf(vouwwijk))
        val viewModel = showScreen(repository)
        repository.days = CompletableDeferred<List<Day>?>().apply { complete(null) }

        viewModel.refresh()

        composeRule.onNodeWithText(LOAD_FAILED).assertIsDisplayed()
        composeRule.onNodeWithText("Vouwpad").assertIsDisplayed()
    }

    @Test
    fun `says in the bar what happened to the last checked address`() {
        val viewModel = showScreen(FakeDaysRepository(listOf(vouwwijk)))

        viewModel.showCheckNotice(CheckNotice.STOP_GONE)

        composeRule.onNodeWithText("This stop is no longer on your route list.").assertIsDisplayed()
        composeRule.onNodeWithText("Check 2 addresses").assertIsDisplayed()
    }

    private fun showScreen(repository: DaysRepository): DaysViewModel {
        val viewModel = DaysViewModel(
            repository,
            FakeDriverRepository(DriverCode("D001")),
            { byteArrayOf(7, 8) },
            Dispatchers.Unconfined,
        )
        composeRule.setContent {
            DriverTheme {
                DaysScreen(viewModel, onPick = { picks += 1 }, onCheck = { checked += it })
            }
        }
        return viewModel
    }

    /** Answers when the test completes [days] or [answer]; with [loaded] the days are already there. */
    private class SlowRepository(loaded: List<Day>? = null) : DaysRepository {
        var days = CompletableDeferred<List<Day>?>().apply { loaded?.let(::complete) }
        var answer = CompletableDeferred<UploadResult>()
        var uploads = 0

        override suspend fun fetchDays(): List<Day>? = days.await()

        override suspend fun upload(pdf: ByteArray): UploadResult {
            uploads += 1
            return answer.await()
        }
    }
}
