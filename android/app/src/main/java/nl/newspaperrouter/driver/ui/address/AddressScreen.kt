package nl.newspaperrouter.driver.ui.address

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.address.Suggestion
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.LinkButton
import nl.newspaperrouter.driver.ui.theme.PrimaryButton
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.SecondaryButton
import nl.newspaperrouter.driver.ui.theme.Sizes
import nl.newspaperrouter.driver.ui.theme.Spacing
import nl.newspaperrouter.driver.ui.theme.brandTextFieldColors

/** Check address screen, showing the state held by [viewModel]; [onFinished] hears how it ended. */
@Composable
fun AddressScreen(viewModel: AddressViewModel, onFinished: (AddressUiState) -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState ?: return
    LaunchedEffect(state.outcome) { state.outcome?.let { onFinished(state) } }
    BackHandler(onBack = viewModel::close)
    AddressContent(state, viewModel)
}

@Composable
private fun AddressContent(state: AddressUiState, viewModel: AddressViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DriverTheme.colors.ground)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20, vertical = Spacing.s24),
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.s24),
        ) {
            Column {
                LinkButton(stringResource(R.string.address_back), viewModel::close)
                Text(stringResource(R.string.address_title), style = DriverTheme.typography.pageTitle)
            }
            PrintedLine(state.stop)
            Suggestions(state, viewModel::select)
            LookupMessage(state)
            OtherAddress(state, viewModel::type, viewModel::search)
        }
        state.saveProblem?.let { Text(stringResource(it.words()), color = DriverTheme.colors.warn) }
        if (state.canRetry) {
            PrimaryButton(stringResource(R.string.days_try_again), viewModel::retry)
        } else {
            SaveButton(state, viewModel::save)
        }
    }
}

@Composable
private fun PrintedLine(stop: CheckedStop) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
        Label(R.string.address_on_route_list)
        Text(
            stringResource(R.string.days_stop, stop.printedLine, stop.titles.joinToString(", ")),
            style = DriverTheme.typography.bodyStrong,
        )
    }
}

@Composable
private fun Label(words: Int) {
    Text(stringResource(words), style = DriverTheme.typography.label, color = DriverTheme.colors.mute)
}

@Composable
private fun Suggestions(state: AddressUiState, onSelect: (Suggestion) -> Unit) {
    if (state.suggestions.isEmpty()) return
    val colors = DriverTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        Label(R.string.address_closest)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(Radius.card)
                .background(colors.card)
                .border(BorderStroke(Sizes.hairline, colors.hair), Radius.card),
        ) {
            state.suggestions.forEachIndexed { index, suggestion ->
                if (index > 0) HorizontalDivider(color = colors.hair, thickness = Sizes.hairline)
                SuggestionRow(suggestion, suggestion == state.selected, state.status != AddressStatus.SAVING) {
                    onSelect(suggestion)
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(suggestion: Suggestion, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = DriverTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected, enabled, Role.RadioButton, onClick = onClick)
            .heightIn(min = Sizes.button)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s12),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = colors.ink, unselectedColor = colors.mute),
        )
        Text(suggestion.address.address())
    }
}

@Composable
private fun LookupMessage(state: AddressUiState) {
    if (state.status == AddressStatus.LOOKING) {
        Text(stringResource(R.string.address_looking), color = DriverTheme.colors.mute)
    }
    state.lookupProblem?.let { Text(stringResource(it.words()), color = DriverTheme.colors.warn) }
}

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

@Composable
private fun OtherAddress(state: AddressUiState, onType: (String) -> Unit, onSearch: () -> Unit) {
    val focus = LocalFocusManager.current
    val search = {
        focus.clearFocus()
        onSearch()
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        OutlinedTextField(
            value = state.typed,
            onValueChange = onType,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.address_type_another)) },
            singleLine = true,
            shape = Radius.tile,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() }),
            colors = brandTextFieldColors(),
        )
        SecondaryButton(stringResource(R.string.address_search), search, enabled = state.canSearch)
    }
}

@Composable
private fun SaveButton(state: AddressUiState, onSave: () -> Unit) {
    val isSaving = state.status == AddressStatus.SAVING
    PrimaryButton(
        text = stringResource(if (isSaving) R.string.address_saving else R.string.address_save),
        onClick = onSave,
        enabled = !isSaving && state.selected != null,
    )
}
