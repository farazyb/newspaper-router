package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/** The brand's tappable warning chip: transparent pill with a warn border and text, at least 44 dp. */
@Composable
fun WarningChip(text: String, onClick: () -> Unit) {
    val colors = DriverTheme.colors
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = Sizes.touchTarget).pressScale(interaction),
        interactionSource = interaction,
        shape = Radius.pill,
        border = BorderStroke(Sizes.hairline, colors.warn),
        contentPadding = PaddingValues(horizontal = Spacing.s16),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.warn),
    ) {
        Text(text, style = DriverTheme.typography.label)
    }
}
