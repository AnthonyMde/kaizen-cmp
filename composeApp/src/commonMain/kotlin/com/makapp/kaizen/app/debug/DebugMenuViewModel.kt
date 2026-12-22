package com.makapp.kaizen.app.debug

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.fakebackend.FakeBackend
import com.makapp.kaizen.core.fakebackend.FakeLatency
import com.makapp.kaizen.core.fakebackend.SampleAccounts
import com.makapp.kaizen.feature.auth.data.InMemoryAccounts
import com.makapp.kaizen.feature.auth.domain.Session
import kotlin.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

internal class DebugMenuViewModel(
    private val fakeBackend: FakeBackend,
    // Not `SessionRepository`: only the in-memory accounts let a session be forced.
    private val inMemoryAccounts: InMemoryAccounts,
    private val uiStateConverter: DebugMenuUiStateConverter,
) : ViewModel() {

    private val viewModelState = MutableStateFlow(DebugMenuViewModelState())

    val uiState: StateFlow<DebugMenuUiState> = combine(
        viewModelState,
        inMemoryAccounts.state,
        fakeBackend.conditions,
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            accountsState = inMemoryAccounts.state.value,
            conditions = fakeBackend.conditions.value,
        ),
    )

    fun onAction(action: DebugMenuAction) {
        when (action) {
            DebugMenuAction.OpenClicked -> viewModelState.update { it.copy(isOpen = true) }
            DebugMenuAction.Dismissed -> viewModelState.update { it.copy(isOpen = false) }
            is DebugMenuAction.SessionClicked ->
                inMemoryAccounts.updateSession(
                    when (action.session) {
                        DebugSession.SignedOut -> Session.SignedOut()
                        DebugSession.AccountDeleted -> Session.SignedOut(isAccountDeleted = true)
                        DebugSession.WithoutProfile ->
                            Session.SignedInWithoutProfile(SampleAccounts.ID_WITHOUT_PROFILE)
                        DebugSession.SignedIn -> Session.SignedIn(SampleAccounts.main.id)
                    },
                )
            is DebugMenuAction.EmailVerifiedToggled ->
                inMemoryAccounts.updateEmailVerified(action.isOn)
            is DebugMenuAction.OfflineToggled ->
                fakeBackend.updateConditions { it.copy(isOffline = action.isOn) }
            is DebugMenuAction.ServerErrorToggled ->
                fakeBackend.updateConditions { it.copy(hasServerError = action.isOn) }
            is DebugMenuAction.EmptyListsToggled ->
                fakeBackend.updateConditions { it.copy(hasEmptyLists = action.isOn) }
            is DebugMenuAction.LatencyClicked ->
                fakeBackend.updateConditions { it.copy(latency = action.latency) }
            DebugMenuAction.NextDayClicked -> fakeBackend.moveToNextDay()
        }
    }
}

internal data class DebugMenuViewModelState(val isOpen: Boolean = false)

// region UiState, Action

@Immutable
internal data class DebugMenuUiState(
    val isOpen: Boolean,
    val settings: DebugMenuSettingsState,
)

@Immutable
internal data class DebugMenuSettingsState(
    val session: DebugSession,
    val isEmailVerified: Boolean,
    val isOffline: Boolean,
    val hasServerError: Boolean,
    val hasEmptyLists: Boolean,
    val latency: FakeLatency,
    val clockOffset: Duration,
)

internal enum class DebugSession { SignedOut, AccountDeleted, WithoutProfile, SignedIn }

internal sealed interface DebugMenuAction {
    data object OpenClicked : DebugMenuAction
    data object Dismissed : DebugMenuAction
    data class SessionClicked(val session: DebugSession) : DebugMenuAction
    data class EmailVerifiedToggled(val isOn: Boolean) : DebugMenuAction
    data class OfflineToggled(val isOn: Boolean) : DebugMenuAction
    data class ServerErrorToggled(val isOn: Boolean) : DebugMenuAction
    data class EmptyListsToggled(val isOn: Boolean) : DebugMenuAction
    data class LatencyClicked(val latency: FakeLatency) : DebugMenuAction
    data object NextDayClicked : DebugMenuAction
}

// endregion
