package com.makapp.kaizen.feature.auth.ui.signin

import com.makapp.kaizen.feature.auth.ui.EmailError
import com.makapp.kaizen.feature.auth.ui.getEmailErrorOrNull

internal data class SignInFormErrors(
    val emailError: EmailError?,
    val isPasswordEmpty: Boolean,
) {
    val hasAny: Boolean
        get() = emailError != null || isPasswordEmpty
}

internal fun getSignInFormErrors(credentials: SignInCredentials) = SignInFormErrors(
    emailError = getEmailErrorOrNull(credentials.email),
    isPasswordEmpty = credentials.password.isEmpty(),
)
