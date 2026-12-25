package nl.newspaperrouter.driver.ui.home

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.ui.address.AddressScreen
import nl.newspaperrouter.driver.ui.address.AddressViewModel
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
    LaunchedEffect(sharedFile) {
        sharedFile?.let {
            daysViewModel.upload(it)
            onSharedFileTaken()
        }
    }
    if (address == null) {
        DaysScreen(daysViewModel, onPick) { day, stop ->
            addressViewModel.open(CheckedStop(day.id, stop.street, stop.number, stop.titles))
        }
    } else {
        AddressScreen(addressViewModel) { addressViewModel.close() }
    }
}
