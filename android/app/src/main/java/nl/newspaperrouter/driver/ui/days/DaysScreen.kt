package nl.newspaperrouter.driver.ui.days

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Sizes
import nl.newspaperrouter.driver.ui.theme.Spacing

private const val PLACEHOLDERS = 4

/**
 * Route lists screen, showing the state held by [viewModel]; [onPick] opens the file picker and [onCheck] the
 * address check of the given unresolved stops.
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
    var openedUploads by remember { mutableIntStateOf(uiState.openedUploads) }
    LaunchedEffect(uiState.openedUploads) {
        if (uiState.openedUploads != openedUploads) listState.scrollToItem(0)
        openedUploads = uiState.openedUploads
    }
    Scaffold(
        containerColor = DriverTheme.colors.ground,
        bottomBar = {
            Box(Modifier.navigationBarsPadding()) {
                DaysBottomBar(uiState) { control ->
                    when (control) {
                        BarControl.PICK, BarControl.ADD -> {
                            viewModel.pickFrom(control)
                            onPick()
                        }

                        BarControl.TRY_AGAIN -> viewModel.tryAgain()

                        BarControl.CHECK -> onCheck(uiState.shownDays.openStops())
                    }
                }
            }
        },
    ) { bars ->
        val below = bars.calculateBottomPadding()
        Box(Modifier.fillMaxSize().padding(top = bars.calculateTopPadding())) {
            if (uiState.days.isEmpty()) {
                NoDays(uiState)
            } else {
                DayList(uiState, listState, below, viewModel::selectDate, viewModel::toggleAddress, onCheck)
            }
        }
    }
}

@Composable
private fun NoDays(uiState: DaysUiState) {
    val colors = DriverTheme.colors
    Column(Modifier.padding(horizontal = Spacing.s20, vertical = Spacing.s16)) {
        uiState.driverCode?.let {
            Text(
                stringResource(R.string.days_joined_as, it.value),
                style = DriverTheme.typography.label,
                color = colors.mute,
            )
        }
        Text(stringResource(R.string.days_title), style = DriverTheme.typography.pageTitle)
        if (uiState.load == LoadState.LOADING) {
            Column(Modifier.padding(top = Spacing.s24), verticalArrangement = Arrangement.spacedBy(Spacing.s12)) {
                repeat(PLACEHOLDERS) {
                    Box(Modifier.fillMaxWidth().height(Sizes.placeholder).background(colors.alt, Radius.tile))
                }
            }
        }
    }
}
