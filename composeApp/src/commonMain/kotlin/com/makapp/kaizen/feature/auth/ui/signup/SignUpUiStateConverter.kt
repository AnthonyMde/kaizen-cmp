package com.makapp.kaizen.feature.auth.ui.signup

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.auth.ui.toUiText
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_sign_up_email_already_used_error
import kaizen.composeapp.generated.resources.feature_auth_sign_up_link_error
import kaizen.composeapp.generated.resources.feature_auth_sign_up_password_rule
import kaizen.composeapp.generated.resources.feature_auth_sign_up_password_too_short_error
import kotlinx.collections.immutable.persistentListOf

internal class SignUpUiStateConverter {

    val openLinkFailedEvent: SignUpEvent =
        SignUpEvent.ShowError(UiText.Resource(Res.string.feature_auth_sign_up_link_error))

    fun toUiState(
        viewModelState: SignUpViewModelState,
        email: String,
        password: String,
    ): SignUpUiState {
        val formErrors =
            if (viewModelState.areFormErrorsShown) getSignUpFormErrors(email, password) else null

        return SignUpUiState(
            emailError = if (viewModelState.alreadyUsedEmail == email) {
                UiText.Resource(Res.string.feature_auth_sign_up_email_already_used_error)
            } else {
                formErrors?.emailError?.toUiText()
            },
            passwordRule = UiText.Resource(
                res = Res.string.feature_auth_sign_up_password_rule,
                args = persistentListOf(SessionRepository.MIN_PASSWORD_LENGTH),
            ),
            passwordError = if (formErrors?.isPasswordTooShort == true) {
                UiText.Resource(
                    res = Res.string.feature_auth_sign_up_password_too_short_error,
                    args = persistentListOf(SessionRepository.MIN_PASSWORD_LENGTH),
                )
            } else {
                null
            },
            isSubmitting = viewModelState.isSubmitting,
        )
    }

    fun toErrorEvent(error: KError): SignUpEvent = SignUpEvent.ShowError(error.toUiText())
}
