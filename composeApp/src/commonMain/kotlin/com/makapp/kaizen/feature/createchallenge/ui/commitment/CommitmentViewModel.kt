package com.makapp.kaizen.feature.createchallenge.ui.commitment

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import com.makapp.kaizen.feature.createchallenge.ui.ChallengeDraftStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class CommitmentViewModel(
    private val challengesRepository: ChallengesRepository,
    challengeDraftStore: ChallengeDraftStore,
    private val uiStateConverter: CommitmentUiStateConverter,
) : ViewModel() {

    private val draft = challengeDraftStore.draft
    val commitmentField = draft?.commitmentField ?: TextFieldState()

    private val viewModelState = MutableStateFlow(CommitmentViewModelState())

    val uiState: StateFlow<CommitmentUiState> = viewModelState
        .map(uiStateConverter::toUiState)
        .stateInWhileSubscribed(
            scope = viewModelScope,
            initialValue = uiStateConverter.toUiState(viewModelState.value),
        )

    private val _events = Channel<CommitmentEvent>(Channel.BUFFERED)
    val events: Flow<CommitmentEvent> = _events.receiveAsFlow()

    init {
        if (draft == null) _events.trySend(CommitmentEvent.DraftLost)
    }

    fun onAction(action: CommitmentAction) {
        when (action) {
            CommitmentAction.SubmitClicked -> createChallenge()
            CommitmentAction.BackClicked -> leave()
        }
    }

    private fun createChallenge() {
        if (draft == null) return
        if (viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val result = challengesRepository.createChallenge(
                name = draft.nameField.text.toString(),
                maxLives = draft.maxLives,
                motivation = draft.motivationField.text.toString(),
                commitment = draft.commitmentField.text.toString(),
            )

            when (result) {
                // The screen stays locked until it leaves: a second tap would create a second one.
                is KResult.Success -> _events.send(CommitmentEvent.Created)
                is KResult.Failure -> {
                    viewModelState.update { it.copy(isSubmitting = false) }
                    _events.send(uiStateConverter.toErrorEvent(result.error))
                }
            }
        }
    }

    private fun leave() {
        // The challenge may already exist: back on this step, the user would create it again.
        if (viewModelState.value.isSubmitting) return

        _events.trySend(CommitmentEvent.StepLeft)
    }
}

internal data class CommitmentViewModelState(
    val isSubmitting: Boolean = false,
)

// region UiState, Action, Event

@Immutable
internal data class CommitmentUiState(
    val isSubmitting: Boolean,
)

internal sealed interface CommitmentAction {
    data object SubmitClicked : CommitmentAction
    data object BackClicked : CommitmentAction
}

internal sealed interface CommitmentEvent {
    data object Created : CommitmentEvent
    data object StepLeft : CommitmentEvent

    /** The app was killed in the background: the first step has to be filled again. */
    data object DraftLost : CommitmentEvent
    data class ShowError(val message: UiText) : CommitmentEvent
}

// endregion
