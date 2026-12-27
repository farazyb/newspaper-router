package nl.newspaperrouter.driver.ui.address

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.address.FakeAddressRepository
import nl.newspaperrouter.driver.data.address.SaveResult
import nl.newspaperrouter.driver.data.address.SearchResult
import nl.newspaperrouter.driver.data.address.drukkerslaan
import nl.newspaperrouter.driver.data.address.drukkerslaanStop
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** The address check of issue #84. */
@OptIn(ExperimentalCoroutinesApi::class)
class AddressViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private val repository = FakeAddressRepository()

    private val viewModel by lazy { AddressViewModel(repository, dispatcher) }

    @Before
    fun useTestMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening a stop looks up its printed line`() = runTest(dispatcher) {
        viewModel.open(listOf(drukkerslaanStop))

        assertEquals(AddressStatus.LOOKING, viewModel.uiState.value?.status)
        advanceUntilIdle()
        assertEquals(listOf(drukkerslaanStop to "DRUKKERSLN 5"), repository.searches)
        assertEquals(drukkerslaan, viewModel.uiState.value?.suggestions)
    }

    @Test
    fun `a pick saved twice in a row is sent once`() = runTest(dispatcher) {
        viewModel.open(listOf(drukkerslaanStop))
        advanceUntilIdle()
        viewModel.select(drukkerslaan[1])

        viewModel.save()
        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf(drukkerslaanStop to drukkerslaan[1]), repository.saves)
        assertEquals(AddressOutcome.SAVED, viewModel.uiState.value?.outcome)
    }

    @Test
    fun `typed text is searched and replaces the closest addresses and the pick`() = runTest(dispatcher) {
        val found = SearchResult.Found(drukkerslaan.drop(2))
        val repository = FakeAddressRepository(mutableListOf(SearchResult.Found(drukkerslaan), found))
        val viewModel = AddressViewModel(repository, dispatcher)
        viewModel.open(listOf(drukkerslaanStop))
        advanceUntilIdle()
        viewModel.select(drukkerslaan[1])

        viewModel.type("Drukerslaan 7")
        viewModel.search()

        val looking = viewModel.uiState.value
        assertEquals(AddressStatus.LOOKING, looking?.status)
        assertEquals(emptyList<Any>(), looking?.suggestions)
        assertNull(looking?.selected)
        advanceUntilIdle()
        assertEquals(drukkerslaanStop to "Drukerslaan 7", repository.searches.last())
        assertEquals(found.suggestions, viewModel.uiState.value?.suggestions)
    }

    @Test
    fun `blank text is not searched and typed text stops at 400 characters`() = runTest(dispatcher) {
        viewModel.open(listOf(drukkerslaanStop))
        advanceUntilIdle()

        viewModel.type("   ")
        viewModel.search()
        advanceUntilIdle()
        assertEquals(1, repository.searches.size)

        viewModel.type("a".repeat(401))
        assertEquals("a".repeat(400), viewModel.uiState.value?.typed)
    }

    @Test
    fun `trying again repeats the lookup that failed, not what is typed since`() = runTest(dispatcher) {
        val found = SearchResult.Found(drukkerslaan)
        val repository = FakeAddressRepository(mutableListOf(found, SearchResult.Failed, found))
        val viewModel = AddressViewModel(repository, dispatcher)
        viewModel.open(listOf(drukkerslaanStop))
        advanceUntilIdle()
        viewModel.type("Drukerslaan 7")
        viewModel.search()
        advanceUntilIdle()
        assertEquals(LookupProblem.FAILED, viewModel.uiState.value?.lookupProblem)
        viewModel.type("Druk")

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(drukkerslaanStop to "Drukerslaan 7", repository.searches.last())
        assertEquals(3, repository.searches.size)
        assertNull(viewModel.uiState.value?.lookupProblem)
        assertEquals(drukkerslaan, viewModel.uiState.value?.suggestions)
    }

    @Test
    fun `a lookup told the stop is gone ends the check`() = runTest(dispatcher) {
        val viewModel = AddressViewModel(FakeAddressRepository(mutableListOf(SearchResult.StopGone)), dispatcher)

        viewModel.open(listOf(drukkerslaanStop))
        advanceUntilIdle()

        assertEquals(AddressOutcome.STOP_GONE, viewModel.uiState.value?.outcome)
    }

    @Test
    fun `a save told the stop is gone or the line has an address ends the check`() = runTest(dispatcher) {
        val outcomes = listOf(SaveResult.StopGone, SaveResult.AlreadyResolved).map { result ->
            val viewModel = AddressViewModel(FakeAddressRepository(saveResults = mutableListOf(result)), dispatcher)
            viewModel.open(listOf(drukkerslaanStop))
            advanceUntilIdle()
            viewModel.select(drukkerslaan[1])
            viewModel.save()
            advanceUntilIdle()
            viewModel.uiState.value?.outcome
        }

        assertEquals(listOf(AddressOutcome.STOP_GONE, AddressOutcome.ALREADY_RESOLVED), outcomes)
    }

    @Test
    fun `skipping a stop of the walk looks up the next one, until the last`() = runTest(dispatcher) {
        viewModel.open(walk)
        advanceUntilIdle()

        viewModel.skip()
        advanceUntilIdle()

        val second = viewModel.uiState.value
        assertEquals(walk[1], second?.stop)
        assertEquals(2 to 3, second?.position to second?.total)
        assertEquals(walk[1] to "KOPPENWG 41", repository.searches.last())
    }

    @Test
    fun `the walk leaves out the stops that got an address meanwhile`() = runTest(dispatcher) {
        viewModel.open(walk)
        advanceUntilIdle()

        val movedOn = viewModel.next(isStillOpen = { it != walk[1] }, notice = null)

        assertEquals(true, movedOn)
        assertEquals(walk[2], viewModel.uiState.value?.stop)
        assertEquals(false, viewModel.next(isStillOpen = { true }, notice = null))
        assertNull(viewModel.uiState.value)
    }

    private val walk = listOf(
        drukkerslaanStop,
        CheckedStop(1, "KOPPENWG", "41", listOf("NRC")),
        CheckedStop(2, "KOLMSTR", "8", listOf("VK")),
    )
}
