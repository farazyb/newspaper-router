package nl.newspaperrouter.driver.ui.days

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.days.Title
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Sizes
import nl.newspaperrouter.driver.ui.theme.Spacing
import nl.newspaperrouter.driver.ui.theme.WarningChip
import nl.newspaperrouter.driver.ui.theme.cardSegment

/**
 * One stop in its street's card: the house number in its own column, then one line per newspaper, the notes and the
 * new subscriber flag. A tap on a resolved stop, where [onToggle] is given, shows or hides its address; an
 * unresolved one offers [onCheck] instead.
 */
@Composable
internal fun StopRow(row: DayRow.StopLine, isExpanded: Boolean, onToggle: (() -> Unit)?, onCheck: () -> Unit) {
    val colors = DriverTheme.colors
    val stop = row.stop
    val point = stop.deliveryPoint
    val onTap = onToggle.takeIf { point != null }
    Row(
        Modifier
            .padding(horizontal = Spacing.s20)
            .cardSegment(colors, row.isFirst, row.isLast)
            .then(if (onTap == null) Modifier else Modifier.clickable(onClick = onTap))
            .padding(horizontal = Spacing.s16, vertical = Spacing.s12),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Text(stop.number, Modifier.width(Sizes.numberColumn), style = DriverTheme.typography.bodyStrong)
        Column(Modifier.weight(1f)) {
            stop.titles.forEach { TitleLine(it) }
            if (point != null && isExpanded) {
                Text(point.address(), style = DriverTheme.typography.secondary, color = colors.mute)
            }
            stop.notes.forEach { Note(it) }
            if (stop.newSubscriber) NewSubscriberFlag()
            if (point == null) AddressNotFound(onCheck)
        }
        if (onTap != null) {
            Icon(
                painterResource(R.drawable.ic_expand),
                null,
                Modifier.align(Alignment.CenterVertically).size(Sizes.icon),
                colors.mute,
            )
        }
    }
}

@Composable
private fun TitleLine(title: Title) {
    val code = title.count?.let { stringResource(R.string.days_title_count, title.code, it) } ?: title.code
    val detail = listOf(title.days, title.name)
        .filter { it.isNotEmpty() }
        .joinToString(stringResource(R.string.days_separator))
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        Text(code, Modifier.alignByBaseline(), style = DriverTheme.typography.bodyStrong)
        if (detail.isNotEmpty()) {
            Text(
                detail,
                Modifier.alignByBaseline(),
                style = DriverTheme.typography.secondary,
                color = DriverTheme.colors.mute,
            )
        }
    }
}

@Composable
private fun Note(text: String) {
    Row(Modifier.padding(top = Spacing.s4), horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        Icon(painterResource(R.drawable.ic_note), null, Modifier.size(Sizes.icon))
        Text(text, style = DriverTheme.typography.secondary)
    }
}

@Composable
private fun AddressNotFound(onCheck: () -> Unit) {
    val colors = DriverTheme.colors
    Row(
        Modifier.padding(top = Spacing.s4, bottom = Spacing.s8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(Sizes.statusDot).background(colors.warn, Radius.pill))
        Text(
            stringResource(R.string.days_address_not_found),
            style = DriverTheme.typography.secondary,
            color = colors.warn,
        )
    }
    WarningChip(stringResource(R.string.address_check), onCheck)
}

@Composable
private fun NewSubscriberFlag() {
    Row(
        modifier = Modifier
            .padding(top = Spacing.s8)
            .heightIn(min = Sizes.chip)
            .background(DriverTheme.colors.alt, Radius.pill)
            .padding(horizontal = Spacing.s12),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(Sizes.statusDot).background(DriverTheme.colors.ok, Radius.pill))
        Text(stringResource(R.string.days_new_subscriber), style = DriverTheme.typography.label)
    }
}
