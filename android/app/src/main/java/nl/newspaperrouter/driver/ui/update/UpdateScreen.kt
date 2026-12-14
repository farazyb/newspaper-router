package nl.newspaperrouter.driver.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Spacing

/** Full screen telling the driver this app is too old; it has no button and makes no calls. */
@Composable
fun UpdateScreen() {
    val colors = DriverTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ground)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20, vertical = Spacing.s24),
        verticalArrangement = Arrangement.spacedBy(Spacing.s24),
    ) {
        Text(stringResource(R.string.update_title), style = DriverTheme.typography.pageTitle)
        Text(stringResource(R.string.update_text), color = colors.ink)
    }
}
