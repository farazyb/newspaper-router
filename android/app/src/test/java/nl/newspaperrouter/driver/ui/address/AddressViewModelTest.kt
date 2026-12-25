package nl.newspaperrouter.driver.ui.address

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.address.FakeAddressRepository
import nl.newspaperrouter.driver.data.address.SearchResult
import nl.newspaperrouter.driver.data.address.audreLordestraat
import nl.newspaperrouter.driver.data.address.audreLordestraatStop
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
        viewModel.open(audreLordestraatStop)

        assertEquals(AddressStatus.LOOKING, viewModel.uiState.value?.status)
        advanceUntilIdle()
        assertEquals(listOf(audreLordestraatStop to "AUDRE LORDESTR 1"), repository.searches)
        assertEquals(audreLordestraat, viewModel.uiState.value?.suggestions)
    }

    @Test
    fun `a pick saved twice in a row is sent once`() = runTest(dispatcher) {
        viewModel.open(audreLordestraatStop)
        advanceUntilIdle()
        viewModel.select(audreLordestraat[1])

        viewModel.save()
        viewModel.save()
        advanceUntilIdle()

        assertEquals(listOf(audreLordestraatStop to audreLordestraat[1]), repository.saves)
        assertEquals(AddressOutcome.SAVED, viewModel.uiState.value?.outcome)
    }

    @Test
    fun `typed text is searched and replaces the closest addresses and the pick`() = runTest(dispatcher) {
        val found = SearchResult.Found(audreLordestraat.drop(2))
        val repository = FakeAddressRepository(mutableListOf(SearchResult.Found(audreLordestraat), found))
        val viewModel = AddressViewModel(repository, dispatcher)
        viewModel.open(audreLordestraatStop)
        advanceUntilIdle()
        viewModel.select(audreLordestraat[1])

        viewModel.type("Audre Lordstraat 5")
        viewModel.search()

        val looking = viewModel.uiState.value
        assertEquals(AddressStatus.LOOKING, looking?.status)
        assertEquals(emptyList<Any>(), looking?.suggestions)
        assertNull(looking?.selected)
        advanceUntilIdle()
        assertEquals(audreLordestraatStop to "Audre Lordstraat 5", repository.searches.last())
        assertEquals(found.suggestions, viewModel.uiState.value?.suggestions)
    }

    @Test
    fun `blank text is not searched and typed text stops at 400 characters`() = runTest(dispatcher) {
        viewModel.open(audreLordestraatStop)
        advanceUntilIdle()

        viewModel.type("   ")
        viewModel.search()
        advanceUntilIdle()
        assertEquals(1, repository.searches.size)

        viewModel.type("a".repeat(401))
        assertEquals("a".repeat(400), viewModel.uiState.value?.typed)
    }
}
