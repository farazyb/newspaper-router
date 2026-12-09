package nl.newspaperrouter.driver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import nl.newspaperrouter.driver.ui.status.StatusScreen

/** Only activity of the driver app; shows the Server status screen. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as DriverApplication).container
        setContent {
            MaterialTheme {
                Surface {
                    StatusScreen(viewModel { container.createStatusViewModel() })
                }
            }
        }
    }
}
