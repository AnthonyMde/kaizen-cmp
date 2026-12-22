package com.makapp.kaizen.feature.auth.domain

import com.makapp.kaizen.core.common.KResult
import kotlinx.coroutines.flow.Flow

/** The only owner of the session. An email reaches it trimmed, and is compared ignoring case. */
interface SessionRepository {
    /**
     * Emits nothing until the session is known. Every change moves the whole app: `App()` resets
     * the stack to the screen of the new session, so no screen navigates on a sign-in, a sign-out
     * or a created profile.
     */
    val session: Flow<Session>

    /**
     * Whether the signed-in account still has to open the link of its verification email. The link
     * opens outside the app, which learns it from [refreshSession] only. Never blocks anything.
     */
    val isEmailVerificationPending: Flow<Boolean>

    /** [AuthError.WrongCredentials] never says whether the account exists. */
    suspend fun signIn(email: String, password: String): KResult<Unit>

    /**
     * Fails with [AuthError.EmailAlreadyUsed], and never signs in instead. Also sends the
     * verification email; its own failure is not one of the sign-up: [sendVerificationEmail] sends
     * another one.
     */
    suspend fun signUp(email: String, password: String): KResult<Unit>

    /** Succeeds for an unknown email too: the answer must not reveal who has an account. */
    suspend fun sendPasswordResetEmail(email: String): KResult<Unit>

    suspend fun sendVerificationEmail(): KResult<Unit>

    /**
     * To call when the app comes back to the foreground: asks the backend for what changed outside
     * the app, a verified email or an account that no longer exists, which ends the session.
     */
    suspend fun refreshSession(): KResult<Unit>

    /** Works offline. Clears no data: each repository stores its own by account id. */
    suspend fun signOut()

    /**
     * Erases everything the account owns, frees its username and ends the session. Fails with
     * [AuthError.WrongCredentials] on a wrong [password]; on any failure nothing is erased.
     */
    suspend fun deleteAccount(password: String): KResult<Unit>

    companion object {
        /** Asked at sign-up only: an older account can have a shorter one. */
        const val MIN_PASSWORD_LENGTH = 8
    }
}
