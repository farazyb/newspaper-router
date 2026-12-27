package nl.newspaperrouter.driver.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign

private const val DISABLED_WORDS_ALPHA = 0.7f

/**
 * What the bar says: [words], with an [icon] in front of them when they report a state, or a spinner while
 * [isWorking] says they describe something still running that no button shows.
 */
data class BarMessage(val words: String, @DrawableRes val icon: Int? = null, val isWorking: Boolean = false)

/**
 * The floating dark bar at the bottom of a driver screen: a [message] and the screen's only primary button, among
 * the [actions]. TalkBack reads it out when it changes.
 */
@Composable
fun BottomBar(
    modifier: Modifier = Modifier,
    message: BarMessage? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = DriverTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.onDark) {
        Column(
            modifier
                .fillMaxWidth()
                .padding(Spacing.s12)
                .background(colors.dark, Radius.sheet)
                .padding(Spacing.s16)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(Spacing.s16),
        ) {
            message?.let { Message(it) }
            actions?.let { Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8), content = it) }
        }
    }
}

@Composable
private fun Message(message: BarMessage) {
    Row(
        Modifier.padding(start = Spacing.s8, top = Spacing.s4, end = Spacing.s8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        if (message.isWorking) Spinner(Modifier.padding(top = Spacing.s4 / 2))
        message.icon?.let { Icon(painterResource(it), null, Modifier.padding(top = Spacing.s4 / 2).size(Sizes.icon)) }
        Text(
            message.words,
            style = DriverTheme.typography.body.copy(
                lineBreak = LineBreak.Heading,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
        )
    }
}

/** The bar's primary button: on-dark fill, at least 56 dp. While [isBusy] it is off and shows a spinner. */
@Composable
fun RowScope.BarButton(text: String, onClick: () -> Unit, enabled: Boolean = true, isBusy: Boolean = false) {
    val colors = DriverTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled && !isBusy,
        modifier = Modifier.weight(1f).heightIn(min = Sizes.button).pressScale(interaction),
        interactionSource = interaction,
        shape = Radius.pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.onDark,
            contentColor = colors.dark,
            disabledContainerColor = colors.darkSoft,
            disabledContentColor = colors.onDark.copy(alpha = DISABLED_WORDS_ALPHA),
        ),
    ) {
        if (isBusy) {
            Spinner()
            Spacer(Modifier.width(Spacing.s8))
        }
        Text(text, style = DriverTheme.typography.bodyStrong, textAlign = TextAlign.Center)
    }
}

/** A round button of the bar with a stroke [icon], named [label] for TalkBack. While [isBusy] it shows a spinner. */
@Composable
fun BarIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isBusy: Boolean = false,
) {
    val colors = DriverTheme.colors
    val interaction = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        enabled = enabled && !isBusy,
        modifier = Modifier.size(Sizes.button).pressScale(interaction).semantics { contentDescription = label },
        interactionSource = interaction,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = colors.darkSoft,
            contentColor = colors.onDark,
            disabledContainerColor = colors.darkSoft,
            disabledContentColor = colors.onDark,
        ),
    ) {
        if (isBusy) Spinner() else Icon(painterResource(icon), null, Modifier.size(Sizes.barIcon))
    }
}
