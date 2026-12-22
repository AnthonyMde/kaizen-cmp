package com.makapp.kaizen.feature.auth.ui.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.auth.ui.EmailTextField
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_password_reset_button
import kaizen.composeapp.generated.resources.feature_auth_password_reset_sent_button
import kaizen.composeapp.generated.resources.feature_auth_password_reset_sent_title
import kaizen.composeapp.generated.resources.feature_auth_password_reset_subtitle
import kaizen.composeapp.generated.resources.feature_auth_password_reset_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PasswordResetDialog(
    state: PasswordResetState,
    emailField: TextFieldState,
    onAction: (SignInAction) -> Unit,
) {
    when (state) {
        is PasswordResetState.Form -> PasswordResetFormDialog(
            state = state,
            emailField = emailField,
            onAction = onAction,
        )
        is PasswordResetState.Sent -> PasswordResetSentDialog(
            message = state.message.asString(),
            onDismiss = { onAction(SignInAction.PasswordResetDismissed) },
        )
    }
}

// Its failures show inside, not in a toast: the dialog has its own window, above the toasts.
@Composable
private fun PasswordResetFormDialog(
    state: PasswordResetState.Form,
    emailField: TextFieldState,
    onAction: (SignInAction) -> Unit,
) {
    ConfirmationModal(
        title = stringResource(Res.string.feature_auth_password_reset_title),
        subtitle = stringResource(Res.string.feature_auth_password_reset_subtitle),
        confirmLabel = stringResource(Res.string.feature_auth_password_reset_button),
        onConfirmClick = { onAction(SignInAction.PasswordResetConfirmed) },
        onDismiss = { onAction(SignInAction.PasswordResetDismissed) },
        isLoading = state.isSending,
        error = state.sendError?.asString(),
    ) {
        // Read here: the dialog's window has its own keyboard controller.
        val keyboard = LocalSoftwareKeyboardController.current

        EmailTextField(
            state = emailField,
            error = state.emailError,
            imeAction = ImeAction.Done,
            isEnabled = !state.isSending,
            onKeyboardAction = {
                keyboard?.hide()
                onAction(SignInAction.PasswordResetConfirmed)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasswordResetSentDialog(
    message: String,
    onDismiss: () -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        // No `maxLines` on these texts: they scroll, a cut email could not be checked.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.feature_auth_password_reset_sent_title),
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
            ) {
                Text(
                    text = stringResource(Res.string.feature_auth_password_reset_sent_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PasswordResetFormDialogPreview() {
    PreviewTheme {
        PasswordResetDialog(
            state = PasswordResetState.Form(
                emailError = null,
                sendError = UiText.Raw("You are offline. Check your connection."),
                isSending = false,
            ),
            emailField = TextFieldState("anna@kaizen.test"),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun PasswordResetSentDialogPreview() {
    PreviewTheme {
        PasswordResetDialog(
            state = PasswordResetState.Sent(
                message = UiText.Raw(
                    "If an account exists, a reset link has been sent to:\nanna@kaizen.test",
                ),
            ),
            emailField = TextFieldState(),
            onAction = {},
        )
    }
}
