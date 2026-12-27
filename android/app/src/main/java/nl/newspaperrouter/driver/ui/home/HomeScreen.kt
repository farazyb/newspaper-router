package nl.newspaperrouter.driver.ui.home

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.ui.address.AddressOutcome
import nl.newspaperrouter.driver.ui.address.AddressScreen
import nl.newspaperrouter.driver.ui.address.AddressViewModel
import nl.newspaperrouter.driver.ui.days.CheckNotice
import nl.newspaperrouter.driver.ui.days.DaysScreen
import nl.newspaperrouter.driver.ui.days.DaysViewModel
import nl.newspaperrouter.driver.ui.days.openStops
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.screenEnter

/**
 * Route lists, or the Check address screen in its place while stops are being checked. Uploads [sharedFile] once
 * and tells [onSharedFileTaken]; [onPick] opens the file picker.
 */
@Composable
fun HomeScreen(
    daysViewModel: DaysViewModel,
    addressViewModel: AddressViewModel,
    sharedFile: Uri?,
    onSharedFileTaken: () -> Unit,
    onPick: () -> Unit,
) {
    val address by addressViewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    LaunchedEffect(sharedFile) {
        sharedFile?.let {
            addressViewModel.close()
            daysViewModel.upload(it)
            onSharedFileTaken()
        }
    }
    Box(Modifier.background(DriverTheme.colors.ground).screenEnter(address?.position)) {
        if (address == null) {
            DaysScreen(daysViewModel, onPick, listState) { stops ->
                daysViewModel.showCheckNotice(null)
                addressViewModel.open(stops)
            }
        } else {
            AddressScreen(addressViewModel) { state ->
                val saved = state.savedDay
                saved?.let { daysViewModel.addressSaved(state.stop, it) }
                val notice = state.outcome?.takeIf { it != AddressOutcome.SAVED }
                val movedOn = addressViewModel.next({ it.isStillOpenAfter(saved) }, notice)
                if (!movedOn) daysViewModel.showCheckNotice(notice?.notice())
            }
        }
    }
}

/** Whether the walk still has to check this stop, given the [day] a save answered with. */
private fun CheckedStop.isStillOpenAfter(day: Day?): Boolean =
    day == null || day.id != dayId || this in listOf(day).openStops()

private fun AddressOutcome.notice(): CheckNotice? = when (this) {
    AddressOutcome.SAVED -> null
    AddressOutcome.ALREADY_RESOLVED -> CheckNotice.LINE_ALREADY_RESOLVED
    AddressOutcome.STOP_GONE -> CheckNotice.STOP_GONE
}
