package nl.newspaperrouter.driver.ui.status

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Sizes
import nl.newspaperrouter.driver.ui.theme.Spacing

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
    val colors = DriverTheme.colors
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.ground)
                .safeDrawingPadding()
                .padding(horizontal = Spacing.s20, vertical = Spacing.s24),
        verticalArrangement = Arrangement.spacedBy(Spacing.s24),
    ) {
        Text(stringResource(R.string.status_title), style = DriverTheme.typography.pageTitle)
        when (uiState) {
            StatusUiState.Loading -> Text(stringResource(R.string.status_checking), color = colors.mute)
            is StatusUiState.Loaded -> {
                val agent =
                    if (uiState.health.agent == "ok") {
                        RowState(R.string.status_running, colors.ok)
                    } else {
                        RowState(R.string.status_not_responding, colors.warn)
                    }
                StatusCard(server = RowState(R.string.status_running, colors.ok), agent = agent)
            }
            StatusUiState.Unreachable -> {
                StatusCard(
                    server = RowState(R.string.status_not_reachable, colors.warn),
                    agent = RowState(R.string.status_unknown, colors.hair),
                )
                Spacer(Modifier.weight(1f))
                RetryButton(onRetry)
            }
        }
    }
}

/** What one status row says, and the colour of the dot beside it. */
private data class RowState(
    @StringRes val words: Int,
    val dot: Color,
)

@Composable
private fun StatusCard(
    server: RowState,
    agent: RowState,
) {
    val colors = DriverTheme.colors
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.card, Radius.card)
                .border(Sizes.hairline, colors.hair, Radius.card),
    ) {
        StatusRow(R.string.status_server, server)
        HorizontalDivider(thickness = Sizes.hairline, color = colors.hair)
        StatusRow(R.string.status_agent, agent)
    }
}

/** One row: [label] on the left, the [state] words with their status dot on the right. */
@Composable
private fun StatusRow(
    @StringRes label: Int,
    state: RowState,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.s20, vertical = Spacing.s16),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(Sizes.statusDot).background(state.dot, Radius.pill))
            Text(stringResource(state.words))
        }
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    val colors = DriverTheme.colors
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(Sizes.button),
        shape = Radius.pill,
        colors = ButtonDefaults.buttonColors(containerColor = colors.ink, contentColor = colors.card),
    ) {
        Text(stringResource(R.string.status_retry), style = DriverTheme.typography.bodyStrong)
    }
}
