package com.makapp.kaizen.feature.auth.ui.signin

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.auth.ui.getEmailErrorOrNull
import com.makapp.kaizen.feature.auth.ui.toUiText
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_password_reset_sent_subtitle
import kaizen.composeapp.generated.resources.feature_auth_sign_in_password_empty_error
import kaizen.composeapp.generated.resources.feature_auth_sign_in_wrong_credentials_error
import kotlinx.collections.immutable.persistentListOf

internal class SignInUiStateConverter {

    fun toUiState(
        viewModelState: SignInViewModelState,
        credentials: SignInCredentials,
        passwordResetEmail: String,
    ): SignInUiState {
        val formErrors =
            if (viewModelState.areFormErrorsShown) getSignInFormErrors(credentials) else null

        return SignInUiState(
            emailError = formErrors?.emailError?.toUiText(),
            passwordError = if (formErrors?.isPasswordEmpty == true) {
                UiText.Resource(Res.string.feature_auth_sign_in_password_empty_error)
            } else {
                null
            },
            credentialsError = if (viewModelState.refusedCredentials == credentials) {
                UiText.Resource(Res.string.feature_auth_sign_in_wrong_credentials_error)
            } else {
                null
            },
            isSubmitting = viewModelState.isSubmitting,
            passwordReset = viewModelState.passwordReset?.toState(passwordResetEmail),
        )
    }

    fun toErrorEvent(error: KError): SignInEvent = SignInEvent.ShowError(error.toUiText())

    private fun PasswordReset.toState(typedEmail: String): PasswordResetState = when (this) {
        is PasswordReset.Form -> PasswordResetState.Form(
            emailError =
                if (isEmailErrorShown) getEmailErrorOrNull(typedEmail)?.toUiText() else null,
            sendError = sendError?.toUiText(),
            isSending = isSending,
        )
        is PasswordReset.Sent -> PasswordResetState.Sent(
            message = UiText.Resource(
                res = Res.string.feature_auth_password_reset_sent_subtitle,
                args = persistentListOf(email),
            ),
        )
    }
}
