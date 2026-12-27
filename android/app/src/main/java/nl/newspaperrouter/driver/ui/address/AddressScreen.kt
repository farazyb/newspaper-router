package nl.newspaperrouter.driver.ui.address

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.address.Suggestion
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.LinkButton
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Sizes
import nl.newspaperrouter.driver.ui.theme.Spacing
import nl.newspaperrouter.driver.ui.theme.Spinner
import nl.newspaperrouter.driver.ui.theme.brandTextFieldColors

/** Check address screen, showing the state held by [viewModel]; [onFinished] hears how each stop's check ended. */
@Composable
fun AddressScreen(viewModel: AddressViewModel, onFinished: (AddressUiState) -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState ?: return
    LaunchedEffect(state.position, state.outcome) { state.outcome?.let { onFinished(state) } }
    BackHandler(onBack = viewModel::close)
    AddressContent(state, viewModel)
}

@Composable
private fun AddressContent(state: AddressUiState, viewModel: AddressViewModel) {
    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = DriverTheme.colors.ground,
        bottomBar = {
            Box(Modifier.navigationBarsPadding()) {
                AddressBottomBar(state, viewModel::save, viewModel::retry)
            }
        },
    ) { bars ->
        val scroll = remember(state.position) { ScrollState(0) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = bars.calculateTopPadding())
                .verticalScroll(scroll)
                .padding(horizontal = Spacing.s20)
                .padding(top = Spacing.s16, bottom = bars.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(Spacing.s24),
        ) {
            AddressHeading(state, viewModel::close, viewModel::skip)
            PrintedLine(state.stop)
            Suggestions(state, viewModel::select)
            OtherAddress(state, viewModel::type, viewModel::search)
        }
    }
}

@Composable
private fun AddressHeading(state: AddressUiState, onBack: () -> Unit, onSkip: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LinkButton(stringResource(R.string.address_back), onBack)
            if (state.canSkip) LinkButton(stringResource(R.string.address_skip), onSkip)
        }
        if (state.total > 1) {
            Text(
                stringResource(R.string.address_walk, state.position, state.total),
                style = DriverTheme.typography.label,
                color = DriverTheme.colors.mute,
            )
        }
        Text(stringResource(R.string.address_title), style = DriverTheme.typography.pageTitle)
    }
}

@Composable
private fun PrintedLine(stop: CheckedStop) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
        Label(R.string.address_on_route_list)
        Text(stop.printedLine, style = DriverTheme.typography.bodyStrong)
        Text(
            stop.titles.joinToString(", "),
            style = DriverTheme.typography.secondary,
            color = DriverTheme.colors.mute,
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

/**
 * The field for another address. It carries its name as a content description only while empty: TalkBack would read
 * the description instead of the typed address.
 */
@Composable
private fun OtherAddress(state: AddressUiState, onType: (String) -> Unit, onSearch: () -> Unit) {
    val focus = LocalFocusManager.current
    val search = {
        focus.clearFocus()
        onSearch()
    }
    val label = stringResource(R.string.address_type_another)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
        Label(R.string.address_type_another)
        OutlinedTextField(
            value = state.typed,
            onValueChange = onType,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { if (state.typed.isEmpty()) contentDescription = label },
            trailingIcon = { SearchButton(state, search) },
            singleLine = true,
            shape = Radius.tile,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { search() }),
            colors = brandTextFieldColors(),
        )
    }
}

@Composable
private fun SearchButton(state: AddressUiState, onSearch: () -> Unit) {
    val words = stringResource(R.string.address_search)
    IconButton(
        onClick = onSearch,
        enabled = state.canSearch,
        modifier = Modifier.size(Sizes.touchTarget).semantics { contentDescription = words },
    ) {
        if (state.status == AddressStatus.LOOKING && state.lookupFrom == LookupFrom.SEARCH) {
            Spinner()
        } else {
            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(Sizes.icon))
        }
    }
}
