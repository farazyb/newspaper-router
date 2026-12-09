package nl.newspaperrouter.driver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import nl.newspaperrouter.driver.ui.status.StatusScreen
import nl.newspaperrouter.driver.ui.theme.DriverTheme

/** Only activity of the driver app; shows the Server status screen. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as DriverApplication).container
        setContent {
            DriverTheme {
                StatusScreen(viewModel { container.createStatusViewModel() })
            }
        }
    }
}
