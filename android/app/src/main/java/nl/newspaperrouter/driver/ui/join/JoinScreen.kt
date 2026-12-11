package nl.newspaperrouter.driver.ui.join

import androidx.compose.runtime.Composable

/** Join screen: the driver pastes an invite link and joins this phone; state held by [viewModel]. */
@Composable
fun JoinScreen(viewModel: JoinViewModel) {
    viewModel.uiState
}
