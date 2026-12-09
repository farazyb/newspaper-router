package nl.newspaperrouter.driver.ui.status

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.health.Health
import nl.newspaperrouter.driver.data.health.HealthRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatusViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun useTestMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows the health from the repository`() =
        runTest(dispatcher) {
            val health = Health(backend = "ok", agent = "down")
            val viewModel = StatusViewModel(FakeHealthRepository(health), dispatcher)

            advanceUntilIdle()

            assertEquals(StatusUiState.Loaded(health), viewModel.uiState.value)
        }

    private class FakeHealthRepository(
        private val health: Health,
    ) : HealthRepository {
        override suspend fun fetchHealth(): Health = health
    }
}
