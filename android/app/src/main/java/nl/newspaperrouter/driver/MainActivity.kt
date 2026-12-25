package nl.newspaperrouter.driver

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.ui.address.AddressScreen
import nl.newspaperrouter.driver.ui.address.AddressViewModel
import nl.newspaperrouter.driver.ui.app.AppState
import nl.newspaperrouter.driver.ui.days.DaysScreen
import nl.newspaperrouter.driver.ui.days.DaysViewModel
import nl.newspaperrouter.driver.ui.days.sharedPdf
import nl.newspaperrouter.driver.ui.days.sharedPdfOnLaunch
import nl.newspaperrouter.driver.ui.join.JoinScreen
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.update.UpdateScreen

/**
 * Only activity of the driver app; shows the Join screen until this phone joined, then the Route lists screen,
 * the Join screen again once the server no longer accepts this phone, and the Update screen once the server says
 * this app is too old. A PDF shared to the app, or picked on the Route lists screen, is uploaded as a route list.
 */
class MainActivity : ComponentActivity() {
    private var sharedFile by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        sharedFile = intent.sharedPdfOnLaunch(restored = savedInstanceState != null)
        val container = (application as DriverApplication).container
        setContent {
            DriverTheme {
                val appState by viewModel { container.createAppViewModel() }.appState.collectAsStateWithLifecycle()
                when (appState) {
                    AppState.STARTING -> Unit

                    AppState.JOIN, AppState.NO_ACCESS -> {
                        val daysViewModel = viewModel { container.createDaysViewModel() }
                        LaunchedEffect(Unit) {
                            sharedFile = null
                            daysViewModel.reset()
                        }
                        JoinScreen(
                            viewModel { container.createJoinViewModel() },
                            hasLostAccess = appState == AppState.NO_ACCESS,
                        )
                    }

                    AppState.HOME -> {
                        val daysViewModel = viewModel { container.createDaysViewModel() }
                        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file ->
                            file?.let(daysViewModel::upload)
                        }
                        LaunchedEffect(sharedFile) {
                            sharedFile?.let(daysViewModel::upload)
                            sharedFile = null
                        }
                        HomeScreen(
                            daysViewModel,
                            viewModel { container.createAddressViewModel() },
                            onPick = { picker.launch(arrayOf("application/pdf")) },
                        )
                    }

                    AppState.TOO_OLD -> UpdateScreen()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sharedFile = intent.sharedPdf()
    }
}

/** Route lists, or the Check address screen in its place while a stop is being checked. */
@Composable
private fun HomeScreen(daysViewModel: DaysViewModel, addressViewModel: AddressViewModel, onPick: () -> Unit) {
    val address by addressViewModel.uiState.collectAsStateWithLifecycle()
    if (address == null) {
        DaysScreen(daysViewModel, onPick) { day, stop ->
            addressViewModel.open(CheckedStop(day.id, stop.street, stop.number, stop.titles))
        }
    } else {
        AddressScreen(addressViewModel) { addressViewModel.close() }
    }
}
