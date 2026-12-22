package com.makapp.kaizen.feature.auth.data

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.fakebackend.FakeBackend
import com.makapp.kaizen.feature.auth.domain.AuthError
import com.makapp.kaizen.feature.auth.domain.Session
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class InMemorySessionRepository(
    private val fakeBackend: FakeBackend,
    private val inMemoryAccounts: InMemoryAccounts,
) : SessionRepository {

    override val session: Flow<Session> = inMemoryAccounts.state
        .map { it.session }
        .distinctUntilChanged()

    override val isEmailVerificationPending: Flow<Boolean> = inMemoryAccounts.state
        .map { it.isEmailVerificationPending }
        .distinctUntilChanged()

    override suspend fun signIn(email: String, password: String): KResult<Unit> =
        fakeBackend.request {
            val account = getAccountOrNull(email)

            if (account == null || account.password != password) {
                KResult.Failure(AuthError.WrongCredentials)
            } else {
                inMemoryAccounts.update { it.withSessionOf(account) }
                KResult.Success(Unit)
            }
        }

    override suspend fun signUp(email: String, password: String): KResult<Unit> =
        fakeBackend.request {
            if (getAccountOrNull(email) != null) {
                KResult.Failure(AuthError.EmailAlreadyUsed)
            } else {
                val account = InMemoryAccount(
                    // Not made from the email: a deleted account signing up again would find in the
                    // other repositories what its old id still stores.
                    id = "account-${Random.nextLong()}",
                    email = email,
                    password = password,
                    isEmailVerified = false,
                    profile = null,
                )

                inMemoryAccounts.update { it.withSessionOf(account) }
                KResult.Success(Unit)
            }
        }

    override suspend fun sendPasswordResetEmail(email: String): KResult<Unit> =
        fakeBackend.request { KResult.Success(Unit) }

    override suspend fun sendVerificationEmail(): KResult<Unit> = requestWithAccount {
        KResult.Success(Unit)
    }

    override suspend fun refreshSession(): KResult<Unit> = requestWithAccount { account ->
        inMemoryAccounts.update { it.withSessionOf(account) }
        KResult.Success(Unit)
    }

    override suspend fun signOut() {
        inMemoryAccounts.update { it.withoutSession(Session.SignedOut()) }
    }

    override suspend fun deleteAccount(password: String): KResult<Unit> =
        requestWithAccount { account ->
            if (account.password != password) {
                KResult.Failure(AuthError.WrongCredentials)
            } else {
                inMemoryAccounts.update { state ->
                    state
                        .copy(accounts = state.accounts - account.id)
                        .withoutSession(Session.SignedOut(isAccountDeleted = true))
                }
                KResult.Success(Unit)
            }
        }

    private fun getAccountOrNull(email: String): InMemoryAccount? =
        inMemoryAccounts.state.value.accounts.values
            .firstOrNull { it.email.equals(email, ignoreCase = true) }

    private suspend fun requestWithAccount(
        answer: (InMemoryAccount) -> KResult<Unit>,
    ): KResult<Unit> = fakeBackend.request {
        val account = inMemoryAccounts.state.value.currentAccount

        if (account == null) KResult.Failure(CommonError.SessionMissing) else answer(account)
    }
}
