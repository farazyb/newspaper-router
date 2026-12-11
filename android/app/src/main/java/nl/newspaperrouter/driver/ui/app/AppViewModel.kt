package nl.newspaperrouter.driver.ui.app

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import nl.newspaperrouter.driver.data.session.DeviceSessionStore

/** Picks the app's screen from the device session in [deviceSessionStore]. */
class AppViewModel(private val deviceSessionStore: DeviceSessionStore) : ViewModel() {
    /** Current screen of the app. */
    val appState: StateFlow<AppState> = MutableStateFlow(AppState.STARTING)
}
