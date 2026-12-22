package com.makapp.kaizen.app

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.auth.domain.Session
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

internal class AppViewModel(
    private val sessionRepository: SessionRepository,
    private val uiStateConverter: AppUiStateConverter,
) : ViewModel() {

    val uiState: StateFlow<AppUiState> = sessionRepository.session
        .map(uiStateConverter::toUiState)
        .stateInWhileSubscribed(viewModelScope, initialValue = AppUiState(root = null))

    private val _events = Channel<AppEvent>(Channel.BUFFERED)
    val events: Flow<AppEvent> = _events.receiveAsFlow()

    init {
        // Said here: the screen that deleted the account is already gone.
        viewModelScope.launch {
            sessionRepository.session
                // The state at launch, not a change: a new ViewModel in the same process would
                // repeat the message.
                .drop(1)
                .collect { session ->
                    if (session is Session.SignedOut && session.isAccountDeleted) {
                        _events.send(AppEvent.ShowSuccess(uiStateConverter.accountDeletedMessage))
                    }
                }
        }
    }
}

// region UiState, Event

@Immutable
internal data class AppUiState(val root: NavKey?)

internal sealed interface AppEvent {
    data class ShowSuccess(val message: UiText) : AppEvent
}

// endregion
