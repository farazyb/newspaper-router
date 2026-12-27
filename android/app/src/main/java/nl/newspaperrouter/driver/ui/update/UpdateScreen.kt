package nl.newspaperrouter.driver.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Spacing
import nl.newspaperrouter.driver.ui.theme.screenEnter

/** Full screen telling the driver this app is too old; it has no button and makes no calls. */
@Composable
fun UpdateScreen() {
    val colors = DriverTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ground)
            .screenEnter(Unit)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20, vertical = Spacing.s48),
        contentAlignment = Alignment.BottomStart,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            Text(stringResource(R.string.update_title), style = DriverTheme.typography.pageTitle)
            Text(stringResource(R.string.update_text), color = colors.ink)
        }
    }
}
