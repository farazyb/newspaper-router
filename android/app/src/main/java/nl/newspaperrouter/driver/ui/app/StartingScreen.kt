package nl.newspaperrouter.driver.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Spinner

/** Shown while the app reads whether this phone joined. */
@Composable
fun StartingScreen() {
    Box(Modifier.fillMaxSize().background(DriverTheme.colors.ground), contentAlignment = Alignment.Center) {
        Spinner()
    }
}
