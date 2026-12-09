package nl.newspaperrouter.driver.ui.status

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.R

/** Server status screen, showing the state held by [viewModel]; checks the server each time the screen starts. */
@Composable
fun StatusScreen(viewModel: StatusViewModel) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refresh() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatusContent(uiState, viewModel::refresh)
}

@Composable
private fun StatusContent(
    uiState: StatusUiState,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.status_title), style = MaterialTheme.typography.headlineSmall)
        when (uiState) {
            StatusUiState.Loading -> Text(stringResource(R.string.status_checking))
            is StatusUiState.Loaded -> {
                StatusRow(R.string.status_server, R.string.status_running)
                StatusRow(R.string.status_agent, describeAgent(uiState.health.agent))
            }
            StatusUiState.Unreachable -> {
                StatusRow(R.string.status_server, R.string.status_not_reachable)
                StatusRow(R.string.status_agent, R.string.status_unknown)
                Button(onClick = onRetry) { Text(stringResource(R.string.status_retry)) }
            }
        }
    }
}

@StringRes
private fun describeAgent(agent: String): Int = if (agent == "ok") R.string.status_running else R.string.status_not_responding

@Composable
private fun StatusRow(
    @StringRes label: Int,
    @StringRes state: Int,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label))
        Text(stringResource(state))
    }
}
