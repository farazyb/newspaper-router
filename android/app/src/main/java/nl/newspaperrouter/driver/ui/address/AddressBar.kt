package nl.newspaperrouter.driver.ui.address

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.ui.theme.BarButton
import nl.newspaperrouter.driver.ui.theme.BarMessage
import nl.newspaperrouter.driver.ui.theme.BottomBar

private enum class AddressButton { SAVE, TRY_AGAIN }

private data class AddressBarSpec(
    @StringRes val words: Int,
    val button: AddressButton?,
    @DrawableRes val icon: Int? = null,
    val isWorking: Boolean = false,
)

/** The Check address bar: the running lookup, then what went wrong, else what saving the pick does. */
@Composable
internal fun AddressBottomBar(state: AddressUiState, onSave: () -> Unit, onRetry: () -> Unit) {
    val bar = state.bar()
    BottomBar(
        message = BarMessage(stringResource(bar.words), bar.icon, bar.isWorking),
        actions = bar.button?.let { button ->
            {
                when (button) {
                    AddressButton.TRY_AGAIN -> BarButton(
                        stringResource(R.string.days_try_again),
                        onRetry,
                        isBusy = state.status == AddressStatus.LOOKING,
                    )

                    AddressButton.SAVE -> {
                        val isSaving = state.status == AddressStatus.SAVING
                        BarButton(
                            stringResource(if (isSaving) R.string.address_saving else R.string.address_save),
                            onSave,
                            enabled = state.selected != null,
                            isBusy = isSaving,
                        )
                    }
                }
            }
        },
    )
}

private fun AddressUiState.bar(): AddressBarSpec {
    val saveFailed = saveProblem
    val lookupFailed = lookupProblem
    val heard = notice?.takeIf { status == AddressStatus.LOOKED_UP }
    return when {
        status == AddressStatus.LOOKING -> lookingBar()

        saveFailed != null -> AddressBarSpec(saveFailed.words(), AddressButton.SAVE, R.drawable.ic_alert)

        lookupFailed != null -> AddressBarSpec(
            lookupFailed.words(),
            AddressButton.TRY_AGAIN.takeIf { canRetry },
            R.drawable.ic_alert,
        )

        heard != null -> AddressBarSpec(heard.words(), AddressButton.SAVE, R.drawable.ic_alert)

        else -> AddressBarSpec(R.string.address_counts, AddressButton.SAVE)
    }
}

private fun AddressUiState.lookingBar() = AddressBarSpec(
    R.string.address_looking,
    AddressButton.TRY_AGAIN.takeIf { lookupFrom == LookupFrom.RETRY },
    isWorking = lookupFrom == LookupFrom.OPENING,
)

@StringRes
private fun LookupProblem.words(): Int = when (this) {
    LookupProblem.NONE_FOUND -> R.string.address_none_found
    LookupProblem.ADDRESSES_UNAVAILABLE -> R.string.days_addresses_unavailable
    LookupProblem.FAILED -> R.string.address_load_failed
}

@StringRes
private fun SaveProblem.words(): Int = when (this) {
    SaveProblem.ADDRESSES_UNAVAILABLE -> R.string.days_addresses_unavailable
    SaveProblem.FAILED -> R.string.address_save_failed
}

@StringRes
private fun AddressOutcome.words(): Int = when (this) {
    AddressOutcome.STOP_GONE -> R.string.days_stop_gone
    AddressOutcome.SAVED, AddressOutcome.ALREADY_RESOLVED -> R.string.days_line_already_resolved
}
