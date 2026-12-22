package com.makapp.kaizen.feature.createchallenge.ui.infos

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.createchallenge.ui.ChallengeDraftStore
import com.makapp.kaizen.feature.createchallenge.ui.LivesAction
import com.makapp.kaizen.feature.createchallenge.ui.LivesState
import com.makapp.kaizen.feature.createchallenge.ui.getUpdatedMaxLives
import com.makapp.kaizen.feature.createchallenge.ui.isNameMissing
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

internal class InfosViewModel(
    private val challengeDraftStore: ChallengeDraftStore,
    private val uiStateConverter: InfosUiStateConverter,
) : ViewModel() {

    private val draft = challengeDraftStore.startDraft()
    val nameField = draft.nameField

    private val viewModelState = MutableStateFlow(InfosViewModelState())

    val uiState: StateFlow<InfosUiState> = combine(
        viewModelState,
        snapshotFlow { nameField.text.toString() },
        snapshotFlow { draft.maxLives },
        snapshotFlow { draft.hasText },
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            name = nameField.text.toString(),
            maxLives = draft.maxLives,
            hasDraftText = draft.hasText,
        ),
    )

    private val _events = Channel<InfosEvent>(Channel.BUFFERED)
    val events: Flow<InfosEvent> = _events.receiveAsFlow()

    // The first step stays in the stack for the whole flow: its end is the end of the flow, created
    // or not. If Android destroys the activity alone, the next steps then find no draft and come back
    // here, instead of keeping one this screen would replace by an empty one.
    override fun onCleared() {
        challengeDraftStore.clearDraft()
    }

    fun onAction(action: InfosAction) {
        when (action) {
            is InfosAction.LivesChanged ->
                draft.maxLives = getUpdatedMaxLives(
                    maxLives = draft.maxLives,
                    minLives = 0,
                    livesAction = action.livesAction,
                )
            InfosAction.NextClicked -> validate()
            InfosAction.BackClicked -> leave()
            InfosAction.LeaveConfirmed -> {
                viewModelState.update { it.copy(isLeaveConfirmationShown = false) }
                _events.trySend(InfosEvent.FlowLeft)
            }
            InfosAction.LeaveDismissed ->
                viewModelState.update { it.copy(isLeaveConfirmationShown = false) }
        }
    }

    private fun validate() {
        viewModelState.update { it.copy(isNameErrorShown = true) }
        _events.trySend(
            if (isNameMissing(nameField.text)) InfosEvent.FormRefused else InfosEvent.FormAccepted,
        )
    }

    private fun leave() {
        if (draft.hasText) {
            viewModelState.update { it.copy(isLeaveConfirmationShown = true) }
        } else {
            _events.trySend(InfosEvent.FlowLeft)
        }
    }
}

internal data class InfosViewModelState(
    val isNameErrorShown: Boolean = false,
    val isLeaveConfirmationShown: Boolean = false,
)

// region UiState, Action, Event

@Immutable
internal data class InfosUiState(
    val nameError: UiText?,
    val lives: LivesState,
    val shouldConfirmLeaving: Boolean,
    val isLeaveConfirmationShown: Boolean,
)

internal sealed interface InfosAction {
    data class LivesChanged(val livesAction: LivesAction) : InfosAction
    data object NextClicked : InfosAction
    data object BackClicked : InfosAction
    data object LeaveConfirmed : InfosAction
    data object LeaveDismissed : InfosAction
}

internal sealed interface InfosEvent {
    data object FormAccepted : InfosEvent

    /** The name has an error, maybe scrolled out of sight. */
    data object FormRefused : InfosEvent
    data object FlowLeft : InfosEvent
}

// endregion
