package com.makapp.kaizen.feature.auth.data

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.fakebackend.FakeBackend
import com.makapp.kaizen.feature.auth.domain.AuthError
import com.makapp.kaizen.feature.auth.domain.Profile
import com.makapp.kaizen.feature.auth.domain.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class InMemoryProfileRepository(
    private val fakeBackend: FakeBackend,
    private val inMemoryAccounts: InMemoryAccounts,
) : ProfileRepository {

    override fun observeProfile(): Flow<KResult<Profile>> = fakeBackend.observe(
        inMemoryAccounts.state
            .map { it.currentAccount?.profile }
            .distinctUntilChanged()
            .map { profile ->
                if (profile == null) {
                    KResult.Failure(CommonError.SessionMissing)
                } else {
                    KResult.Success(profile)
                }
            },
    )

    override suspend fun createProfile(
        username: String,
        displayName: String?,
        avatarIndex: Int,
    ): KResult<Unit> = fakeBackend.request {
        val state = inMemoryAccounts.state.value
        val account = state.currentAccount
        val isUsernameTaken = state.accounts.values.any { it.profile?.username == username }

        when {
            account == null -> KResult.Failure(CommonError.SessionMissing)
            isUsernameTaken -> KResult.Failure(AuthError.UsernameTaken)
            else -> {
                val profile = Profile(account.id, username, displayName, avatarIndex)

                inMemoryAccounts.update { it.withSessionOf(account.copy(profile = profile)) }
                KResult.Success(Unit)
            }
        }
    }

    override suspend fun updateProfile(displayName: String?, avatarIndex: Int): KResult<Unit> =
        fakeBackend.request {
            val account = inMemoryAccounts.state.value.currentAccount
            val profile = account?.profile

            if (profile == null) {
                KResult.Failure(CommonError.SessionMissing)
            } else {
                val updatedProfile = profile.copy(
                    displayName = displayName,
                    avatarIndex = avatarIndex,
                )

                inMemoryAccounts.update { it.withAccount(account.copy(profile = updatedProfile)) }
                KResult.Success(Unit)
            }
        }
}
