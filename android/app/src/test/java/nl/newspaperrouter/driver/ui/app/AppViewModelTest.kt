package nl.newspaperrouter.driver.ui.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import nl.newspaperrouter.driver.data.session.DeviceSession
import nl.newspaperrouter.driver.data.session.FakeDeviceSessionRepository
import nl.newspaperrouter.driver.data.version.AppVersionRepository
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
        val viewModel = AppViewModel(AppVersionRepository(), FakeDeviceSessionRepository())

        advanceUntilIdle()

        assertEquals(AppState.JOIN, viewModel.appState.value)
    }

    @Test
    fun `opens home at start when a device session is stored`() = runTest(dispatcher) {
        val viewModel = AppViewModel(AppVersionRepository(), FakeDeviceSessionRepository(DeviceSession("session-1")))

        advanceUntilIdle()

        assertEquals(AppState.HOME, viewModel.appState.value)
    }

    @Test
    fun `opens home once the phone joined`() = runTest(dispatcher) {
        val deviceSessionRepository = FakeDeviceSessionRepository()
        val viewModel = AppViewModel(AppVersionRepository(), deviceSessionRepository)
        advanceUntilIdle()

        deviceSessionRepository.save(DeviceSession("session-1"))
        advanceUntilIdle()

        assertEquals(AppState.HOME, viewModel.appState.value)
    }

    @Test
    fun `shows the join screen with no access once the device session is dropped`() = runTest(dispatcher) {
        val deviceSessionRepository = FakeDeviceSessionRepository(DeviceSession("session-1"))
        val viewModel = AppViewModel(AppVersionRepository(), deviceSessionRepository)
        advanceUntilIdle()

        deviceSessionRepository.clear()
        advanceUntilIdle()

        assertEquals(AppState.NO_ACCESS, viewModel.appState.value)
    }

    @Test
    fun `shows the update screen once the server says the app is too old`() = runTest(dispatcher) {
        val appVersionRepository = AppVersionRepository()
        val viewModel = AppViewModel(appVersionRepository, FakeDeviceSessionRepository(DeviceSession("session-1")))
        advanceUntilIdle()

        appVersionRepository.markTooOld()
        advanceUntilIdle()

        assertEquals(AppState.TOO_OLD, viewModel.appState.value)
    }
}
