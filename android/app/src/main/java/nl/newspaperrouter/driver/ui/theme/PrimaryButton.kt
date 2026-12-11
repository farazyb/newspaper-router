package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The brand's primary button: full width, pill, 56 dp, ink fill. One per screen. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = DriverTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(Sizes.button),
        shape = Radius.pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.ink,
            contentColor = colors.card,
            disabledContainerColor = colors.hair,
            disabledContentColor = colors.mute,
        ),
    ) {
        Text(text, style = DriverTheme.typography.bodyStrong)
    }
}
