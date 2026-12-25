package nl.newspaperrouter.driver.ui.theme

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable

/** The brand's colours of an outlined text field: card fill, ink when focused, hairline otherwise. */
@Composable
fun brandTextFieldColors(): TextFieldColors {
    val colors = DriverTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        cursorColor = colors.ink,
        focusedBorderColor = colors.ink,
        unfocusedBorderColor = colors.hair,
        focusedLabelColor = colors.ink,
        unfocusedLabelColor = colors.mute,
    )
}
