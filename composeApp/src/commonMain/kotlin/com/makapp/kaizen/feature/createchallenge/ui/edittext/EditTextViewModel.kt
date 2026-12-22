package com.makapp.kaizen.feature.createchallenge.ui.edittext

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import com.makapp.kaizen.feature.createchallenge.ui.EditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.EditNotice
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(SavedStateHandleSaveableApi::class)
internal class EditTextViewModel(
    private val challengeId: String,
    private val editedText: EditedText,
    savedStateHandle: SavedStateHandle,
    private val challengesRepository: ChallengesRepository,
    private val uiStateConverter: EditTextUiStateConverter,
) : ViewModel() {

    val textField = savedStateHandle.saveable(
        key = "text",
        saver = TextFieldState.Saver,
        init = { TextFieldState() },
    )

    private val isFormFilled = savedStateHandle.getMutableStateFlow("isFormFilled", false)

    private val challenge: StateFlow<Observed<Challenge>> = challengesRepository
        .observeChallenge(challengeId)
        .toObserved()
        .stateInWhileSubscribed(viewModelScope, initialValue = Observed())

    private val viewModelState = MutableStateFlow(EditTextViewModelState())

    val uiState: StateFlow<EditTextUiState> = combine(
        viewModelState,
        challenge,
        isFormFilled,
    ) { viewModelState, challenge, isFormFilled ->
        uiStateConverter.toUiState(editedText, viewModelState, challenge, isFormFilled)
    }.stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            editedText = editedText,
            viewModelState = viewModelState.value,
            challenge = challenge.value,
            isFormFilled = isFormFilled.value,
        ),
    )

    private val _events = Channel<EditTextEvent>(Channel.BUFFERED)
    val events: Flow<EditTextEvent> = _events.receiveAsFlow()

    init {
        // Once: what the user typed must survive a refresh, and a process death.
        if (!isFormFilled.value) viewModelScope.launch { fillForm() }
    }

    fun onAction(action: EditTextAction) {
        when (action) {
            EditTextAction.SaveClicked -> save()
            EditTextAction.BackClicked -> leave()
        }
    }

    private suspend fun fillForm() {
        val challenge = challenge.mapNotNull { it.value }.first()
        val text = when (editedText) {
            EditedText.Motivation -> challenge.motivation
            EditedText.Commitment -> challenge.commitment
        }

        textField.setTextAndPlaceCursorAtEnd(text.orEmpty())
        isFormFilled.value = true
    }

    private fun save() {
        if (!isFormFilled.value) return
        if (viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val text = textField.text.toString()
            val result = when (editedText) {
                EditedText.Motivation -> challengesRepository.updateMotivation(challengeId, text)
                EditedText.Commitment -> challengesRepository.updateCommitment(challengeId, text)
            }

            when (result) {
                // The screen stays locked until it leaves.
                is KResult.Success -> _events.send(EditTextEvent.Saved)
                is KResult.Failure -> {
                    viewModelState.update { it.copy(isSubmitting = false) }
                    _events.send(uiStateConverter.toErrorEvent(result.error))
                }
            }
        }
    }

    private fun leave() {
        // The user would never know whether it was saved.
        if (viewModelState.value.isSubmitting) return

        _events.trySend(EditTextEvent.StepLeft)
    }
}

internal enum class EditedText { Motivation, Commitment }

internal data class EditTextViewModelState(
    val isSubmitting: Boolean = false,
)

// region UiState, Action, Event

@Immutable
internal data class EditTextUiState(
    val title: UiText,
    val info: UiText,
    val placeholder: UiText,
    val status: EditFormStatus,
    val notice: EditNotice?,
    val isFormEnabled: Boolean,
    val isSubmitting: Boolean,
)

internal sealed interface EditTextAction {
    data object SaveClicked : EditTextAction
    data object BackClicked : EditTextAction
}

internal sealed interface EditTextEvent {
    data object Saved : EditTextEvent
    data object StepLeft : EditTextEvent
    data class ShowError(val message: UiText) : EditTextEvent
}

// endregion
