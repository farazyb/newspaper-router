package nl.newspaperrouter.driver.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import nl.newspaperrouter.driver.data.session.DeviceSessionRepository

/** Picks the app's screen from the device session in [deviceSessionRepository]: join without one, home with one. */
class AppViewModel(deviceSessionRepository: DeviceSessionRepository) : ViewModel() {
    /** Current screen of the app. */
    val appState: StateFlow<AppState> =
        deviceSessionRepository.deviceSession
            .map { if (it == null) AppState.JOIN else AppState.HOME }
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppState.STARTING)
}
