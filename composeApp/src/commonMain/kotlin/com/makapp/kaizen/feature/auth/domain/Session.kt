package com.makapp.kaizen.feature.auth.domain

sealed interface Session {
    /** `null` when signed out: a repository then answers `CommonError.SessionMissing`. */
    val accountId: String?

    data class SignedOut(val isAccountDeleted: Boolean = false) : Session {
        override val accountId: String? = null
    }

    data class SignedInWithoutProfile(override val accountId: String) : Session

    data class SignedIn(override val accountId: String) : Session
}
