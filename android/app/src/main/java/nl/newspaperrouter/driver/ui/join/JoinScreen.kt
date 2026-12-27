package nl.newspaperrouter.driver.ui.join

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.join.JoinProblem
import nl.newspaperrouter.driver.ui.theme.BarButton
import nl.newspaperrouter.driver.ui.theme.BarMessage
import nl.newspaperrouter.driver.ui.theme.BottomBar
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.FieldPill
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Spacing
import nl.newspaperrouter.driver.ui.theme.brandTextFieldColors
import nl.newspaperrouter.driver.ui.theme.screenEnter

/**
 * Join screen: the driver pastes an invite link and joins this phone; state held by [viewModel].
 * [hasLostAccess] tells the driver the server no longer accepts this phone.
 */
@Composable
fun JoinScreen(viewModel: JoinViewModel, hasLostAccess: Boolean) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    JoinContent(uiState, hasLostAccess, viewModel::join)
}

@Composable
private fun JoinContent(uiState: JoinUiState, hasLostAccess: Boolean, onJoin: (String) -> Unit) {
    var pastedText by rememberSaveable { mutableStateOf("") }
    val isJoining = uiState == JoinUiState.Joining
    Column(Modifier.fillMaxSize().background(DriverTheme.colors.ground).screenEnter(Unit).safeDrawingPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s20),
                verticalArrangement = Arrangement.spacedBy(Spacing.s8),
            ) {
                Text(stringResource(R.string.join_title), style = DriverTheme.typography.pageTitle)
                Text(stringResource(R.string.join_help), color = DriverTheme.colors.mute)
                InviteLinkField(pastedText, Modifier.padding(top = Spacing.s12, bottom = Spacing.s12)) {
                    pastedText = it
                }
            }
        }
        val message = when {
            uiState is JoinUiState.Refused -> describeProblem(uiState.problem)
            hasLostAccess && uiState == JoinUiState.Ready -> R.string.join_no_access
            else -> null
        }
        BottomBar(message = message?.let { BarMessage(stringResource(it), R.drawable.ic_alert) }) {
            BarButton(
                text = stringResource(if (isJoining) R.string.join_joining else R.string.join_button),
                onClick = { onJoin(pastedText) },
                isBusy = isJoining,
            )
        }
    }
}

@Composable
private fun InviteLinkField(text: String, modifier: Modifier, onTextChange: (String) -> Unit) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                stringResource(R.string.join_invite_link),
                style = DriverTheme.typography.body,
                color = DriverTheme.colors.mute,
            )
        },
        trailingIcon = { PasteButton(onTextChange) },
        singleLine = true,
        shape = Radius.tile,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        colors = brandTextFieldColors(),
    )
}

@Composable
private fun PasteButton(onPaste: (String) -> Unit) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    FieldPill(stringResource(R.string.join_paste)) {
        scope.launch {
            val copied = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.coerceToText(context)
            copied?.let { onPaste(it.toString().trim()) }
        }
    }
}

@StringRes
private fun describeProblem(problem: JoinProblem): Int = when (problem) {
    JoinProblem.NOT_AN_INVITE -> R.string.join_not_an_invite
    JoinProblem.LINK_INVALID -> R.string.join_link_invalid
    JoinProblem.LINK_USED -> R.string.join_link_used
    JoinProblem.LINK_EXPIRED -> R.string.join_link_expired
    JoinProblem.NO_CONNECTION -> R.string.join_no_connection
    JoinProblem.FAILED -> R.string.join_failed
}
