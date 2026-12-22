package com.makapp.kaizen.feature.auth.ui.signup

import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.auth.ui.EmailError
import com.makapp.kaizen.feature.auth.ui.getEmailErrorOrNull

internal data class SignUpFormErrors(
    val emailError: EmailError?,
    val isPasswordTooShort: Boolean,
) {
    val hasAny: Boolean
        get() = emailError != null || isPasswordTooShort
}

internal fun getSignUpFormErrors(email: String, password: String) = SignUpFormErrors(
    emailError = getEmailErrorOrNull(email),
    isPasswordTooShort = password.length < SessionRepository.MIN_PASSWORD_LENGTH,
)
