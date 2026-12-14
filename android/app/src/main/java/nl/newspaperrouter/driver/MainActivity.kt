package nl.newspaperrouter.driver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import nl.newspaperrouter.driver.ui.app.AppState
import nl.newspaperrouter.driver.ui.join.JoinScreen
import nl.newspaperrouter.driver.ui.status.StatusScreen
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.update.UpdateScreen

/**
 * Only activity of the driver app; shows the Join screen until this phone joined, then the Server status screen,
 * the Join screen again once the server no longer accepts this phone, and the Update screen once the server says
 * this app is too old.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as DriverApplication).container
        setContent {
            DriverTheme {
                val appState by viewModel { container.createAppViewModel() }.appState.collectAsStateWithLifecycle()
                when (appState) {
                    AppState.STARTING -> Unit

                    AppState.JOIN, AppState.NO_ACCESS -> JoinScreen(
                        viewModel { container.createJoinViewModel() },
                        hasLostAccess = appState == AppState.NO_ACCESS,
                    )

                    AppState.HOME -> StatusScreen(viewModel { container.createStatusViewModel() })

                    AppState.TOO_OLD -> UpdateScreen()
                }
            }
        }
    }
}
