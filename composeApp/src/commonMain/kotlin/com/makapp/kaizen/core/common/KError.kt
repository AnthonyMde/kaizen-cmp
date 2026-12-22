package com.makapp.kaizen.core.common

/**
 * A feature adds its own cases in this package, in its own file:
 * `sealed interface FriendsError : KError { … }` in `FriendsError.kt`. Kotlin accepts the subtypes
 * of a sealed type in its package only.
 */
sealed interface KError {
    data object NetworkUnreachable : KError
    data object SessionMissing : KError
    data object Forbidden : KError
    data object NotFound : KError
    data object InvalidRequest : KError
    data object Server : KError
    data object Unknown : KError
}
