package nl.newspaperrouter.driver.ui.days

import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.DaysRepository
import nl.newspaperrouter.driver.data.days.FakeDaysRepository
import nl.newspaperrouter.driver.data.days.Stop
import nl.newspaperrouter.driver.data.days.Title
import nl.newspaperrouter.driver.data.days.UploadResult
import nl.newspaperrouter.driver.data.days.almerePoort
import nl.newspaperrouter.driver.data.days.almerePoortWithAddresses
import nl.newspaperrouter.driver.data.driver.DriverCode
import nl.newspaperrouter.driver.data.driver.FakeDriverRepository
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DaysScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var picks = 0

    private val checked = mutableListOf<Pair<Day, Stop>>()

    private val file = Uri.parse("content://shared/wijk-900.pdf")

    @Test
    fun `shows the title and the driver code this phone joined as`() {
        showScreen(FakeDaysRepository())

        composeRule.onNodeWithText("Route lists").assertIsDisplayed()
        composeRule.onNodeWithText("Joined as D001").assertIsDisplayed()
    }

    @Test
    fun `shows each date with its districts and stops in pdf order`() {
        showScreen(FakeDaysRepository(listOf(almerePoort)))

        composeRule.onNodeWithText("Saturday 23 May 2026").assertIsDisplayed()
        composeRule.onNodeWithText("1315 900 Almere Poort").assertIsDisplayed()
        composeRule.onNodeWithText("3 stops").assertIsDisplayed()
        composeRule.onNodeWithText("TESTSTRAAT").assertIsDisplayed()
        composeRule.onNodeWithText("307 · NRC").assertIsDisplayed()
        composeRule.onNodeWithText("317 · HFD").assertIsDisplayed()
        composeRule.onNodeWithText("317 · HP").assertIsDisplayed()
        composeRule.onNodeWithText("TESTZICHT").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shows the bag address under each stop, or that none was found`() {
        showScreen(FakeDaysRepository(listOf(almerePoortWithAddresses)))

        composeRule.onNodeWithText("Liselott Linsenhoffstraat 3, 1361CH Almere").assertIsDisplayed()
        composeRule.onNodeWithText("Address not found").assertIsDisplayed()
        composeRule.onNodeWithText("Markerkant 12 6-20, 1314AK Almere").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Audre Lordestraat 1A, 1349NC Almere").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `offers to check the address of an unresolved stop only`() {
        showScreen(FakeDaysRepository(listOf(almerePoortWithAddresses)))

        composeRule.onAllNodesWithText("Check address").assertCountEquals(1)
        composeRule.onNodeWithText("Check address").performClick()

        assertEquals(listOf(almerePoortWithAddresses to almerePoortWithAddresses.stops[1]), checked)
    }

    @Test
    fun `shows one line for each newspaper with its count, days and name`() {
        val titles = listOf(
            Title("TEL", days = "ZA", name = "Bakker"),
            Title("NRC", days = "DO-ZA"),
            Title("AD", count = 3, name = "Winkel Voorbeeld"),
            Title("HP", count = 1),
        )
        showScreen(FakeDaysRepository(listOf(almerePoort.copy(stops = listOf(Stop("TESTSTRAAT", "24", titles))))))

        composeRule.onNodeWithText("24 · TEL · ZA · Bakker").assertIsDisplayed()
        composeRule.onNodeWithText("24 · NRC · DO-ZA").assertIsDisplayed()
        composeRule.onNodeWithText("24 · AD ×3 · Winkel Voorbeeld").assertIsDisplayed()
        composeRule.onNodeWithText("24 · HP ×1").assertIsDisplayed()
    }

    @Test
    fun `shows a stop's newspapers, address, notes and new subscriber flag in that order`() {
        val stop = almerePoortWithAddresses.stops.first().copy(
            notes = listOf("achter het hek", "eerst bellen"),
            newSubscriber = true,
        )
        showScreen(FakeDaysRepository(listOf(almerePoort.copy(stops = listOf(stop)))))

        val tops = listOf(
            "3 · HFD",
            "Liselott Linsenhoffstraat 3, 1361CH Almere",
            "achter het hek",
            "eerst bellen",
            "New subscriber",
        ).map { composeRule.onNodeWithText(it).assertIsDisplayed().getUnclippedBoundsInRoot().top }

        assertEquals(tops.sortedBy { it.value }, tops)
    }

    @Test
    fun `flags only the stop that has a new subscriber`() {
        val stops = listOf(
            almerePoort.stops[0],
            almerePoort.stops[1].copy(newSubscriber = true),
        )
        showScreen(FakeDaysRepository(listOf(almerePoort.copy(stops = stops))))

        composeRule.onAllNodesWithText("New subscriber").assertCountEquals(1)
    }

    @Test
    fun `lists the mutations between the stop count and the first street`() {
        val line = "XX · 23-05-2026 · TEL · 1 · ZA · Testlaan 8, ALMERE · Smit"
        showScreen(FakeDaysRepository(listOf(almerePoort.copy(mutations = listOf(line)))))

        val tops = listOf("3 stops", "Mutations", line, "TESTSTRAAT")
            .map { composeRule.onNodeWithText(it).assertIsDisplayed().getUnclippedBoundsInRoot().top }

        assertEquals(tops.sortedBy { it.value }, tops)
    }

    @Test
    fun `shows no mutations heading when the sheet left none`() {
        showScreen(FakeDaysRepository(listOf(almerePoort)))

        composeRule.onAllNodesWithText("Mutations").assertCountEquals(0)
    }

    @Test
    fun `says the district was not found and offers no try again`() {
        val repository = FakeDaysRepository(uploadResults = mutableListOf(UploadResult.DISTRICT_NOT_FOUND))
        showScreen(repository).upload(file)

        composeRule
            .onNodeWithText("The district on this route list was not found. Nothing was saved.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Try again").assertCountEquals(0)
    }

    @Test
    fun `says the addresses could not be looked up and try again sends the file again`() {
        val repository = FakeDaysRepository(
            uploadResults = mutableListOf(UploadResult.ADDRESSES_UNAVAILABLE, UploadResult.UPLOADED),
        )
        showScreen(repository).upload(file)
        composeRule
            .onNodeWithText("Could not look up the addresses. Nothing was saved. Try again later.")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Try again").performClick()

        assertEquals(2, repository.uploads.size)
    }

    @Test
    fun `counts one stop in the singular`() {
        showScreen(FakeDaysRepository(listOf(almerePoort.copy(stops = almerePoort.stops.take(1)))))

        composeRule.onNodeWithText("1 stop").assertIsDisplayed()
    }

    @Test
    fun `shows loading while the days have not arrived`() {
        showScreen(
            object : DaysRepository {
                override suspend fun fetchDays(): List<Day> = awaitCancellation()

                override suspend fun upload(pdf: ByteArray): UploadResult = awaitCancellation()
            },
        )

        composeRule.onNodeWithText("Loading…").assertIsDisplayed()
    }

    @Test
    fun `shows how to add a route list when there are no days`() {
        showScreen(FakeDaysRepository())

        composeRule
            .onNodeWithText("No route lists yet. Share a route list PDF from WhatsApp or email, or pick one.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Pick route list").assertIsDisplayed()
    }

    @Test
    fun `pick route list opens the file picker`() {
        showScreen(FakeDaysRepository())

        composeRule.onNodeWithText("Pick route list").performClick()

        assertEquals(1, picks)
    }

    @Test
    fun `turns the button off while uploading`() {
        val hanging = object : DaysRepository {
            override suspend fun fetchDays(): List<Day> = emptyList()

            override suspend fun upload(pdf: ByteArray): UploadResult = awaitCancellation()
        }
        showScreen(hanging).upload(file)

        composeRule.onNodeWithText("Uploading route list…").assertIsDisplayed()
        composeRule.onNodeWithText("Pick route list").assertIsNotEnabled()
    }

    @Test
    fun `says the file is not a route list`() {
        val repository = FakeDaysRepository(uploadResults = mutableListOf(UploadResult.NOT_A_ROUTE_LIST))
        showScreen(repository).upload(file)

        composeRule
            .onNodeWithText("This file is not a route list. Share or pick a route list PDF.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Pick route list").assertIsDisplayed()
    }

    @Test
    fun `says the upload failed and try again sends the file again`() {
        val repository = FakeDaysRepository(uploadResults = mutableListOf(UploadResult.FAILED, UploadResult.UPLOADED))
        showScreen(repository).upload(file)
        composeRule.onNodeWithText("Could not upload the route list. Try again.").assertIsDisplayed()

        composeRule.onNodeWithText("Try again").performClick()

        assertEquals(2, repository.uploads.size)
        composeRule.onNodeWithText("Pick route list").assertIsDisplayed()
    }

    @Test
    fun `says the days could not be loaded and try again loads them`() {
        val repository = object : DaysRepository {
            private var answers = mutableListOf<List<Day>?>(null, listOf(almerePoort))

            override suspend fun fetchDays(): List<Day>? = answers.removeFirst()

            override suspend fun upload(pdf: ByteArray): UploadResult = UploadResult.UPLOADED
        }
        showScreen(repository)
        composeRule.onNodeWithText("Could not load your route lists. Try again.").assertIsDisplayed()

        composeRule.onNodeWithText("Try again").performClick()

        composeRule.onNodeWithText("1315 900 Almere Poort").assertIsDisplayed()
    }

    @Test
    fun `after a failed upload the driver can still pick another file`() {
        val repository = FakeDaysRepository(uploadResults = mutableListOf(UploadResult.FAILED))
        showScreen(repository).upload(file)

        composeRule.onNodeWithText("Pick route list").performClick()

        assertEquals(1, picks)
    }

    @Test
    fun `shows one try again when the upload and the load both failed`() {
        val repository = object : DaysRepository {
            override suspend fun fetchDays(): List<Day>? = null

            override suspend fun upload(pdf: ByteArray): UploadResult = UploadResult.FAILED
        }
        showScreen(repository).upload(file)

        composeRule.onAllNodesWithText("Try again").assertCountEquals(1)
    }

    @Test
    fun `keeps showing the stops it has when a reload fails`() {
        val repository = object : DaysRepository {
            private var answers = mutableListOf<List<Day>?>(listOf(almerePoort), null)

            override suspend fun fetchDays(): List<Day>? = answers.removeFirst()

            override suspend fun upload(pdf: ByteArray): UploadResult = UploadResult.UPLOADED
        }
        val viewModel = showScreen(repository)
        viewModel.refresh()

        composeRule.onNodeWithText("Could not load your route lists. Try again.").assertIsDisplayed()
        composeRule.onNodeWithText("TESTSTRAAT").assertIsDisplayed()
    }

    private fun newViewModel(repository: DaysRepository) = DaysViewModel(
        repository,
        FakeDriverRepository(DriverCode("D001")),
        { byteArrayOf(7, 8) },
        Dispatchers.Unconfined,
    )

    private fun showScreen(repository: DaysRepository): DaysViewModel {
        val viewModel = newViewModel(repository)
        composeRule.setContent {
            DriverTheme {
                DaysScreen(viewModel, onPick = { picks += 1 }, onCheck = { day, stop -> checked += day to stop })
            }
        }
        return viewModel
    }
}
