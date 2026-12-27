package nl.newspaperrouter.driver.ui.days

import android.net.Uri
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.DaysRepository
import nl.newspaperrouter.driver.data.days.FakeDaysRepository
import nl.newspaperrouter.driver.data.days.UploadResult
import nl.newspaperrouter.driver.data.days.almerePoort
import nl.newspaperrouter.driver.data.days.vouwwijk
import nl.newspaperrouter.driver.data.days.vouwwijkEarlier
import nl.newspaperrouter.driver.data.driver.DriverCode
import nl.newspaperrouter.driver.data.driver.FakeDriverRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.FileNotFoundException
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DaysViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private val file = Uri.parse("content://shared/wijk-900.pdf")

    @Before
    fun useTestMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows the days and the driver code after loading`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeDaysRepository(listOf(almerePoort)))

        viewModel.refresh()

        assertEquals(LoadState.LOADING, viewModel.uiState.value.load)
        advanceUntilIdle()
        assertEquals(
            DaysUiState(LoadState.LOADED, listOf(almerePoort), UploadState.IDLE, DriverCode("D001")),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `shows a failed load when the days cannot be fetched`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeDaysRepository(days = null))

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(LoadState.FAILED, viewModel.uiState.value.load)
    }

    @Test
    fun `an upload opens the day the server answers with, without loading again`() = runTest(dispatcher) {
        val repository = FakeDaysRepository(listOf(vouwwijk), mutableListOf(UploadResult.Uploaded(vouwwijkEarlier)))
        val viewModel = viewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.upload(file)
        advanceUntilIdle()

        assertEquals(listOf(listOf<Byte>(7, 8)), repository.uploads)
        assertEquals(UploadState.IDLE, viewModel.uiState.value.upload)
        assertEquals(listOf(vouwwijk, vouwwijkEarlier), viewModel.uiState.value.days)
        assertEquals(LocalDate.of(2026, 12, 22), viewModel.uiState.value.shownDate)
        assertEquals(1, repository.fetches)
    }

    @Test
    fun `a route list uploaded again replaces the one shown`() = runTest(dispatcher) {
        val again = vouwwijk.copy(stops = vouwwijk.stops.take(1))
        val repository = FakeDaysRepository(listOf(vouwwijk), mutableListOf(UploadResult.Uploaded(again)))
        val viewModel = viewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.upload(file)
        advanceUntilIdle()

        assertEquals(listOf(again), viewModel.uiState.value.days)
    }

    @Test
    fun `a first load that answers after an upload does not hide the uploaded day`() = runTest(dispatcher) {
        val repository = SlowFirstLoadRepository()
        val viewModel = viewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()
        viewModel.upload(file)
        advanceUntilIdle()

        repository.firstAnswer.complete(emptyList())
        advanceUntilIdle()

        assertEquals(listOf(almerePoort), viewModel.uiState.value.days)
    }

    @Test
    fun `shows uploading while the server has not answered`() = runTest(dispatcher) {
        val viewModel = viewModel(HangingRepository())

        viewModel.upload(file)
        advanceUntilIdle()

        assertEquals(UploadState.UPLOADING, viewModel.uiState.value.upload)
    }

    @Test
    fun `shows a file that is not a route list`() = runTest(dispatcher) {
        val viewModel = viewModel(FakeDaysRepository(uploadResults = mutableListOf(UploadResult.NotARouteList)))

        viewModel.upload(file)
        advanceUntilIdle()

        assertEquals(UploadState.NOT_A_ROUTE_LIST, viewModel.uiState.value.upload)
    }

    @Test
    fun `try again after a failed upload sends the same file`() = runTest(dispatcher) {
        val repository = FakeDaysRepository(
            uploadResults = mutableListOf(UploadResult.Failed, UploadResult.Uploaded(almerePoort)),
        )
        val viewModel = viewModel(repository)
        viewModel.upload(file)
        advanceUntilIdle()
        assertEquals(UploadState.FAILED, viewModel.uiState.value.upload)

        viewModel.tryAgain()
        advanceUntilIdle()

        assertEquals(listOf(listOf<Byte>(7, 8), listOf<Byte>(7, 8)), repository.uploads)
        assertEquals(UploadState.IDLE, viewModel.uiState.value.upload)
    }

    @Test
    fun `a second upload waits for the one running`() = runTest(dispatcher) {
        val repository = HangingRepository()
        val viewModel = viewModel(repository)
        viewModel.upload(file)
        advanceUntilIdle()

        viewModel.upload(file)
        advanceUntilIdle()

        assertEquals(1, repository.started)
        repository.answer.complete(UploadResult.Uploaded(almerePoort))
        advanceUntilIdle()
        assertEquals(2, repository.started)
    }

    @Test
    fun `a file that cannot be read is shown as not a route list and uploads nothing`() = runTest(dispatcher) {
        val repository = FakeDaysRepository()
        val viewModel = DaysViewModel(repository, FakeDriverRepository(DriverCode("D001")), { null }, dispatcher)

        viewModel.upload(file)
        advanceUntilIdle()

        assertEquals(UploadState.NOT_A_ROUTE_LIST, viewModel.uiState.value.upload)
        assertEquals(emptyList<List<Byte>>(), repository.uploads)
    }

    @Test
    fun `a file that throws when read is shown as not a route list instead of crashing`() = runTest(dispatcher) {
        val unreadable: (Uri) -> ByteArray? = { throw FileNotFoundException("gone") }
        val viewModel = DaysViewModel(
            FakeDaysRepository(),
            FakeDriverRepository(DriverCode("D001")),
            unreadable,
            dispatcher,
        )

        viewModel.upload(file)
        advanceUntilIdle()

        assertEquals(UploadState.NOT_A_ROUTE_LIST, viewModel.uiState.value.upload)
    }

    @Test
    fun `reset forgets the driver code, the days and a failed upload`() = runTest(dispatcher) {
        val repository = FakeDaysRepository(
            listOf(almerePoort),
            mutableListOf(UploadResult.Failed, UploadResult.Uploaded(almerePoort)),
        )
        val viewModel = viewModel(repository)
        viewModel.upload(file)
        advanceUntilIdle()

        viewModel.reset()

        assertEquals(DaysUiState(), viewModel.uiState.value)
    }

    private fun viewModel(repository: DaysRepository) =
        DaysViewModel(repository, FakeDriverRepository(DriverCode("D001")), { byteArrayOf(7, 8) }, dispatcher)

    private class SlowFirstLoadRepository : DaysRepository {
        val firstAnswer = CompletableDeferred<List<Day>>()
        private var fetches = 0

        override suspend fun fetchDays() = if (fetches++ == 0) firstAnswer.await() else listOf(almerePoort)

        override suspend fun upload(pdf: ByteArray) = UploadResult.Uploaded(almerePoort)
    }

    private class HangingRepository : DaysRepository {
        val answer = CompletableDeferred<UploadResult>()
        var started = 0

        override suspend fun fetchDays() = emptyList<Day>()

        override suspend fun upload(pdf: ByteArray): UploadResult {
            started += 1
            return answer.await()
        }
    }
}
