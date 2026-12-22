package com.makapp.kaizen.feature.auth.data

import com.makapp.kaizen.core.fakebackend.SampleAccount
import com.makapp.kaizen.core.fakebackend.SampleAccounts
import com.makapp.kaizen.feature.auth.domain.Profile
import com.makapp.kaizen.feature.auth.domain.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Every sample account signs in with `<username>@kaizen.test`, `anna@kaizen.test` for instance, and
// the one without a profile with `new@kaizen.test`.
private const val SAMPLE_PASSWORD = "kaizen365"

/** Shared by the two repositories: creating a profile also changes the session. */
internal class InMemoryAccounts {
    private val _state = MutableStateFlow(InMemoryAccountsState(accounts = getInitialAccounts()))
    val state: StateFlow<InMemoryAccountsState> = _state.asStateFlow()

    fun update(transform: (InMemoryAccountsState) -> InMemoryAccountsState) {
        _state.update(transform)
    }

    /**
     * For the debug menu only. An account that no longer fits [session], deleted or with a profile
     * created since, comes back as it was at launch.
     */
    fun updateSession(session: Session) {
        update { state ->
            val account = state.accounts[session.accountId]?.takeIf { it.toSession() == session }
                ?: getInitialAccounts()[session.accountId]

            if (account == null) state.withoutSession(session) else state.withSessionOf(account)
        }
    }

    /** For the debug menu only: the app learns it from its next refresh, as with a real link. */
    fun updateEmailVerified(isEmailVerified: Boolean) {
        update { state ->
            val account = state.currentAccount ?: return@update state

            state.withAccount(account.copy(isEmailVerified = isEmailVerified))
        }
    }

    private fun getInitialAccounts(): Map<String, InMemoryAccount> {
        val sampleAccounts = SampleAccounts.friends + SampleAccounts.strangers + SampleAccounts.main
        val accountWithoutProfile = InMemoryAccount(
            id = SampleAccounts.ID_WITHOUT_PROFILE,
            email = "new@kaizen.test",
            password = SAMPLE_PASSWORD,
            isEmailVerified = false,
            profile = null,
        )

        return (sampleAccounts.map { it.toInMemoryAccount() } + accountWithoutProfile)
            .associateBy { it.id }
    }

    private fun SampleAccount.toInMemoryAccount() = InMemoryAccount(
        id = id,
        email = "$username@kaizen.test",
        password = SAMPLE_PASSWORD,
        isEmailVerified = true,
        profile = Profile(id, username, displayName, avatarIndex),
    )
}

/** @property isEmailVerificationPending what the app knows, late on the account's own state. */
internal data class InMemoryAccountsState(
    val accounts: Map<String, InMemoryAccount>,
    val session: Session = Session.SignedOut(),
    val isEmailVerificationPending: Boolean = false,
) {
    val currentAccount: InMemoryAccount?
        get() = accounts[session.accountId]

    fun withAccount(account: InMemoryAccount) = copy(accounts = accounts + (account.id to account))

    fun withSessionOf(account: InMemoryAccount) = withAccount(account).copy(
        session = account.toSession(),
        isEmailVerificationPending = !account.isEmailVerified,
    )

    fun withoutSession(session: Session) = copy(
        session = session,
        isEmailVerificationPending = false,
    )
}

internal data class InMemoryAccount(
    val id: String,
    val email: String,
    val password: String,
    val isEmailVerified: Boolean,
    val profile: Profile?,
) {
    fun toSession(): Session =
        if (profile == null) Session.SignedInWithoutProfile(id) else Session.SignedIn(id)
}
