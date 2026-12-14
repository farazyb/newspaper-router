package nl.newspaperrouter.driver.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import nl.newspaperrouter.driver.data.session.DeviceSession
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository
import nl.newspaperrouter.driver.data.version.AppVersionRepository

/**
 * Picks the app's screen: update once [appVersionRepository] says the app is too old, else from the device session in
 * [deviceSessionRepository]: join without one, home with one, no access once it is dropped.
 */
class AppViewModel(appVersionRepository: AppVersionRepository, deviceSessionRepository: DeviceSessionRepository) :
    ViewModel() {
    /** Current screen of the app. */
    val appState: StateFlow<AppState> =
        combine(
            appVersionRepository.appTooOld,
            deviceSessionRepository.deviceSession.runningFold(AppState.STARTING, ::advanceAppState),
        ) { tooOld, sessionState -> if (tooOld) AppState.TOO_OLD else sessionState }
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppState.STARTING)
}

private fun advanceAppState(current: AppState, deviceSession: DeviceSession?): AppState = when {
    deviceSession != null -> AppState.HOME
    current == AppState.HOME || current == AppState.NO_ACCESS -> AppState.NO_ACCESS
    else -> AppState.JOIN
}
