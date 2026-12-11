package nl.newspaperrouter.driver.ui.status

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.driver.DriverCode
import nl.newspaperrouter.driver.data.driver.FakeDriverRepository
import nl.newspaperrouter.driver.data.health.FakeHealthRepository
import nl.newspaperrouter.driver.data.health.Health
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatusViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    private val joinedAsD001 = FakeDriverRepository(DriverCode("D001"))

    @Before
    fun useTestMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows the health from the repository`() = runTest(dispatcher) {
        val health = Health(backend = "ok", agent = "down")
        val viewModel = StatusViewModel(FakeHealthRepository(health), joinedAsD001, dispatcher)
        viewModel.refresh()

        advanceUntilIdle()

        assertEquals(StatusUiState.Loaded(health, DriverCode("D001")), viewModel.uiState.value)
    }

    @Test
    fun `shows the server unreachable when there is no health`() = runTest(dispatcher) {
        val viewModel = StatusViewModel(FakeHealthRepository(null), joinedAsD001, dispatcher)
        viewModel.refresh()

        advanceUntilIdle()

        assertEquals(StatusUiState.Unreachable, viewModel.uiState.value)
    }

    @Test
    fun `refresh shows checking and then the health`() = runTest(dispatcher) {
        val health = Health(backend = "ok", agent = "ok")
        val viewModel = StatusViewModel(FakeHealthRepository(null, health), joinedAsD001, dispatcher)
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.refresh()

        assertEquals(StatusUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(StatusUiState.Loaded(health, DriverCode("D001")), viewModel.uiState.value)
    }
}
