package com.makapp.kaizen.feature.createchallenge.ui.editinfos

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengesRepository
import com.makapp.kaizen.feature.createchallenge.ui.EditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.EditNotice
import com.makapp.kaizen.feature.createchallenge.ui.LeaveStep
import com.makapp.kaizen.feature.createchallenge.ui.LivesAction
import com.makapp.kaizen.feature.createchallenge.ui.LivesState
import com.makapp.kaizen.feature.createchallenge.ui.getEditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.getUpdatedMaxLives
import com.makapp.kaizen.feature.createchallenge.ui.hasUnsavedInfos
import com.makapp.kaizen.feature.createchallenge.ui.isNameMissing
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
internal class EditInfosViewModel(
    private val challengeId: String,
    savedStateHandle: SavedStateHandle,
    private val challengesRepository: ChallengesRepository,
    private val uiStateConverter: EditInfosUiStateConverter,
) : ViewModel() {

    val nameField = savedStateHandle.saveable(
        key = "name",
        saver = TextFieldState.Saver,
        init = { TextFieldState() },
    )

    // What the challenge had when the form was filled, so that a restored form knows it even offline.
    // Were lives added on another device since, the backend refuses fewer.
    private val initialName = savedStateHandle.getMutableStateFlow("initialName", "")
    private val initialLives = savedStateHandle.getMutableStateFlow("initialLives", 0)
    private val pickedLives = savedStateHandle.getMutableStateFlow("pickedLives", 0)
    private val isFormFilled = savedStateHandle.getMutableStateFlow("isFormFilled", false)

    private val challenge: StateFlow<Observed<Challenge>> = challengesRepository
        .observeChallenge(challengeId)
        .toObserved()
        .stateInWhileSubscribed(viewModelScope, initialValue = Observed())

    private val viewModelState = MutableStateFlow(EditInfosViewModelState())

    private val hasChanges: Boolean
        get() = hasUnsavedInfos(
            status = getEditFormStatus(challenge.value, isFormFilled.value),
            name = nameField.text,
            initialName = initialName.value,
            pickedLives = pickedLives.value,
            initialLives = initialLives.value,
        )

    val uiState: StateFlow<EditInfosUiState> = combine(
        viewModelState,
        combine(challenge, isFormFilled, initialName, ::Triple),
        snapshotFlow { nameField.text.toString() },
        initialLives,
        pickedLives,
    ) { viewModelState, (challenge, isFormFilled, initialName), name, initialLives, pickedLives ->
        uiStateConverter.toUiState(
            viewModelState = viewModelState,
            challenge = challenge,
            isFormFilled = isFormFilled,
            name = name,
            initialName = initialName,
            initialLives = initialLives,
            pickedLives = pickedLives,
        )
    }.stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            challenge = challenge.value,
            isFormFilled = isFormFilled.value,
            name = nameField.text.toString(),
            initialName = initialName.value,
            initialLives = initialLives.value,
            pickedLives = pickedLives.value,
        ),
    )

    private val _events = Channel<EditInfosEvent>(Channel.BUFFERED)
    val events: Flow<EditInfosEvent> = _events.receiveAsFlow()

    init {
        // Once: what the user typed must survive a refresh, and a process death.
        if (!isFormFilled.value) viewModelScope.launch { fillForm() }
    }

    fun onAction(action: EditInfosAction) {
        when (action) {
            is EditInfosAction.LivesChanged ->
                pickedLives.value = getUpdatedMaxLives(
                    maxLives = pickedLives.value,
                    minLives = initialLives.value,
                    livesAction = action.livesAction,
                )
            EditInfosAction.SaveClicked -> submit()
            EditInfosAction.FirstLifeConfirmed -> save()
            EditInfosAction.FirstLifeDismissed -> closeFirstLifeConfirmation()
            EditInfosAction.BackClicked -> leave()
            EditInfosAction.DiscardConfirmed -> discardChanges()
            EditInfosAction.DiscardDismissed ->
                viewModelState.update { it.copy(leaveStep = LeaveStep.Editing) }
        }
    }

    private suspend fun fillForm() {
        val challenge = challenge.mapNotNull { it.value }.first()

        nameField.setTextAndPlaceCursorAtEnd(challenge.name)
        initialName.value = challenge.name
        initialLives.value = challenge.maxLives
        pickedLives.value = challenge.maxLives
        isFormFilled.value = true
    }

    private fun submit() {
        if (!isFormFilled.value) return
        if (viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(isNameErrorShown = true) }
        if (isNameMissing(nameField.text)) {
            _events.trySend(EditInfosEvent.FormRefused)
            return
        }

        if (initialLives.value == 0 && pickedLives.value > 0) {
            viewModelState.update { it.copy(firstLifeConfirmation = FirstLifeConfirmation()) }
        } else {
            save()
        }
    }

    private fun save() {
        if (viewModelState.value.isSubmitting) return

        viewModelState.update {
            it.copy(
                isSubmitting = true,
                firstLifeConfirmation = it.firstLifeConfirmation?.copy(error = null),
            )
        }
        viewModelScope.launch {
            val result = challengesRepository.updateNameAndLives(
                id = challengeId,
                name = nameField.text.toString(),
                maxLives = pickedLives.value,
            )

            when (result) {
                // The screen stays locked until it leaves, but the dialog would stay above it.
                is KResult.Success -> {
                    viewModelState.update { it.copy(firstLifeConfirmation = null) }
                    _events.send(EditInfosEvent.Saved)
                }
                is KResult.Failure -> showFailure(result.error)
            }
        }
    }

    private suspend fun showFailure(error: KError) {
        val confirmation = viewModelState.value.firstLifeConfirmation

        viewModelState.update {
            it.copy(isSubmitting = false, firstLifeConfirmation = confirmation?.copy(error = error))
        }
        // The dialog shows its own error: its window is above the toasts.
        if (confirmation == null) _events.send(uiStateConverter.toErrorEvent(error))
    }

    private fun closeFirstLifeConfirmation() {
        if (viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(firstLifeConfirmation = null) }
    }

    private fun leave() {
        // A failure would be lost with the screen.
        if (viewModelState.value.isSubmitting) return
        // Changes just discarded are still in the fields: asking again would pop a second screen.
        if (viewModelState.value.leaveStep == LeaveStep.Leaving) return

        if (hasChanges) {
            viewModelState.update { it.copy(leaveStep = LeaveStep.ConfirmationAsked) }
        } else {
            _events.trySend(EditInfosEvent.StepLeft)
        }
    }

    private fun discardChanges() {
        // A second tap on the dialog would close the screen below too.
        if (viewModelState.value.leaveStep != LeaveStep.ConfirmationAsked) return

        viewModelState.update { it.copy(leaveStep = LeaveStep.Leaving) }
        _events.trySend(EditInfosEvent.StepLeft)
    }
}

