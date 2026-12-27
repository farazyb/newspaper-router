package nl.newspaperrouter.driver.ui.days

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.ui.theme.BarButton
import nl.newspaperrouter.driver.ui.theme.BarIconButton
import nl.newspaperrouter.driver.ui.theme.BarMessage
import nl.newspaperrouter.driver.ui.theme.BottomBar

private sealed interface BarWords {
    data class Fixed(@StringRes val id: Int) : BarWords
    data class OpenStops(val count: Int) : BarWords
    data class AllFound(val count: Int) : BarWords
}

/** What the bar holds: its words and buttons, the button that spins, and whether the buttons wait for that work. */
private data class DaysBar(
    val words: BarWords,
    val controls: List<BarControl> = emptyList(),
    @DrawableRes val icon: Int? = null,
    val isWorking: Boolean = false,
    val busy: BarControl? = null,
    val isWaiting: Boolean = false,
)

/** The day screen's bar: running work first, then its error, a load error, missing addresses, all found. */
@Composable
internal fun DaysBottomBar(uiState: DaysUiState, onPress: (BarControl) -> Unit) {
    val bar = uiState.bar()
    val openStops = uiState.shownDays.openStops().size
    BottomBar(
        message = BarMessage(bar.words.text(), bar.icon, bar.isWorking),
        actions = if (bar.controls.isEmpty()) {
            null
        } else {
            { bar.controls.forEach { Control(it, bar, openStops) { onPress(it) } } }
        },
    )
}

@Composable
private fun RowScope.Control(control: BarControl, bar: DaysBar, openStops: Int, onClick: () -> Unit) {
    val isBusy = bar.busy == control
    val words = when (control) {
        BarControl.PICK, BarControl.ADD -> stringResource(R.string.days_pick)
        BarControl.TRY_AGAIN -> stringResource(R.string.days_try_again)
        BarControl.CHECK -> pluralStringResource(R.plurals.days_check_addresses, openStops, openStops)
    }
    if (control == BarControl.ADD) {
        BarIconButton(R.drawable.ic_add, words, onClick, enabled = !bar.isWaiting, isBusy = isBusy)
    } else {
        BarButton(words, onClick, enabled = !bar.isWaiting, isBusy = isBusy)
    }
}

@Composable
private fun BarWords.text(): String = when (this) {
    is BarWords.Fixed -> stringResource(id)
    is BarWords.OpenStops -> pluralStringResource(R.plurals.days_open_stops, count, count)
    is BarWords.AllFound -> pluralStringResource(R.plurals.days_all_found, count, count)
}

private fun DaysUiState.bar(): DaysBar = when {
    upload == UploadState.UPLOADING -> uploadingBar()

    upload != UploadState.IDLE -> uploadFailedBar()

    load == LoadState.LOADING -> loadingBar()

    load == LoadState.FAILED ->
        DaysBar(BarWords.Fixed(R.string.days_load_failed), listOf(BarControl.TRY_AGAIN), R.drawable.ic_alert)

    else -> restingBar()
}

private fun DaysUiState.restingBar(): DaysBar {
    val open = shownDays.openStops().size
    val bar = when {
        days.isEmpty() -> DaysBar(BarWords.Fixed(R.string.days_empty), listOf(BarControl.PICK))

        open > 0 ->
            DaysBar(BarWords.OpenStops(open), listOf(BarControl.ADD, BarControl.CHECK), R.drawable.ic_alert)

        else -> DaysBar(
            BarWords.AllFound(shownDays.sumOf { it.stops.size }),
            listOf(BarControl.PICK),
            R.drawable.ic_done,
        )
    }
    val notice = checkNotice ?: return bar
    return bar.copy(words = BarWords.Fixed(notice.words()), icon = R.drawable.ic_alert)
}

private fun DaysUiState.uploadingBar(): DaysBar {
    val controls = when (uploadButton) {
        null, BarControl.CHECK -> emptyList()

        BarControl.PICK -> listOf(BarControl.PICK)

        BarControl.ADD -> {
            val besidePlus = if (shownDays.openStops().isEmpty()) BarControl.PICK else BarControl.CHECK
            listOf(BarControl.ADD, besidePlus)
        }

        BarControl.TRY_AGAIN -> listOf(BarControl.ADD, BarControl.TRY_AGAIN)
    }
    return DaysBar(
        BarWords.Fixed(R.string.days_uploading),
        controls,
        isWorking = uploadButton == null,
        busy = uploadButton,
        isWaiting = true,
    )
}

private fun DaysUiState.loadingBar(): DaysBar {
    val words = BarWords.Fixed(R.string.days_loading)
    if (isRetryingLoad) {
        return DaysBar(words, listOf(BarControl.TRY_AGAIN), busy = BarControl.TRY_AGAIN, isWaiting = true)
    }
    val controls = if (days.isEmpty()) emptyList() else restingBar().controls
    return DaysBar(words, controls, isWorking = true)
}

private fun DaysUiState.uploadFailedBar(): DaysBar {
    val again = listOf(BarControl.ADD, BarControl.TRY_AGAIN)
    val pick = listOf(BarControl.PICK)
    val (words, controls) = when (upload) {
        UploadState.NOT_A_ROUTE_LIST -> R.string.days_not_a_route_list to pick
        UploadState.DISTRICT_NOT_FOUND -> R.string.days_district_not_found to pick
        UploadState.ADDRESSES_UNAVAILABLE -> R.string.days_addresses_unavailable to again
        else -> R.string.days_upload_failed to again
    }
    return DaysBar(BarWords.Fixed(words), controls, R.drawable.ic_alert)
}

@StringRes
private fun CheckNotice.words(): Int = when (this) {
    CheckNotice.LINE_ALREADY_RESOLVED -> R.string.days_line_already_resolved
    CheckNotice.STOP_GONE -> R.string.days_stop_gone
}
