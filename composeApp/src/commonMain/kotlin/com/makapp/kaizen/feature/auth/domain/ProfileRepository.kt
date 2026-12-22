package com.makapp.kaizen.feature.auth.domain

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KResult
import kotlinx.coroutines.flow.Flow

/** The profile of the signed-in account, never someone else's. */
interface ProfileRepository {
    /** Answers [CommonError.SessionMissing] as long as the session has no profile. */
    fun observeProfile(): Flow<KResult<Profile>>

    /**
     * Moves the session to [Session.SignedIn]. Fails with [AuthError.UsernameTaken]: no separate
     * question tells whether a username is free, since someone could take it in between.
     */
    suspend fun createProfile(
        username: String,
        displayName: String?,
        avatarIndex: Int,
    ): KResult<Unit>

    suspend fun updateProfile(displayName: String?, avatarIndex: Int): KResult<Unit>
}