internal data class EditInfosViewModelState(
    val isNameErrorShown: Boolean = false,
    val isSubmitting: Boolean = false,
    val firstLifeConfirmation: FirstLifeConfirmation? = null,
    val leaveStep: LeaveStep = LeaveStep.Editing,
)

internal data class FirstLifeConfirmation(val error: KError? = null)

// region UiState, Action, Event

@Immutable
internal data class EditInfosUiState(
    val status: EditFormStatus,
    val notice: EditNotice?,
    val nameError: UiText?,
    val lives: LivesState,
    val isFormEnabled: Boolean,
    val isSubmitting: Boolean,
    val firstLifeConfirmation: FirstLifeConfirmationState?,
    val shouldHandleBack: Boolean,
    val isDiscardDialogShown: Boolean,
)

@Immutable
internal data class FirstLifeConfirmationState(val error: UiText?)

internal sealed interface EditInfosAction {
    data class LivesChanged(val livesAction: LivesAction) : EditInfosAction
    data object SaveClicked : EditInfosAction
    data object FirstLifeConfirmed : EditInfosAction
    data object FirstLifeDismissed : EditInfosAction
    data object BackClicked : EditInfosAction
    data object DiscardConfirmed : EditInfosAction
    data object DiscardDismissed : EditInfosAction
}

internal sealed interface EditInfosEvent {
    data object Saved : EditInfosEvent
    data object StepLeft : EditInfosEvent

    /** The name has an error, maybe scrolled out of sight. */
    data object FormRefused : EditInfosEvent
    data class ShowError(val message: UiText) : EditInfosEvent
}

// endregion
