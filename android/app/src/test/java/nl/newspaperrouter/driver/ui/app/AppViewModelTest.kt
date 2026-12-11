package nl.newspaperrouter.driver.ui.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.session.FakeDeviceSessionStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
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
    fun `shows the join screen before the phone joined`() = runTest(dispatcher) {
        val viewModel = AppViewModel(FakeDeviceSessionStore())

        advanceUntilIdle()

        assertEquals(AppState.JOIN, viewModel.appState.value)
    }

    @Test
    fun `opens home at start when a device session is stored`() = runTest(dispatcher) {
        val viewModel = AppViewModel(FakeDeviceSessionStore("session-1"))

        advanceUntilIdle()

        assertEquals(AppState.HOME, viewModel.appState.value)
    }

    @Test
    fun `opens home once the phone joined`() = runTest(dispatcher) {
        val store = FakeDeviceSessionStore()
        val viewModel = AppViewModel(store)
        advanceUntilIdle()

        store.save("session-1")
        advanceUntilIdle()

        assertEquals(AppState.HOME, viewModel.appState.value)
    }
}
