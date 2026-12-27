package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The brand's spinner: a ring that turns while something loads or is sent. */
@Composable
fun Spinner(modifier: Modifier = Modifier) {
    Box(modifier.size(Sizes.spinner))
}
