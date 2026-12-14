package nl.newspaperrouter.driver.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import nl.newspaperrouter.driver.data.session.DeviceSession
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository

/**
 * Picks the app's screen from the device session in [deviceSessionRepository]: join without one, home with one,
 * no access once it is dropped.
 */
class AppViewModel(appTooOld: Flow<Boolean>, deviceSessionRepository: DeviceSessionRepository) : ViewModel() {
    /** Current screen of the app. */
    val appState: StateFlow<AppState> =
        deviceSessionRepository.deviceSession
            .runningFold(AppState.STARTING, ::advanceAppState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppState.STARTING)
}

private fun advanceAppState(current: AppState, deviceSession: DeviceSession?): AppState = when {
    deviceSession != null -> AppState.HOME
    current == AppState.HOME || current == AppState.NO_ACCESS -> AppState.NO_ACCESS
    else -> AppState.JOIN
}
