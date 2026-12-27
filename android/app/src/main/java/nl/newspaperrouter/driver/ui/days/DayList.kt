package nl.newspaperrouter.driver.ui.days

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Sizes
import nl.newspaperrouter.driver.ui.theme.Spacing
import nl.newspaperrouter.driver.ui.theme.cardSegment
import nl.newspaperrouter.driver.ui.theme.pressScale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateTitle = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)
private val dateChip = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)
private val gutter = Modifier.padding(horizontal = Spacing.s20)

/** The day shown in [uiState]: its date, the date chips, its districts and every stop, grouped by street. */
@Composable
internal fun DayList(
    uiState: DaysUiState,
    listState: LazyListState,
    below: Dp,
    onDate: (LocalDate) -> Unit,
    onToggle: (CheckedStop) -> Unit,
    onCheck: (List<CheckedStop>) -> Unit,
) {
    val rows = dayRows(uiState.shownDays)
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), listState, PaddingValues(top = Spacing.s16, bottom = below)) {
        items(rows) { row ->
            when (row) {
                DayRow.Heading -> DayHeading(uiState, onDate)

                DayRow.Districts -> DistrictCard(uiState.shownDays) { day ->
                    scope.launch { listState.scrollToItem(rows.indexOf(DayRow.DistrictName(day))) }
                }

                is DayRow.DistrictName -> Text(
                    row.day.districtName,
                    gutter.padding(top = Spacing.s24),
                    style = DriverTheme.typography.sheetTitle,
                )

                is DayRow.Mutations -> Mutations(row.lines)

                is DayRow.StreetName -> Text(
                    row.name,
                    gutter.padding(top = if (row.isFirst) Spacing.s12 else Spacing.s24, bottom = Spacing.s8),
                    style = DriverTheme.typography.bodyStrong,
                )

                is DayRow.StopLine -> {
                    val stop = row.day.checkedStop(row.stop)
                    val isPicked = stop in uiState.picked
                    StopRow(
                        row,
                        isExpanded = isPicked || stop in uiState.expanded,
                        onToggle = { onToggle(stop) }.takeUnless { isPicked },
                        onCheck = { onCheck(listOf(stop)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHeading(uiState: DaysUiState, onDate: (LocalDate) -> Unit) {
    val colors = DriverTheme.colors
    val label = DriverTheme.typography.label
    Column {
        Row(gutter.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.days_title), style = label, color = colors.mute)
            uiState.driverCode?.let {
                Text(stringResource(R.string.days_joined_as, it.value), style = label, color = colors.mute)
            }
        }
        uiState.shownDate?.let {
            Text(it.format(dateTitle), gutter.padding(top = Spacing.s4), style = DriverTheme.typography.pageTitle)
        }
        Row(
            Modifier.padding(top = Spacing.s12).horizontalScroll(rememberScrollState()).then(gutter),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            uiState.dates.forEach { date ->
                val day = date.format(dateChip)
                val open = uiState.daysOn(date).openStops().size
                DateChip(
                    if (open == 0) day else stringResource(R.string.days_to_check, day, open),
                    isSelected = date == uiState.shownDate,
                    onClick = { onDate(date) },
                )
            }
        }
    }
}

@Composable
private fun DateChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = DriverTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = Sizes.touchTarget)
            .pressScale(interaction)
            .selectable(isSelected, interaction, LocalIndication.current, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .height(Sizes.chip)
                .background(if (isSelected) colors.ink else colors.alt, Radius.pill)
                .padding(horizontal = Spacing.s12),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = DriverTheme.typography.label, color = if (isSelected) colors.card else colors.ink)
        }
    }
}

@Composable
private fun DistrictCard(days: List<Day>, onJump: (Day) -> Unit) {
    val colors = DriverTheme.colors
    Column(gutter.padding(top = Spacing.s16)) {
        days.forEachIndexed { index, day ->
            Row(
                Modifier
                    .cardSegment(colors, isFirst = index == 0, isLast = index == days.lastIndex)
                    .clickable { onJump(day) }
                    .heightIn(min = Sizes.button)
                    .padding(horizontal = Spacing.s16, vertical = Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${day.districtCode} ${day.districtName}", style = DriverTheme.typography.bodyStrong)
                    Text(stopCount(day), style = DriverTheme.typography.secondary, color = colors.mute)
                }
                Icon(painterResource(R.drawable.ic_expand), null, Modifier.size(Sizes.icon), colors.mute)
            }
        }
    }
}

@Composable
private fun stopCount(day: Day): String {
    val count = day.stops.size
    val stops = pluralStringResource(R.plurals.days_stops, count, count)
    val open = listOf(day).openStops().size
    return if (open == 0) stops else stringResource(R.string.days_to_check, stops, open)
}

@Composable
private fun Mutations(lines: List<String>) {
    val colors = DriverTheme.colors
    Column(gutter.padding(top = Spacing.s12)) {
        Text(
            stringResource(R.string.days_mutations),
            Modifier.padding(bottom = Spacing.s8),
            style = DriverTheme.typography.bodyStrong,
        )
        Column(
            Modifier
                .cardSegment(colors, isFirst = true, isLast = true)
                .padding(horizontal = Spacing.s16, vertical = Spacing.s12),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            lines.forEach { Text(it, style = DriverTheme.typography.secondary) }
        }
    }
}
