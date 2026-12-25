package nl.newspaperrouter.driver.ui.address

import androidx.compose.runtime.Composable

/** Check address screen, showing the state held by [viewModel]; [onFinished] hears how it ended. */
@Composable
fun AddressScreen(viewModel: AddressViewModel, onFinished: (AddressOutcome) -> Unit) = Unit
