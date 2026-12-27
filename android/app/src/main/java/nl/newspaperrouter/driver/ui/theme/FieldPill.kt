package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role

/** A small pill with [text], shown inside a text field, with a hit area of at least 44 dp. */
@Composable
fun FieldPill(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .padding(end = Spacing.s4)
            .sizeIn(minWidth = Sizes.touchTarget, minHeight = Sizes.touchTarget)
            .pressScale(interaction)
            .clip(Radius.pill)
            .background(DriverTheme.colors.alt)
            .clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.s12),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = DriverTheme.typography.label, color = DriverTheme.colors.ink)
    }
}
