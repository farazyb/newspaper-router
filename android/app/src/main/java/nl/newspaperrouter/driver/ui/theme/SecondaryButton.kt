package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight

/** The brand's secondary button: full width, pill, 56 dp, alt fill, no border. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = DriverTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(Sizes.button),
        shape = Radius.pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.alt,
            contentColor = colors.ink,
            disabledContainerColor = colors.alt,
            disabledContentColor = colors.mute,
        ),
    ) {
        Text(text, style = DriverTheme.typography.body.copy(fontWeight = FontWeight.Medium))
    }
}
