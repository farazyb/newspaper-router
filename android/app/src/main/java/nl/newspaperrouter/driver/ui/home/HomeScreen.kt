package nl.newspaperrouter.driver.ui.home

import android.net.Uri
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.ui.address.AddressOutcome
import nl.newspaperrouter.driver.ui.address.AddressScreen
import nl.newspaperrouter.driver.ui.address.AddressViewModel
import nl.newspaperrouter.driver.ui.days.CheckNotice
import nl.newspaperrouter.driver.ui.days.DaysScreen
import nl.newspaperrouter.driver.ui.days.DaysViewModel

/**
 * Route lists, or the Check address screen in its place while a stop is being checked. Uploads [sharedFile] once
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
    if (address == null) {
        DaysScreen(daysViewModel, onPick, listState) { day, stop ->
            daysViewModel.showCheckNotice(null)
            addressViewModel.open(CheckedStop(day.id, stop.street, stop.number, stop.titles.map { it.code }))
        }
    } else {
        AddressScreen(addressViewModel) { outcome ->
            daysViewModel.showCheckNotice(outcome.notice())
            addressViewModel.close()
        }
    }
}

private fun AddressOutcome.notice(): CheckNotice? = when (this) {
    AddressOutcome.SAVED -> null
    AddressOutcome.ALREADY_RESOLVED -> CheckNotice.LINE_ALREADY_RESOLVED
    AddressOutcome.STOP_GONE -> CheckNotice.STOP_GONE
}
