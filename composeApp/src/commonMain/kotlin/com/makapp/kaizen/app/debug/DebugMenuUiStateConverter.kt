package com.makapp.kaizen.app.debug

import com.makapp.kaizen.core.fakebackend.FakeBackendConditions
import com.makapp.kaizen.feature.auth.data.InMemoryAccountsState
import com.makapp.kaizen.feature.auth.domain.Session
import kotlin.time.Duration.Companion.minutes

internal class DebugMenuUiStateConverter {

    fun toUiState(
        viewModelState: DebugMenuViewModelState,
        accountsState: InMemoryAccountsState,
        conditions: FakeBackendConditions,
    ): DebugMenuUiState = DebugMenuUiState(
        isOpen = viewModelState.isOpen,
        settings = DebugMenuSettingsState(
            session = when (val session = accountsState.session) {
                is Session.SignedOut ->
                    if (session.isAccountDeleted) DebugSession.AccountDeleted else DebugSession.SignedOut
                is Session.SignedInWithoutProfile -> DebugSession.WithoutProfile
                is Session.SignedIn -> DebugSession.SignedIn
            },
            isEmailVerified = accountsState.currentAccount?.isEmailVerified == true,
            isOffline = conditions.isOffline,
            hasServerError = conditions.hasServerError,
            hasEmptyLists = conditions.hasEmptyLists,
            latency = conditions.latency,
            clockOffset = conditions.clockOffset.inWholeMinutes.minutes,
        ),
    )
}
