package nl.newspaperrouter.driver.ui.join

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import nl.newspaperrouter.driver.R
import nl.newspaperrouter.driver.data.join.JoinProblem
import nl.newspaperrouter.driver.ui.theme.DriverTheme
import nl.newspaperrouter.driver.ui.theme.PrimaryButton
import nl.newspaperrouter.driver.ui.theme.Radius
import nl.newspaperrouter.driver.ui.theme.Spacing

/**
 * Join screen: the driver pastes an invite link and joins this phone; state held by [viewModel].
 * [hasLostAccess] tells the driver the server no longer accepts this phone.
 */
@Composable
fun JoinScreen(viewModel: JoinViewModel, hasLostAccess: Boolean = false) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    JoinContent(uiState, hasLostAccess, viewModel::join)
}

@Composable
private fun JoinContent(uiState: JoinUiState, hasLostAccess: Boolean, onJoin: (String) -> Unit) {
    val colors = DriverTheme.colors
    var pastedText by rememberSaveable { mutableStateOf("") }
    val isJoining = uiState == JoinUiState.Joining
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ground)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20, vertical = Spacing.s24),
        verticalArrangement = Arrangement.spacedBy(Spacing.s24),
    ) {
        Text(stringResource(R.string.join_title), style = DriverTheme.typography.pageTitle)
        InviteLinkField(pastedText) { pastedText = it }
        Spacer(Modifier.weight(1f))
        val message = when {
            uiState is JoinUiState.Refused -> describeProblem(uiState.problem)
            hasLostAccess && uiState == JoinUiState.Ready -> R.string.join_no_access
            else -> null
        }
        if (message != null) Text(stringResource(message), color = colors.warn)
        PrimaryButton(
            text = stringResource(if (isJoining) R.string.join_joining else R.string.join_button),
            onClick = { onJoin(pastedText) },
            enabled = !isJoining,
        )
    }
}

@Composable
private fun InviteLinkField(text: String, onTextChange: (String) -> Unit) {
    val colors = DriverTheme.colors
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.join_invite_link)) },
        singleLine = true,
        shape = Radius.tile,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            focusedContainerColor = colors.card,
            unfocusedContainerColor = colors.card,
            cursorColor = colors.ink,
            focusedBorderColor = colors.ink,
            unfocusedBorderColor = colors.hair,
            focusedLabelColor = colors.ink,
            unfocusedLabelColor = colors.mute,
        ),
    )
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
