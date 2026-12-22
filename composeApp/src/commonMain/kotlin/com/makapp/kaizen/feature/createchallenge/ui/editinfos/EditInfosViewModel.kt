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
import com.makapp.kaizen.feature.createchallenge.ui.LivesAction
import com.makapp.kaizen.feature.createchallenge.ui.LivesState
import com.makapp.kaizen.feature.createchallenge.ui.getUpdatedMaxLives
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

    private val pickedLives = savedStateHandle.getMutableStateFlow("pickedLives", 0)
    private val isFormFilled = savedStateHandle.getMutableStateFlow("isFormFilled", false)

    private val challenge: StateFlow<Observed<Challenge>> = challengesRepository
        .observeChallenge(challengeId)
        .toObserved()
        .stateInWhileSubscribed(viewModelScope, initialValue = Observed())

    private val viewModelState = MutableStateFlow(EditInfosViewModelState())

    val uiState: StateFlow<EditInfosUiState> = combine(
        viewModelState,
        challenge,
        isFormFilled,
        snapshotFlow { nameField.text.toString() },
        pickedLives,
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            challenge = challenge.value,
            isFormFilled = isFormFilled.value,
            name = nameField.text.toString(),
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
            is EditInfosAction.LivesChanged -> changeLives(action.action)
            EditInfosAction.SaveClicked -> submit()
            EditInfosAction.FirstLifeConfirmed -> save()
            EditInfosAction.FirstLifeDismissed -> closeFirstLifeConfirmation()
            EditInfosAction.BackClicked -> Unit
        }
    }

    private suspend fun fillForm() {
        val challenge = challenge.mapNotNull { it.value }.first()

        nameField.setTextAndPlaceCursorAtEnd(challenge.name)
        pickedLives.value = challenge.maxLives
        isFormFilled.value = true
    }

    private fun changeLives(action: LivesAction) {
        val challenge = challenge.value.value ?: return

        pickedLives.value = getUpdatedMaxLives(
            maxLives = getMaxLives(challenge),
            minLives = challenge.maxLives,
            action = action,
        )
    }

    private fun submit() {
        val challenge = challenge.value.value ?: return

        if (!isFormFilled.value || viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(isNameErrorShown = true) }
        if (nameField.text.isBlank()) {
            _events.trySend(EditInfosEvent.FormRefused)
            return
        }

        if (challenge.isTrueKaizen && getMaxLives(challenge) > 0) {
            viewModelState.update { it.copy(firstLifeConfirmation = FirstLifeConfirmation()) }
        } else {
            save()
        }
    }

    private fun save() {
        val challenge = challenge.value.value ?: return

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
                maxLives = getMaxLives(challenge),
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

    /** Never less than the challenge has, even if lives were added on another device meanwhile. */
    private fun getMaxLives(challenge: Challenge): Int =
        pickedLives.value.coerceAtLeast(challenge.maxLives)
}

internal data class EditInfosViewModelState(
    val isNameErrorShown: Boolean = false,
    val isSubmitting: Boolean = false,
    val firstLifeConfirmation: FirstLifeConfirmation? = null,
)

internal data class FirstLifeConfirmation(val error: KError? = null)

// region UiState, Action, Event

@Immutable
internal data class EditInfosUiState(
    val status: EditFormStatus,
    val notice: EditNotice?,
    val nameError: UiText?,
    val lives: LivesState,
    val isSubmitting: Boolean,
    val firstLifeConfirmation: FirstLifeConfirmationState?,
)

@Immutable
internal data class FirstLifeConfirmationState(val error: UiText?)

internal sealed interface EditInfosAction {
    data class LivesChanged(val action: LivesAction) : EditInfosAction
    data object SaveClicked : EditInfosAction
    data object FirstLifeConfirmed : EditInfosAction
    data object FirstLifeDismissed : EditInfosAction
    data object BackClicked : EditInfosAction
}

internal sealed interface EditInfosEvent {
    data object Saved : EditInfosEvent

    /** The name has an error, maybe scrolled out of sight. */
    data object FormRefused : EditInfosEvent
    data class ShowError(val message: UiText) : EditInfosEvent
}

// endregion
