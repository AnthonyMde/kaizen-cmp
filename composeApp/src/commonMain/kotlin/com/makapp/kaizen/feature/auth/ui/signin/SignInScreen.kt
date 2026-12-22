package com.makapp.kaizen.feature.auth.ui.signin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.PasswordTextField
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.auth.ui.AuthFormLayout
import com.makapp.kaizen.feature.auth.ui.EmailTextField
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_password_label
import kaizen.composeapp.generated.resources.feature_auth_password_placeholder
import kaizen.composeapp.generated.resources.feature_auth_sign_in_button
import kaizen.composeapp.generated.resources.feature_auth_sign_in_forgot_password_button
import kaizen.composeapp.generated.resources.feature_auth_sign_in_sign_up_button
import kaizen.composeapp.generated.resources.feature_auth_sign_in_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SignInScreen(
    onOpenSignUp: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignInViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            is SignInEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
        }
    }

    SignInContent(
        state = state,
        emailField = viewModel.emailField,
        passwordField = viewModel.passwordField,
        passwordResetEmailField = viewModel.passwordResetEmailField,
        onAction = { action ->
            when (action) {
                SignInAction.SignUpClicked -> onOpenSignUp()
                else -> viewModel.onAction(action)
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun SignInContent(
    state: SignInUiState,
    emailField: TextFieldState,
    passwordField: TextFieldState,
    passwordResetEmailField: TextFieldState,
    onAction: (SignInAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        onAction(SignInAction.SubmitClicked)
    }

    if (state.passwordReset != null) {
        PasswordResetDialog(
            state = state.passwordReset,
            emailField = passwordResetEmailField,
            onAction = onAction,
        )
    }
    AuthFormLayout(
        title = stringResource(Res.string.feature_auth_sign_in_title),
        modifier = modifier,
    ) {
        EmailTextField(
            state = emailField,
            error = state.emailError,
            imeAction = ImeAction.Next,
            isEnabled = !state.isSubmitting,
        )
        Spacer(Modifier.height(4.dp))
        PasswordTextField(
            state = passwordField,
            label = stringResource(Res.string.feature_auth_password_label),
            placeholder = stringResource(Res.string.feature_auth_password_placeholder),
            error = state.passwordError?.asString(),
            onDone = submit,
            isEnabled = !state.isSubmitting,
        )
        TextButton(
            onClick = { onAction(SignInAction.ForgotPasswordClicked) },
            modifier = Modifier.align(Alignment.End),
            enabled = !state.isSubmitting,
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Text(
                text = stringResource(Res.string.feature_auth_sign_in_forgot_password_button),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Spacer(Modifier.height(32.dp))
        LoadingButton(
            label = stringResource(Res.string.feature_auth_sign_in_button),
            onClick = submit,
            isLoading = state.isSubmitting,
            shouldShrinkToText = true,
        )
        Spacer(Modifier.height(16.dp))
        if (state.credentialsError != null) {
            FormErrorText(
                message = state.credentialsError.asString(),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        TextButton(
            onClick = { onAction(SignInAction.SignUpClicked) },
            enabled = !state.isSubmitting,
        ) {
            Text(
                text = stringResource(Res.string.feature_auth_sign_in_sign_up_button),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun SignInContentPreview() {
    PreviewTheme {
        SignInContent(
            state = SignInUiState(
                emailError = null,
                passwordError = null,
                credentialsError = null,
                isSubmitting = false,
                passwordReset = null,
            ),
            emailField = TextFieldState(),
            passwordField = TextFieldState(),
            passwordResetEmailField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun SignInContentErrorPreview() {
    PreviewTheme {
        SignInContent(
            state = SignInUiState(
                emailError = null,
                passwordError = null,
                credentialsError = UiText.Raw("Email or password invalid."),
                isSubmitting = false,
                passwordReset = null,
            ),
            emailField = TextFieldState("anna@kaizen.test"),
            passwordField = TextFieldState("kaizen"),
            passwordResetEmailField = TextFieldState(),
            onAction = {},
        )
    }
}
