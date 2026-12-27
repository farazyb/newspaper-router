package nl.newspaperrouter.driver.ui.days

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.Stop
import nl.newspaperrouter.driver.data.days.Title
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.PrimaryButton
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Sizes
import nl.newspaperrouter.driver.ui.theme.Spacing
import nl.newspaperrouter.driver.ui.theme.WarningChip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateHeading = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH)

/**
 * Route lists screen, showing the state held by [viewModel]; [onPick] opens the file picker and [onCheck] the
 * address check of an unresolved stop.
 */
@Composable
fun DaysScreen(
    viewModel: DaysViewModel,
    onPick: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    onCheck: (List<CheckedStop>) -> Unit = {},
) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refresh() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DriverTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ground)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20, vertical = Spacing.s24),
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
    ) {
        Text(stringResource(R.string.days_title), style = DriverTheme.typography.pageTitle)
        uiState.driverCode?.let { Text(stringResource(R.string.days_joined_as, it.value), color = colors.mute) }
        when (uiState.load) {
            LoadState.LOADING -> Text(stringResource(R.string.days_loading), color = colors.mute)
            LoadState.FAILED -> Text(stringResource(R.string.days_load_failed), color = colors.mute)
            LoadState.LOADED -> Unit
        }
        if (uiState.load == LoadState.LOADED || uiState.days.isNotEmpty()) {
            DaysList(uiState, listState, { day, stop -> onCheck(listOf(CheckedStop(day.id, stop.street, stop.number, stop.titles.map { it.code }))) }, Modifier.weight(1f))
        }
        uiState.checkNotice?.let { Text(stringResource(it.words()), color = colors.mute) }
        UploadNotice(uiState.upload)
        TryAgainButton(uiState, viewModel)
        PrimaryButton(stringResource(R.string.days_pick), onPick, enabled = uiState.upload != UploadState.UPLOADING)
    }
}

@Composable
private fun TryAgainButton(uiState: DaysUiState, viewModel: DaysViewModel) {
    if (uiState.upload == UploadState.FAILED || uiState.upload == UploadState.ADDRESSES_UNAVAILABLE) {
        PrimaryButton(stringResource(R.string.days_try_again), viewModel::retryUpload)
    } else if (uiState.load == LoadState.FAILED) {
        PrimaryButton(stringResource(R.string.days_try_again), viewModel::refresh)
    }
}

@StringRes
private fun CheckNotice.words(): Int = when (this) {
    CheckNotice.LINE_ALREADY_RESOLVED -> R.string.days_line_already_resolved
    CheckNotice.STOP_GONE -> R.string.days_stop_gone
}

@Composable
private fun UploadNotice(upload: UploadState) {
    @StringRes val words = when (upload) {
        UploadState.IDLE -> null
        UploadState.UPLOADING -> R.string.days_uploading
        UploadState.NOT_A_ROUTE_LIST -> R.string.days_not_a_route_list
        UploadState.DISTRICT_NOT_FOUND -> R.string.days_district_not_found
        UploadState.ADDRESSES_UNAVAILABLE -> R.string.days_addresses_unavailable
        UploadState.FAILED -> R.string.days_upload_failed
    }
    words?.let { Text(stringResource(it), color = DriverTheme.colors.mute) }
}

@Composable
private fun DaysList(
    uiState: DaysUiState,
    listState: LazyListState,
    onCheck: (Day, Stop) -> Unit,
    modifier: Modifier,
) {
    if (uiState.days.isEmpty()) {
        Text(stringResource(R.string.days_empty), color = DriverTheme.colors.mute, modifier = modifier)
        return
    }
    LazyColumn(modifier, listState, verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        val byDate = uiState.days.groupBy { it.deliveryDate }
        byDate.forEach { (date, days) ->
            item { DateHeading(date) }
            items(days) { day -> DayCard(day, onCheck) }
        }
    }
}

@Composable
private fun DateHeading(date: LocalDate) {
    Text(
        date.format(dateHeading),
        style = DriverTheme.typography.bodyStrong,
        modifier = Modifier.padding(top = Spacing.s16),
    )
}

@Composable
private fun DayCard(day: Day, onCheck: (Day, Stop) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
        Text("${day.districtCode} ${day.districtName}", style = DriverTheme.typography.bodyStrong)
        val count = day.stops.size
        Text(pluralStringResource(R.plurals.days_stops, count, count), color = DriverTheme.colors.mute)
        if (day.mutations.isNotEmpty()) Mutations(day.mutations)
        var street: String? = null
        day.stops.forEach { stop ->
            if (stop.street != street) {
                street = stop.street
                Text(stop.street, modifier = Modifier.padding(top = Spacing.s8))
            }
            StopRow(stop, onCheck = { onCheck(day, stop) })
        }
    }
}

@Composable
private fun Mutations(lines: List<String>) {
    Column(Modifier.padding(top = Spacing.s8), verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        Text(stringResource(R.string.days_mutations))
        lines.forEach { Text(it, color = DriverTheme.colors.mute) }
    }
}

@Composable
private fun StopRow(stop: Stop, onCheck: () -> Unit) {
    Column(Modifier.padding(bottom = Spacing.s4)) {
        stop.titles.forEach { Text(newspaperLine(stop.number, it), color = DriverTheme.colors.mute) }
        val point = stop.deliveryPoint
        if (point == null) {
            Text(stringResource(R.string.days_address_not_found), color = DriverTheme.colors.warn)
            WarningChip(stringResource(R.string.address_check), onCheck)
        } else {
            Text(point.address(), color = DriverTheme.colors.mute)
        }
        stop.notes.forEach { Text(it, Modifier.padding(top = Spacing.s4)) }
        if (stop.newSubscriber) NewSubscriberFlag()
    }
}

@Composable
private fun newspaperLine(number: String, title: Title): String {
    val code = title.count?.let { stringResource(R.string.days_title_count, title.code, it) } ?: title.code
    return listOf(number, code, title.days, title.name)
        .filter { it.isNotEmpty() }
        .joinToString(stringResource(R.string.days_separator))
}

@Composable
private fun NewSubscriberFlag() {
    Row(
        modifier = Modifier
            .padding(top = Spacing.s4)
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
