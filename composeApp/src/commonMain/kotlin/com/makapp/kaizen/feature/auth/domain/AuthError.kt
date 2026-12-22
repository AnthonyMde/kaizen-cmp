package com.makapp.kaizen.feature.auth.domain

import com.makapp.kaizen.core.common.KError

sealed interface AuthError : KError {
    data object WrongCredentials : AuthError
    data object EmailAlreadyUsed : AuthError
    data object UsernameTaken : AuthError
}
